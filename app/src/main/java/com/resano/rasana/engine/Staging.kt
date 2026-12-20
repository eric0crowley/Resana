package com.resano.rasana.engine

import android.content.Context
import com.resano.rasana.core.Safety
import java.io.File

/**
 * مسیر استیج هر قلم داخل نشست — **منبع واحد** برای transport و دفترچهٔ ذخیره:
 * زیرپوشهٔ یکتای `id` (مثل f1, f2) تا دو قلم هم‌نام در یک سبد یا دو انتخاب
 * با مسیر نسبی یکسان روی هم نیفتند و resume هر کدام جدا بماند.
 * پوشه‌های میانی مسیر نسبی ساخته می‌شوند.
 */
object Staging {

    fun dirFor(context: Context, sessionId: String, id: String): File {
        val safeSession = sessionId.replace(Regex("[^A-Za-z0-9._-]"), "_").take(64).ifBlank { "session" }
        val safeId = id.replace(Regex("[^A-Za-z0-9._-]"), "_").take(64).ifBlank { "item" }
        return File(context.filesDir, "staging/$safeSession/$safeId")
    }

    /**
     * فایل مقصد استیج برای قلم. با [createDirs]=false فقط محاسبه می‌شود
     * (برای بررسی وجود در دفترچه، پوشهٔ خالی ساخته نشود).
     */
    fun pathFor(context: Context, sessionId: String, id: String, relativePath: String, createDirs: Boolean = true): File {
        val safeRel = Safety.sanitizeRelativePath(relativePath)
            ?: Safety.sanitizeDisplayName(relativePath)
        val target = File(dirFor(context, sessionId, id), safeRel)
        if (createDirs) target.parentFile?.mkdirs()
        return target
    }
}
