package com.resano.rasana.core

import java.io.File
import java.io.IOException
import java.io.OutputStream

/**
 * درگاه عملیات مقصدِ انتشار: پیاده‌سازی اندرویدی در MediaStorePublisher؛
 * تست‌ها با fake (حتی نتیجهٔ صفرِ finalize) رفتار را بازتولید می‌کنند.
 */
interface PublishStore {
    /** ردیف/سند تازه با وضعیت pending ساخته می‌شود؛ کلید آن برمی‌گردد. */
    fun createPending(safeName: String, mime: String, relativePath: String): String
    fun openOutput(key: String): OutputStream
    /** تأیید نهایی ردیف؛ صفر یعنی انتشار قطعی نشد. */
    fun finalizePending(key: String): Int
    /** پاک‌سازی ردیف/سندِ همین عملیات؛ false یعنی پاک‌سازی تأیید نشد. */
    fun deleteCreated(key: String): Boolean
}

/** خطای انتشار با پیام فارسی برای نمایش به کاربر؛ staged دست‌نخورده می‌ماند. */
class PublishFailedException(message: String) : IOException(message)

/**
 * انتشار اتمی فایلِ تأییدشده (اصلاح P0):
 * - فقط پس از finalizePending با ردیفِ موفق، success برمی‌گردد؛
 * - نتیجهٔ صفر یعنی شکست: ردیف همین عملیات پاک و PublishFailedException پرتاب می‌شود؛
 * - ناموفق‌بودن پاک‌سازی در پیام خطا دیده می‌شود؛
 * - staged هرگز اینجا حذف نمی‌شود؛ مالکیت نگهداری نسخهٔ سالم با فراخواننده است.
 */
fun publishAtomically(
    store: PublishStore,
    staged: File,
    safeName: String,
    mime: String,
    relativePath: String,
): String {
    val key = store.createPending(safeName, mime, relativePath)
    try {
        store.openOutput(key).use { out ->
            staged.inputStream().use { input -> input.copyTo(out) }
        }
        val rows = store.finalizePending(key)
        if (rows <= 0) {
            val cleaned = runCatching { store.deleteCreated(key) }.getOrDefault(false)
            throw PublishFailedException(
                if (cleaned) "انتشار تأیید نشد؛ ردیف ناقص پاک شد"
                else "انتشار تأیید نشد و پاک‌سازی ردیف ناقص تأیید نشد"
            )
        }
        return key
    } catch (e: PublishFailedException) {
        throw e
    } catch (e: Exception) {
        val cleaned = runCatching { store.deleteCreated(key) }.getOrDefault(false)
        if (!cleaned) {
            throw IOException("خطا در انتشار: ${e.message}؛ پاک‌سازی ردیف ناقص تأیید نشد", e)
        }
        throw e
    }
}

/** درگاه انتشار درختی SAF: پیاده‌سازی اندرویدی با DocumentFile؛ تست‌ها با fake. */
interface TreePublishStore {
    /** سند تازه در مسیر نسبی (پوشه‌ها در صورت نبود ساخته می‌شوند)؛ کلید برمی‌گردد. */
    fun createDocument(relativeParts: List<String>, mime: String): String
    fun openOutput(key: String): OutputStream
    /** پاک‌سازی سندِ تازه‌ساختهٔ همین عملیات؛ false یعنی تأیید نشد. */
    fun deleteDocument(key: String): Boolean
}

/**
 * انتشار درختی (SAF) — اصلاح P1-A:
 * در شکست openOutput/copyTo فقط سند تازه‌ساختهٔ همین عملیات پاک می‌شود؛
 * شکست پاک‌سازی در پیام خطا دیده می‌شود؛ فایل قبلی کاربر هرگز لمس نمی‌شود؛
 * staged دست‌نخورده می‌ماند (مالکیت نگهداری با فراخواننده).
 */
fun publishTreeAtomically(
    store: TreePublishStore,
    staged: File,
    displayName: String,
    mime: String,
): String {
    val safeRelative = Safety.sanitizeRelativePath(displayName)
        ?: Safety.sanitizeDisplayName(displayName)
    val parts = safeRelative.split('/')
    val safeMime = mime.ifBlank { "application/octet-stream" }
    val key = store.createDocument(parts, safeMime)
    try {
        store.openOutput(key).use { out ->
            staged.inputStream().use { input -> input.copyTo(out) }
        }
    } catch (e: Exception) {
        val cleaned = runCatching { store.deleteDocument(key) }.getOrDefault(false)
        if (!cleaned) {
            throw IOException("خطا در نوشتن سند تازه: ${e.message}؛ پاک‌سازی آن تأیید نشد", e)
        }
        throw e
    }
    return key
}
