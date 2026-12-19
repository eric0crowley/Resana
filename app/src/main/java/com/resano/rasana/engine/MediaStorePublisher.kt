package com.resano.rasana.engine

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.resano.rasana.core.PublishStore
import com.resano.rasana.core.Safety
import com.resano.rasana.core.TreePublishStore
import com.resano.rasana.core.publishAtomically
import com.resano.rasana.core.publishTreeAtomically
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.IOException
import java.io.OutputStream

/**
 * انتشار اتمی فایلِ تأییدشده: منطق تصمیم (کپی → تأیید ردیف → پاک‌سازی شکست)
 * در `core/Publish.kt` و تست‌پذیر است؛ اینجا فقط پیاده‌سازی اندرویدی درگاه.
 * اول با IS_PENDING=1 نامرئی نوشته می‌شود، بعد از کپی کامل با IS_PENDING=0 قابل‌مشاهده می‌شود.
 * شکست یعنی حذف ردیف همین عملیات؛ staged هرگز اینجا حذف نمی‌شود.
 * فقط فایلی که هش آن تطبیق کرده حق رسیدن به این تابع را دارد.
 */
object MediaStorePublisher {

    fun publish(context: Context, staged: File, displayName: String, mime: String): Uri {
        val resolver = context.contentResolver
        // displayName می‌تواند مسیر نسبی پوشه باشد (folder/sub/file.jpg)
        val safeRelative = Safety.sanitizeRelativePath(displayName)
            ?: Safety.sanitizeDisplayName(displayName)
        val parts = safeRelative.split('/')
        val safeName = parts.last()
        val parentPath = if (parts.size > 1) parts.dropLast(1).joinToString("/") else ""
        val relativePath = Environment.DIRECTORY_DOWNLOADS + "/Rasana" +
            if (parentPath.isBlank()) "" else "/$parentPath"
        val store = object : PublishStore {
            override fun createPending(safeName: String, mime: String, relativePath: String): String {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                return (resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: throw IOException("MediaStore insert failed")).toString()
            }

            override fun openOutput(key: String): OutputStream =
                resolver.openOutputStream(Uri.parse(key))
                    ?: throw IOException("no output stream for $key")

            override fun finalizePending(key: String): Int {
                val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                return resolver.update(Uri.parse(key), done, null, null)
            }

            override fun deleteCreated(key: String): Boolean =
                runCatching { resolver.delete(Uri.parse(key), null, null) > 0 }.getOrDefault(false)
        }
        return Uri.parse(publishAtomically(store, staged, safeName, mime, relativePath))
    }

    /** انتشار در پوشهٔ انتخاب‌شده توسط کاربر (SAF)؛ مسیر نسبی فایل داخل همان پوشه ساخته می‌شود. */
    fun publishToTree(context: Context, staged: File, treeUriString: String, displayName: String, mime: String): Uri {
        val root = DocumentFile.fromTreeUri(context, Uri.parse(treeUriString))
            ?: throw IOException("invalid tree uri")
        val store = object : TreePublishStore {
            override fun createDocument(relativeParts: List<String>, mime: String): String {
                var dir = root
                for (p in relativeParts.dropLast(1)) {
                    dir = dir.findFile(p) ?: dir.createDirectory(p) ?: throw IOException("cannot create directory $p")
                }
                val doc = dir.createFile(mime, relativeParts.last()) ?: throw IOException("cannot create file")
                return doc.uri.toString()
            }

            override fun openOutput(key: String): OutputStream =
                context.contentResolver.openOutputStream(Uri.parse(key))
                    ?: throw IOException("no output stream for $key")

            override fun deleteDocument(key: String): Boolean =
                runCatching { DocumentFile.fromSingleUri(context, Uri.parse(key))?.delete() == true }
                    .getOrDefault(false)
        }
        return Uri.parse(publishTreeAtomically(store, staged, displayName, mime))
    }
}
