package com.resano.rasana.transport

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import com.resano.rasana.core.DIRECTORY_MIME
import com.resano.rasana.core.FileItemMeta
import com.resano.rasana.core.ReceiveResult
import com.resano.rasana.core.Safety
import com.resano.rasana.core.SessionSettlement
import com.resano.rasana.core.receiveToStaged
import com.resano.rasana.engine.Staging
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * تنها transport فعال فعلی: Nearby Connections با استراتژی یک‌به‌یک.
 *
 * پروتکل روی سیم (v2):
 *  1) فرستنده session-manifest (سبد کامل) می‌فرستد و **صبر می‌کند**.
 *  2) گیرنده offer-accept یا offer-reject می‌فرستد.
 *  3) بعد از قبول، فرستنده برای هر قلم به ترتیب file-manifest + STREAM می‌فرستد.
 *  4) گیرنده هش را حین نوشتن استریم حساب می‌کند و با هش manifest مقایسه می‌کند.
 * هیچ استریمی قبل از قبول گیرنده شروع نمی‌شود.
 */
class NearbyTransport(context: Context, listener: Listener) {

    /**
     * یافتهٔ #2: listener قابل-تعویض — رابطِ بازسازی‌شده خودش را وصل می‌کند
     * بی‌آنکه transport (و نشست جاری) تخریب شود. هر رویداد به آخرین listener می‌رود.
     */
    @Volatile
    var listener: Listener = listener

    interface Listener {
        fun onPeerFound(endpointId: String, name: String)
        fun onPeerLost(endpointId: String)
        fun onConnectionInitiated(endpointId: String, name: String, authenticationDigits: String)
        fun onConnected(endpointId: String)
        fun onConnectionFailed(endpointId: String, message: String)
        fun onDisconnected(endpointId: String)
        /** سبد کامل قبل از هر دانلود؛ UI باید قبول/رد را از کاربر بگیرد. */
        fun onOffer(endpointId: String, sessionId: String, items: List<FileItemMeta>)
        fun onOfferAccepted(endpointId: String, sessionId: String)
        fun onOfferRejected(endpointId: String, sessionId: String, reason: String)
        fun onSendProgress(transferred: Long, total: Long)
        fun onSendFileFinished(meta: FileItemMeta)
        fun onSendSessionFinished(success: Boolean, message: String)
        /** نتیجهٔ ذخیرهٔ یک قلم نزد گیرنده به فرستنده رسید (ack)؛ شمارندهٔ زنده برای رابط. */
        fun onFileSaveResult(savedCount: Int, failedCount: Int, totalCount: Int) {}
        fun onReceiveProgress(transferred: Long, total: Long)
        /** نتیجهٔ کامل دریافت: verified، overflow و تعداد بایت رسیده (یافتهٔ ۸: خطا نوعش را حفظ می‌کند). */
        fun onReceiveFinished(meta: FileItemMeta, staged: File, result: ReceiveResult)
        /** توکن QR طرف مقابل پس از اتصال رسید (SHA-256 توکن به‌صورت hex). */
        fun onAuthToken(endpointId: String, tokenHashHex: String)
        fun onAuthOk(endpointId: String)
        /** عکس پروفایل طرف مقابل (JPEG کوچک) رسید. */
        fun onPeerAvatar(endpointId: String, jpegBytes: ByteArray)
        /** آواتار آمادهٔ طرف مقابل رسید. */
        fun onPeerAvatarBuiltin(endpointId: String, builtinId: Int)
        /** نسخهٔ برنامهٔ طرف مقابل پس از اتصال اعلام شد. */
        fun onPeerVersion(endpointId: String, versionCode: Int, versionName: String)
        /** پیشنهاد از نوع «آپدیت خودکار رسانا»؛ سبد عادی نیست، APK خود برنامه است. */
        fun onUpdateOffer(endpointId: String, sessionId: String, items: List<FileItemMeta>, versionCode: Int, versionName: String)
        fun onError(message: String)
    }

    private data class FileOffer(val sessionId: String, val meta: FileItemMeta)

    private class OutgoingPlan(
        val sessionId: String,
        val items: List<FileItemMeta>,
        val openers: Map<String, () -> InputStream>,
        var index: Int = 0,
        var cancelled: Boolean = false,
        var currentPayloadId: Long = -1L,
        var currentMeta: FileItemMeta? = null,
        var currentStream: InputStream? = null,
        var resumeOffsets: Map<String, Long> = emptyMap(),
        // ── تسویهٔ صادقانه (یافته‌های ۱ و ۵) ──
        /** شناسهٔ پیلود BYTESِ مانیفست پیشنهاد؛ تحویل آن، مهلت پاسخ گیرنده را شروع می‌کند. */
        var manifestPayloadId: Long = -1L,
        var guardArmed: Boolean = false,
        /** آیا تاکنون هر نوع ack از گیرنده رسیده؟ (تفکیک گیرندهٔ قدیمی از جدید) */
        var acksSeen: Boolean = false,
        /** ack هر قلم: fileId → SAVED/FAILED */
        val acked: MutableMap<String, SessionSettlement.Ack> = mutableMapOf(),
        /** زمان پایان ارسال آخرین پیلود (0 = هنوز تمام نشده) */
        var payloadsDoneAtMs: Long = 0L,
        /** نسل تایمر تسویه؛ برای بی‌اثرکردن تایمرهای قدیمی */
        var settleGen: Int = 0,
    )

    private val appContext: Context = context.applicationContext
    private val client: ConnectionsClient = Nearby.getConnectionsClient(appContext)
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private val connected = ConcurrentHashMap.newKeySet<String>()
    /** نشست‌هایی که گیرنده قبول کرده (سمت گیرنده). */
    private val acceptedSessions = ConcurrentHashMap.newKeySet<String>()
    /** manifest سبدِ در انتظار تصمیم کاربر، به‌ازای endpoint (سمت گیرنده). */
    private val pendingOffers = ConcurrentHashMap<String, Pair<String, List<FileItemMeta>>>()
    /** صف file-manifestهای یک نشست در حال دریافت (سمت گیرنده). */
    private val fileQueues = ConcurrentHashMap<String, ArrayDeque<FileOffer>>()
    /** برنامه‌ی ارسال فعال، به‌ازای endpoint (سمت فرستنده). */
    private val outgoingPlans = ConcurrentHashMap<String, OutgoingPlan>()
    private val incomingPayloadByEndpoint = ConcurrentHashMap<String, Long>()
    /** نشستِ پذیرفته‌شدهٔ سمت گیرنده، به‌ازای endpoint — مبنای ack ذخیره. */
    private val recvSessions = ConcurrentHashMap<String, String>()

    private fun post(block: () -> Unit) {
        main.post(block)
    }

    private val connectionListener = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: com.google.android.gms.nearby.connection.ConnectionInfo) {
            val digits = info.authenticationDigits ?: ""
            post { listener.onConnectionInitiated(endpointId, info.endpointName, digits) }
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.statusCode == ConnectionsStatusCodes.STATUS_OK) {
                connected.add(endpointId)
                post { listener.onConnected(endpointId) }
            } else {
                val msg = result.status.statusMessage ?: "status ${result.status.statusCode}"
                post { listener.onConnectionFailed(endpointId, msg) }
            }
        }

        override fun onDisconnected(endpointId: String) {
            connected.remove(endpointId)
            pendingOffers.remove(endpointId)
            acceptedSessions.clear()
            fileQueues.remove(endpointId)
            incomingPayloadByEndpoint.remove(endpointId)
            recvSessions.remove(endpointId)
            val plan = outgoingPlans[endpointId]
            plan?.cancelled = true
            runCatching { plan?.currentStream?.close() }
            // اول پیام قطع ارتباط، بعد تسویه — تا وضعیت نهایی، پیام صادقانهٔ «تأیید نشده» باشد
            post { listener.onDisconnected(endpointId) }
            if (plan != null) {
                outgoingPlans.remove(endpointId)
                // یافتهٔ ۱: ارسال کامل بوده ولی ذخیرهٔ بعضی قلم‌ها ack نشده ⇒
                // «اتصال قطع شد؛ ذخیره تأیید نشد» گزارش می‌شود — نه موفقیت خاموش.
                if (plan.payloadsDoneAtMs > 0L && plan.acked.size < plan.items.size) {
                    val decision = SessionSettlement.decide(
                        totalItems = plan.items.size,
                        acked = plan.acked,
                        allPayloadsDone = true,
                        acksSeen = plan.acksSeen,
                        disconnected = true,
                        nowMs = System.currentTimeMillis(),
                        payloadsDoneAtMs = plan.payloadsDoneAtMs,
                    )
                    if (decision is SessionSettlement.Decision.Finish) {
                        val msg = finishMessage(plan, decision, disconnected = true)
                        post { listener.onSendSessionFinished(decision.success, msg) }
                    }
                }
            }
        }
    }

    private val discoveryListener = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            post { listener.onPeerFound(endpointId, info.endpointName) }
        }

        override fun onEndpointLost(endpointId: String) {
            post { listener.onPeerLost(endpointId) }
        }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            when (payload.type) {
                Payload.Type.BYTES -> handleBytes(endpointId, payload.asBytes() ?: ByteArray(0))
                Payload.Type.STREAM -> handleIncomingStream(endpointId, payload)
                else -> post { listener.onError("این نوع داده پشتیبانی نمی‌شود") }
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            val plan = outgoingPlans[endpointId] ?: return
            // تحویل پیشنهاد (پیلود BYTES مانیفست): مهلت پاسخ گیرنده از لحظهٔ تحویل حساب می‌شود،
            // نه از لحظهٔ فراخوانی sendOffer (یافتهٔ ۵).
            if (plan.manifestPayloadId >= 0L && update.payloadId == plan.manifestPayloadId) {
                when (update.status) {
                    PayloadTransferUpdate.Status.SUCCESS -> armOfferGuard(endpointId, plan)
                    PayloadTransferUpdate.Status.CANCELED, PayloadTransferUpdate.Status.FAILURE -> {
                        if (plan.index == 0 && plan.currentPayloadId < 0L && !plan.cancelled) {
                            plan.cancelled = true
                            outgoingPlans.remove(endpointId)
                            post { listener.onSendSessionFinished(false, "ارسال پیشنهاد ناتمام ماند") }
                        }
                    }
                    else -> Unit
                }
                return
            }
            if (update.payloadId != plan.currentPayloadId) return
            when (update.status) {
                PayloadTransferUpdate.Status.IN_PROGRESS -> {
                    val meta = plan.currentMeta
                    val base = meta?.let { plan.resumeOffsets[it.id] ?: 0L } ?: 0L
                    val total = meta?.sizeBytes ?: update.totalBytes
                    post { listener.onSendProgress(base + update.bytesTransferred, total) }
                }
                PayloadTransferUpdate.Status.SUCCESS -> {
                    val meta = plan.currentMeta
                    runCatching { plan.currentStream?.close() }
                    plan.currentStream = null
                    plan.currentPayloadId = -1L
                    plan.currentMeta = null
                    plan.index += 1
                    if (meta != null) post { listener.onSendFileFinished(meta) }
                    if (!plan.cancelled) startNextItem(endpointId, plan)
                }
                PayloadTransferUpdate.Status.CANCELED, PayloadTransferUpdate.Status.FAILURE -> {
                    runCatching { plan.currentStream?.close() }
                    plan.currentStream = null
                    val wasCancelled = plan.cancelled
                    outgoingPlans.remove(endpointId)
                    post {
                        listener.onSendSessionFinished(
                            false,
                            if (wasCancelled) "ارسال لغو شد" else "انتقال لغو/ناموفق شد"
                        )
                    }
                }
            }
        }
    }

    private fun metaFromJson(obj: JSONObject): FileItemMeta {
        val rawName = obj.getString("name")
        val safePath = Safety.sanitizeRelativePath(rawName)
            ?: Safety.sanitizeDisplayName(rawName)
        val mimeRaw = obj.optString("mime", "application/octet-stream")
        val mime = if (mimeRaw.length <= 120 && mimeRaw.none { it.code < 0x20 }) mimeRaw
            else "application/octet-stream"
        return FileItemMeta(
            id = obj.getString("fileId"),
            name = safePath,
            sizeBytes = obj.getLong("size"),
            sha256Hex = obj.getString("sha256").lowercase(),
            mime = mime
        )
    }

    private fun handleBytes(endpointId: String, bytes: ByteArray) {
        if (bytes.size > AVATAR_MAGIC.size && bytes[0] == AVATAR_MAGIC[0] && bytes[1] == AVATAR_MAGIC[1] && bytes[2] == AVATAR_MAGIC[2] && bytes[3] == AVATAR_MAGIC[3]) {
            post { listener.onPeerAvatar(endpointId, bytes.copyOfRange(AVATAR_MAGIC.size, bytes.size)) }
            return
        }
        val text = String(bytes, Charsets.UTF_8)
        val obj = runCatching { JSONObject(text) }.getOrNull() ?: return
        when (obj.optString("type")) {
            "session-manifest" -> handleSessionManifest(endpointId, obj)
            "manifest" -> handleFileManifest(endpointId, obj)
            "offer-accept" -> {
                val sessionId = obj.optString("sessionId")
                val plan = outgoingPlans[endpointId]
                if (plan != null && plan.sessionId == sessionId && !plan.cancelled) {
                    val offsetsObj = obj.optJSONObject("resumeOffsets")
                    if (offsetsObj != null) {
                        val map = mutableMapOf<String, Long>()
                        offsetsObj.keys().forEach { key ->
                            map[key] = offsetsObj.optLong(key, 0L).coerceAtLeast(0L)
                        }
                        plan.resumeOffsets = map
                    }
                    post { listener.onOfferAccepted(endpointId, sessionId) }
                    startNextItem(endpointId, plan)
                }
            }
            "auth-token" -> {
                val hash = obj.optString("tokenHash")
                if (hash.isNotBlank()) post { listener.onAuthToken(endpointId, hash.lowercase()) }
            }
            "auth-ok" -> post { listener.onAuthOk(endpointId) }
            // ack ذخیره از گیرنده (یافتهٔ ۱): «ارسال شد» با «ذخیره شد» فرق می‌کند
            "file-saved" -> handleFileAck(endpointId, obj, saved = true)
            "file-failed" -> handleFileAck(endpointId, obj, saved = false)
            "app-version" -> {
                val vc = obj.optInt("vc")
                val vn = obj.optString("vn")
                if (vc > 0) post { listener.onPeerVersion(endpointId, vc, vn) }
            }
            "avatar-id" -> post { listener.onPeerAvatarBuiltin(endpointId, obj.optInt("id")) }
            "offer-reject", "offer-cancel" -> {
                val sessionId = obj.optString("sessionId")
                // سمت گیرنده: فرستنده لغو کرد. سمت فرستنده: گیرنده رد کرد.
                pendingOffers.remove(endpointId)
                acceptedSessions.remove(sessionId)
                val plan = outgoingPlans[endpointId]
                if (plan != null && plan.sessionId == sessionId) {
                    plan.cancelled = true
                    outgoingPlans.remove(endpointId)
                    runCatching { plan.currentStream?.close() }
                    post { listener.onOfferRejected(endpointId, sessionId, "گیرنده رد کرد") }
                } else {
                    post { listener.onOfferRejected(endpointId, sessionId, "ارسال لغو شد") }
                }
            }
        }
    }

    private fun handleSessionManifest(endpointId: String, obj: JSONObject) {
        val sessionId = obj.optString("sessionId", "session")
        val items = runCatching {
            val arr = obj.getJSONArray("items")
            require(arr.length() in 1..200) { "items count out of range" }
            val list = ArrayList<FileItemMeta>(arr.length())
            for (i in 0 until arr.length()) {
                val it = metaFromJson(arr.getJSONObject(i))
                require(it.sha256Hex.length == 64) { "bad sha256" }
                require(it.mime != DIRECTORY_MIME || it.sizeBytes == 0L) { "dir marker must be 0 bytes" }
                list.add(it)
            }
            list
        }.getOrElse {
            post { listener.onError("سبد نامعتبر: ${it.message}") }
            sendControl(endpointId, "offer-reject", sessionId)
            return
        }
        // نشست هم‌شناسه‌ای که دیگر جریانی ندارد (کامل شده یا قطع شده)، پیشنهاد تازه را سد نمی‌کند.
        val busyReceiving = fileQueues[endpointId]?.let { q -> synchronized(q) { q.isNotEmpty() } } == true
        if (acceptedSessions.contains(sessionId) && !busyReceiving && !incomingPayloadByEndpoint.containsKey(endpointId)) {
            acceptedSessions.remove(sessionId)
        }
        if (pendingOffers.containsKey(endpointId) || acceptedSessions.contains(sessionId)) {
            sendControl(endpointId, "offer-reject", sessionId)
            post { listener.onError("نشست دیگری در جریان است") }
            return
        }
        pendingOffers[endpointId] = sessionId to items
        if (obj.optString("kind") == "app-update") {
            post { listener.onUpdateOffer(endpointId, sessionId, items, obj.optInt("vc"), obj.optString("vn")) }
        } else {
            post { listener.onOffer(endpointId, sessionId, items) }
        }
    }

    private fun handleFileManifest(endpointId: String, obj: JSONObject) {
        val meta = runCatching {
            val m = metaFromJson(obj)
            require(m.mime != DIRECTORY_MIME || m.sizeBytes == 0L) { "dir marker must be 0 bytes" }
            m
        }.getOrElse {
            post { listener.onError("manifest نامعتبر: ${it.message}") }
            return
        }
        val sessionId = obj.optString("sessionId", "session")
        if (!acceptedSessions.contains(sessionId)) {
            post { listener.onError("فایل بدون قبول گیرنده شروع شد؛ لغو شد") }
            return
        }
        val q = fileQueues.getOrPut(endpointId) { ArrayDeque() }
        synchronized(q) { q.addLast(FileOffer(sessionId, meta)) }
    }

    private fun handleIncomingStream(endpointId: String, payload: Payload) {
        val q = fileQueues[endpointId]
        val offer = if (q == null) null else synchronized(q) { q.pollFirst() }
        if (offer == null) {
            // ترتیب رسیدن manifest و STREAM بین دو نوع payload تضمینی نیست؛
            // تا چند ثانیه برای manifest صبر می‌کنیم و بعد دوباره امتحان می‌کنیم.
            io.execute {
                var waited = false
                for (attempt in 0 until 30) {
                    val qq = fileQueues[endpointId]
                    val ready = qq != null && synchronized(qq) { qq.peek() != null }
                    if (ready) {
                        waited = true
                        break
                    }
                    Thread.sleep(100)
                }
                if (waited) {
                    handleIncomingStream(endpointId, payload)
                } else {
                    runCatching { client.cancelPayload(payload.id) }
                    post { listener.onError("استریم بدون manifest رسید؛ لغو شد") }
                }
            }
            return
        }
        if (!acceptedSessions.contains(offer.sessionId)) {
            runCatching { client.cancelPayload(payload.id) }
            post { listener.onError("استریم قبل از قبول گیرنده رسید؛ لغو شد") }
            return
        }
        val stream = payload.asStream()?.asInputStream()
        if (stream == null) {
            post { listener.onError("استریم خالی رسید") }
            return
        }
        incomingPayloadByEndpoint[endpointId] = payload.id
        io.execute {
            val staged = stagingFor(offer.sessionId, offer.meta.id, offer.meta.name)
            try {
                val result = receiveToStaged(
                    input = stream,
                    staged = staged,
                    expectedSize = offer.meta.sizeBytes,
                    expectedSha256Hex = offer.meta.sha256Hex,
                    onProgress = { t -> post { listener.onReceiveProgress(t, offer.meta.sizeBytes) } },
                )
                incomingPayloadByEndpoint.remove(endpointId)
                post { listener.onReceiveFinished(offer.meta, staged, result) }
            } catch (e: Exception) {
                incomingPayloadByEndpoint.remove(endpointId)
                // خطای ورودی/دیسک: به فرستنده ack منفی می‌دهیم تا نشست بی‌جهت منتظر نماند
                ackFileFailed(endpointId, offer.meta.id, "io")
                post { listener.onError("دریافت ناموفق: ${e.message}") }
            }
        }
    }

    /**
     * مسیر استیج هر قلم داخل نشست — از منبع واحد Staging (همان مسیری که
     * دفترچهٔ «در انتظار ذخیره» برای بازیابی استفاده می‌کند؛ یافتهٔ ۴).
     */
    private fun stagingFor(sessionId: String, id: String, relativePath: String): File =
        Staging.pathFor(appContext, sessionId, id, relativePath)

    /** نشستِ پذیرفته‌شدهٔ سمت گیرنده برای endpoint — مبنای ثبت دفترچهٔ ذخیره. */
    fun currentRecvSession(endpointId: String): String? = recvSessions[endpointId]

    private fun sendControl(endpointId: String, type: String, sessionId: String) {
        val msg = JSONObject().apply {
            put("v", 2)
            put("type", type)
            put("sessionId", sessionId)
        }.toString()
        runCatching {
            client.sendPayload(endpointId, Payload.fromBytes(msg.toByteArray(Charsets.UTF_8)))
        }
    }

    /** سبد را به‌صورت پیشنهاد می‌فرستد و منتظر قبول می‌ماند؛ هیچ استریمی هنوز شروع نشده است. */
    fun sendOffer(
        endpointId: String,
        sessionId: String,
        items: List<FileItemMeta>,
        openers: Map<String, () -> InputStream>,
        kind: String? = null,
        updateVersionCode: Int = 0,
        updateVersionName: String = ""
    ) {
        require(items.isNotEmpty()) { "empty basket" }
        val plan = OutgoingPlan(sessionId, items, openers)
        outgoingPlans[endpointId] = plan
        val arr = JSONArray()
        items.forEach { meta ->
            arr.put(JSONObject().apply {
                put("fileId", meta.id)
                put("name", meta.name)
                put("size", meta.sizeBytes)
                put("sha256", meta.sha256Hex)
                put("mime", meta.mime)
            })
        }
        val manifest = JSONObject().apply {
            put("v", 2)
            put("type", "session-manifest")
            put("sessionId", sessionId)
            put("items", arr)
            if (kind != null) {
                put("kind", kind)
                put("vc", updateVersionCode)
                put("vn", updateVersionName)
            }
        }.toString()
        val manifestPayload = Payload.fromBytes(manifest.toByteArray(Charsets.UTF_8))
        plan.manifestPayloadId = manifestPayload.id
        client.sendPayload(endpointId, manifestPayload)
            // یافتهٔ ۵: نتیجهٔ غیرهم‌زمان sendPayload بررسی می‌شود؛ شکست تحویل همان‌جا نشست را می‌بندد
            .addOnFailureListener { e ->
                if (outgoingPlans[endpointId] === plan) {
                    plan.cancelled = true
                    outgoingPlans.remove(endpointId)
                    post { listener.onSendSessionFinished(false, "ارسال پیشنهاد ناموفق: ${e.message}") }
                }
            }
        // اگر رویداد تحویل (SUCCESS پیلود BYTES) هرگز نرسید، مهلت پاسخ از همین‌جا کلید می‌خورد
        main.postDelayed({ armOfferGuard(endpointId, plan) }, OFFER_FALLBACK_ARM_MS)
    }

    /**
     * مهلت ۲ دقیقه‌ای پاسخ گیرنده (یافتهٔ ۵): از لحظهٔ تحویل پیشنهاد شروع می‌شود،
     * نه از لحظهٔ فراخوانی sendOffer — و فقط یک‌بار کلید می‌خورد (بدون پیام تکراری).
     */
    private fun armOfferGuard(endpointId: String, plan: OutgoingPlan) {
        if (plan.guardArmed || plan.cancelled) return
        if (plan.index > 0 || plan.currentPayloadId >= 0L) return // قبول رسیده؛ ارسال شروع شده
        plan.guardArmed = true
        main.postDelayed({
            val p = outgoingPlans[endpointId]
            if (p === plan && !plan.cancelled && plan.index == 0 && plan.currentPayloadId < 0L) {
                plan.cancelled = true
                outgoingPlans.remove(endpointId)
                post { listener.onSendSessionFinished(false, "گیرنده پاسخ نداد؛ پیشنهاد پس از ۲ دقیقه لغو شد") }
            }
        }, OFFER_GUARD_MS)
    }

    /** ack ذخیره از گیرنده: قلم را ثبت و نشست را تسویه می‌کند (یافتهٔ ۱). */
    private fun handleFileAck(endpointId: String, obj: JSONObject, saved: Boolean) {
        val plan = outgoingPlans[endpointId] ?: return
        if (obj.optString("sessionId") != plan.sessionId) return
        val fileId = obj.optString("fileId")
        if (fileId.isEmpty() || plan.items.none { it.id == fileId }) return
        if (plan.acked.containsKey(fileId)) return
        plan.acked[fileId] = if (saved) SessionSettlement.Ack.SAVED else SessionSettlement.Ack.FAILED
        plan.acksSeen = true
        val savedCount = plan.acked.values.count { it == SessionSettlement.Ack.SAVED }
        val failedCount = plan.acked.values.count { it == SessionSettlement.Ack.FAILED }
        post { listener.onFileSaveResult(savedCount, failedCount, plan.items.size) }
        settle(endpointId, plan)
    }

    /**
     * تسویهٔ نشست با منطق خالص SessionSettlement: فقط با همهٔ ackها «کامل»؛
     * قطع ارتباط/مهلت بی‌پاسخ ⇒ «تأیید نشده»؛ گیرندهٔ قدیمی ⇒ رفتار قبلی.
     */
    private fun settle(endpointId: String, plan: OutgoingPlan) {
        if (plan.cancelled) return
        if (outgoingPlans[endpointId] !== plan) return
        val decision = SessionSettlement.decide(
            totalItems = plan.items.size,
            acked = plan.acked,
            allPayloadsDone = plan.payloadsDoneAtMs > 0L,
            acksSeen = plan.acksSeen,
            disconnected = endpointId !in connected,
            nowMs = System.currentTimeMillis(),
            payloadsDoneAtMs = plan.payloadsDoneAtMs,
        )
        when (decision) {
            SessionSettlement.Decision.Wait -> return
            is SessionSettlement.Decision.Finish -> {
                outgoingPlans.remove(endpointId)
                plan.cancelled = true
                val disconnected = endpointId !in connected
                post { listener.onSendSessionFinished(decision.success, finishMessage(plan, decision, disconnected)) }
            }
        }
    }

    /** پیام فارسیِ تسویه برای نمایش به کاربر فرستنده. */
    private fun finishMessage(plan: OutgoingPlan, d: SessionSettlement.Decision.Finish, disconnected: Boolean): String =
        when (d.kind) {
            SessionSettlement.FinishKind.ALL_SAVED -> "ارسال و ذخیرهٔ ${d.saved} فایل تأیید شد"
            SessionSettlement.FinishKind.LEGACY_SUCCESS -> ""
            SessionSettlement.FinishKind.PARTIAL_FAILURE -> {
                val names = plan.items
                    .filter { plan.acked[it.id] == SessionSettlement.Ack.FAILED }
                    .joinToString("، ") { it.name.substringAfterLast('/') }
                    .take(120)
                "ذخیرهٔ ${d.saved} فایل تأیید شد؛ ${d.failed} فایل ناموفق: $names"
            }
            SessionSettlement.FinishKind.UNCONFIRMED -> {
                val prefix = if (disconnected) "اتصال قطع شد؛ " else ""
                "${prefix}ذخیرهٔ ${d.unconfirmed} فایل تأیید نشد"
            }
        }

    private fun startNextItem(endpointId: String, plan: OutgoingPlan) {
        if (plan.cancelled) return
        if (plan.index >= plan.items.size) {
            // پایان ارسال پیلودها ≠ پایان نشست: حالا منتظر ack ذخیرهٔ گیرنده می‌مانیم (یافتهٔ ۱)
            if (plan.payloadsDoneAtMs == 0L) {
                plan.payloadsDoneAtMs = System.currentTimeMillis()
                val gen = plan.settleGen + 1
                plan.settleGen = gen
                main.postDelayed({
                    if (plan.settleGen == gen && !plan.cancelled) settle(endpointId, plan)
                }, SessionSettlement.DEFAULT_ACK_TIMEOUT_MS)
            }
            settle(endpointId, plan)
            return
        }
        val meta = plan.items[plan.index]
        val opener = plan.openers[meta.id]
        if (opener == null) {
            outgoingPlans.remove(endpointId)
            post { listener.onSendSessionFinished(false, "منبع فایل پیدا نشد: ${meta.name}") }
            return
        }
        try {
            val manifest = JSONObject().apply {
                put("v", 2)
                put("type", "manifest")
                put("sessionId", plan.sessionId)
                put("fileId", meta.id)
                put("name", meta.name)
                put("size", meta.sizeBytes)
                put("sha256", meta.sha256Hex)
                put("mime", meta.mime)
            }.toString()
            client.sendPayload(endpointId, Payload.fromBytes(manifest.toByteArray(Charsets.UTF_8)))
            val rawStream = opener()
            val resumeOffset = plan.resumeOffsets[meta.id] ?: 0L
            val stream: InputStream = if (resumeOffset > 0) {
                var skipped = 0L
                while (skipped < resumeOffset) {
                    var n = 0L
                    runCatching { n = rawStream.skip(resumeOffset - skipped) }
                    if (n <= 0L) {
                        val read = rawStream.read()
                        if (read < 0) break
                        n = 1L
                    }
                    skipped += n
                }
                rawStream
            } else rawStream
            val payload = Payload.fromStream(stream)
            plan.currentStream = stream
            plan.currentMeta = meta
            plan.currentPayloadId = payload.id
            client.sendPayload(endpointId, payload).addOnFailureListener { e ->
                runCatching { stream.close() }
                if (outgoingPlans[endpointId] === plan) outgoingPlans.remove(endpointId)
                post { listener.onSendSessionFinished(false, e.message ?: "send failed") }
            }
        } catch (e: Exception) {
            outgoingPlans.remove(endpointId)
            post { listener.onSendSessionFinished(false, "بازکردن فایل ناموفق: ${e.message}") }
        }
    }

    /** ارسال هش توکن QR بعد از اتصال (مد QR). */
    /** عکس پروفایل به‌صورت بایت خام با پیشوند AVA1 (زیر سقف ۳۲KB پیلود BYTES). */
    fun sendAvatar(endpointId: String, jpegBytes: ByteArray) {
        runCatching {
            client.sendPayload(endpointId, Payload.fromBytes(AVATAR_MAGIC + jpegBytes))
        }
    }

    fun sendAvatarBuiltin(endpointId: String, builtinId: Int) {
        val msg = JSONObject().apply {
            put("v", 2); put("type", "avatar-id"); put("id", builtinId)
        }.toString()
        runCatching { client.sendPayload(endpointId, Payload.fromBytes(msg.toByteArray(Charsets.UTF_8))) }
    }

    fun sendAuthToken(endpointId: String, tokenHashHex: String) {
        val msg = JSONObject().apply {
            put("v", 2); put("type", "auth-token"); put("tokenHash", tokenHashHex)
        }.toString()
        runCatching { client.sendPayload(endpointId, Payload.fromBytes(msg.toByteArray(Charsets.UTF_8))) }
    }

    fun sendAuthOk(endpointId: String) = sendControl(endpointId, "auth-ok", "")

    /** اعلام نسخهٔ برنامه بعد از اتصال؛ سمت مقابل برای آپدیت خودکار گوشی‌به‌گوشی استفاده می‌کند. */
    fun sendAppVersion(endpointId: String, versionCode: Int, versionName: String) {
        val msg = JSONObject().apply {
            put("v", 2); put("type", "app-version"); put("vc", versionCode); put("vn", versionName)
        }.toString()
        runCatching { client.sendPayload(endpointId, Payload.fromBytes(msg.toByteArray(Charsets.UTF_8))) }
    }

    /** قبول سبد از طرف گیرنده؛ اگر استیج ناقص قبلی هست، آفست ادامه هم فرستاده می‌شود. */
    fun acceptOffer(endpointId: String, sessionId: String) {
        val pending = pendingOffers.remove(endpointId)
        acceptedSessions.add(sessionId)
        recvSessions[endpointId] = sessionId // مبنای ack ذخیره (یافتهٔ ۱)
        val offsets = JSONObject()
        pending?.second?.forEach { meta ->
            val staged = stagingFor(sessionId, meta.id, meta.name)
            val len = if (staged.exists()) staged.length() else 0L
            if (len in 1..meta.sizeBytes) offsets.put(meta.id, len)
        }
        val msg = JSONObject().apply {
            put("v", 2); put("type", "offer-accept"); put("sessionId", sessionId)
            put("resumeOffsets", offsets)
        }.toString()
        runCatching { client.sendPayload(endpointId, Payload.fromBytes(msg.toByteArray(Charsets.UTF_8))) }
    }

    /** رد سبد از طرف گیرنده. */
    fun rejectOffer(endpointId: String, sessionId: String) {
        pendingOffers.remove(endpointId)
        sendControl(endpointId, "offer-reject", sessionId)
    }

    // ── ack ذخیره به فرستنده (یافتهٔ ۱) ─────────────────────────────
    // سه وضعیت واقعی: قلم رسید (payload SUCCESS)، هش تأیید شد، ذخیره شد.
    // فقط «ذخیره شد» یعنی موفقیت نهایی؛ شکست انتشار یا رد کاربر هم ack منفی می‌فرستد.

    /** ذخیرهٔ قلم موفق بود؛ ردیف/سند نهایی شد. */
    fun ackFileSaved(endpointId: String, fileId: String) =
        sendFileAck(endpointId, fileId, saved = true, reason = "")

    /** ذخیرهٔ قلم شکست خورد (publish/hash/reject/io/…)؛ دلیل برای دیاگ فرستنده ثبت می‌شود. */
    fun ackFileFailed(endpointId: String, fileId: String, reason: String) =
        sendFileAck(endpointId, fileId, saved = false, reason = reason)

    private fun sendFileAck(endpointId: String, fileId: String, saved: Boolean, reason: String) {
        val sessionId = recvSessions[endpointId] ?: return
        val msg = JSONObject().apply {
            put("v", 2)
            put("type", if (saved) "file-saved" else "file-failed")
            put("sessionId", sessionId)
            put("fileId", fileId)
            if (!saved) put("reason", reason.take(40))
        }.toString()
        runCatching {
            client.sendPayload(endpointId, Payload.fromBytes(msg.toByteArray(Charsets.UTF_8)))
        }
    }

    /** لغو کل انتقال جاری؛ چه فرستنده باشیم چه گیرنده. */
    fun cancelCurrent(endpointId: String) {
        // سمت گیرنده
        incomingPayloadByEndpoint.remove(endpointId)?.let { pid ->
            runCatching { client.cancelPayload(pid) }
        }
        // سمت فرستنده
        val plan = outgoingPlans.remove(endpointId)
        if (plan != null) {
            plan.cancelled = true
            sendControl(endpointId, "offer-cancel", plan.sessionId)
            if (plan.currentPayloadId >= 0) {
                runCatching { client.cancelPayload(plan.currentPayloadId) }
            }
            runCatching { plan.currentStream?.close() }
            post { listener.onSendSessionFinished(false, "ارسال لغو شد") }
        }
        val pending = pendingOffers.remove(endpointId)
        if (pending != null) {
            sendControl(endpointId, "offer-cancel", pending.first)
        }
        if (plan != null || pending != null) {
            // نشست از سمت گیرنده هم می‌تواند در جریان باشد
            acceptedSessions.clear()
        }
    }

    // ── یافتهٔ #2: پرس‌وجوی وضعیت برای بازگردانی رابطِ بازسازی‌شده ──

    /** endpointهای متصل فعلی. */
    fun connectedEndpoints(): Set<String> = connected.toSet()

    /** endpoint دارای ارسال فعال (برنامهٔ ارسال در جریان). */
    fun activeSendEndpoint(): String? = outgoingPlans.keys.firstOrNull()

    /** آیا دریافت یا پیشنهادی در جریان است؟ (sessionهای خوابیدهٔ ack شمرده نمی‌شوند) */
    fun hasActiveReceive(): Boolean =
        incomingPayloadByEndpoint.isNotEmpty() || fileQueues.isNotEmpty() || pendingOffers.isNotEmpty()

    /** snapshot پیشنهادِ در انتظار تصمیم — برای بازسازی دیالوگ پس از بازسازی رابط. */
    fun pendingOfferSnapshot(): Triple<String, String, List<FileItemMeta>>? =
        pendingOffers.entries.firstOrNull()?.let { (ep, v) -> Triple(ep, v.first, v.second) }

    /** لغو همهٔ انتقال‌های فعال بدون رابط کاربری (مبدأ: دکمهٔ «لغو» در اعلان سرویس). */
    fun cancelAllActive() {
        val eps = (outgoingPlans.keys + incomingPayloadByEndpoint.keys + pendingOffers.keys).toSet()
        eps.forEach { cancelCurrent(it) }
    }

    fun startDiscovery(localName: String) {
        client.startDiscovery(
            SERVICE_ID, discoveryListener,
            DiscoveryOptions.Builder().setStrategy(STRATEGY).build()
        ).addOnFailureListener { e ->
            post { listener.onError("شروع کشف ناموفق: ${e.message}") }
        }
    }

    fun startAdvertising(localName: String) {
        client.startAdvertising(
            localName, SERVICE_ID, connectionListener,
            AdvertisingOptions.Builder().setStrategy(STRATEGY).build()
        ).addOnFailureListener { e ->
            post { listener.onError("شروع تبلیغ ناموفق: ${e.message}") }
        }
    }

    fun stopDiscovery() = runCatching { client.stopDiscovery() }

    fun stopAdvertising() = runCatching { client.stopAdvertising() }

    fun connect(endpointId: String, localName: String) {
        client.requestConnection(localName, endpointId, connectionListener)
            .addOnFailureListener { e ->
                post { listener.onConnectionFailed(endpointId, e.message ?: "requestConnection failed") }
            }
    }

    fun accept(endpointId: String) {
        client.acceptConnection(endpointId, payloadCallback)
    }

    fun reject(endpointId: String) {
        runCatching { client.rejectConnection(endpointId) }
    }

    fun disconnect(endpointId: String) {
        connected.remove(endpointId)
        runCatching { client.disconnectFromEndpoint(endpointId) }
    }

    fun disconnectAll() {
        connected.toList().forEach { runCatching { client.disconnectFromEndpoint(it) } }
        connected.clear()
    }

    fun isConnected(endpointId: String): Boolean = endpointId in connected

    fun cancelPayload(payloadId: Long) {
        runCatching { client.cancelPayload(payloadId) }
    }

    fun shutdown() {
        disconnectAll()
        stopDiscovery()
        stopAdvertising()
        outgoingPlans.values.forEach { p ->
            p.cancelled = true
            runCatching { p.currentStream?.close() }
        }
        outgoingPlans.clear()
        io.shutdownNow()
    }

    companion object {
        private val AVATAR_MAGIC = "AVA1".toByteArray(Charsets.UTF_8)
        const val SERVICE_ID = "com.resano.rasana.m1"
        private val STRATEGY = Strategy.P2P_POINT_TO_POINT
        /** مهلت پاسخ گیرنده پس از تحویل پیشنهاد (یافتهٔ ۵). */
        private const val OFFER_GUARD_MS = 120_000L
        /** اگر رویداد تحویل هرگز نرسید، این‌قدر بعد از sendOffer مهلت کلید می‌خورد. */
        private const val OFFER_FALLBACK_ARM_MS = 15_000L
    }
}
