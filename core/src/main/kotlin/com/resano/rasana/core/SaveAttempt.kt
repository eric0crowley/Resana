package com.resano.rasana.core

import java.io.File

/**
 * یافتهٔ #7 (گام ۱): تصمیم «تلاش ذخیرهٔ قلم دریافتی» بدون UI و بدون Android.
 * طرف انتشار واقعی (MediaStore / ساخت پوشه) به‌صورت lambda تزریق می‌شود؛ اینجا فقط
 * قرارداد تصمیم پیاده می‌شود:
 *   موفق → حذف استیج + نتیجهٔ انتشار (مثلاً Uri)؛
 *   شکست → حفظ استیج (نسخهٔ سالم برای تلاش مجدد — شکست ≠ حذف داده) + دلیل ack.
 * دلیل شکست «publish» است تا با پروتکل ack یافتهٔ ۱ هم‌خوان بماند (رفتار قبلی حفظ شده).
 *
 * معیار پذیرش یافتهٔ ۷: جریان «دریافت → تأیید → شکست ذخیره → تلاش مجدد» با تست
 * بدون ساخت Activity — گروه `save-attempt-flow` در CoreTests.
 */
object SaveAttempt {

    sealed class Result<out T> {
        /** ذخیره موفق؛ استیج مطابق قرارداد حذف شده است. */
        data class Saved<T>(val value: T) : Result<T>()

        /** ذخیره ناموفق؛ استیج برای تلاش مجدد نگه داشته شده (یا اصلاً وجود ندارد). */
        data class Failed(val reason: String, val stagedRetained: Boolean, val message: String) : Result<Nothing>()
    }

    /**
     * یک تلاش ذخیره. `publish` کار واقعی انتشار را انجام می‌دهد و نتیجه‌اش (مثلاً Uri)
     * را برمی‌گرداند؛ هر استثنایی شکست محسوب می‌شود.
     * حذف استیج فقط پس از موفقیتِ publish انجام می‌شود (شکست هرگز داده را پاک نمی‌کند).
     */
    fun <T> run(staged: File, publish: () -> T): Result<T> = try {
        val value = publish()
        // publish موفق است؛ شکستِ خودِ حذف (نادر) نباید موفقیت را به شکست تبدیل کند
        // (رفتار قدیمی در این لبه استثنا publish را دوباره تحویل می‌داد ⇒ فایل تکراری در مقصد)
        runCatching { staged.delete() }
        Result.Saved(value)
    } catch (e: Exception) {
        Result.Failed("publish", staged.exists(), e.message ?: "publish failed")
    }
}
