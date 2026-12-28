package dev.edgardeleonortega.leemostodos.data.storage

import android.content.ContentResolver
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.Closeable
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream

/**
 * Read-only zip with random access, over a [FileChannel] instead of a path.
 *
 * java.util.zip.ZipFile only opens paths, and without all-files access the app has none: documents
 * come as descriptors from Android. This reads the central directory once and then any entry
 * straight from the descriptor, so CBZ and Office files open without being copied. Supports
 * stored and deflated entries and ZIP64; names that aren't UTF-8 are read as Latin-1.
 *
 * Entries can be read from several threads at once (positional reads don't share a cursor).
 */
class ChannelZip private constructor(
    private val channel: FileChannel,
    private val owner: Closeable,
) : Closeable {

    class Entry internal constructor(
        val name: String,
        internal val method: Int,
        internal val compressedSize: Long,
        val size: Long,
        internal val localHeaderOffset: Long,
        val isEncrypted: Boolean,
    ) {
        val isDirectory: Boolean get() = name.endsWith("/")
    }

    private val size: Long = channel.size()

    val entries: List<Entry>
    private val byName: Map<String, Entry>

    init {
        try {
            entries = readCentralDirectory()
            byName = entries.associateBy { it.name }
        } catch (e: Exception) {
            close()
            throw e as? IOException ?: IOException("Not a valid zip", e)
        }
    }

    fun entry(name: String): Entry? = byName[name]

    fun open(entry: Entry): InputStream {
        if (entry.isEncrypted) throw IOException("Encrypted zip entry: ${entry.name}")
        val header = read(entry.localHeaderOffset, LOCAL_HEADER_SIZE)
        if (header.getInt(0) != LOCAL_HEADER_SIG) throw IOException("Bad local header: ${entry.name}")
        val nameLength = header.getShort(26).toUnsigned()
        val extraLength = header.getShort(28).toUnsigned()
        val dataStart = entry.localHeaderOffset + LOCAL_HEADER_SIZE + nameLength + extraLength
        if (dataStart + entry.compressedSize > size) throw IOException("Truncated entry: ${entry.name}")
        val raw = RangeInputStream(channel, dataStart, entry.compressedSize)
        return when (entry.method) {
            METHOD_STORED -> raw
            METHOD_DEFLATED -> EntryInflaterStream(raw)
            else -> throw IOException("Unsupported compression (${entry.method}): ${entry.name}")
        }
    }

    override fun close() {
        runCatching { channel.close() }
        runCatching { owner.close() }
    }

    private fun readCentralDirectory(): List<Entry> {
        if (size < EOCD_SIZE) throw IOException("Too small for a zip")
        // The end record sits in the last 22 bytes plus a comment of up to 64 KB.
        val tailLength = minOf(size, (EOCD_SIZE + MAX_COMMENT).toLong()).toInt()
        val tailStart = size - tailLength
        val tail = read(tailStart, tailLength)
        var eocd = -1
        for (i in tailLength - EOCD_SIZE downTo 0) {
            if (tail.getInt(i) == EOCD_SIG) {
                eocd = i
                break
            }
        }
        if (eocd < 0) throw IOException("No end of central directory")

        var count = tail.getShort(eocd + 10).toUnsigned().toLong()
        var cdSize = tail.getInt(eocd + 12).toUnsignedLong()
        var cdOffset = tail.getInt(eocd + 16).toUnsignedLong()

        // ZIP64: the real values live in a second record that a locator just before points to.
        if (count == 0xFFFFL || cdSize == 0xFFFFFFFFL || cdOffset == 0xFFFFFFFFL) {
            val locatorPos = tailStart + eocd - ZIP64_LOCATOR_SIZE
            if (locatorPos >= 0) {
                val locator = read(locatorPos, ZIP64_LOCATOR_SIZE)
                if (locator.getInt(0) == ZIP64_LOCATOR_SIG) {
                    val record = read(locator.getLong(8), ZIP64_EOCD_MIN)
                    if (record.getInt(0) != ZIP64_EOCD_SIG) throw IOException("Bad ZIP64 record")
                    count = record.getLong(32)
                    cdSize = record.getLong(40)
                    cdOffset = record.getLong(48)
                }
            }
        }
        if (cdOffset < 0 || cdSize < 0 || cdOffset + cdSize > size || cdSize > MAX_CENTRAL_DIRECTORY) {
            throw IOException("Bad central directory")
        }

        val cd = read(cdOffset, cdSize.toInt())
        val result = ArrayList<Entry>(count.coerceAtMost(65_536).toInt())
        var pos = 0
        while (pos + CD_HEADER_SIZE <= cd.limit() && cd.getInt(pos) == CD_HEADER_SIG) {
            val flags = cd.getShort(pos + 8).toUnsigned()
            val method = cd.getShort(pos + 10).toUnsigned()
            var compressed = cd.getInt(pos + 20).toUnsignedLong()
            var uncompressed = cd.getInt(pos + 24).toUnsignedLong()
            val nameLength = cd.getShort(pos + 28).toUnsigned()
            val extraLength = cd.getShort(pos + 30).toUnsigned()
            val commentLength = cd.getShort(pos + 32).toUnsigned()
            var localOffset = cd.getInt(pos + 42).toUnsignedLong()
            val nameStart = pos + CD_HEADER_SIZE
            if (nameStart + nameLength + extraLength > cd.limit()) throw IOException("Truncated central directory")

            val nameBytes = ByteArray(nameLength).also { cd.position(nameStart); cd.get(it) }
            val name = decodeName(nameBytes, utf8Flag = flags and FLAG_UTF8 != 0)

            // ZIP64 extra field: 64-bit values, only for the fields that are maxed out above.
            var extra = nameStart + nameLength
            val extraEnd = extra + extraLength
            while (extra + 4 <= extraEnd) {
                val id = cd.getShort(extra).toUnsigned()
                val length = cd.getShort(extra + 2).toUnsigned()
                if (id == ZIP64_EXTRA_ID) {
                    var field = extra + 4
                    if (uncompressed == 0xFFFFFFFFL && field + 8 <= extraEnd) { uncompressed = cd.getLong(field); field += 8 }
                    if (compressed == 0xFFFFFFFFL && field + 8 <= extraEnd) { compressed = cd.getLong(field); field += 8 }
                    if (localOffset == 0xFFFFFFFFL && field + 8 <= extraEnd) { localOffset = cd.getLong(field) }
                }
                extra += 4 + length
            }

            if (localOffset < 0 || compressed < 0 || localOffset >= size) throw IOException("Bad entry: $name")
            result += Entry(
                name = name,
                method = method,
                compressedSize = compressed,
                size = uncompressed,
                localHeaderOffset = localOffset,
                isEncrypted = flags and FLAG_ENCRYPTED != 0,
            )
            pos = nameStart + nameLength + extraLength + commentLength
        }
        return result
    }

    private fun read(position: Long, length: Int): ByteBuffer {
        val buffer = ByteBuffer.allocate(length).order(ByteOrder.LITTLE_ENDIAN)
        var at = position
        while (buffer.hasRemaining()) {
            val n = channel.read(buffer, at)
            if (n < 0) throw EOFException("Unexpected end of zip")
            at += n
        }
        buffer.flip()
        return buffer
    }

    /** One entry's bytes, read with positional reads so other entries can be read meanwhile. */
    private class RangeInputStream(
        private val channel: FileChannel,
        private var position: Long,
        private var remaining: Long,
    ) : InputStream() {
        override fun read(): Int {
            val one = ByteArray(1)
            return if (read(one, 0, 1) == 1) one[0].toInt() and 0xFF else -1
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (remaining <= 0) return -1
            val wanted = minOf(len.toLong(), remaining).toInt()
            val n = channel.read(ByteBuffer.wrap(b, off, wanted), position)
            if (n <= 0) return -1
            position += n
            remaining -= n
            return n
        }

        override fun available(): Int = remaining.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    /**
     * Raw deflate needs one extra dummy byte at the end of the input to finish (what ZipFile does
     * internally too).
     */
    private class EntryInflaterStream(input: InputStream) :
        InflaterInputStream(input, Inflater(true), BUFFER_SIZE) {
        private var gaveDummy = false
        private var closed = false

        override fun fill() {
            if (gaveDummy) throw EOFException("Unexpected end of deflated entry")
            len = `in`.read(buf, 0, buf.size)
            if (len == -1) {
                buf[0] = 0
                len = 1
                gaveDummy = true
            }
            inf.setInput(buf, 0, len)
        }

        override fun close() {
            if (closed) return
            closed = true
            super.close()
            inf.end() // created here, so InflaterInputStream doesn't release it
        }
    }

    companion object {
        private const val LOCAL_HEADER_SIG = 0x04034b50
        private const val CD_HEADER_SIG = 0x02014b50
        private const val EOCD_SIG = 0x06054b50
        private const val ZIP64_EOCD_SIG = 0x06064b50
        private const val ZIP64_LOCATOR_SIG = 0x07064b50
        private const val LOCAL_HEADER_SIZE = 30
        private const val CD_HEADER_SIZE = 46
        private const val EOCD_SIZE = 22
        private const val ZIP64_LOCATOR_SIZE = 20
        private const val ZIP64_EOCD_MIN = 56
        private const val ZIP64_EXTRA_ID = 0x0001
        private const val MAX_COMMENT = 0xFFFF
        private const val MAX_CENTRAL_DIRECTORY = 64L * 1024 * 1024
        private const val FLAG_ENCRYPTED = 0x1
        private const val FLAG_UTF8 = 0x800
        private const val METHOD_STORED = 0
        private const val METHOD_DEFLATED = 8
        private const val BUFFER_SIZE = 64 * 1024

        /** First bytes of every zip (and so of CBZ, EPUB, DOCX, XLSX, PPTX). */
        private val MAGIC = byteArrayOf(0x50, 0x4B, 0x03, 0x04)

        fun open(file: File): ChannelZip {
            val stream = FileInputStream(file)
            return ChannelZip(stream.channel, stream)
        }

        /**
         * The zip behind [uri], read in place. Null when the descriptor can't seek (a pipe from a
         * cloud or chat app): those have to be copied first.
         */
        fun open(resolver: ContentResolver, uri: Uri): ChannelZip? {
            val pfd = resolver.openFileDescriptor(uri, "r") ?: return null
            val stream = ParcelFileDescriptor.AutoCloseInputStream(pfd)
            val channel = stream.channel
            val seekable = runCatching { channel.size() > 0 && channel.position(0) != null }.getOrDefault(false)
            if (!seekable) {
                runCatching { stream.close() }
                return null
            }
            return ChannelZip(channel, stream)
        }

        /** Whether [uri] starts like a zip, without reading the rest. */
        fun looksLikeZip(resolver: ContentResolver, uri: Uri): Boolean = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                val header = ByteArray(MAGIC.size)
                var read = 0
                while (read < header.size) {
                    val n = input.read(header, read, header.size - read)
                    if (n < 0) break
                    read += n
                }
                read == header.size && header.contentEquals(MAGIC)
            } ?: false
        }.getOrDefault(false)

        private fun decodeName(bytes: ByteArray, utf8Flag: Boolean): String {
            if (utf8Flag) return String(bytes, Charsets.UTF_8)
            // No flag: most tools still write UTF-8; old Windows ones wrote a code page.
            return try {
                Charsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString()
            } catch (e: CharacterCodingException) {
                String(bytes, Charset.forName("ISO-8859-1"))
            }
        }

        private fun Short.toUnsigned(): Int = toInt() and 0xFFFF
        private fun Int.toUnsignedLong(): Long = toLong() and 0xFFFFFFFFL
    }
}
