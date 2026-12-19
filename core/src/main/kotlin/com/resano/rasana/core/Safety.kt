package com.resano.rasana.core

/**
 * ورودیِ سمت مقابل همیشه غیرقابل‌اعتماد است: نام فایل، مسیر ZIP و متن کاربر.
 * این فایل تنها مرجع پاک‌سازی/اعتبارسنجی در پروژه است (رفتارِ پورت‌شده از تست‌های v16).
 */
object Safety {

    // کاراکترهای جهت‌نما و نامرئی که برای تقلب در نام فایل به کار می‌روند (bidi spoofing).
    private val BIDI = setOf(
        '\u200E', '\u200F', '\u202A', '\u202B', '\u202C', '\u202D', '\u202E',
        '\u2066', '\u2067', '\u2068', '\u2069', '\uFEFF'
    )

    /**
     * نام نمایشی امن برای یک فایل دریافتی: فقط بخش آخر مسیر می‌ماند،
     * کاراکترهای کنترلی/جهت‌نما حذف می‌شوند، نتیجه هرگز خالی یا "." / ".." نیست.
     */
    fun sanitizeDisplayName(raw: String): String {
        val last = raw.replace('\\', '/').substringAfterLast('/')
        val cleaned = last
            .filter { it !in BIDI && it.code >= 0x20 && it.code != 0x7F }
            .trim()
            .trimEnd('.', ' ')
        if (cleaned.isEmpty() || cleaned == "." || cleaned == "..") return "file"
        return cleaned.take(180)
    }

    /**
     * مسیر نسبی چندبخشی برای پوشه‌ها: هر بخش جداگانه پاک می‌شود، بخش‌های خالی/نقطه حذف،
     * و بخش «..» کل مسیر را رد می‌کند (null). نتیجه حداکثر ۸ بخش و ۴۰۰ کاراکتر است.
     */
    fun sanitizeRelativePath(raw: String): String? {
        if (raw.isBlank()) return null
        val p = raw.replace('\\', '/')
        if (p.startsWith("/") || p.contains(':')) return null
        val segs = p.split('/').filter { it.isNotEmpty() && it != "." }
        if (segs.isEmpty() || segs.size > 8) return null
        if (segs.any { it == ".." }) return null
        val cleaned = segs.map { sanitizeDisplayName(it) }
        val joined = cleaned.joinToString("/")
        return if (joined.length > 400) null else joined
    }

    /**
     * ضد Zip-Slip: مسیر ورودیِ یک ورودی ZIP فقط وقتی امن است که نسبی باشد
     * و هیچ بخش خالی/نقطه/دوپ‌نقطه و هیچ کاراکتر جهت‌نما نداشته باشد.
     */
    fun isSafeEntryPath(raw: String): Boolean {
        if (raw.isEmpty()) return false
        val p = raw.replace('\\', '/')
        if (p.startsWith("/") || p.contains(':')) return false
        val parts = p.split('/')
        if (parts.any { it.isEmpty() || it == "." || it == ".." }) return false
        if (parts.any { seg -> seg.any { it in BIDI || it.code < 0x20 } }) return false
        return true
    }

    /** ارقام فارسی/عربی و حروف ي/ك عربی به شکل استاندارد فارسی/ASCII (برای جست‌وجو و کد دستی). */
    /**
     * آیا مسیر یک symbolic link است؟ در پیمایش درخت‌های حساس (دیتای بازی، آمار، کلیک) پیروی نمی‌شود
     * تا چرخهٔ symlink بی‌نهایت نشود و محتوای خارج از درختِ انتخاب‌شده ارسال/شمرده نشود.
     * lstat است: خودِ لینک را بررسی می‌کند نه مقصدش را.
     */
    fun isSymlink(file: java.io.File): Boolean = try {
        java.nio.file.Files.isSymbolicLink(file.toPath())
    } catch (e: Exception) {
        false // مسیر ناموجود یا فسیستم بدون پشتیبانی symlink — لینک نیست
    }

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val c = ch.code
            when {
                c in 0x06F0..0x06F9 -> sb.append('0' + (c - 0x06F0)) // ۰-۹ فارسی
                c in 0x0660..0x0669 -> sb.append('0' + (c - 0x0660)) // ٠-٩ عربی
                c == 0x064A -> sb.append('ی') // ي -> ی
                c == 0x0643 -> sb.append('ک') // ك -> ک
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
