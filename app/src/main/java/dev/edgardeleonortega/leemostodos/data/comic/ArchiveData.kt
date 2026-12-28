package dev.edgardeleonortega.leemostodos.data.comic

import android.os.ParcelFileDescriptor
import me.zhanghai.android.libarchive.Archive
import java.io.File

/**
 * Reads the current libarchive entry's data.
 *
 * Always through archive_read_data_into_fd, never Archive.readData: with some solid RAR5 archives
 * (seen with a 170 MB CBR that WinRAR tests clean) archive_read_data fails partway with
 * "Unsupported block header size", in every libarchive up to master, while the block-based reader
 * that archive_read_data_into_fd uses extracts the same archive byte for byte.
 */
object ArchiveData {

    /** Writes the current entry to [file], replacing it. Deletes it if reading fails. */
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

    /** The current entry's bytes, staged in a temporary file inside [scratchDir]. */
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
