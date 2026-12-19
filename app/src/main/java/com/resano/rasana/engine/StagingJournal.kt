package com.resano.rasana.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * دفترچهٔ «در انتظار ذخیره» (یافتهٔ ۴ گزارش ارزیابی فنی).
 *
 * هر فایلِ تأییدشده که انتشارش شکست خورد — یا پشت دیالوگ بازبینی APK ماند و
 * برنامه بسته شد — اینجا ثبت می‌شود تا با بازشدن دوبارهٔ برنامه، **بدون اتصال
 * به فرستنده** قابل ذخیره یا حذف باشد. کلید: sessionId/fileId (نام‌ها بین نشست‌ها
 * تکراری‌اند).
 *
 * پاک‌سازی بر اساس **زمان ثبت** است، نه mtime پوشه؛ ورودهای مانده‌تر از
 * [MAX_AGE_MS] حذف می‌شوند مگر متعلق به نشستِ فعال ([prune] با activeSessionIds).
 */
object StagingJournal {

    /** حداکثر عمر یک ورودی در انتظار ذخیره: ۷ روز. */
    const val MAX_AGE_MS: Long = 7L * 24 * 60 * 60 * 1000

    data class Entry(
        val sessionId: String,
        val fileId: String,
        /** مسیر نسبیِ هدف (نام با شاخه‌ها) — همان meta.name. */
        val relPath: String,
        val sizeBytes: Long,
        val sha256Hex: String,
        val mime: String,
        /** زمان ثبت ورود (مبنای پاک‌سازی کهنگی). */
        val savedAtMs: Long,
        /** نام نمایشی برای لیست. */
        val stagedName: String,
    ) {
        val key: String get() = "$sessionId/$fileId"
    }

    private fun journalFile(context: Context): File = File(context.filesDir, "staging/journal.json")

    /**
     * قفل read-modify-write: دو انتشار شکست‌خوردهٔ همزمان (IO موازی) نباید
     * ورودِ یکدیگر را از دفترچه پاک کنند. JVM monitor قفل تجدیدپذیر است،
     * پس فراخوانی list()/write() داخل همین قفل امن است.
     */
    private val lock = Any()

    fun list(context: Context): List<Entry> {
        val f = journalFile(context)
        if (!f.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val e = Entry(
                    sessionId = o.optString("sessionId"),
                    fileId = o.optString("fileId"),
                    relPath = o.optString("relPath"),
                    sizeBytes = o.optLong("size"),
                    sha256Hex = o.optString("sha"),
                    mime = o.optString("mime", "application/octet-stream"),
                    savedAtMs = o.optLong("at"),
                    stagedName = o.optString("display"),
                )
                if (e.sessionId.isBlank() || e.fileId.isBlank() || e.relPath.isBlank()) null else e
            }
        }.getOrDefault(emptyList())
    }

    fun add(context: Context, e: Entry) = synchronized(lock) {
        val cur = list(context).filterNot { it.key == e.key }
        write(context, cur + e)
    }

    fun remove(context: Context, sessionId: String, fileId: String) = synchronized(lock) {
        val cur = list(context)
        val next = cur.filterNot { it.sessionId == sessionId && it.fileId == fileId }
        if (next.size != cur.size) write(context, next)
    }

    /**
     * پاک‌سازی کهنگی: ورودهای مانده‌تر از [maxAgeMs] حذف می‌شوند و فایل staged‌شان
     * هم پاک می‌شود؛ ورودهای [activeSessionIds] (نشست در جریان) کنار گذاشته می‌شوند.
     * @return تعداد حذف‌شده‌ها
     */
    fun prune(
        context: Context,
        nowMs: Long = System.currentTimeMillis(),
        activeSessionIds: Set<String> = emptySet(),
        maxAgeMs: Long = MAX_AGE_MS,
    ): Int = synchronized(lock) {
        val cur = list(context)
        if (cur.isEmpty()) return 0
        var removed = 0
        val keep = cur.filter { e ->
            val expired = nowMs - e.savedAtMs > maxAgeMs && e.sessionId !in activeSessionIds
            if (expired) {
                runCatching { Staging.pathFor(context, e.sessionId, e.fileId, e.relPath, createDirs = false).delete() }
                removed++
                false
            } else true
        }
        if (removed > 0) write(context, keep)
        removed
    }

    private fun write(context: Context, entries: List<Entry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("sessionId", e.sessionId)
                put("fileId", e.fileId)
                put("relPath", e.relPath)
                put("size", e.sizeBytes)
                put("sha", e.sha256Hex)
                put("mime", e.mime)
                put("at", e.savedAtMs)
                put("display", e.stagedName)
            })
        }
        runCatching { journalFile(context).writeText(arr.toString()) }
    }
}
