package com.resano.rasana.security

import android.content.Context
import android.content.pm.PackageManager
import com.resano.rasana.core.Hashing
import java.io.File

/**
 * اثر انگشت امضای سازنده برای APK:
 *  - از فایل دریافتی (قبل از هر دکمه‌ی نصبی به کاربر نشان داده می‌شود)
 *  - از نسخه‌ی نصب‌شده‌ی همان بسته (برای تشخیص تعویض امضا)
 */
object ApkSigner {

    fun fingerprintOfApkFile(context: Context, apk: File): String? {
        val info = context.packageManager
            .getPackageArchiveInfo(apk.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
            ?: return null
        return fingerprintOf(info.packageName, info)
    }

    fun fingerprintOfInstalled(context: Context, packageName: String): String? {
        val info = runCatching {
            context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        }.getOrNull() ?: return null
        return fingerprintOf(packageName, info)
    }

    fun packageNameOfApk(context: Context, apk: File): String? =
        context.packageManager
            .getPackageArchiveInfo(apk.absolutePath, 0)
            ?.packageName

    private fun fingerprintOf(packageName: String, info: android.content.pm.PackageInfo): String? {
        val signers = info.signingInfo?.apkContentsSigners ?: return null
        if (signers.isEmpty()) return null
        // امضای خط اول امضای موثر است؛ برای امضای چرخشی همین امضای فعلی نمایش داده می‌شود.
        val sha = Hashing.sha256Hex(signers[0].toByteArray())
        return Hashing.signerFingerprint(sha)
    }
}
