package dev.edgardeleonortega.leemostodos.data.office

import dev.edgardeleonortega.leemostodos.R
import dev.edgardeleonortega.leemostodos.i18n.tr
import android.content.ContentResolver
import android.net.Uri
import android.util.Xml
import dev.edgardeleonortega.leemostodos.data.storage.ChannelZip
import org.xmlpull.v1.XmlPullParser
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Modern Office file (DOCX, XLSX, PPTX): a zip of XML parts linked by relationships
 * (.rels files in _rels folders). Read-only; each format interprets its own parts.
 */
class OoxmlPackage private constructor(private val zip: ChannelZip) : Closeable {

    /** Lowercased names (no leading slash) for case-insensitive lookup. */
    private val entriesByLowerName: Map<String, String> =
        zip.entries.associate { it.name.lowercase() to it.name }

    init {
        if (zip.entry("[Content_Types].xml") == null && "[content_types].xml" !in entriesByLowerName) {
            zip.close()
            throw IOException(tr(R.string.err_office_no_content_types))
        }
        if ("encryptioninfo" in entriesByLowerName || "encryptedpackage" in entriesByLowerName) {
            zip.close()
            throw SecurityException(tr(R.string.err_office_protected))
        }
    }

    private val relsCache = HashMap<String, Map<String, Relationship>>()

    fun exists(path: String): Boolean = resolveName(path) != null

    fun open(path: String): InputStream? = resolveName(path)?.let { name -> zip.entry(name)?.let(zip::open) }

    fun bytes(path: String): ByteArray? = open(path)?.use { it.readBytes() }

    /** Null if the part doesn't exist. */
    fun xml(path: String): XNode? = open(path)?.use { XNode.parse(it) }

    /**
     * "word/document.xml" -> "word/_rels/document.xml.rels". Targets come back resolved from the
     * zip root.
     */
    fun relationships(partPath: String): Map<String, Relationship> = relsCache.getOrPut(partPath) {
        val dir = partPath.substringBeforeLast('/', "")
        val name = partPath.substringAfterLast('/')
        val relsPath = (if (dir.isEmpty()) "" else "$dir/") + "_rels/$name.rels"
        val root = xml(relsPath) ?: return@getOrPut emptyMap()
        root.children("Relationship").mapNotNull { rel ->
            val id = rel.attr("Id") ?: return@mapNotNull null
            val target = rel.attr("Target") ?: return@mapNotNull null
            val external = rel.attr("TargetMode").equals("External", ignoreCase = true)
            id to Relationship(
                id = id,
                type = rel.attr("Type").orEmpty(),
                target = if (external) target else resolvePath(dir, target),
                external = external,
            )
        }.toMap()
    }

    /** Target of the officeDocument relationship in /_rels/.rels. */
    fun mainPart(): String? = relationships("").values
        .firstOrNull { it.type.endsWith("/officeDocument") }?.target

    override fun close() = zip.close()

    private fun resolveName(path: String): String? {
        val clean = path.removePrefix("/")
        return if (zip.entry(clean) != null) clean else entriesByLowerName[clean.lowercase()]
    }

    companion object {
        /** A local file: a cached copy of a document that can't be read in place. */
        fun open(file: File): OoxmlPackage {
            if (isCompoundFile(runCatching { file.inputStream() }.getOrNull())) throw protectedOrOld()
            val zip = try {
                ChannelZip.open(file)
            } catch (e: IOException) {
                throw IOException(tr(R.string.err_office_damaged), e)
            }
            return OoxmlPackage(zip)
        }

        /**
         * Straight from the descriptor Android hands out, without copying. Null when it can't
         * seek (a pipe from a cloud or chat app): copy the file and use [open] (File) then.
         */
        fun open(resolver: ContentResolver, uri: Uri): OoxmlPackage? {
            if (isCompoundFile(runCatching { resolver.openInputStream(uri) }.getOrNull())) throw protectedOrOld()
            val zip = try {
                ChannelZip.open(resolver, uri) ?: return null
            } catch (e: IOException) {
                throw IOException(tr(R.string.err_office_damaged), e)
            }
            return OoxmlPackage(zip)
        }

        /** Encrypted Office files (and legacy .doc/.xls/.ppt) are compound files, not zips. */
        private fun protectedOrOld() = SecurityException(tr(R.string.err_office_protected_or_old))

        private fun isCompoundFile(stream: InputStream?): Boolean = try {
            stream?.use { input ->
                val header = ByteArray(8)
                input.read(header) == 8 && header.contentEquals(OLE_SIGNATURE)
            } ?: false
        } catch (e: IOException) {
            false
        }

        private val OLE_SIGNATURE = byteArrayOf(
            0xD0.toByte(), 0xCF.toByte(), 0x11, 0xE0.toByte(), 0xA1.toByte(), 0xB1.toByte(), 0x1A, 0xE1.toByte(),
        )

        /** Joins a directory and a relative path ("../media/a.png") without escaping the root. */
        fun resolvePath(baseDir: String, target: String): String {
            val decoded = percentDecode(target)
            if (decoded.startsWith("/")) return normalize(decoded.removePrefix("/"))
            return normalize(if (baseDir.isEmpty()) decoded else "$baseDir/$decoded")
        }

        private fun normalize(path: String): String {
            val parts = ArrayDeque<String>()
            path.split('/').forEach { part ->
                when (part) {
                    "", "." -> Unit
                    ".." -> parts.removeLastOrNull()
                    else -> parts.addLast(part)
                }
            }
            return parts.joinToString("/")
        }

        private fun percentDecode(text: String): String {
            if ('%' !in text) return text
            return try {
                java.net.URLDecoder.decode(text.replace("+", "%2B"), "UTF-8")
            } catch (e: IllegalArgumentException) {
                text
            }
        }

        fun imageMediaType(path: String): String? = when (path.substringAfterLast('.').lowercase()) {
            "png" -> "image/png"
            "jpg", "jpeg", "jpe" -> "image/jpeg"
            "gif" -> "image/gif"
            "bmp" -> "image/bmp"
            "webp" -> "image/webp"
            "svg" -> "image/svg+xml"
            else -> null // EMF, WMF, TIFF...: Android can't decode them
        }
    }
}

data class Relationship(val id: String, val type: String, val target: String, val external: Boolean)

/**
 * Minimal XML node. Names are stored without prefix ("w:p" -> "p"), except attributes in the
 * relationships namespace, kept as "r:id", "r:embed"... so they don't collide with "w:id".
 */
class XNode(
    val name: String,
    val attrs: Map<String, String>,
    val children: List<XNode>,
    /** Own text only, not the children's. */
    val text: String,
) {
    fun attr(name: String): String? = attrs[name]

    fun child(name: String): XNode? = children.firstOrNull { it.name == name }

    fun children(name: String): List<XNode> = children.filter { it.name == name }

    /** Depth-first. */
    fun find(name: String): XNode? {
        for (c in children) {
            if (c.name == name) return c
            c.find(name)?.let { return it }
        }
        return null
    }

    fun findAll(name: String, into: MutableList<XNode> = mutableListOf()): List<XNode> {
        for (c in children) {
            if (c.name == name) into += c
            c.findAll(name, into)
        }
        return into
    }

    /** path("spPr", "xfrm", "off") */
    fun path(vararg names: String): XNode? {
        var node: XNode? = this
        for (n in names) node = node?.child(n) ?: return null
        return node
    }

    fun allText(): String = buildString { appendAllText(this) }

    private fun appendAllText(sb: StringBuilder) {
        sb.append(text)
        children.forEach { it.appendAllText(sb) }
    }

    companion object {
        const val REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

        fun parse(input: InputStream): XNode {
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            parser.setInput(input, null)
            val stack = ArrayDeque<Builder>()
            var root: XNode? = null
            while (true) {
                when (parser.next()) {
                    XmlPullParser.START_TAG -> {
                        val attrs = HashMap<String, String>(parser.attributeCount * 2)
                        for (i in 0 until parser.attributeCount) {
                            val key = if (parser.getAttributeNamespace(i) == REL_NS) {
                                "r:" + parser.getAttributeName(i)
                            } else {
                                parser.getAttributeName(i)
                            }
                            attrs[key] = parser.getAttributeValue(i)
                        }
                        stack.addLast(Builder(parser.name, attrs))
                    }
                    XmlPullParser.TEXT -> stack.lastOrNull()?.text?.append(parser.text)
                    XmlPullParser.END_TAG -> {
                        val node = stack.removeLast().build()
                        if (stack.isEmpty()) root = node else stack.last().children += node
                    }
                    XmlPullParser.END_DOCUMENT -> break
                }
            }
            return root ?: throw IOException(tr(R.string.err_empty_xml))
        }
    }

    private class Builder(val name: String, val attrs: Map<String, String>) {
        val children = ArrayList<XNode>()
        val text = StringBuilder()
        fun build() = XNode(name, attrs, children, text.toString())
    }
}
