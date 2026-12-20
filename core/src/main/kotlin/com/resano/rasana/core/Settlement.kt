package com.resano.rasana.core

/**
 * تسویهٔ نشست ارسال از دید فرستنده — منطق خالص و تست‌پذیر (یافتهٔ ۱ گزارش ارزیابی فنی).
 *
 * سه وضعیت واقعی را از هم تفکیک می‌کند:
 *  - «ارسال شد»: پیلود به لایهٔ Nearby رسید (جای دیگری ثبت می‌شود)؛
 *  - «صحت تأیید شد»: گیرنده هش را حین دریافت حساب کرده؛
 *  - «ذخیره شد»: گیرنده پس از انتشار موفق، ack فرستاده است.
 *
 * قاعده: فرستنده فقط با دریافت همهٔ ackها نشست را «کامل» اعلام می‌کند؛
 * قطع ارتباط یا مهلتِ بی‌پاسخ، ذخیره‌های بی‌ack را «تأیید نشده» گزارش می‌کند، نه موفق.
 * گیرندهٔ قدیمی (بدون ack) با LEGACY_SUCCESS پشتیبانی می‌شود تا رفتار قبلی حفظ شود.
 */
object SessionSettlement {

    /** وضعیت هر قلم نزد فرستنده پس از دریافت ack گیرنده. */
    enum class Ack { SAVED, FAILED }

    /** چرا نشست تمام شد. */
    enum class FinishKind {
        /** همهٔ قلم‌ها ذخیره‌شان تأیید شد. */
        ALL_SAVED,
        /** بعضی ذخیره شد، بعضی ack منفی گرفتند. */
        PARTIAL_FAILURE,
        /** ارسال کامل ولی ذخیرهٔ بعضی قلم‌ها هرگز تأیید نشد (قطع ارتباط یا مهلت). */
        UNCONFIRMED,
        /** گیرندهٔ نسخهٔ قدیمی (بدون ack): موفقیتِ صرف ارسال، همان رفتار قبلی. */
        LEGACY_SUCCESS,
    }

    sealed class Decision {
        /** هنوز باید صبر کرد (ارسال جریان دارد یا مهلت ack تمام نشده). */
        data object Wait : Decision()

        data class Finish(
            val success: Boolean,
            val kind: FinishKind,
            val saved: Int,
            val failed: Int,
            val unconfirmed: Int,
        ) : Decision()
    }

    /** مهلت دریافت ack پس از پایان ارسال همهٔ پیلودها (کپیِ گیرنده ممکن است طول بکشد). */
    const val DEFAULT_ACK_TIMEOUT_MS: Long = 300_000L

    fun decide(
        totalItems: Int,
        acked: Map<String, Ack>,
        allPayloadsDone: Boolean,
        acksSeen: Boolean,
        disconnected: Boolean,
        nowMs: Long,
        payloadsDoneAtMs: Long,
        timeoutMs: Long = DEFAULT_ACK_TIMEOUT_MS,
    ): Decision {
        require(totalItems >= 1) { "empty basket" }
        if (!allPayloadsDone) return Decision.Wait
        val saved = acked.values.count { it == Ack.SAVED }
        val failed = acked.values.count { it == Ack.FAILED }
        val pending = (totalItems - acked.size).coerceAtLeast(0)
        if (pending > 0) {
            // قطع ارتباط: ذخیره‌های بی‌ack هرگز موفق اعلام نمی‌شوند (حتی با گیرندهٔ قدیمی)
            if (disconnected) {
                return Decision.Finish(false, FinishKind.UNCONFIRMED, saved, failed, pending)
            }
            if (nowMs - payloadsDoneAtMs >= timeoutMs) {
                return if (acksSeen) {
                    Decision.Finish(false, FinishKind.UNCONFIRMED, saved, failed, pending)
                } else {
                    // گیرندهٔ نسخهٔ قدیمی: ack ندارد — رفتار قبلی (موفقیتِ صرف ارسال)
                    Decision.Finish(true, FinishKind.LEGACY_SUCCESS, saved, failed, pending)
                }
            }
            return Decision.Wait
        }
        return if (failed == 0) {
            Decision.Finish(true, FinishKind.ALL_SAVED, saved, 0, 0)
        } else {
            Decision.Finish(false, FinishKind.PARTIAL_FAILURE, saved, failed, 0)
        }
    }
}
