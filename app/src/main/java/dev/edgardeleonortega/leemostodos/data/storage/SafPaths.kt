package dev.edgardeleonortega.leemostodos.data.storage

import android.os.Environment
import java.io.File

/**
 * Maps between storage document IDs ("primary:Manga/Berserk") and the paths they stand for.
 * Only for moving data saved by versions that read storage by path, and to open the folder
 * picker where the old library was. Never used to read files.
 */
object SafPaths {
    const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"

    /** /storage/emulated/0/Manga -> "primary:Manga"; /storage/1A2B-3C4D/Books -> "1A2B-3C4D:Books". */
    fun documentIdFor(file: File): String? {
        val path = file.absolutePath.trimEnd('/')
        val primary = Environment.getExternalStorageDirectory().absolutePath
        return when {
            path == primary -> "primary:"
            path.startsWith("$primary/") -> "primary:" + path.removePrefix("$primary/")
            path.startsWith("/storage/") -> {
                val rest = path.removePrefix("/storage/")
                val volume = rest.substringBefore('/')
                if (volume.isEmpty() || volume == "emulated" || volume == "self") return null
                "$volume:" + rest.substringAfter('/', "")
            }
            else -> null
        }
    }

    /**
     * "primary:Manga/Berserk" -> /storage/emulated/0/Manga/Berserk; "1A2B-3C4D:Books" ->
     * /storage/1A2B-3C4D/Books.
     */
    fun fileForDocumentId(documentId: String): File? {
        val volume = documentId.substringBefore(':', missingDelimiterValue = "")
        if (volume.isEmpty()) return null
        val relative = documentId.substringAfter(':')
        val root = when (volume) {
            "primary" -> Environment.getExternalStorageDirectory()
            "home" -> File(Environment.getExternalStorageDirectory(), Environment.DIRECTORY_DOCUMENTS)
            else -> File("/storage", volume)
        }
        return if (relative.isEmpty()) root else File(root, relative)
    }
}
