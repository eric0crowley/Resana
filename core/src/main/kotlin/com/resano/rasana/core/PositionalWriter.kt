package com.resano.rasana.core

import java.io.File
import java.io.RandomAccessFile

/**
 * نویسنده‌ی موقعیت‌مند روی فایل مقصد (استیج خصوصی گیرنده).
 * به‌جای append کور، هر چانک در آفست مطلق خودش نوشته می‌شود؛
 * replay چانک همان بایت‌ها را سر جایش می‌گذارد و خرابیِ «طول درست، محتوای غلط» نمی‌سازد.
 */
class PositionalFileWriter(private val file: File) : java.io.Closeable {

    private val raf = RandomAccessFile(file, "rw")

    fun preallocate(sizeBytes: Long) {
        raf.setLength(sizeBytes)
    }

    fun writeAt(offset: Long, bytes: ByteArray) {
        synchronized(raf) {
            raf.seek(offset)
            raf.write(bytes)
        }
    }

    fun verifyAgainst(expectedSha256Hex: String): Boolean =
        Hashing.sha256HexOfFile(file).equals(expectedSha256Hex, ignoreCase = true)

    override fun close() {
        raf.close()
    }
}
