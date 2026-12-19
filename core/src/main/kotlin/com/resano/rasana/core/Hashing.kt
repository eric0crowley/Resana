package com.resano.rasana.core

import java.io.File
import java.security.MessageDigest

/** هش و اثر انگشت؛ تنها مرجع قالب‌بندی در کل پروژه. */
object Hashing {

    private const val HEX = "0123456789abcdef"

    fun sha256Hex(data: ByteArray): String =
        bytesToHex(MessageDigest.getInstance("SHA-256").digest(data))

    fun sha256HexOfFile(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return bytesToHex(md.digest())
    }

    fun bytesToHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            sb.append(HEX[v ushr 4])
            sb.append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    /** تبدیل hex به بایت؛ ورودی نامعتبر null (برای توکن اسکن‌شده از QR). */
    fun hexToBytes(hex: String): ByteArray? {
        val clean = hex.trim().lowercase()
        if (clean.length < 32 || clean.length % 2 != 0) return null
        if (clean.any { it !in '0'..'9' && it !in 'a'..'f' }) return null
        return ByteArray(clean.length / 2) { i ->
            ((clean[i * 2].digitToInt(16) shl 4) or clean[i * 2 + 1].digitToInt(16)).toByte()
        }
    }

    /** اثر انگشت نشست: ۸ بایت اول توکن، گروه‌های چهارتایی (همان قالبی که دمو نشان می‌دهد). */
    fun sessionFingerprint(token: ByteArray): String {
        require(token.size >= 8) { "token too short for fingerprint" }
        val hex = bytesToHex(token.copyOfRange(0, 8)).uppercase()
        return (0 until 4).joinToString(" ") { hex.substring(it * 4, it * 4 + 4) }
    }

    /** اثر انگشت امضای سازنده: جفت‌های هگز با دونقطه، از SHA-256 هگز ۶۴ کاراکتری. */
    fun signerFingerprint(sha256Hex: String): String {
        val clean = sha256Hex.trim().lowercase()
        require(clean.length == 64 && clean.all { it in '0'..'9' || it in 'a'..'f' }) {
            "expected 64-char sha256 hex"
        }
        return clean.uppercase().chunked(2).joinToString(":")
    }
}
