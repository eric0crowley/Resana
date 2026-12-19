package com.resano.rasana.core

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/** نتیجهٔ دریافت استریم به استیج. */
data class ReceiveResult(
    val transferred: Long,
    val sha256Hex: String,
    val verified: Boolean,
    /** true یعنی استریم از ظرفیت اعلام‌شده بیشتر داد. */
    val overflow: Boolean = false,
)

/**
 * خواندن استریم به استیج (اصلاح P1-B):
 * - قبل از نوشتن هر قطعه، ظرفیت باقی‌ماندهٔ اعلام‌شده کنترل می‌شود؛
 *   قطعه‌ای که از sizeBytes عبور کند هرگز نوشته نمی‌شود (overflow=true)؛
 * - پیشوند موجود اول هش می‌شود (resume از آخرین بایت)؛
 * - فقط طولِ برابر و SHA-256 برابر می‌سازد verified؛ فایل تأییدنشده هرگز منتشر نمی‌شود
 *   (دروازهٔ verified در فراخواننده)؛
 * - ورودی بسته می‌شود؛ حذف استیج در شکست با فراخواننده است.
 */
fun receiveToStaged(
    input: InputStream,
    staged: File,
    expectedSize: Long,
    expectedSha256Hex: String,
    onProgress: (transferred: Long) -> Unit = {},
    bufferBytes: Int = 128 * 1024,
): ReceiveResult {
    val digest = MessageDigest.getInstance("SHA-256")
    var existing = if (staged.exists()) staged.length() else 0L
    if (existing > expectedSize) {
        runCatching { staged.delete() }
        existing = 0L
    }
    var transferred = existing
    var lastPosted = existing
    input.use { stream ->
        if (existing > 0L) {
            staged.inputStream().use { prefix ->
                val pbuf = ByteArray(bufferBytes)
                while (true) {
                    val pn = prefix.read(pbuf)
                    if (pn <= 0) break
                    digest.update(pbuf, 0, pn)
                }
            }
        }
        java.io.FileOutputStream(staged, existing > 0L).use { out ->
            val buf = ByteArray(bufferBytes)
            while (true) {
                val n = stream.read(buf)
                if (n <= 0) break
                if (transferred + n > expectedSize) {
                    // کنترل ظرفیت قبل از نوشتن: قطعهٔ زائد هرگز روی دیسک نمی‌رود
                    val overflowHex = digest.digest().joinToString("") { "%02x".format(it) }
                    return ReceiveResult(transferred, overflowHex, verified = false, overflow = true)
                }
                out.write(buf, 0, n)
                digest.update(buf, 0, n)
                transferred += n
                if (transferred - lastPosted >= 1024 * 1024) {
                    lastPosted = transferred
                    onProgress(transferred)
                }
            }
        }
    }
    val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
    val verified = transferred == expectedSize &&
        actualHex.equals(expectedSha256Hex, ignoreCase = true)
    return ReceiveResult(transferred, actualHex, verified)
}
