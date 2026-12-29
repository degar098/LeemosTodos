package dev.edgardeleonortega.leemostodos.data.comic

import android.os.ParcelFileDescriptor
import me.zhanghai.android.libarchive.Archive
import java.io.File

/**
 * Always archive_read_data_into_fd, never Archive.readData. With some solid RAR5 files (a 170 MB
 * CBR that tests fine in WinRAR) readData dies halfway with "Unsupported block header size", on
 * every libarchive version I tried. The into_fd path extracts the same file fine.
 */
object ArchiveData {

    /** Deletes [file] if reading fails. */
    fun writeTo(archive: Long, file: File) {
        try {
            ParcelFileDescriptor.open(
                file,
                ParcelFileDescriptor.MODE_WRITE_ONLY or ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE,
            ).use { Archive.readDataIntoFd(archive, it.fd) }
        } catch (e: Throwable) {
            file.delete()
            throw e
        }
    }

    fun readBytes(archive: Long, scratchDir: File): ByteArray {
        val temp = File.createTempFile("entry", null, scratchDir)
        try {
            writeTo(archive, temp)
            return temp.readBytes()
        } finally {
            temp.delete()
        }
    }
}
