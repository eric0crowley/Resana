package com.resano.rasana.transport

import android.content.Context

/**
 * مالک سطح-فرایند انتقال (یافتهٔ #2 از ممیزی):
 *  - transport و نشست جاری پشتچرخهٔ عمر رابط کاربری زنده می‌مانند؛ بازسازی Activity
 *    دیگر نشست را نمی‌کشد (حذفِ shutdown از onDispose رابط).
 *  - رابط فقط listener موقت وصل/جدا می‌کند؛ رویدادها همیشه به آخرین listener می‌روند.
 *  - لغو اعلان TransferService بدون نیاز به رابط کاربری کار می‌کند (معیار پذیرش یافتهٔ #2).
 *
 * یادداشت صادقانه: رزرو وضعیتِ ارسالِ سمت فرستنده (resumeOffsets) عمداً روی دیسک
 * ذخیره نمی‌شود — این نقشه در پیام offer-accept از گیرنده می‌آید و گیرنده همان است
 * که استیج را روی دیسک نگه می‌دارد (Staging + دفترچهٔ R3). وضعیت فرستنده
 * connection-scoped است: پس از مرگ فرایند، اتصال Nearby می‌میرد و resume از
 * پیشنهاد تازه + پیشوند استیجِ گیرنده ادامه می‌یابد (پوشش‌داده‌شده در e2e-resume هسته).
 */
object TransferHost {

    private val lock = Any()

    @Volatile
    private var transportRef: NearbyTransport? = null

    /** listener بی‌اثر: تا پیش از وصل شدن رابط (یا پس از جدایی آن) رویداد به مقصد مرده نرود. */
    private val neutralListener = object : NearbyTransport.Listener {
        override fun onPeerFound(endpointId: String, name: String) {}
        override fun onPeerLost(endpointId: String) {}
        override fun onConnectionInitiated(endpointId: String, name: String, authenticationDigits: String) {}
        override fun onConnected(endpointId: String) {}
        override fun onConnectionFailed(endpointId: String, message: String) {}
        override fun onDisconnected(endpointId: String) {}
        override fun onOffer(endpointId: String, sessionId: String, items: List<com.resano.rasana.core.FileItemMeta>) {}
        override fun onOfferAccepted(endpointId: String, sessionId: String) {}
        override fun onOfferRejected(endpointId: String, sessionId: String, reason: String) {}
        override fun onSendProgress(transferred: Long, total: Long) {}
        override fun onSendFileFinished(meta: com.resano.rasana.core.FileItemMeta) {}
        override fun onSendSessionFinished(success: Boolean, message: String) {}
        override fun onReceiveProgress(transferred: Long, total: Long) {}
        override fun onReceiveFinished(meta: com.resano.rasana.core.FileItemMeta, staged: java.io.File, result: com.resano.rasana.core.ReceiveResult) {}
        override fun onAuthToken(endpointId: String, tokenHashHex: String) {}
        override fun onAuthOk(endpointId: String) {}
        override fun onPeerAvatar(endpointId: String, jpegBytes: ByteArray) {}
        override fun onPeerAvatarBuiltin(endpointId: String, builtinId: Int) {}
        override fun onPeerVersion(endpointId: String, versionCode: Int, versionName: String) {}
        override fun onUpdateOffer(endpointId: String, sessionId: String, items: List<com.resano.rasana.core.FileItemMeta>, versionCode: Int, versionName: String) {}
        override fun onError(message: String) {}
    }

    /** transport واحدِ فرایند؛ اولین فراخوانی می‌سازد و از UI هرگز تخریب نمی‌شود. */
    fun get(context: Context): NearbyTransport = synchronized(lock) {
        transportRef ?: NearbyTransport(context.applicationContext, neutralListener).also { transportRef = it }
    }

    /** وصل کردن listener رابطِ جاری (پس از بازسازی Activity، رابطِ تازه جایگزین می‌شود). */
    fun attach(listener: NearbyTransport.Listener) {
        synchronized(lock) { transportRef }?.listener = listener
    }

    /** جدا کردن listener هنگام تخریب رابط — بدون shutdown؛ فقط به حالت بی‌اثر می‌رود. */
    fun detach(listener: NearbyTransport.Listener) {
        synchronized(lock) { transportRef }?.let { t ->
            if (t.listener === listener) t.listener = neutralListener
        }
    }

    /** لغو همهٔ انتقال‌های فعال، بی‌نیاز از رابط کاربری — مبدأ: دکمهٔ «لغو» در اعلان. */
    fun cancelActiveTransfers(): Boolean {
        val t = synchronized(lock) { transportRef } ?: return false
        t.cancelAllActive()
        return true
    }
}
