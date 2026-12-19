package com.resano.rasana.core

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * نشست جفت‌سازی.
 * مد Nearby: کد شش‌رقمی از API (authenticationDigits) می‌آید و همین کلاس فقط انقضا/محدودیت تلاش را نگه می‌دارد.
 * مد QR: توکن تصادفی ۳۲ بایتی داخل QR می‌رود؛ کد و اثر انگشت از همان توکن مشتق می‌شوند تا هر دو گوشی یکسان ببینند.
 */
class PairingSession(
    val mode: PairMode,
    val token: ByteArray,
    val createdAtEpochMs: Long,
    val ttlMs: Long = 60_000L
) {
    init {
        require(token.size >= 16) { "pairing token too short" }
    }

    fun code6(): String {
        val d = MessageDigest.getInstance("SHA-256").digest(token)
        val v = ((d[0].toInt() and 0xFF) shl 16) or
                ((d[1].toInt() and 0xFF) shl 8) or
                (d[2].toInt() and 0xFF)
        return (v % 1_000_000).toString().padStart(6, '0')
    }

    fun fingerprint(): String = Hashing.sessionFingerprint(token)

    fun isExpired(nowEpochMs: Long): Boolean = nowEpochMs - createdAtEpochMs > ttlMs
}

object PairingFactory {

    fun create(
        mode: PairMode,
        nowEpochMs: Long,
        randomBytes: (Int) -> ByteArray = { n -> ByteArray(n).also { SecureRandom().nextBytes(it) } }
    ): PairingSession = PairingSession(mode, randomBytes(32), nowEpochMs)
}

/** محدودکننده‌ی تلاش کد دستی/اتصال: حداکثر N تلاش در هر پنجره‌ی زمانی. */
class AttemptLimiter(
    private val maxAttempts: Int = 5,
    private val windowMs: Long = 60_000L
) {
    private var count = 0
    private var windowStart = Long.MIN_VALUE

    fun tryAcquire(nowEpochMs: Long): Boolean {
        if (windowStart == Long.MIN_VALUE || nowEpochMs - windowStart > windowMs) {
            windowStart = nowEpochMs
            count = 0
        }
        if (count >= maxAttempts) return false
        count++
        return true
    }

    fun reset() {
        count = 0
        windowStart = Long.MIN_VALUE
    }
}
