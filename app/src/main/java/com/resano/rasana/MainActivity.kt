package com.resano.rasana

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.StatFs
import android.content.ContentUris
import android.graphics.BitmapFactory
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import android.os.Environment
import androidx.compose.material3.Checkbox
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.resano.rasana.core.DIRECTORY_MIME
import com.resano.rasana.core.FileItemMeta
import com.resano.rasana.core.Hashing
import com.resano.rasana.core.PairMode
import com.resano.rasana.core.PairingFactory
import com.resano.rasana.core.PairingSession
import com.resano.rasana.core.ReceiveResult
import com.resano.rasana.core.Safety
import com.resano.rasana.core.SaveAttempt
import com.resano.rasana.engine.MediaStorePublisher
import com.resano.rasana.engine.Staging
import com.resano.rasana.engine.StagingJournal
import com.resano.rasana.engine.TransferService
import com.resano.rasana.pair.QrCode
import com.resano.rasana.pair.QrScannerView
import com.resano.rasana.security.ApkSigner
import com.resano.rasana.transport.NearbyTransport
import com.resano.rasana.transport.TransferHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject

/* ── پالت بصری (همان زبان دمو) ───────────────────────── */
private val BgTop = Color(0xFF0D1230)
private val BgBottom = Color(0xFF070A1C)
private val CardBg = Color(0xFF141A38)
private val CardStroke = Color(0xFF232B57)
private val InnerBg = Color(0xFF0F1430)
private val Muted = Color(0xFF9AA5CC)
private val Purple = Color(0xFF7C6CFF)
private val Purple2 = Color(0xFF9B7CFF)
private val Teal = Color(0xFF2DD4BF)
private val Green = Color(0xFF34D399)
private val Amber = Color(0xFFFFC857)
private val Danger = Color(0xFFFF7A93)
private val OnBg = Color(0xFFEEF1FF)

private val PurpleBrush = Brush.linearGradient(listOf(Purple, Purple2))
private val TealBrush = Brush.linearGradient(listOf(Teal, Green))

private val RasanaFont = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold)
)

private data class PairRequest(val endpointId: String, val name: String, val digits: String)

private data class BasketOffer(
    val endpointId: String,
    val sessionId: String,
    val items: List<FileItemMeta>
)

/** قلم APK که بعد از دانلود، قبل از انتشار منتظر بازبینی امضاست. */
private data class OfferUi(
    val endpointId: String,
    val meta: FileItemMeta,
    val staged: File,
    val verified: Boolean,
    val signerFingerprint: String?,
    val signerMatchesInstalled: Boolean?,
    val packageName: String?
)

private data class SelectedItem(
    val uri: Uri,
    val name: String,
    val size: Long,
    val mime: String,
    val relativePath: String? = null
)

private data class SavedInfo(val uri: Uri, val name: String, val mime: String)

/**
 * نتیجهٔ ناقص پیمایش پوشه (یافتهٔ ۳): سقف ۲۰۰ قلم، عمق ۱۲ یا خطای دسترسی
 * بی‌صدا رد نمی‌شود — پیش از افزودن به سبد، تأیید آگاهانهٔ کاربر می‌خواهد.
 */
private data class PendingWalk(
    val items: List<SelectedItem>,
    val totalSize: Long,
    val hitLimit: Boolean,
    val hitDepth: Boolean,
    val unreadable: List<String>,
    val walkCompleted: Boolean,
)

private data class InstalledApp(
    val packageName: String,
    val label: String,
    val sizeBytes: Long,
    val sourceDir: String,
    val isSplit: Boolean,
    val icon: Bitmap? = null,
    val isSystem: Boolean = false,
    val dataBytes: Long = 0L,
    val splitDirs: List<String> = emptyList()
)

private fun drawableToBitmap(drawable: Drawable, sizePx: Int = 96): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(canvas)
    return bitmap
}

private data class HistoryEntry(
    val title: String,
    val subtitle: String,
    val outgoing: Boolean,
    val sizeBytes: Long = 0L,
    val savedUri: String? = null,
    val peerName: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

private data class Cat(val label: String, val mimes: List<String>, val color: Color, val letter: String)

private val CATS = listOf(
    Cat("برنامه‌ها", listOf("application/vnd.android.package-archive"), Color(0xFF6FB3E8), "ب"),
    Cat("تصاویر", listOf("image/*"), Color(0xFFB79CFF), "ت"),
    Cat("ویدیو", listOf("video/*"), Color(0xFFFF8FA3), "و"),
    Cat("موسیقی", listOf("audio/*"), Color(0xFF4BE6C3), "م"),
    Cat("اسناد", listOf("application/pdf", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "text/plain"), Color(0xFF8FA8FF), "س"),
    Cat("APK", listOf("application/vnd.android.package-archive"), Color(0xFFFFB35C), "A"),
    Cat("پوشه", listOf("folder"), Color(0xFF7ED491), "پ"),
    Cat("سایر", listOf("*/*"), Color(0xFFA7B0D8), "•")
)

/** سرعت/ETA با میانگین متحرک؛ پیشرفت را محدودکننده‌ی نرخ به UI می‌دهد. */
private class ProgressTracker {
    private var lastBytes = -1L
    private var lastAt = 0L
    private var speed = 0.0
    fun reset() { lastBytes = -1L; lastAt = 0L; speed = 0.0 }
    /** @return (percent, speedText, etaText) */
    fun update(bytes: Long, total: Long): Triple<Int, String, String> {
        val now = System.currentTimeMillis()
        if (lastBytes >= 0 && now > lastAt && bytes > lastBytes) {
            val inst = (bytes - lastBytes) * 1000.0 / (now - lastAt)
            speed = if (speed == 0.0) inst else speed * 0.75 + inst * 0.25
        }
        lastBytes = bytes; lastAt = now
        val percent = if (total > 0) ((bytes * 100) / total).toInt().coerceIn(0, 100) else 0
        val speedText = if (speed >= 1024) "${formatSize(speed.toLong())}/ثانیه" else ""
        val etaText = if (speed >= 1024 && total > bytes) {
            val sec = ((total - bytes) / speed).toLong()
            when {
                sec < 60 -> "مانده: ${faDigits(sec.toString())} ثانیه"
                sec < 3600 -> "مانده: ${faDigits((sec / 60).toString())} دقیقه"
                else -> "مانده: ${faDigits((sec / 3600).toString())} ساعت"
            }
        } else ""
        return Triple(percent, speedText, etaText)
    }
}

private fun loadHistory(context: Context): List<HistoryEntry> {
    val f = File(context.filesDir, "history.json")
    if (!f.exists()) return emptyList()
    return runCatching {
        val arr = JSONArray(f.readText())
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            HistoryEntry(
                title = o.optString("title", "فایل"),
                subtitle = o.optString("subtitle", ""),
                outgoing = o.optBoolean("outgoing", false),
                sizeBytes = o.optLong("size", 0L),
                savedUri = o.optString("uri").ifBlank { null },
                peerName = o.optString("peer", ""),
                timestamp = o.optLong("ts", 0L)
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveHistory(context: Context, items: List<HistoryEntry>) {
    runCatching {
        val arr = JSONArray()
        items.take(200).forEach { h ->
            arr.put(JSONObject().apply {
                put("title", h.title); put("subtitle", h.subtitle)
                put("outgoing", h.outgoing); put("size", h.sizeBytes)
                put("uri", h.savedUri ?: ""); put("peer", h.peerName); put("ts", h.timestamp)
            })
        }
        File(context.filesDir, "history.json").writeText(arr.toString())
    }
}

/** F3 (A-05): گارد انتشارِ هم‌زمان دیالوگ دریافت — سطح‌فایل تا در اسکلت بایت‌کدی `RasanaApp` ننشیند (سقف ۶۴KB متد JVM). */
private val publishInFlight = mutableStateOf(false)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val scheme = darkColorScheme(
                primary = Purple,
                onPrimary = Color.White,
                secondary = Teal,
                onSecondary = Color(0xFF06231F),
                tertiary = Amber,
                background = BgBottom,
                onBackground = OnBg,
                surface = CardBg,
                onSurface = OnBg,
                surfaceVariant = InnerBg,
                onSurfaceVariant = Muted,
                outline = CardStroke,
                error = Danger,
                onError = Color.White
            )
            androidx.compose.runtime.CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalTextStyle provides TextStyle(fontFamily = RasanaFont)
            ) {
                MaterialTheme(colorScheme = scheme) {
                    RasanaApp()
                }
            }
        }
    }
}

private fun faDigits(s: String): String {
    val fa = "۰۱۲۳۴۵۶۷۸۹"
    return s.map { c -> if (c in '0'..'9') fa[c - '0'] else c }.joinToString("")
}

private fun formatSize(bytes: Long): String {
    if (bytes < 0) return "نامشخص"
    return when {
        bytes < 1024 -> "${faDigits(bytes.toString())} بایت"
        bytes < 1024 * 1024 -> "${faDigits((bytes / 1024).toString())} کیلوبایت"
        bytes < 1024L * 1024 * 1024 ->
            "${faDigits(String.format("%.1f", bytes / (1024.0 * 1024)).replace(".", "٫"))} مگابایت"
        else ->
            "${faDigits(String.format("%.2f", bytes / (1024.0 * 1024 * 1024)).replace(".", "٫"))} گیگابایت"
    }
}

private fun queryMeta(context: Context, uri: Uri): Pair<String, Long> {
    var name = "file"
    var size = 0L
    context.contentResolver.query(
        uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null
    )?.use { c ->
        if (c.moveToFirst()) {
            if (!c.isNull(0)) name = c.getString(0) ?: name
            if (!c.isNull(1)) size = c.getLong(1)
        }
    }
    return name to size
}

/** هش را با پیشرفت خواندن حساب می‌کند؛ ‎(hex, bytes)‎ برمی‌گرداند تا حجم واقعی هم معلوم شود. */
private fun sha256OfFile(file: File): Pair<String, Long> {
    val digest = java.security.MessageDigest.getInstance("SHA-256")
    var total = 0L
    file.inputStream().use { input ->
        val buf = ByteArray(256 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            digest.update(buf, 0, n)
            total += n
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) } to total
}

private fun receivedTreeBase(treeStr: String?, sub: String): String? {
    val legacy = Environment.getExternalStorageDirectory().path + "/Download/Rasana/$sub"
    if (treeStr == null) return legacy
    return runCatching {
        val docId = DocumentsContract.getTreeDocumentId(Uri.parse(treeStr))
        val volume = docId.substringBefore(':', "")
        val rel = docId.substringAfter(':', "")
        val rootPath = if (volume == "primary") Environment.getExternalStorageDirectory().path else "/storage/$volume"
        if (rel.isBlank()) "$rootPath/$sub" else "$rootPath/$rel/$sub"
    }.getOrNull()
}

private fun copyTree(src: File, dst: File): Boolean {
    var ok = true
    if (src.isDirectory) {
        dst.mkdirs()
        src.listFiles()?.forEach { if (!copyTree(it, File(dst, it.name))) ok = false }
    } else {
        dst.parentFile?.mkdirs()
        try {
            src.inputStream().use { i -> dst.outputStream().use { o -> i.copyTo(o) } }
        } catch (e: Exception) {
            ok = false
        }
    }
    return ok
}

private fun sha256OfUri(
    context: Context, uri: Uri, onProgress: (Long) -> Unit = {}
): Pair<String, Long> {
    val md = MessageDigest.getInstance("SHA-256")
    var counted = 0L
    var lastReported = 0L
    context.contentResolver.openInputStream(uri)?.use { input ->
        val buf = ByteArray(128 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            md.update(buf, 0, n)
            counted += n
            if (counted - lastReported >= 1024 * 1024) {
                lastReported = counted
                onProgress(counted)
            }
        }
    } ?: throw IllegalStateException("openInputStream failed")
    onProgress(counted)
    return Hashing.bytesToHex(md.digest()) to counted
}

@Suppress("DEPRECATION")
private fun bluetoothEnabled(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter?.isEnabled == true
    } else {
        BluetoothAdapter.getDefaultAdapter()?.isEnabled == true
    }

private fun radiosOn(context: Context): Boolean {
    val bt = bluetoothEnabled(context)
    val wifi = (context.getSystemService(Context.WIFI_SERVICE) as? WifiManager)?.isWifiEnabled == true
    return bt && wifi
}

/* ── اجزای بصری ──────────────────────────────────────── */

@Composable
private fun LogoMark(sizeDp: Int = 46) {
    Box(
        Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp * 0.3f).dp))
            .background(Brush.linearGradient(listOf(Purple, Teal))),
        contentAlignment = Alignment.Center
    ) {
        SendPlaneIcon(Modifier.size((sizeDp * 0.58f).dp))
    }
}

@Composable
private fun SendPlaneIcon(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.08f, h * 0.54f)
            lineTo(w * 0.95f, h * 0.08f)
            lineTo(w * 0.68f, h * 0.92f)
            lineTo(w * 0.46f, h * 0.63f)
            close()
        }
        drawPath(path, Color.White)
        drawLine(
            Color(0xFF6B5BFF), Offset(w * 0.46f, h * 0.63f), Offset(w * 0.95f, h * 0.08f),
            strokeWidth = w * 0.05f, cap = StrokeCap.Round
        )
    }
}

@Composable
private fun DownloadTrayIcon(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        val cx = w * 0.5f
        drawLine(Color.White, Offset(cx, h * 0.12f), Offset(cx, h * 0.52f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(cx, h * 0.52f), Offset(w * 0.30f, h * 0.34f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(cx, h * 0.52f), Offset(w * 0.70f, h * 0.34f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.22f, h * 0.72f), Offset(w * 0.78f, h * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.22f, h * 0.72f), Offset(w * 0.22f, h * 0.84f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.78f, h * 0.72f), Offset(w * 0.78f, h * 0.84f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
private fun WifiGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.80f
        val sw = size.width * 0.09f
        listOf(0.20f, 0.36f, 0.52f).forEach { f ->
            drawArc(
                color = Color.White,
                startAngle = 225f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(cx - size.width * f, cy - size.width * f),
                size = androidx.compose.ui.geometry.Size(size.width * f * 2, size.width * f * 2),
                style = Stroke(width = sw, cap = StrokeCap.Round)
            )
        }
        drawCircle(Color.White, radius = sw * 0.75f, center = Offset(cx, cy))
    }
}

@Composable
private fun RadarRings(active: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "radar")
    val pulse by transition.animateFloat(
        1f, 1.07f,
        infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = minOf(size.width, size.height) / 2f
            val base = if (active) Color(0xFF7C6CFF) else Color(0xFF3A4270)
            listOf(0.42f, 0.68f, 0.94f).forEach { f ->
                drawCircle(
                    color = base.copy(alpha = if (active) 0.45f else 0.8f),
                    radius = r * f * (if (active) pulse else 1f),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        Box(
            Modifier
                .size(78.dp)
                .clip(CircleShape)
                .background(if (active) TealBrush else Brush.linearGradient(listOf(Color(0xFF2A3160), Color(0xFF232B57)))),
            contentAlignment = Alignment.Center
        ) {
            WifiGlyph(Modifier.size(36.dp))
        }
    }
}

@Composable
private fun GradientButton(
    text: String,
    brush: Brush,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(brush),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = Color(0xFF8A93B8)
        ),
        contentPadding = PaddingValues(vertical = 15.dp)
    ) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CircleAction(
    label: String,
    sub: String,
    brush: Brush,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(148.dp)
                .clip(CircleShape)
                .background(brush)
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) { icon() }
        Spacer(Modifier.height(12.dp))
        Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = OnBg)
        Text(sub, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun CategoryGlyph(cat: Cat, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val c = cat.color
        val sw = w * 0.09f
        fun card(x: Float, y: Float, cw: Float, ch: Float) {
            drawRoundRect(
                color = c,
                topLeft = Offset(w * x, h * y),
                size = androidx.compose.ui.geometry.Size(w * cw, h * ch),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                style = Stroke(width = sw)
            )
        }
        when (cat.label) {
            "برنامه‌ها" -> {
                card(0.08f, 0.08f, 0.36f, 0.36f); card(0.56f, 0.08f, 0.36f, 0.36f)
                card(0.08f, 0.56f, 0.36f, 0.36f); card(0.56f, 0.56f, 0.36f, 0.36f)
            }
            "تصاویر" -> {
                card(0.08f, 0.14f, 0.84f, 0.72f)
                drawCircle(c, radius = w * 0.08f, center = Offset(w * 0.70f, h * 0.34f))
                val mountain = Path().apply {
                    moveTo(w * 0.14f, h * 0.80f)
                    lineTo(w * 0.40f, h * 0.48f)
                    lineTo(w * 0.56f, h * 0.66f)
                    lineTo(w * 0.68f, h * 0.54f)
                    lineTo(w * 0.86f, h * 0.80f)
                    close()
                }
                drawPath(mountain, c.copy(alpha = 0.85f))
            }
            "ویدیو" -> {
                card(0.06f, 0.18f, 0.88f, 0.64f)
                val play = Path().apply {
                    moveTo(w * 0.42f, h * 0.36f)
                    lineTo(w * 0.42f, h * 0.64f)
                    lineTo(w * 0.66f, h * 0.50f)
                    close()
                }
                drawPath(play, c)
            }
            "موسیقی" -> {
                drawOval(c, topLeft = Offset(w * 0.14f, h * 0.62f), size = androidx.compose.ui.geometry.Size(w * 0.34f, h * 0.24f))
                drawOval(c, topLeft = Offset(w * 0.58f, h * 0.54f), size = androidx.compose.ui.geometry.Size(w * 0.34f, h * 0.24f))
                drawLine(c, Offset(w * 0.46f, h * 0.68f), Offset(w * 0.46f, h * 0.18f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(c, Offset(w * 0.88f, h * 0.60f), Offset(w * 0.88f, h * 0.12f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(c, Offset(w * 0.46f, h * 0.18f), Offset(w * 0.88f, h * 0.12f), strokeWidth = w * 0.14f, cap = StrokeCap.Round)
            }
            "اسناد" -> {
                card(0.18f, 0.08f, 0.64f, 0.84f)
                listOf(0.34f, 0.50f, 0.66f).forEach { y ->
                    drawLine(c, Offset(w * 0.32f, h * y), Offset(w * 0.68f, h * y), strokeWidth = sw * 0.8f, cap = StrokeCap.Round)
                }
            }
            "APK" -> {
                card(0.14f, 0.20f, 0.72f, 0.62f)
                drawLine(c, Offset(w * 0.14f, h * 0.38f), Offset(w * 0.86f, h * 0.38f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(c, Offset(w * 0.50f, h * 0.48f), Offset(w * 0.50f, h * 0.66f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(c, Offset(w * 0.50f, h * 0.66f), Offset(w * 0.38f, h * 0.56f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(c, Offset(w * 0.50f, h * 0.66f), Offset(w * 0.62f, h * 0.56f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            "پوشه" -> {
                val folder = Path().apply {
                    moveTo(w * 0.08f, h * 0.24f)
                    lineTo(w * 0.40f, h * 0.24f)
                    lineTo(w * 0.52f, h * 0.38f)
                    lineTo(w * 0.92f, h * 0.38f)
                    lineTo(w * 0.92f, h * 0.82f)
                    lineTo(w * 0.08f, h * 0.82f)
                    close()
                }
                drawPath(folder, c.copy(alpha = 0.30f))
                drawPath(folder, c, style = Stroke(width = sw))
            }
            else -> {
                listOf(0.25f, 0.50f, 0.75f).forEach { x ->
                    drawCircle(c, radius = w * 0.09f, center = Offset(w * x, h * 0.50f))
                }
            }
        }
    }
}

@Composable
private fun CatTile(cat: Cat, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(CardBg)
            .border(1.dp, CardStroke, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(cat.color.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            CategoryGlyph(cat, Modifier.size(26.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(cat.label, fontSize = 11.sp, color = OnBg)
    }
}

@Composable
private fun CatGrid(onPick: (Cat) -> Unit) {
    CATS.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { cat ->
                CatTile(cat, Modifier.weight(1f).aspectRatio(0.9f)) { onPick(cat) }
            }
            repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

private data class BuiltinAvatarDef(val id: Int, val bg1: Int, val bg2: Int, val plane: Int, val facet: Int, val dash: Int)

private val BuiltinAvatars = listOf(
    BuiltinAvatarDef(0, 0xFF7C6CFF.toInt(), 0xFF4B3FBF.toInt(), 0xFFFFFFFF.toInt(), 0xFFD9D2FF.toInt(), 0xFF2DD4BF.toInt()),
    BuiltinAvatarDef(1, 0xFF0E7C86.toInt(), 0xFF0A4F57.toInt(), 0xFFE6FFF9.toInt(), 0xFF9BE8DC.toInt(), 0xFF7C6CFF.toInt()),
    BuiltinAvatarDef(2, 0xFFB97E10.toInt(), 0xFF7A520A.toInt(), 0xFFFFF3D6.toInt(), 0xFFFFDF9E.toInt(), 0xFF232B57.toInt()),
    BuiltinAvatarDef(3, 0xFFC2437A.toInt(), 0xFF7A2750.toInt(), 0xFFFFE3F0.toInt(), 0xFFFFB9D6.toInt(), 0xFFFFFFFF.toInt()),
    BuiltinAvatarDef(4, 0xFF1F8A4C.toInt(), 0xFF125C31.toInt(), 0xFFE4FFE9.toInt(), 0xFFA9E8BC.toInt(), 0xFFFFC857.toInt()),
    BuiltinAvatarDef(5, 0xFFC25E1E.toInt(), 0xFF7A3A0E.toInt(), 0xFFFFEAD6.toInt(), 0xFFFFC79E.toInt(), 0xFF2DD4BF.toInt()),
    BuiltinAvatarDef(6, 0xFF2563C9.toInt(), 0xFF173E7A.toInt(), 0xFFE3EFFF.toInt(), 0xFFA9C8FF.toInt(), 0xFFFF8FB3.toInt()),
    BuiltinAvatarDef(7, 0xFF3A4356.toInt(), 0xFF20242F.toInt(), 0xFFE8ECF5.toInt(), 0xFFB9C2D8.toInt(), 0xFF7C6CFF.toInt())
)

@Composable
private fun AvatarArt(id: Int, modifier: Modifier = Modifier) {
    val def = BuiltinAvatars.getOrElse(id) { BuiltinAvatars[0] }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.linearGradient(
                listOf(Color(def.bg1), Color(def.bg2)),
                start = Offset(0f, 0f), end = Offset(w, h)
            )
        )
        val dashColor = Color(def.dash)
        listOf(0.36f, 0.51f, 0.66f).forEachIndexed { i, fy ->
            drawRoundRect(
                color = dashColor.copy(alpha = if (i == 1) 1f else 0.7f),
                topLeft = Offset(w * 0.09f, h * fy),
                size = Size(w * (0.15f + 0.03f * i), h * 0.075f),
                cornerRadius = CornerRadius(h * 0.0375f)
            )
        }
        fun pt(x: Float, y: Float) = Offset(w * x, h * y)
        val nose = pt(0.92f, 0.18f)
        val tail = pt(0.20f, 0.50f)
        val notch = pt(0.44f, 0.60f)
        val bottom = pt(0.58f, 0.88f)
        val inner = pt(0.35f, 0.75f)
        drawPath(
            Path().apply { moveTo(nose.x, nose.y); lineTo(notch.x, notch.y); lineTo(bottom.x, bottom.y); close() },
            color = Color(def.facet)
        )
        drawPath(
            Path().apply { moveTo(tail.x, tail.y); lineTo(nose.x, nose.y); lineTo(notch.x, notch.y); close() },
            color = Color(def.plane)
        )
        drawPath(
            Path().apply { moveTo(tail.x, tail.y); lineTo(notch.x, notch.y); lineTo(inner.x, inner.y); close() },
            color = Color(def.plane).copy(alpha = 0.75f)
        )
    }
}

@Composable
private fun AvatarView(kind: String, photo: Bitmap?, letter: String, sizeDp: Int) {
    Box(Modifier.size(sizeDp.dp).clip(CircleShape)) {
        when {
            kind == "photo" && photo != null -> Image(
                photo.asImageBitmap(), contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
            )
            kind.startsWith("builtin:") -> AvatarArt(kind.removePrefix("builtin:").toIntOrNull() ?: 0, Modifier.fillMaxSize())
            else -> Box(Modifier.fillMaxSize().background(PurpleBrush), contentAlignment = Alignment.Center) {
                Text(letter.ifBlank { "ر" }, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (sizeDp * 0.42f).sp)
            }
        }
    }
}

private fun bitmapToJpegBytes(bmp: Bitmap, maxPx: Int, quality: Int): ByteArray {
    val scaled = if (bmp.width > maxPx || bmp.height > maxPx) {
        val s = maxPx.toFloat() / maxOf(bmp.width, bmp.height)
        Bitmap.createScaledBitmap(bmp, (bmp.width * s).toInt().coerceAtLeast(1), (bmp.height * s).toInt().coerceAtLeast(1), true)
    } else bmp
    val out = java.io.ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
    return out.toByteArray()
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000).toInt()
    val m = totalSec / 60
    val s = totalSec % 60
    return faDigits("$m:${s.toString().padStart(2, '0')}")
}

private data class MusicItem(
    val uri: Uri, val title: String, val artist: String,
    val durationMs: Long, val size: Long, val mime: String, val name: String
)

@Composable
private fun RasanaApp() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val prefs = remember { appContext.getSharedPreferences("rasana", Context.MODE_PRIVATE) }

    var deviceName by remember {
        mutableStateOf(prefs.getString("deviceName", "گوشی من") ?: "گوشی من")
    }
    var apkPrompt by remember { mutableStateOf(prefs.getBoolean("apkPrompt", true)) }
    var tab by remember { mutableStateOf("home") }
    var subpage by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    var phaseText by remember { mutableStateOf("") }
    var progressPercent by remember { mutableStateOf(0) }
    var progressSpeed by remember { mutableStateOf("") }
    var progressEta by remember { mutableStateOf("") }
    var progressBytes by remember { mutableStateOf(0L) }
    var progressTotal by remember { mutableStateOf(0L) }
    var searching by remember { mutableStateOf(false) }
    val peers = remember { mutableStateMapOf<String, String>() }
    var connectedId by remember { mutableStateOf<String?>(null) }
    var connectedName by remember { mutableStateOf("") }
    var pairRequest by remember { mutableStateOf<PairRequest?>(null) }
    val selectedItems = remember { mutableStateListOf<SelectedItem>() }
    var sending by remember { mutableStateOf(false) }
    var receiving by remember { mutableStateOf(false) }
    var transferActive by remember { mutableStateOf(false) }
    var receivingTotalFiles by remember { mutableStateOf(0) }
    var receivingDoneFiles by remember { mutableStateOf(0) }
    var recvGameDataExpected by remember { mutableStateOf(0) }
    var recvGameDataPublished by remember { mutableStateOf(0) }
    val recvGameDataPkgs = remember { mutableStateListOf<String>() }
    var recvBundleExpected by remember { mutableStateOf(0) }
    var recvBundlePublished by remember { mutableStateOf(0) }
    var bundleReadyPkg by remember { mutableStateOf("") }
    var bundleReadySrcBase by remember { mutableStateOf("") }
    var pendingGameDataMoves by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var pendingOffer by remember { mutableStateOf<BasketOffer?>(null) }
    val signerReviews = remember { mutableStateListOf<OfferUi>() }
    var installUri by remember { mutableStateOf<Uri?>(null) }
    var signerInstallWarning by remember { mutableStateOf<String?>(null) }
    var savedInfo by remember { mutableStateOf<SavedInfo?>(null) }
    var showAppsBrowser by remember { mutableStateOf(false) }
    var appSearch by remember { mutableStateOf("") }
    var appsLoading by remember { mutableStateOf(false) }
    val installedApps = remember { mutableStateListOf<InstalledApp>() }
    var qrSession by remember { mutableStateOf<PairingSession?>(null) }
    var qrRole by remember { mutableStateOf("") }
    var qrScannedToken by remember { mutableStateOf<ByteArray?>(null) }
    var qrTargetName by remember { mutableStateOf("") }
    var qrAdvertiseName by remember { mutableStateOf("") }
    var qrDisplayName by remember { mutableStateOf("") }
    var qrConnectFor by remember { mutableStateOf("") }
    var qrAuthEvent by remember { mutableStateOf<Pair<String, String>?>(null) }
    var cameraGranted by remember { mutableStateOf(false) }
    var showPermRationale by remember { mutableStateOf(false) }
    var permMissing by remember { mutableStateOf<List<String>>(emptyList()) }
    var showPermDenied by remember { mutableStateOf(false) }
    var historyQuery by remember { mutableStateOf("") }
    var showOnboarding by remember { mutableStateOf(!prefs.getBoolean("seenOnboarding", false)) }
    var onboardingStep by remember { mutableStateOf(0) }
    var nameDraft by remember { mutableStateOf(deviceName) }
    val history = remember {
        mutableStateListOf<HistoryEntry>().apply { addAll(loadHistory(appContext)) }
    }
    val sendTracker = remember { ProgressTracker() }
    val recvTracker = remember { ProgressTracker() }
    val pendingAction = remember { mutableStateOf<(() -> Unit)?>(null) }
    val diagLog = remember { mutableStateListOf<String>() }
    val diagTime = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    fun logDiag(msg: String) {
        diagLog.add(0, "${diagTime.format(Date())} — $msg")
        while (diagLog.size > 100) diagLog.removeAt(diagLog.lastIndex)
    }

    val peerVersions = remember { mutableStateMapOf<String, Int>() }
    val updateSentFor = remember { mutableStateListOf<String>() }
    var pendingUpdateSession by remember { mutableStateOf<String?>(null) }
    var pendingAutoAccept by remember { mutableStateOf<Pair<Boolean, Pair<String, String>>?>(null) }
    var autoUpdateSend by remember { mutableStateOf(prefs.getBoolean("autoUpdateSend", true)) }
    var autoUpdateReceive by remember { mutableStateOf(prefs.getBoolean("autoUpdateReceive", true)) }
    var connectedTick by remember { mutableStateOf(0L) }
    val myVersionCode = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt() }.getOrDefault(0)
    }
    val myVersionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }
    var hasAllFilesAccess by remember { mutableStateOf(false) }
    var appsLoadedWithAccess by remember { mutableStateOf(false) }
    var appDetail by remember { mutableStateOf<InstalledApp?>(null) }
    var appDetailData by remember { mutableStateOf<Pair<Long, Int>?>(null) }
    var appDetailWithData by remember { mutableStateOf(false) }

    val peerAvatars = remember { mutableStateMapOf<String, Bitmap>() }
    val peerBuiltins = remember { mutableStateMapOf<String, Int>() }
    var avatarKind by remember { mutableStateOf(prefs.getString("avatarKind", "builtin:0") ?: "builtin:0") }
    var ownAvatarBitmap by remember {
        mutableStateOf(runCatching { BitmapFactory.decodeFile(File(appContext.filesDir, "avatar.jpg").absolutePath) }.getOrNull())
    }
    var showAvatarPicker by remember { mutableStateOf(false) }
    var receiveTree by remember { mutableStateOf(prefs.getString("receiveTree", null)) }
    val musicItems = remember { mutableStateListOf<MusicItem>() }
    val musicChecked = remember { mutableStateListOf<Uri>() }
    var musicLoading by remember { mutableStateOf(false) }

    fun persistHistory() {
        saveHistory(appContext, history.toList())
    }

    fun resetProgress() {
        progressPercent = 0; progressSpeed = ""; progressEta = ""
        progressBytes = 0L; progressTotal = 0L; phaseText = ""
        sendTracker.reset(); recvTracker.reset()
    }

    /** انتشار فایل تأییدشده؛ بعدش دیالوگ «ذخیره شد» یا پیشنهاد نصب می‌آید. */
    /**
     * ساخت پوشهٔ خالیِ دریافتی در مقصد: با درخت SAF زنجیرهٔ createDirectory،
     * وگرنه mkdirs روی همان پایهٔ Downloads/Rasana که انتشار MediaStore استفاده می‌کند.
     * بدون دسترسی کامل فایل‌ها (یا درخت SAF) ساخت پوشه در Downloads ممکن نیست → false و گزارش صادقانه.
     */
    fun createReceivedDirectory(treeStr: String?, relativePath: String): Boolean {
        val safeRel = Safety.sanitizeRelativePath(relativePath)
            ?: Safety.sanitizeDisplayName(relativePath)
        if (treeStr != null) {
            return runCatching {
                var dir = DocumentFile.fromTreeUri(context, Uri.parse(treeStr)) ?: return@runCatching false
                for (seg in safeRel.split('/')) {
                    if (seg.isBlank()) continue
                    val next = dir.findFile(seg) ?: dir.createDirectory(seg) ?: return@runCatching false
                    dir = next
                }
                true
            }.getOrDefault(false)
        }
        return runCatching {
            val base = File(Environment.getExternalStorageDirectory(), Environment.DIRECTORY_DOWNLOADS + "/Rasana")
            val target = File(base, safeRel)
            target.isDirectory || target.mkdirs()
        }.getOrDefault(false)
    }

    fun publishReceived(meta: FileItemMeta, staged: File, openInstall: Boolean = false) {
        // مبنای دفترچهٔ «در انتظار ذخیره» (یافتهٔ ۴): نشست گیرنده همین لحظه ثبت می‌شود
        val recvEp = connectedId
        val recvSess = recvEp?.let { transport.currentRecvSession(it) }
        fun journalAwaitingSave() {
            if (recvSess == null) return
            StagingJournal.add(context, StagingJournal.Entry(
                sessionId = recvSess,
                fileId = meta.id,
                relPath = meta.name,
                sizeBytes = meta.sizeBytes,
                sha256Hex = meta.sha256Hex,
                mime = meta.mime,
                savedAtMs = System.currentTimeMillis(),
                stagedName = meta.name.substringAfterLast('/'),
            ))
        }
        fun journalSaved() {
            if (recvSess != null) StagingJournal.remove(context, recvSess, meta.id)
        }
        // یافتهٔ #7 (گام ۱): مسیر شکست ذخیره — فقط اینجا؛ تصمیم حفظ/حذف استیج با SaveAttempt (هسته)
        fun onSaveFailed(reason: String, msg: String?) {
            // ack منفی (یافتهٔ ۱) + دفترچه (یافتهٔ ۴)؛ استیج را SaveAttempt نگه داشته است
            connectedId?.let { transport.ackFileFailed(it, meta.id, reason) }
            journalAwaitingSave()
            status = "خطا در ذخیره فایل: ${msg ?: "خطای ناشناخته"} — نسخهٔ دریافتی موقت نگه داشته شد"
        }
        // شمارنده‌های دیتای بازی پس از انتشار هر قلم game-data — روی Main صدا زده شود؛
        // true یعنی قلم آخر بود (مبنای به‌روزرسانی savedInfo در شاخهٔ فایل).
        fun onGameDataItemPublished(treeStr: String?, itemName: String): Boolean {
            recvGameDataPublished += 1
            val pkgName = itemName.removePrefix("game-data/").split('/').getOrNull(0)
            if (!pkgName.isNullOrBlank() && pkgName !in recvGameDataPkgs) recvGameDataPkgs.add(pkgName)
            if (recvGameDataExpected > 0 && recvGameDataPublished >= recvGameDataExpected) {
                val grantedNow = Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()
                val srcBase = receivedTreeBase(treeStr, "game-data")
                if (grantedNow && srcBase != null) {
                    pendingGameDataMoves = recvGameDataPkgs.map { it to srcBase }
                }
                return true
            }
            return false
        }
        scope.launch(Dispatchers.IO) {
            try {
                val treeStr = receiveTree
                if (meta.mime == DIRECTORY_MIME) {
                    // پوشهٔ خالی: به‌جای انتشار فایل، مسیر مقصد ساخته می‌شود
                    // F1 (A-04): نشانگر staged فقط پس از موفقیت ساخت پوشه پاک می‌شود؛ شکست ≠ حذف داده
                    // یافتهٔ #7 (گام ۱): تصمیم موفق/شکست ساخت پوشه هم در هسته (SaveAttempt)
                    val dirAttempt = SaveAttempt.run(staged) {
                        if (!createReceivedDirectory(treeStr, meta.name)) throw java.io.IOException("ساخت پوشه ناموفق")
                    }
                    val created = dirAttempt is SaveAttempt.Result.Saved
                    withContext(Dispatchers.Main) {
                        // F2 (A-06): شمارش/ثبت game-data فقط وقتی پوشه واقعاً ساخته شد (شکست ≠ انتشارِ خیالی)
                        if (created && meta.name.startsWith("game-data/")) {
                            onGameDataItemPublished(treeStr, meta.name)
                        }
                        // ack ذخیره به فرستنده (یافتهٔ ۱)
                        connectedId?.let { ep ->
                            if (created) transport.ackFileSaved(ep, meta.id)
                            else transport.ackFileFailed(ep, meta.id, "publish")
                        }
                        // ساخت پوشه شکست خورد ⇒ در دفترچه ثبت تا با بازشدن برنامه قابل ساخت باشد (یافتهٔ ۴)
                        if (!created) journalAwaitingSave()
                        status = if (created) "پوشه ساخته شد: ${meta.name}"
                            else "ساخت پوشه ناموفق (دسترسی ذخیره‌سازی کافی نیست): ${meta.name}"
                        if (signerReviews.isEmpty() && receivingDoneFiles >= receivingTotalFiles) {
                            transferActive = false
                            TransferService.stop(context)
                        }
                    }
                    return@launch
                }
                // یافتهٔ #7 (گام ۱): تصمیم «موفق → حذف استیج / شکست → حفظ + دلیل» در هسته (SaveAttempt)
                val attempt = SaveAttempt.run(staged) {
                    if (treeStr != null) {
                        MediaStorePublisher.publishToTree(context, staged, treeStr, meta.name, meta.mime)
                    } else {
                        MediaStorePublisher.publish(context, staged, meta.name, meta.mime)
                    }
                }
                if (attempt is SaveAttempt.Result.Failed) {
                    withContext(Dispatchers.Main) { onSaveFailed(attempt.reason, attempt.message) }
                    return@launch
                }
                val uri = (attempt as SaveAttempt.Result.Saved).value
                withContext(Dispatchers.Main) {
                    // ack ذخیره موفق به فرستنده (یافتهٔ ۱): فقط پس از finalize واقعی ردیف
                    connectedId?.let { transport.ackFileSaved(it, meta.id) }
                    journalSaved() // از دفترچهٔ «در انتظار ذخیره» خارج شد (یافتهٔ ۴)
                    val isGameDataFile = meta.name.startsWith("game-data/")
                    val isBundleFile = meta.name.startsWith("app-bundle/")
                    var lastGameDataFile = false
                    var lastBundleFile = false
                    if (!isGameDataFile && !isBundleFile) {
                        history.add(0, HistoryEntry(
                            title = meta.name.substringAfterLast('/'),
                            subtitle = "دریافت شد · ${formatSize(meta.sizeBytes)}",
                            outgoing = false, sizeBytes = meta.sizeBytes,
                            peerName = connectedName,
                            savedUri = uri.toString()
                        ))
                        persistHistory()
                    }
                    status = if (treeStr != null) "ذخیره شد: ${meta.name}" else "ذخیره شد: Downloads/Rasana/${meta.name}"
                    if (isGameDataFile) {
                        lastGameDataFile = onGameDataItemPublished(treeStr, meta.name)
                    }
                    if (isBundleFile) {
                        recvBundlePublished += 1
                        if (recvBundleExpected > 0 && recvBundlePublished >= recvBundleExpected) {
                            lastBundleFile = true
                            val pkgName = meta.name.removePrefix("app-bundle/").split('/').getOrNull(0)
                            val grantedNow = Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()
                            val srcBase = receivedTreeBase(treeStr, "app-bundle")
                            if (!pkgName.isNullOrBlank() && grantedNow && srcBase != null) {
                                bundleReadyPkg = pkgName
                                bundleReadySrcBase = srcBase
                            }
                        }
                    }
                    if (openInstall && apkPrompt) {
                        installUri = uri
                    } else if ((!isGameDataFile && !isBundleFile) || lastGameDataFile || lastBundleFile) {
                        savedInfo = SavedInfo(uri, meta.name, meta.mime)
                    }
                    if (signerReviews.isEmpty() && receivingDoneFiles >= receivingTotalFiles) {
                        transferActive = false
                        TransferService.stop(context)
                    }
                }
            } catch (e: Exception) {
                // خطای غیرمنتظرهٔ خارج از SaveAttempt — همان مسیر شکست (استیج دست‌نخورده می‌ماند)
                withContext(Dispatchers.Main) { onSaveFailed("publish", e.message) }
            }
        }
    }

    // یافتهٔ #2: transport سطح-فرایند است (TransferHost) — با بازسازی رابط نمی‌میرد؛
    // اینجا فقط listener موقتِ رابط ساخته می‌شود و در DisposableEffect وصل/جدا می‌شود.
    val transport = TransferHost.get(appContext)
    val uiListener = remember {
        object : NearbyTransport.Listener {
            override fun onPeerFound(endpointId: String, name: String) {
                peers[endpointId] = name
            }

            override fun onPeerLost(endpointId: String) {
                peers.remove(endpointId)
            }

            override fun onConnectionInitiated(endpointId: String, name: String, digits: String) {
                val display = if (qrRole == "scanner" && qrDisplayName.isNotBlank()) qrDisplayName else name
                pairRequest = PairRequest(endpointId, display, digits)
            }

            override fun onConnected(endpointId: String) {
                connectedId = endpointId
                connectedName = pairRequest?.name ?: peers[endpointId] ?: "گیرنده"
                pairRequest = null
                searching = false
                status = "متصل شد: $connectedName"
                connectedTick = System.currentTimeMillis()
            }

            override fun onConnectionFailed(endpointId: String, message: String) {
                pairRequest = null
                status = "اتصال ناموفق: $message"
                logDiag("اتصال ناموفق: $message")
            }

            override fun onDisconnected(endpointId: String) {
                val wasActive = sending || transferActive
                if (connectedId == endpointId) {
                    connectedId = null
                    connectedName = ""
                }
                sending = false
                transferActive = false
                resetProgress()
                if (wasActive) TransferService.stop(appContext)
                pendingOffer = null
                pairRequest = null
                status = "اتصال قطع شد"
                logDiag("اتصال قطع شد")
            }

            override fun onOffer(endpointId: String, sessionId: String, items: List<FileItemMeta>) {
                pendingOffer = BasketOffer(endpointId, sessionId, items)
                receivingTotalFiles = items.size
                receivingDoneFiles = 0
                recvGameDataExpected = items.count { it.name.startsWith("game-data/") }
                recvGameDataPublished = 0
                recvGameDataPkgs.clear()
                recvBundleExpected = items.count { it.name.startsWith("app-bundle/") }
                recvBundlePublished = 0
                bundleReadyPkg = ""
                transferActive = true
                resetProgress()
                phaseText = "پیشنهاد دریافت ${faDigits(items.size.toString())} فایل"
            }

            override fun onOfferAccepted(endpointId: String, sessionId: String) {
                phaseText = "گیرنده قبول کرد؛ در حال ارسال…"
            }

            override fun onOfferRejected(endpointId: String, sessionId: String, reason: String) {
                if (pendingOffer?.sessionId == sessionId) pendingOffer = null
                if (pendingUpdateSession == sessionId) {
                    pendingUpdateSession = null
                    updateSentFor.remove(endpointId)
                    sending = false
                    transferActive = false
                    resetProgress()
                    TransferService.stop(appContext)
                    status = "گوشی مقابل آپدیت را قبول نکرد (شاید مشغول بود)"
                    logDiag("آپدیت خودکار رد شد: $reason")
                    return
                }
                val wasSender = sending
                sending = false
                transferActive = false
                resetProgress()
                TransferService.stop(appContext)
                status = if (wasSender) "گیرنده دریافت را قبول نکرد" else reason
            }

            override fun onSendProgress(transferred: Long, total: Long) {
                val (pct, speed, eta) = sendTracker.update(transferred, total)
                progressPercent = pct; progressSpeed = speed; progressEta = eta
                progressBytes = transferred; progressTotal = total
                TransferService.updateProgress(
                    appContext, "ارسال فایل",
                    "${formatSize(transferred)} از ${formatSize(total)}", pct
                )
            }

            override fun onSendFileFinished(meta: FileItemMeta) {
                if (meta.mime == DIRECTORY_MIME) return // پوشهٔ خالی رویداد تاریخچه نیست
                history.add(0, HistoryEntry(
                    title = meta.name.substringAfterLast('/'),
                    subtitle = "ارسال شد · ${formatSize(meta.sizeBytes)}",
                    outgoing = true, sizeBytes = meta.sizeBytes, peerName = connectedName
                ))
                persistHistory()
            }

            override fun onSendSessionFinished(success: Boolean, message: String) {
                val wasUpdate = pendingUpdateSession != null
                pendingUpdateSession = null
                sending = false
                transferActive = false
                phaseText = ""
                resetProgress()
                TransferService.stop(appContext)
                if (!success) logDiag(message.ifBlank { "ارسال ناموفق بود" })
                status = when {
                    // یافتهٔ ۱: پیام تسویه (ذخیرهٔ تأییدشده/ناقص/تأییدنشده) جایگزین «ارسال کامل شد» کور می‌شود
                    success -> if (wasUpdate) "آپدیت رسانا فرستاده شد"
                        else message.ifBlank { "ارسال کامل شد" }
                    message.isBlank() -> "ارسال ناموفق بود"
                    else -> message
                }
                if (success) {
                    selectedItems.clear()
                }
            }

            /** شمارندهٔ زندهٔ «ارسال شد / ذخیره شد» حین تسویه (یافتهٔ ۱). */
            override fun onFileSaveResult(savedCount: Int, failedCount: Int, totalCount: Int) {
                phaseText = buildString {
                    append("تأیید ذخیره: ")
                    append(faDigits(savedCount.toString()))
                    append(" از ")
                    append(faDigits(totalCount.toString()))
                    if (failedCount > 0) append(" · ${faDigits(failedCount.toString())} ناموفق")
                }
            }

            override fun onReceiveProgress(transferred: Long, total: Long) {
                val (pct, speed, eta) = recvTracker.update(transferred, total)
                progressPercent = pct; progressSpeed = speed; progressEta = eta
                progressBytes = transferred; progressTotal = total
                TransferService.updateProgress(
                    appContext, "دریافت فایل",
                    "${formatSize(transferred)} از ${formatSize(total)}", pct
                )
            }

            override fun onReceiveFinished(meta: FileItemMeta, staged: File, result: ReceiveResult) {
                receivingDoneFiles += 1
                if (!result.verified) {
                    // یافتهٔ ۸: نوع خطا تا رابط حفظ می‌شود — «ناقص»، «بیش از حد» و «هش خراب» جدا گزارش می‌شوند
                    val reason = when {
                        result.overflow -> "حجم بیش از حد اعلام‌شده بود"
                        result.transferred < meta.sizeBytes ->
                            "ناقص رسید (${formatSize(result.transferred)} از ${formatSize(meta.sizeBytes)})"
                        else -> "هش تطبیق نکرد"
                    }
                    val ackReason = when {
                        result.overflow -> "overflow"
                        result.transferred < meta.sizeBytes -> "truncated"
                        else -> "hash"
                    }
                    runCatching { staged.delete() }
                    connectedId?.let { transport.ackFileFailed(it, meta.id, ackReason) }
                    history.add(0, HistoryEntry(
                        title = meta.name.substringAfterLast('/'),
                        subtitle = "دریافت ناموفق · $reason",
                        outgoing = false, sizeBytes = meta.sizeBytes, peerName = connectedName
                    ))
                    persistHistory()
                    status = "فایل «${meta.name.substringAfterLast('/')}» ذخیره نشد: $reason"
                    if (receivingDoneFiles >= receivingTotalFiles) {
                        transferActive = false
                        TransferService.stop(appContext)
                    }
                    return
                }
                // قلم پوشهٔ خالی: پیش از شاخهٔ APK (نام پوشه ممکن است .apk تمام شود)
                if (meta.mime == DIRECTORY_MIME) {
                    publishReceived(meta, staged)
                    return
                }
                val isApk = meta.name.endsWith(".apk", ignoreCase = true)
                if (isApk) {
                    val signerFp = ApkSigner.fingerprintOfApkFile(appContext, staged)
                    val pkg = ApkSigner.packageNameOfApk(appContext, staged)
                    val installed = pkg?.let { ApkSigner.fingerprintOfInstalled(appContext, it) }
                    val matches = if (signerFp != null && installed != null) signerFp == installed else null
                    if (meta.id == "app-update" && pkg == appContext.packageName && matches == true) {
                        publishReceived(meta, staged, openInstall = true)
                        return
                    }
                    signerReviews.add(OfferUi(
                        endpointId = connectedId ?: "",
                        meta = meta, staged = staged, verified = true,
                        signerFingerprint = signerFp,
                        signerMatchesInstalled = matches,
                        packageName = pkg
                    ))
                    // APK پشت دیالوگ بازبینی می‌ماند؛ اگر برنامه بسته شود، دفترچه نجاتش می‌دهد (یافتهٔ ۴)
                    run {
                        val reviewSess = connectedId?.let { transport.currentRecvSession(it) }
                        if (reviewSess != null) {
                            StagingJournal.add(context, StagingJournal.Entry(
                                sessionId = reviewSess,
                                fileId = meta.id,
                                relPath = meta.name,
                                sizeBytes = meta.sizeBytes,
                                sha256Hex = meta.sha256Hex,
                                mime = meta.mime,
                                savedAtMs = System.currentTimeMillis(),
                                stagedName = meta.name.substringAfterLast('/'),
                            ))
                        }
                    }
                    if (receivingDoneFiles >= receivingTotalFiles) transferActive = false
                } else {
                    publishReceived(meta, staged)
                }
            }

            override fun onPeerAvatar(endpointId: String, jpegBytes: ByteArray) {
                val name = peers[endpointId] ?: connectedName.ifBlank { endpointId }
                val bmp = runCatching { BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size) }.getOrNull() ?: return
                peerAvatars[name] = bmp
                logDiag("عکس طرف مقابل رسید")
            }

            override fun onPeerAvatarBuiltin(endpointId: String, builtinId: Int) {
                val name = peers[endpointId] ?: connectedName.ifBlank { endpointId }
                peerBuiltins[name] = builtinId
                logDiag("آواتار طرف مقابل رسید")
            }

            override fun onPeerVersion(endpointId: String, versionCode: Int, versionName: String) {
                peerVersions[endpointId] = versionCode
                logDiag("نسخهٔ گوشی مقابل: $versionName")
            }

            override fun onUpdateOffer(endpointId: String, sessionId: String, items: List<FileItemMeta>, versionCode: Int, versionName: String) {
                val busy = transferActive || pendingOffer != null || signerReviews.isNotEmpty()
                if (autoUpdateReceive && versionCode > myVersionCode && !busy) {
                    receivingTotalFiles = items.size
                    receivingDoneFiles = 0
                    recvGameDataExpected = items.count { it.name.startsWith("game-data/") }
                    recvGameDataPublished = 0
                    recvGameDataPkgs.clear()
                    recvBundleExpected = items.count { it.name.startsWith("app-bundle/") }
                    recvBundlePublished = 0
                    bundleReadyPkg = ""
                    transferActive = true
                    resetProgress()
                    phaseText = "دریافت آپدیت رسانا $versionName…"
                    status = "آپدیت جدید رسید (نسخه $versionName)؛ در حال دریافت خودکار"
                    logDiag("دریافت خودکار آپدیت: $versionName")
                    pendingAutoAccept = true to (endpointId to sessionId)
                } else {
                    pendingAutoAccept = false to (endpointId to sessionId)
                    if (versionCode > myVersionCode) {
                        status = "آپدیت آماده بود ولی برنامه مشغول بود؛ دفعهٔ بعد دوباره پیشنهاد می‌شود"
                    }
                    logDiag("آپدیت دریافتی رد شد (مشغول بودن یا خاموش بودن دریافت خودکار)")
                }
            }

            override fun onAuthToken(endpointId: String, tokenHashHex: String) {
                qrAuthEvent = endpointId to tokenHashHex
            }

            override fun onAuthOk(endpointId: String) {
                if (qrRole == "scanner") {
                    status = "اتصال QR تأیید شد؛ آماده‌ی ارسال و دریافت است"
                }
            }

            override fun onError(message: String) {
                status = message
                logDiag(message)
                if (message.startsWith("دریافت ناموفق") || message.startsWith("استریم")) {
                    transferActive = false
                    TransferService.stop(appContext)
                }
            }
        }
    }
    /** اگر طرف مقابل نسخه‌ی قدیمی‌تری دارد (یا نسخه‌اش پس از اتصال اعلام نشد و قدیمی به نظر می‌رسد)،
     *  نسخه‌ی فعلی رسانا را خودکار به‌صورت یک پیشنهاد آپدیت می‌فرستد. */
    fun maybeSendUpdate(endpointId: String) {
        if (!autoUpdateSend || myVersionCode <= 0) return
        if (connectedId != endpointId) return
        if (sending || transferActive || pendingOffer != null) return
        if (updateSentFor.contains(endpointId)) return
        val peerVc = peerVersions[endpointId]
        if (peerVc != null && peerVc >= myVersionCode) return
        scope.launch(Dispatchers.IO) {
            try {
                val info = appContext.packageManager.getApplicationInfo(appContext.packageName, 0)
                val apkFile = File(info.sourceDir)
                if (!apkFile.exists() || apkFile.length() == 0L) return@launch
                val (sha, _) = sha256OfFile(apkFile)
                val sessionId = "s" + Hashing.sha256Hex("appupdate:$myVersionCode".toByteArray(Charsets.UTF_8)).take(24)
                val meta = FileItemMeta(
                    id = "app-update",
                    name = "Rasana-$myVersionName.apk",
                    sizeBytes = apkFile.length(),
                    sha256Hex = sha,
                    mime = "application/vnd.android.package-archive"
                )
                val openers = mapOf<String, () -> java.io.InputStream>("app-update" to { apkFile.inputStream() })
                withContext(Dispatchers.Main) {
                    if (connectedId != endpointId || sending || transferActive || pendingOffer != null) return@withContext
                    if (updateSentFor.contains(endpointId)) return@withContext
                    updateSentFor.add(endpointId)
                    pendingUpdateSession = sessionId
                    sending = true
                    transferActive = true
                    phaseText = "فرستادن آپدیت رسانا برای گوشی مقابل…"
                    transport.sendOffer(
                        endpointId, sessionId, listOf(meta), openers,
                        kind = "app-update", updateVersionCode = myVersionCode, updateVersionName = myVersionName
                    )
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { logDiag("آپدیت خودکار: ${e.message}") }
            }
        }
    }

    LaunchedEffect(pendingAutoAccept) {
        val p = pendingAutoAccept ?: return@LaunchedEffect
        pendingAutoAccept = null
        if (p.first) transport.acceptOffer(p.second.first, p.second.second)
        else transport.rejectOffer(p.second.first, p.second.second)
    }
    LaunchedEffect(connectedTick) {
        if (connectedTick == 0L) return@LaunchedEffect
        val ep = connectedId ?: return@LaunchedEffect
        transport.sendAppVersion(ep, myVersionCode, myVersionName)
        when {
            avatarKind == "photo" && ownAvatarBitmap != null -> {
                val bytes = bitmapToJpegBytes(ownAvatarBitmap!!, 160, 65)
                if (bytes.size < 30000) transport.sendAvatar(ep, bytes)
            }
            avatarKind.startsWith("builtin:") ->
                transport.sendAvatarBuiltin(ep, avatarKind.removePrefix("builtin:").toIntOrNull() ?: 0)
        }
        delay(3000)
        if (connectedId == ep) maybeSendUpdate(ep)
    }
    LaunchedEffect(connectedId, sending, transferActive, peerVersions[connectedId ?: ""]) {
        val ep = connectedId ?: return@LaunchedEffect
        maybeSendUpdate(ep)
    }

    // ── یافتهٔ ۴: فایل‌های «در انتظار ذخیره» از بازهای قبلی برنامه ──
    var pendingSaves by remember { mutableStateOf<List<StagingJournal.Entry>?>(null) }

    // با بازشدن برنامه، فایل‌های در انتظار ذخیره بازیابی می‌شوند؛
    // پاک‌سازی کهنگی بر اساس زمان ثبت (۷ روز) است، نه mtime پوشه.
    LaunchedEffect(Unit) {
        val pending = withContext(Dispatchers.IO) {
            runCatching { StagingJournal.prune(appContext) }
            StagingJournal.list(appContext).filter {
                Staging.pathFor(appContext, it.sessionId, it.fileId, it.relPath, createDirs = false).exists()
            }
        }
        if (pending.isNotEmpty()) pendingSaves = pending
    }

    DisposableEffect(Unit) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAllFilesAccess = Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()
            }
        }
        runCatching { (context as? ComponentActivity)?.lifecycle?.addObserver(obs) }
        onDispose { runCatching { (context as? ComponentActivity)?.lifecycle?.removeObserver(obs) } }
    }

    // یافتهٔ #2: رابط فقط نظاره‌گر است — وصل/جدا کردن listener بدون shutdown؛
    // لغو اعلان دیگر به رابط وابسته نیست (TransferHost از سرویس مستقیم لغو می‌کند).
    DisposableEffect(transport, uiListener) {
        TransferHost.attach(uiListener)
        // بازگردانی وضعیت پس از بازسازی رابط: نشستِ جاری بدون «نشست تکراری» ادامه می‌یابد؛
        // اعداد پیشرفت با اولین رویداد بعدی تازه می‌شوند.
        val activeSend = transport.activeSendEndpoint()
        val activeRecv = transport.hasActiveReceive()
        val live = activeSend ?: transport.connectedEndpoints().firstOrNull()
        if (live != null && connectedId == null) {
            connectedId = live
            connectedName = peers[live] ?: connectedName.ifBlank { "گیرنده" }
        }
        if (activeSend != null) {
            sending = true
            transferActive = true
            phaseText = "ادامهٔ ارسال…"
        }
        if (activeRecv) transferActive = true
        if (pendingOffer == null) {
            transport.pendingOfferSnapshot()?.let { (ep, sess, items) ->
                pendingOffer = BasketOffer(ep, sess, items)
                receivingTotalFiles = items.size
                transferActive = true
                phaseText = "پیشنهاد دریافت ${faDigits(items.size.toString())} فایل"
            }
        }
        if (activeSend == null && !activeRecv && transport.pendingOfferSnapshot() == null) {
            // رویداد پایان در بازهٔ وصل‌نشدن رابط گم رفته باشد، اعلان بی‌جا نماند (stop روی سرویس خاموش بی‌خطر است)
            TransferService.stop(appContext)
        }
        onDispose { TransferHost.detach(uiListener) }
    }

    fun cancelCurrentTransfer() {
        connectedId?.let { transport.cancelCurrent(it) }
        sending = false
        transferActive = false
        resetProgress()
        TransferService.stop(context)
        status = "انتقال لغو شد"
    }

    BackHandler(enabled = subpage != null) {
        subpage = null
    }

    LaunchedEffect(qrAuthEvent) {
        val (endpointId, tokenHashHex) = qrAuthEvent ?: return@LaunchedEffect
        val session = qrSession
        if (qrRole == "creator" && session != null) {
            val expected = Hashing.sha256Hex(session.token)
            if (expected.equals(tokenHashHex, ignoreCase = true)) {
                transport.sendAuthOk(endpointId)
                status = "اتصال QR تأیید شد؛ آماده‌ی ارسال و دریافت است"
            } else {
                transport.disconnect(endpointId)
                status = "توکن QR نمی‌خواند؛ اتصال قطع شد"
            }
        }
        qrAuthEvent = null
    }

    LaunchedEffect(connectedId) {
        val ep = connectedId ?: return@LaunchedEffect
        transport.stopDiscovery()
        transport.stopAdvertising()
        searching = false
        if (qrRole == "scanner") {
            val token = qrScannedToken
            if (token != null) {
                delay(400)
                // در این ۴۰۰ms ممکن است اتصال قطع شده باشد؛ ep ثبت‌شده ملاک است،
                // نه خواندن دوبارهٔ state با !! (NPE مسابقه‌ای = کرش برنامه).
                if (connectedId == ep) transport.sendAuthToken(ep, Hashing.sha256Hex(token))
            }
        }
    }

    LaunchedEffect(peers, qrRole, qrTargetName) {
        if (qrRole == "scanner" && qrTargetName.isNotBlank()) {
            val ep = peers.entries.firstOrNull { it.value == qrTargetName }?.key
            if (ep != null && ep != qrConnectFor) {
                qrConnectFor = ep
                transport.connect(ep, deviceName)
                status = "پیدا شد؛ درخواست اتصال به فرستنده‌ی QR…"
            }
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                val stagingDir = File(appContext.filesDir, "staging")
                val cutoff = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
                stagingDir.listFiles()?.forEach { dir ->
                    if (dir.isDirectory && dir.lastModified() < cutoff) dir.deleteRecursively()
                }
            }
        }
    }

    LaunchedEffect(showAppsBrowser, hasAllFilesAccess) {
        if (showAppsBrowser && !appsLoading && (installedApps.isEmpty() || (hasAllFilesAccess && !appsLoadedWithAccess))) {
            appsLoadedWithAccess = hasAllFilesAccess
            appsLoading = true
            val apps = withContext(Dispatchers.IO) {
                runCatching {
                    val pm = context.packageManager
                    // اندروید ۱۱+ لیست برنامه‌ها را فیلتر می‌کند؛ با <queries> + QUERY_ALL_PACKAGES همه دیده می‌شوند.
                    // اجتماعِ «لانچ‌پذیرها» و «همه‌ی بسته‌ها» تا هیچ برنامه‌ی کاربری/به‌روز‌شده‌ای جا نماند.
                    val launcherPkgs = pm.queryIntentActivities(
                        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
                    ).map { it.activityInfo.packageName }.toSet()
                    pm.getInstalledPackages(0)
                        .filter { pi ->
                            val ai = pi.applicationInfo ?: return@filter false
                            val flags = ai.flags
                            val userOrUpdated =
                                (flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0 ||
                                    (flags and android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                            ai.enabled && pi.packageName != context.packageName &&
                                (userOrUpdated || pi.packageName in launcherPkgs)
                        }
                        .mapNotNull { pi ->
                            val ai = pi.applicationInfo ?: return@mapNotNull null
                            val label = pm.getApplicationLabel(ai).toString()
                                .ifBlank { pi.packageName }
                            val splits = ai.splitSourceDirs?.toList().orEmpty()
                            val totalSize = runCatching {
                                File(ai.sourceDir).length() + splits.sumOf { File(it).length() }
                            }.getOrDefault(0L)
                            val dataSize = if (Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()) runCatching {
                                val extDir = Environment.getExternalStorageDirectory()
                                var bytes = 0L
                                listOf("data", "obb").forEach { kind ->
                                    val rootDir = File(extDir, "Android/$kind/${pi.packageName}")
                                    if (rootDir.exists()) {
                                        rootDir.walkTopDown()
                                            // symlink پیروی نمی‌شود: ضد چرخهٔ بی‌نهایت در آمار دیتا
                                            .onEnter { d -> d.name !in setOf("cache", "code_cache") && !Safety.isSymlink(d) }
                                            .forEach { f -> if (!Safety.isSymlink(f) && f.isFile) bytes += f.length() }
                                    }
                                }
                                bytes
                            }.getOrDefault(0L) else 0L
                            InstalledApp(
                                packageName = pi.packageName,
                                label = label,
                                sizeBytes = totalSize,
                                sourceDir = ai.sourceDir,
                                isSplit = splits.isNotEmpty(),
                                splitDirs = splits,
                                icon = runCatching {
                                    drawableToBitmap(pm.getApplicationIcon(ai))
                                }.getOrNull(),
                                isSystem = (ai.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0,
                                dataBytes = dataSize
                            )
                        }
                        .sortedBy { Safety.normalizeDigits(it.label.lowercase()) }
                }.getOrDefault(emptyList())
            }
            installedApps.addAll(apps)
            appsLoading = false
        }
    }

    fun requiredPermissions(): Array<String> {
        val list = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 31) {
            list += android.Manifest.permission.BLUETOOTH_SCAN
            list += android.Manifest.permission.BLUETOOTH_ADVERTISE
            list += android.Manifest.permission.BLUETOOTH_CONNECT
        }
        if (Build.VERSION.SDK_INT >= 33) {
            list += android.Manifest.permission.NEARBY_WIFI_DEVICES
            list += android.Manifest.permission.POST_NOTIFICATIONS
        } else {
            list += android.Manifest.permission.ACCESS_FINE_LOCATION
        }
        if (Build.VERSION.SDK_INT >= 33) {
            list += android.Manifest.permission.READ_MEDIA_AUDIO
        } else {
            list += android.Manifest.permission.READ_EXTERNAL_STORAGE
        }
        list += android.Manifest.permission.ACCESS_WIFI_STATE
        list += android.Manifest.permission.CHANGE_WIFI_STATE
        return list.toTypedArray()
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.all { it }) {
            pendingAction.value?.invoke()
        } else {
            val denied = result.entries.firstOrNull { !it.value }?.key
            val permanent = denied != null && context is Activity &&
                !(context as Activity).shouldShowRequestPermissionRationale(denied)
            pendingAction.value = null
            if (permanent) {
                showPermDenied = true
            } else {
                status = "مجوز لازم داده نشد؛ بدون آن کشف و اتصال ممکن نیست"
            }
        }
        pendingAction.value = null
    }

    fun ensurePermissions(action: () -> Unit) {
        val missing = requiredPermissions().filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            action()
        } else {
            pendingAction.value = action
            permMissing = missing
            showPermRationale = true
        }
    }

    fun checkRadios(): Boolean {
        if (!radiosOn(context)) {
            status = "وای‌فای یا بلوتوث خاموش است؛ آن‌ها را روشن کن و دوباره تلاش کن"
            return false
        }
        return true
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraGranted = granted
        if (!granted) status = "مجوز دوربین داده نشد؛ اسکن QR ممکن نیست"
    }

    val receiveTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            receiveTree = uri.toString()
            prefs.edit().putString("receiveTree", uri.toString()).apply()
            status = "پوشهٔ دریافت تغییر کرد"
        }
    }

    val photoAvatarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                        ?: throw IllegalStateException("خواندن عکس ناموفق بود")
                    val side = minOf(bmp.width, bmp.height)
                    val cropped = Bitmap.createBitmap(bmp, (bmp.width - side) / 2, (bmp.height - side) / 2, side, side)
                    val scaled = Bitmap.createScaledBitmap(cropped, 256, 256, true)
                    File(appContext.filesDir, "avatar.jpg").outputStream().use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
                    }
                    withContext(Dispatchers.Main) {
                        ownAvatarBitmap = scaled
                        avatarKind = "photo"
                        prefs.edit().putString("avatarKind", "photo").apply()
                        status = "عکس تو انتخاب شد"
                    }
                }.onFailure { e -> withContext(Dispatchers.Main) { status = "انتخاب عکس ناموفق: ${e.message}" } }
            }
        }
    }

    fun startQrShow() {
        if (!checkRadios()) return
        ensurePermissions {
            val session = PairingFactory.create(PairMode.QR, System.currentTimeMillis())
            qrSession = session
            qrRole = "creator"
            qrScannedToken = null
            qrDisplayName = deviceName
            qrAdvertiseName = "Rasana-" + session.fingerprint().replace(" ", "").take(6)
            qrTargetName = ""
            qrConnectFor = ""
            transport.stopDiscovery()
            transport.startAdvertising(qrAdvertiseName)
            subpage = "qrshow"
        }
    }

    fun onQrScanned(text: String) {
        val uri = runCatching { Uri.parse(text) }.getOrNull()
        val tokenHex = uri?.getQueryParameter("token") ?: ""
        val token = Hashing.hexToBytes(tokenHex)
        val name = uri?.getQueryParameter("name") ?: ""
        val adv = uri?.getQueryParameter("adv") ?: name
        if (uri?.scheme != "rasana" || token == null || adv.isBlank()) {
            status = "این کد خوانا نیست یا مال رسانا نیست"
            return
        }
        qrScannedToken = token
        qrTargetName = adv
        qrDisplayName = name
        qrRole = "scanner"
        qrSession = null
        qrConnectFor = ""
        subpage = null
        tab = "home"
        if (!checkRadios()) return
        ensurePermissions {
            transport.stopAdvertising()
            transport.startDiscovery(deviceName)
            searching = true
            status = "در حال پیدا کردن فرستنده‌ی اسکن‌شده…"
        }
    }

    fun addSelection(item: SelectedItem) {
        if (selectedItems.none { it.uri == item.uri }) selectedItems.add(item)
    }

    val pickLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (!uris.isNullOrEmpty()) {
            var added = 0
            uris.forEach { uri ->
                val (name, size) = queryMeta(context, uri)
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                val before = selectedItems.size
                addSelection(SelectedItem(uri, name, size, mime))
                if (selectedItems.size > before) added++
            }
            status = "${faDigits(added.toString())} فایل به سبد اضافه شد"
        }
    }

    // ── یافتهٔ ۳: پیمایش صادقانه — سقف/عمق/خطای دسترسی بی‌صدا رد نمی‌شود ──
    var pendingWalk by remember { mutableStateOf<PendingWalk?>(null) }

    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val collected = mutableListOf<SelectedItem>()
                var totalSize = 0L
                var hitLimit = false
                var hitDepth = false
                val unreadable = mutableListOf<String>()
                // پیمایش با فهرست از‌پیش‌خوانده‌شده: هر پوشه دقیقاً یک‌بار listFiles می‌شود.
                // پوشهٔ خالی به‌صورت قلم ویژه (DIRECTORY_MIME، صفربایت) ثبت می‌شود تا گیرنده بازسازی‌اش کند؛
                // سقف عمق ۱۲ مانع چرخهٔ symlink احتمالیِ درخت میزبان می‌شود (DocumentFile وضعیت لینک را معلوم نمی‌کند).
                // پوشهٔ بدون دسترسی خوانده نمی‌شود و «خالی» جعل نمی‌شود (یافتهٔ ۳).
                fun walk(children: Array<DocumentFile>, prefix: String, depth: Int) {
                    if (collected.size >= 200) { hitLimit = true; return }
                    if (depth > 12) { hitDepth = true; return }
                    children.forEach { child ->
                        if (collected.size >= 200) { hitLimit = true; return@forEach }
                        val childName = Safety.sanitizeDisplayName(child.name ?: "file")
                        val rel = if (prefix.isBlank()) childName else "$prefix/$childName"
                        if (child.isDirectory) {
                            if (!child.canRead()) { unreadable.add(rel); return@forEach }
                            val kids = child.listFiles()
                            if (kids.isEmpty()) {
                                collected.add(SelectedItem(
                                    uri = child.uri,
                                    name = childName,
                                    size = 0L,
                                    mime = DIRECTORY_MIME,
                                    relativePath = rel
                                ))
                            } else {
                                walk(kids, rel, depth + 1)
                            }
                        } else if (child.isFile) {
                            collected.add(SelectedItem(
                                uri = child.uri,
                                name = childName,
                                size = child.length(),
                                mime = child.type ?: "application/octet-stream",
                                relativePath = rel
                            ))
                            totalSize += child.length()
                        }
                    }
                }
                val walkCompleted = runCatching {
                    val root = DocumentFile.fromTreeUri(context, uri)
                    if (root == null || !root.canRead()) false
                    else { walk(root.listFiles(), "", 0); true }
                }.getOrDefault(false)
                withContext(Dispatchers.Main) {
                    when {
                        collected.isEmpty() && !walkCompleted ->
                            status = "پوشه باز نشد یا قابل خواندن نیست (دسترسی کافی نیست)"
                        collected.isEmpty() ->
                            status = "در این پوشه فایلی پیدا نشد"
                        // نقص پیمایش ⇒ تأیید آگاهانه؛ هیچ انتخاب ناقصی «کامل» معرفی نمی‌شود
                        hitLimit || hitDepth || unreadable.isNotEmpty() || !walkCompleted ->
                            pendingWalk = PendingWalk(
                                items = collected.toList(),
                                totalSize = totalSize,
                                hitLimit = hitLimit,
                                hitDepth = hitDepth,
                                unreadable = unreadable.toList(),
                                walkCompleted = walkCompleted,
                            )
                        else -> {
                            collected.forEach { addSelection(it) }
                            status = "${faDigits(collected.size.toString())} قلم از پوشه به سبد اضافه شد · ${formatSize(totalSize)}"
                        }
                    }
                }
            }
        }
    }

    // دیالوگ تأیید انتخاب ناقص (یافتهٔ ۳)
    pendingWalk?.let { pw ->
        AlertDialog(
            onDismissRequest = { pendingWalk = null },
            containerColor = Color(0xFF171E3D),
            title = { Text("پوشه ناقص خوانده شد", color = OnBg, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Text(
                        "${faDigits(pw.items.size.toString())} قلم · ${formatSize(pw.totalSize)} خوانده شد",
                        color = OnBg, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.size(8.dp))
                    val bullets = buildList {
                        if (pw.hitLimit) add("سقف ${faDigits("200")} قلم پیمایش تمام شد؛ بقیهٔ فایل‌ها جا ماندند")
                        if (pw.hitDepth) add("عمق بیش از ${faDigits("12")} پوشه رد شد")
                        if (pw.unreadable.isNotEmpty())
                            add("${faDigits(pw.unreadable.size.toString())} پوشه قابل خواندن نبود: ${pw.unreadable.take(3).joinToString("، ")}")
                        if (!pw.walkCompleted) add("پیمایش ناتمام ماند (خطای دسترسی)")
                    }
                    bullets.forEach { b ->
                        Text("• $b", color = Amber, fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp))
                    }
                    Text(
                        "این انتخاب کامل نیست؛ با ادامه فقط همین ${faDigits(pw.items.size.toString())} قلم به سبد می‌رود.",
                        color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pw.items.forEach { addSelection(it) }
                        status = buildString {
                            append(faDigits(pw.items.size.toString()))
                            append(" قلم (ناقص) به سبد اضافه شد · ")
                            append(formatSize(pw.totalSize))
                            if (pw.unreadable.isNotEmpty()) {
                                append(" · ")
                                append(faDigits(pw.unreadable.size.toString()))
                                append(" پوشه خوانده نشد")
                            }
                        }
                        pendingWalk = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("افزودن همین‌ها", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingWalk = null; status = "افزودن پوشه لغو شد" }) {
                    Text("انصراف", color = Muted)
                }
            }
        )
    }

    // ── یافتهٔ ۴: بازیابی ذخیره بدون اتصال به فرستنده ──
    fun dismissPendingSave(e: StagingJournal.Entry) {
        StagingJournal.remove(appContext, e.sessionId, e.fileId)
        val rest = pendingSaves.orEmpty().filterNot { it.key == e.key }
        pendingSaves = if (rest.isEmpty()) null else rest
    }

    fun savePendingSave(e: StagingJournal.Entry) {
        val staged = Staging.pathFor(appContext, e.sessionId, e.fileId, e.relPath)
        if (!staged.exists()) {
            dismissPendingSave(e)
            status = "فایل موقت دیگر وجود ندارد؛ از فهرست حذف شد"
            return
        }
        scope.launch(Dispatchers.IO) {
            try {
                if (e.mime == DIRECTORY_MIME) {
                    val ok = createReceivedDirectory(receiveTree, e.relPath)
                    withContext(Dispatchers.Main) {
                        if (ok) {
                            runCatching { staged.delete() }
                            dismissPendingSave(e)
                            status = "پوشه ساخته شد: ${e.relPath}"
                        } else {
                            status = "ساخت پوشه ناموفق (دسترسی ذخیره‌سازی کافی نیست)"
                        }
                    }
                } else {
                    // یافتهٔ #7 (گام ۱): تلاش مجدد هم از تصمیم مشترک هسته می‌گذرد (SaveAttempt)
                    val attempt = SaveAttempt.run(staged) {
                        receiveTree?.let {
                            MediaStorePublisher.publishToTree(context, staged, it, e.relPath, e.mime)
                        } ?: MediaStorePublisher.publish(context, staged, e.relPath, e.mime)
                    }
                    if (attempt is SaveAttempt.Result.Failed) {
                        withContext(Dispatchers.Main) {
                            status = "خطا در ذخیره: ${attempt.message} — فایل موقت نگه داشته شد"
                        }
                        return@launch
                    }
                    val uri = (attempt as SaveAttempt.Result.Saved).value
                    withContext(Dispatchers.Main) {
                        dismissPendingSave(e)
                        history.add(0, HistoryEntry(
                            title = e.relPath.substringAfterLast('/'),
                            subtitle = "ذخیره شد (تلاش مجدد) · ${formatSize(e.sizeBytes)}",
                            outgoing = false, sizeBytes = e.sizeBytes,
                            peerName = "—", savedUri = uri.toString()
                        ))
                        persistHistory()
                        status = "ذخیره شد: ${e.relPath}"
                    }
                }
            } catch (ex: Exception) {
                withContext(Dispatchers.Main) {
                    status = "خطا در ذخیره: ${ex.message} — فایل موقت نگه داشته شد"
                }
            }
        }
    }

    fun deletePendingSave(e: StagingJournal.Entry) {
        runCatching { Staging.pathFor(appContext, e.sessionId, e.fileId, e.relPath, createDirs = false).delete() }
        dismissPendingSave(e)
        status = "از فهرست در انتظار ذخیره حذف شد"
    }

    pendingSaves?.takeIf { it.isNotEmpty() }?.let { entries ->
        AlertDialog(
            onDismissRequest = { pendingSaves = null },
            containerColor = Color(0xFF171E3D),
            title = { Text("فایل‌های در انتظار ذخیره", color = OnBg, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Text(
                        "${faDigits(entries.size.toString())} قلم دریافتی ذخیره نشد. بدون اتصال به گوشی مقابل می‌توانی ذخیره‌اش کنی.",
                        color = Muted, fontSize = 12.sp
                    )
                    Spacer(Modifier.size(8.dp))
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(entries) { e ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        e.stagedName, color = OnBg, fontSize = 13.sp,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${formatSize(e.sizeBytes)} · ${if (e.mime == DIRECTORY_MIME) "پوشهٔ خالی" else "فایل"}",
                                        color = Muted, fontSize = 11.sp
                                    )
                                }
                                TextButton(onClick = { savePendingSave(e) }) {
                                    Text("ذخیره", color = Teal, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = { deletePendingSave(e) }) {
                                    Text("حذف", color = Danger)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingSaves = null }) { Text("بعداً", color = Muted) }
            }
        )
    }

    fun loadMusic() {
        musicLoading = true
        scope.launch(Dispatchers.IO) {
            val items = mutableListOf<MusicItem>()
            runCatching {
                val proj = arrayOf(
                    MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.DURATION,
                    MediaStore.Audio.Media.SIZE, MediaStore.Audio.Media.MIME_TYPE,
                    MediaStore.Audio.Media.DISPLAY_NAME
                )
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, proj, null, null,
                    MediaStore.Audio.Media.TITLE + " ASC"
                )?.use { c ->
                    val idI = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleI = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistI = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val durI = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val sizeI = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                    val mimeI = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                    val nameI = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                    while (c.moveToNext()) {
                        val id = c.getLong(idI)
                        items.add(MusicItem(
                            uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                            title = c.getString(titleI) ?: "بدون عنوان",
                            artist = c.getString(artistI) ?: "نامشخص",
                            durationMs = c.getLong(durI),
                            size = c.getLong(sizeI),
                            mime = c.getString(mimeI) ?: "audio/*",
                            name = c.getString(nameI) ?: "audio"
                        ))
                    }
                }
            }
            withContext(Dispatchers.Main) {
                musicItems.clear()
                musicItems.addAll(items)
                musicLoading = false
            }
        }
    }

    LaunchedEffect(subpage) {
        if (subpage == "music" && musicItems.isEmpty() && !musicLoading) {
            val audioPerm = if (Build.VERSION.SDK_INT >= 33) android.Manifest.permission.READ_MEDIA_AUDIO else android.Manifest.permission.READ_EXTERNAL_STORAGE
            if (ContextCompat.checkSelfPermission(context, audioPerm) == PackageManager.PERMISSION_GRANTED) {
                loadMusic()
            } else {
                ensurePermissions { loadMusic() }
            }
        }
    }

    fun pickCategory(cat: Cat) {
        when (cat.label) {
            "برنامه‌ها" -> showAppsBrowser = true
            "پوشه" -> folderLauncher.launch(null)
            "موسیقی" -> subpage = "music"
            else -> pickLauncher.launch(cat.mimes.toTypedArray())
        }
    }

    fun beginDiscovery() {
        if (!checkRadios()) return
        ensurePermissions {
            transport.stopAdvertising()
            transport.startDiscovery(deviceName)
            searching = true
            status = "در حال جست‌وجوی دستگاه‌های نزدیک…"
        }
    }

    fun gameDataStats(pkg: String): Pair<Long, Int> {
        var bytes = 0L
        var count = 0
        val ext = Environment.getExternalStorageDirectory()
        listOf("data", "obb").forEach { kind ->
            val root = File(ext, "Android/$kind/$pkg")
            if (root.exists()) {
                root.walkTopDown()
                    // symlink پیروی نمی‌شود: ضد چرخهٔ بی‌نهایت در آمار دیتای بازی
                    .onEnter { d -> d.name !in setOf("cache", "code_cache") && !Safety.isSymlink(d) }
                    .forEach { f -> if (!Safety.isSymlink(f) && f.isFile) { bytes += f.length(); count++ } }
            }
        }
        return bytes to count
    }

    fun collectGameDataItems(pkg: String): List<SelectedItem> {
        val ext = Environment.getExternalStorageDirectory()
        val out = mutableListOf<SelectedItem>()
        listOf("data", "obb").forEach { kind ->
            val root = File(ext, "Android/$kind/$pkg")
            if (!root.exists()) return@forEach
            root.walkTopDown()
                // symlink پیروی نمی‌شود: ضد چرخهٔ بی‌نهایت و ضد خروج از درخت بازی
                .onEnter { d -> d.name !in setOf("cache", "code_cache") && !Safety.isSymlink(d) }
                .forEach { f ->
                    val rel = f.relativeTo(root).path.replace('\\', '/')
                    when {
                        !Safety.isSymlink(f) && f.isFile -> out.add(SelectedItem(
                            uri = Uri.fromFile(f),
                            name = f.name,
                            size = f.length(),
                            mime = "application/octet-stream",
                            relativePath = "game-data/$pkg/$kind/$rel"
                        ))
                        // پوشهٔ خالی (شامل ریشهٔ خالی data/obb): قلم ویژه تا گیرنده بازسازی‌اش کند
                        !Safety.isSymlink(f) && f.isDirectory &&
                            f.name !in setOf("cache", "code_cache") &&
                            f.listFiles()?.isEmpty() == true -> out.add(SelectedItem(
                            uri = Uri.fromFile(f),
                            name = f.name,
                            size = 0L,
                            mime = DIRECTORY_MIME,
                            relativePath = if (rel.isEmpty()) "game-data/$pkg/$kind"
                                else "game-data/$pkg/$kind/$rel"
                        ))
                    }
                }
        }
        return out
    }

    fun addAppToBasket(app: InstalledApp, withData: Boolean) {
        scope.launch(Dispatchers.IO) {
            try {
                var added = 0
                var addedBytes = 0L
                if (app.isSplit) {
                    val dir = File(context.cacheDir, "shared_apks/${app.packageName}")
                    dir.mkdirs()
                    val parts = listOf(app.sourceDir) + app.splitDirs
                    parts.forEachIndexed { idx, path ->
                        val f = File(path)
                        val dstName = if (idx == 0) "base.apk" else "split_${f.name}"
                        val dst = File(dir, dstName)
                        f.inputStream().use { input -> dst.outputStream().use { out -> input.copyTo(out) } }
                        val uri = FileProvider.getUriForFile(context, "com.resano.rasana.fileprovider", dst)
                        withContext(Dispatchers.Main) {
                            addSelection(SelectedItem(
                                uri = uri,
                                name = if (idx == 0) "${app.label}.apk" else dstName,
                                size = dst.length(),
                                mime = "application/vnd.android.package-archive",
                                relativePath = "app-bundle/${app.packageName}/$dstName"
                            ))
                        }
                        added++
                        addedBytes += dst.length()
                    }
                } else {
                    val src = File(app.sourceDir)
                    val dir = File(context.cacheDir, "shared_apks")
                    dir.mkdirs()
                    val dst = File(dir, "${app.packageName}.apk")
                    src.inputStream().use { input -> dst.outputStream().use { out -> input.copyTo(out) } }
                    val uri = FileProvider.getUriForFile(context, "com.resano.rasana.fileprovider", dst)
                    withContext(Dispatchers.Main) {
                        addSelection(SelectedItem(uri, "${app.label}.apk", dst.length(), "application/vnd.android.package-archive"))
                    }
                    added++
                    addedBytes += dst.length()
                }
                if (withData) {
                    val items = collectGameDataItems(app.packageName)
                    withContext(Dispatchers.Main) { items.forEach { addSelection(it) } }
                    added += items.size
                    addedBytes += items.sumOf { it.size }
                }
                withContext(Dispatchers.Main) {
                    status = if (added > 0) "«${app.label}» به سبد اضافه شد (${formatSize(addedBytes)})" else "چیزی برای افزودن پیدا نشد"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { status = "افزودن برنامه ناموفق: ${e.message}" }
            }
        }
    }

    fun moveGameDataToAndroid(name: String, srcBase: String? = null) {
        val parts = name.removePrefix("game-data/").split('/')
        val pkg = parts.getOrNull(0) ?: return
        scope.launch(Dispatchers.IO) {
            try {
                val ext = Environment.getExternalStorageDirectory()
                val srcRoot = if (srcBase != null) File(srcBase, pkg) else File(ext, "Download/Rasana/game-data/$pkg")
                var copied = 0
                var allOk = true
                listOf("data", "obb").forEach { kind ->
                    val src = File(srcRoot, kind)
                    if (src.exists()) {
                        if (copyTree(src, File(ext, "Android/$kind/$pkg"))) copied++ else allOk = false
                    }
                }
                if (copied > 0 && allOk) {
                    runCatching { srcRoot.deleteRecursively() }
                }
                withContext(Dispatchers.Main) {
                    status = when {
                        copied > 0 && allOk -> "دیتای بازی به پوشهٔ آن منتقل شد"
                        copied > 0 -> "انتقال دیتا ناقص بود؛ نسخهٔ دانلودشده در Downloads/Rasana ماند"
                        else -> "پوشهٔ دیتای بازی پیدا نشد"
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { status = "انتقال دیتا ناموفق: ${e.message}" }
            }
        }
    }

    fun installBundle(pkg: String, srcBase: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val dir = File(srcBase, pkg)
                val files = dir.listFiles()?.filter { it.isFile && it.name.endsWith(".apk") }
                    ?.sortedBy { it.name != "base.apk" } ?: emptyList()
                if (files.none { it.name == "base.apk" }) throw IllegalStateException("فایل پایهٔ برنامه پیدا نشد")
                val installer = context.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                val sessionId = installer.createSession(params)
                val session = installer.openSession(sessionId)
                files.forEach { f ->
                    session.openWrite(f.name, 0, f.length()).use { out ->
                        f.inputStream().use { input -> input.copyTo(out) }
                    }
                }
                val resultIntent = Intent("com.resano.rasana.INSTALL_RESULT").setPackage(context.packageName)
                val pending = PendingIntent.getBroadcast(
                    context, sessionId, resultIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                )
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context, intent: Intent) {
                        val st = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)
                        when (st) {
                            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                                @Suppress("DEPRECATION")
                                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                                confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                if (confirm != null) runCatching { ctx.startActivity(confirm) }
                            }
                            PackageInstaller.STATUS_SUCCESS -> {
                                runCatching { context.unregisterReceiver(this) }
                                scope.launch(Dispatchers.Main) { status = "برنامه نصب شد" }
                            }
                            else -> {
                                runCatching { context.unregisterReceiver(this) }
                                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "خطای نامشخص"
                                scope.launch(Dispatchers.Main) { status = "نصب برنامه ناموفق: $msg" }
                            }
                        }
                    }
                }
                val filter = IntentFilter("com.resano.rasana.INSTALL_RESULT")
                if (Build.VERSION.SDK_INT >= 33) {
                    context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    // R1-1: API 29–32 — فقط فرستندهٔ هم‌امضا (خودِ برنامه از طریق PendingIntent)
                    context.registerReceiver(
                        receiver, filter,
                        "com.resano.rasana.permission.INSTALL_RESULT", null
                    )
                }
                session.commit(pending.intentSender)
                session.close()
                withContext(Dispatchers.Main) { status = "در انتظار تأیید نصب…" }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { status = "نصب برنامه ناموفق: ${e.message}" }
            }
        }
    }

    LaunchedEffect(pendingGameDataMoves) {
        if (pendingGameDataMoves.isNotEmpty()) {
            val moves = pendingGameDataMoves
            pendingGameDataMoves = emptyList()
            moves.forEach { (pkg, srcBase) -> moveGameDataToAndroid("game-data/$pkg", srcBase) }
        }
    }

    /** یافتهٔ #7 (گام ۱): هش‌گیری سبد — منطق آماده‌سازی جدا از ارسال تا بازبینی‌پذیر باشد. */
    suspend fun hashBasket(items: List<SelectedItem>): Pair<List<FileItemMeta>, Map<String, () -> java.io.InputStream>> {
        val metas = mutableListOf<FileItemMeta>()
        val openers = mutableMapOf<String, () -> java.io.InputStream>()
        items.forEachIndexed { index, item ->
            withContext(Dispatchers.Main) {
                sending = true
                transferActive = true
                phaseText = "آماده‌سازی ${faDigits((index + 1).toString())} از ${faDigits(items.size.toString())}: ${item.relativePath ?: item.name}"
                progressTotal = item.size
                progressBytes = 0L
                status = ""
            }
            // قلم پوشهٔ خالی: صفربایت و هش خالی — بدون خواندن (URI پوشه قابل‌بازکردن نیست)
            val isDirMarker = item.mime == DIRECTORY_MIME
            val (sha, counted) = if (isDirMarker) {
                Hashing.sha256Hex(ByteArray(0)) to 0L
            } else {
                sha256OfUri(context, item.uri) { done ->
                    progressBytes = done
                    if (item.size > 0) progressPercent = ((done * 100) / item.size).toInt().coerceIn(0, 100)
                }
            }
            val size = if (isDirMarker) 0L else if (item.size > 0) item.size else counted
            val mime = when {
                item.mime.isNotBlank() && item.mime != "*/*" -> item.mime
                else -> context.contentResolver.getType(item.uri) ?: "application/octet-stream"
            }
            val display = item.relativePath ?: Safety.sanitizeDisplayName(item.name)
            val meta = FileItemMeta(
                id = "f${index + 1}",
                name = display,
                sizeBytes = size,
                sha256Hex = sha,
                mime = mime
            )
            metas.add(meta)
            val opener: () -> java.io.InputStream = if (isDirMarker) {
                { java.io.ByteArrayInputStream(ByteArray(0)) }
            } else {
                {
                    context.contentResolver.openInputStream(item.uri)
                        ?: throw IllegalStateException("openInputStream failed")
                }
            }
            openers[meta.id] = opener
        }
        return metas to openers
    }

    /** یافتهٔ #7 (گام ۱): هماهنگ‌سازی ارسال — هش در hashBasket، پیشنهاد از طریق transport. */
    fun startSend() {
        if (sending) return
        val items = selectedItems.toList()
        if (items.isEmpty()) {
            status = "سبد خالی است؛ اول فایل انتخاب کن"
            return
        }
        val ep = connectedId ?: return
        if (!checkRadios()) return
        if (items.size > 200) {
            // پیش از شروع هش‌گیری؛ گیرنده همین سقف را دارد و نشست بزرگ‌تر را رد می‌کند
            status = "سبد بزرگ‌تر از حد مجاز است (حد هر نشست: ${faDigits("200")} قلم)"
            return
        }
        TransferService.start(context)
        sending = true
        scope.launch(Dispatchers.IO) {
            try {
                val (metas, openers) = hashBasket(items)
                withContext(Dispatchers.Main) {
                    resetProgress()
                    phaseText = "پیشنهاد ارسال ${faDigits(metas.size.toString())} فایل فرستاده شد؛ منتظر تأیید گیرنده…"
                    val deterministicSession = "s" + Hashing.sha256Hex(
                        metas.joinToString("|") { "${it.id}:${it.name}:${it.sizeBytes}:${it.sha256Hex}" }
                            .toByteArray(Charsets.UTF_8)
                    ).take(24)
                    transport.sendOffer(ep, deterministicSession, metas, openers)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    sending = false
                    transferActive = false
                    resetProgress()
                    status = "خطا در آماده‌سازی ارسال: ${e.message}"
                    TransferService.stop(context)
                }
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, BgBottom)))
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            /* هدر ثابت */
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LogoMark()
                Spacer(Modifier.size(10.dp))
                Column {
                    Text("رسانا", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = OnBg)
                    Text("سریع · آفلاین · خصوصی", color = Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = { subpage = null; tab = "me" },
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardBg)
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = "تنظیمات", tint = OnBg)
                }
            }

            if (status.isNotBlank()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1B2347))
                        .border(1.dp, Purple.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(status, color = OnBg, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    IconButton(onClick = { status = "" }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن پیام", tint = Muted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
            ) {
                when (subpage) {
                    "qrshow" -> {
                        val session = qrSession
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    transport.stopAdvertising()
                                    qrSession = null; qrRole = ""
                                    subpage = "send"
                                },
                                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(CardBg)
                            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = OnBg) }
                            Spacer(Modifier.size(10.dp))
                            Text("اتصال با QR", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = OnBg)
                        }
                        if (session == null) {
                            Text("کد QR منقضی شده است؛ از صفحه‌ی ارسال دوباره بساز.", color = Muted, modifier = Modifier.padding(top = 16.dp))
                        } else {
                            val initialRemain = ((session.createdAtEpochMs + session.ttlMs -
                                System.currentTimeMillis()) / 1000).toInt().coerceIn(0, 60)
                            var remain by remember(session) { mutableStateOf(initialRemain) }
                            LaunchedEffect(session) {
                                while (remain > 0) {
                                    delay(1000)
                                    remain -= 1
                                }
                                if (qrRole == "creator") {
                                    transport.stopAdvertising()
                                    qrSession = null; qrRole = ""
                                    status = "کد QR منقضی شد؛ دوباره بساز"
                                    subpage = "send"
                                }
                            }
                            val qrBitmap = remember(session, deviceName) {
                                QrCode.createBitmap(
                                    QrCode.pairingPayload(session, qrDisplayName.ifBlank { deviceName }, qrAdvertiseName)
                                )
                            }
                            Text(
                                "گیرنده این QR را اسکن می‌کند. بعد از اسکن، اتصال ساخته می‌شود و باید کد تأیید روی هر دو گوشی یکی باشد.",
                                color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp)
                            )
                            Box(Modifier.fillMaxWidth().padding(top = 16.dp), contentAlignment = Alignment.Center) {
                                Box(
                                    Modifier.clip(RoundedCornerShape(22.dp)).background(Color.White).padding(14.dp)
                                ) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "QR اتصال",
                                        modifier = Modifier.size(220.dp)
                                    )
                                }
                            }
                            Text(
                                "کد نشست: ${faDigits(session.code6())}",
                                color = OnBg, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp)
                            )
                            Text(
                                "اثر انگشت نشست: ${session.fingerprint()}",
                                color = Muted, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)
                            )
                            Text(
                                "اعتبار کد: ${faDigits(remain.toString())} ثانیه",
                                color = if (remain <= 10) Danger else Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp)
                            )
                            OutlinedButton(
                                onClick = {
                                    transport.stopAdvertising()
                                    qrSession = null; qrRole = ""
                                    subpage = "send"
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) { Text("بستن و توقف نمایش") }
                        }
                        Spacer(Modifier.height(20.dp))
                    }

                    "qrscan" -> {
                        LaunchedEffect(Unit) {
                            val granted = ContextCompat.checkSelfPermission(
                                context, android.Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            cameraGranted = granted
                            if (!granted) cameraLauncher.launch(android.Manifest.permission.CAMERA)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { subpage = null },
                                modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(CardBg)
                            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = OnBg) }
                            Spacer(Modifier.size(10.dp))
                            Text("اسکن QR اتصال", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = OnBg)
                        }
                        if (cameraGranted) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(430.dp)
                                    .padding(top = 16.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(CardBg)
                            ) {
                                QrScannerView(onDecoded = { text -> onQrScanned(text) })
                            }
                            Text(
                                "QR نشان‌داده‌شده روی گوشی فرستنده را در کادر بگیر.",
                                color = Muted, fontSize = 12.sp,
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp)
                            )
                        } else {
                            Text(
                                "برای اسکن QR، رسانا فقط از دوربین برای خواندن کد استفاده می‌کند؛ عکس گرفته یا فرستاده نمی‌شود.",
                                color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 16.dp)
                            )
                            GradientButton(
                                text = "دادن مجوز دوربین",
                                brush = TealBrush,
                                modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
                            ) { cameraLauncher.launch(android.Manifest.permission.CAMERA) }
                        }
                        Spacer(Modifier.height(20.dp))
                    }

                    "send" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { subpage = null },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CardBg)
                            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = OnBg) }
                            Spacer(Modifier.size(10.dp))
                            Text("ارسال", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = OnBg)
                        }
                        Spacer(Modifier.height(16.dp))

                        /* سبد چندفایلی */
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(CardBg)
                                .border(1.dp, CardStroke, RoundedCornerShape(22.dp))
                                .padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(PurpleBrush),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        faDigits(selectedItems.size.toString()),
                                        color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp
                                    )
                                }
                                Spacer(Modifier.size(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("سبد ارسال", fontWeight = FontWeight.Bold, color = OnBg)
                                    Text(
                                        if (selectedItems.isEmpty()) "هنوز چیزی انتخاب نشده"
                                        else "${faDigits(selectedItems.size.toString())} فایل · ${formatSize(selectedItems.sumOf { it.size })}",
                                        color = Muted, fontSize = 12.sp
                                    )
                                }
                                OutlinedButton(
                                    onClick = { pickLauncher.launch(arrayOf("*/*")) },
                                    shape = RoundedCornerShape(14.dp),
                                    enabled = !sending
                                ) { Text("افزودن فایل") }
                            }
                            selectedItems.forEach { item ->
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        val gdPkg = item.relativePath?.takeIf { it.startsWith("game-data/") }
                                            ?.removePrefix("game-data/")?.substringBefore('/')
                                        Text(
                                            if (gdPkg != null) item.name else (item.relativePath ?: item.name),
                                            color = OnBg, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1
                                        )
                                        Text(
                                            if (gdPkg != null) "دیتای بازی · $gdPkg · ${formatSize(item.size)}" else formatSize(item.size),
                                            color = if (gdPkg != null) Color(0xFFFF8A3D) else Muted, fontSize = 11.sp
                                        )
                                    }
                                    TextButton(
                                        onClick = { selectedItems.remove(item) },
                                        enabled = !sending
                                    ) { Text("حذف", color = Danger, fontSize = 12.sp) }
                                }
                            }
                            if (selectedItems.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { selectedItems.clear() },
                                    shape = RoundedCornerShape(14.dp),
                                    enabled = !sending,
                                    modifier = Modifier.padding(top = 8.dp)
                                ) { Text("پاک‌کردن سبد") }
                            }
                        }

                        Text("انتخاب محتوا", fontWeight = FontWeight.Bold, color = OnBg, modifier = Modifier.padding(top = 20.dp))
                        CatGrid { cat -> pickCategory(cat) }
                        Text(
                            "فولدرهای محافظت‌شدهٔ برنامه‌ها (Android/data و obb) در اندرویدهای جدید بدون «دسترسی کامل فایل‌ها» مسدودند.",
                            color = Muted, fontSize = 11.sp,
                            modifier = Modifier.padding(top = 14.dp)
                        )

                        Spacer(Modifier.height(18.dp))
                        GradientButton(
                            text = if (searching) "در حال جست‌وجو…" else "جست‌وجوی دستگاه‌ها",
                            brush = PurpleBrush,
                            enabled = !sending,
                            modifier = Modifier.fillMaxWidth()
                        ) { beginDiscovery() }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                transport.stopDiscovery()
                                searching = false
                                status = "جست‌وجو متوقف شد"
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) { Text("توقف جست‌وجو") }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { startQrShow() },
                            enabled = !sending,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) { Text("یا اتصال با QR — نمایش کد روی این گوشی") }
                        if (!radiosOn(context)) {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) }
                                            .onFailure { status = "بازکردن تنظیمات وای‌فای ناموفق بود" }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) { Text("تنظیمات وای‌فای") }
                                OutlinedButton(
                                    onClick = {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                                            .onFailure { status = "بازکردن تنظیمات بلوتوث ناموفق بود" }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                ) { Text("تنظیمات بلوتوث") }
                            }
                            Text(
                                "برای کشف گوشی‌ها وای‌فای و بلوتوث هر دو باید روشن باشند؛ گیرنده هم باید «آماده دریافت» را زده باشد.",
                                color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        if (searching) {
                            Box(Modifier.fillMaxWidth().padding(top = 18.dp), contentAlignment = Alignment.Center) {
                                RadarRings(active = true, modifier = Modifier.size(170.dp))
                            }
                            Text(
                                "در حال جست‌وجوی دستگاه‌های نزدیک…",
                                color = OnBg, fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp)
                            )
                        }

                        if (peers.isEmpty()) {
                            Text(
                                if (searching) "هنوز دستگاهی پیدا نشده است" else "برای دیدن دستگاه‌های نزدیک، جست‌وجو را شروع کن",
                                color = Muted, modifier = Modifier.padding(top = 16.dp)
                            )
                        } else {
                            Text("دستگاه‌های نزدیک:", fontWeight = FontWeight.Bold, color = OnBg, modifier = Modifier.padding(top = 18.dp))
                            peers.entries.forEach { (id, name) ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(CardBg)
                                        .border(1.dp, CardStroke, RoundedCornerShape(18.dp))
                                        .clickable {
                                            transport.connect(id, deviceName)
                                            status = "درخواست اتصال به $name…"
                                        }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier.size(44.dp).clip(CircleShape).background(PurpleBrush),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(name.take(1), color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.size(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(name, fontWeight = FontWeight.Bold, color = OnBg)
                                        Text(
                                            if (peers.values.count { it == name } > 1)
                                                "چند گوشی با این نام هست · ${id.take(4)}"
                                            else "برای اتصال لمس کن",
                                            color = Muted, fontSize = 11.sp
                                        )
                                    }
                                    Text("‹", color = Muted, fontSize = 22.sp)
                                }
                            }
                        }

                        if (connectedId != null) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF0F2F31))
                                    .border(1.dp, Teal.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Teal)
                                Spacer(Modifier.size(10.dp))
                                Text("متصل به: $connectedName", color = OnBg, fontWeight = FontWeight.Bold)
                            }
                            GradientButton(
                                text = when {
                                    sending -> "در حال ارسال…"
                                    selectedItems.isEmpty() -> "اول فایل انتخاب کن"
                                    else -> "ارسال ${faDigits(selectedItems.size.toString())} فایل"
                                },
                                brush = PurpleBrush,
                                enabled = selectedItems.isNotEmpty() && !sending,
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                            ) { startSend() }
                            OutlinedButton(
                                onClick = {
                                    connectedId?.let { transport.disconnect(it) }
                                    connectedId = null
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) { Text("قطع اتصال") }
                        }
                        if (sending) {
                            TransferProgressCard(
                                title = "ارسال",
                                detail = phaseText,
                                percent = progressPercent,
                                speedText = progressSpeed,
                                etaText = progressEta,
                                bytesText = "${formatSize(progressBytes)} از ${formatSize(progressTotal)}",
                                onCancel = { cancelCurrentTransfer() }
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                    }

                    "receive" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { subpage = null },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CardBg)
                            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = OnBg) }
                            Spacer(Modifier.size(10.dp))
                            Text("دریافت", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = OnBg)
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            RadarRings(active = receiving, modifier = Modifier.size(210.dp))
                        }
                        Text(
                            if (receiving) "در حال انتظار برای فرستنده…" else "حالت دریافت خاموش است",
                            color = OnBg, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp)
                        )
                        Text(
                            if (receiving) "«$deviceName» برای دستگاه‌های نزدیک قابل‌مشاهده است. هیچ فایلی بدون تأیید تو ذخیره نمی‌شود."
                            else "با فعال‌کردن، دستگاه‌های نزدیک «$deviceName» را می‌بینند. هیچ فایلی بدون تأیید تو ذخیره نمی‌شود.",
                            color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp, start = 24.dp, end = 24.dp)
                        )
                        GradientButton(
                            text = if (receiving) "توقف دریافت" else "آماده دریافت",
                            brush = TealBrush,
                            modifier = Modifier.fillMaxWidth().padding(top = 18.dp, start = 40.dp, end = 40.dp)
                        ) {
                            if (!receiving) {
                                if (checkRadios()) {
                                    ensurePermissions {
                                        transport.stopDiscovery()
                                        transport.startAdvertising(deviceName)
                                        receiving = true
                                        TransferService.start(context)
                                        status = "منتظر فرستنده…"
                                    }
                                }
                            } else {
                                transport.stopAdvertising()
                                receiving = false
                                TransferService.stop(context)
                                status = "دریافت متوقف شد"
                            }
                        }

                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 26.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(CardBg)
                                .border(1.dp, CardStroke, RoundedCornerShape(22.dp))
                                .padding(16.dp)
                        ) {
                            Text("راه دوم — اتصال با QR", fontWeight = FontWeight.Bold, color = OnBg)
                            Text(
                                "اگر کشف مستقیم جواب نداد: فرستنده از «ارسال» گزینه‌ی QR را نمایش می‌دهد؛ اینجا اسکن کن. بعد از اسکن همان اتصال برقرار می‌شود و کد تأیید را روی هر دو گوشی مقایسه می‌کنی.",
                                color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)
                            )
                            GradientButton(
                                text = "اسکن QR اتصال",
                                brush = TealBrush,
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                            ) { subpage = "qrscan" }
                        }
                        if (transferActive) {
                            TransferProgressCard(
                                title = "دریافت",
                                detail = phaseText,
                                percent = progressPercent,
                                speedText = progressSpeed,
                                etaText = progressEta,
                                bytesText = "${formatSize(progressBytes)} از ${formatSize(progressTotal)}",
                                onCancel = { cancelCurrentTransfer() }
                            )
                        }
                        Text(
                            "فایل‌های دریافتی در Downloads/Rasana ذخیره می‌شوند",
                            color = Muted, fontSize = 11.sp,
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp)
                        )
                        Spacer(Modifier.height(20.dp))
                    }

                    "music" -> {
                        MusicPage(
                            musicLoading = musicLoading,
                            musicItems = musicItems,
                            musicChecked = musicChecked,
                            onSystemPick = { pickLauncher.launch(arrayOf("audio/*")) },
                            onAddChecked = {
                                val byUri = musicItems.associateBy { it.uri }
                                musicChecked.forEach { u ->
                                    byUri[u]?.let { m -> addSelection(SelectedItem(m.uri, m.name, m.size, m.mime)) }
                                }
                                musicChecked.clear()
                                status = "آهنگ‌ها به سبد اضافه شدند"
                                subpage = null
                            }
                        )
                    }

                    else -> {
                        when (tab) {
                            "home" -> {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CardBg)
                                        .border(1.dp, CardStroke, RoundedCornerShape(22.dp))
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AvatarView(avatarKind, ownAvatarBitmap, deviceName.take(1), 52)
                                    Spacer(Modifier.size(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(deviceName, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = OnBg)
                                        Text("مستقیم و آفلاین · بدون تبلیغ، بدون حساب", color = Muted, fontSize = 11.sp)
                                    }
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(50))
                                            .border(1.dp, CardStroke, RoundedCornerShape(50))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text("مستقیم و آفلاین", color = Muted, fontSize = 10.sp)
                                    }
                                }
                                Spacer(Modifier.height(26.dp))
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    CircleAction(
                                        label = "ارسال",
                                        sub = "انتخاب و بفرست",
                                        brush = PurpleBrush,
                                        onClick = { subpage = "send" }
                                    ) { SendPlaneIcon(Modifier.size(62.dp)) }
                                    CircleAction(
                                        label = "دریافت",
                                        sub = "آمادهٔ گرفتن شو",
                                        brush = TealBrush,
                                        onClick = { subpage = "receive" }
                                    ) { DownloadTrayIcon(Modifier.size(62.dp)) }
                                }
                                Spacer(Modifier.height(24.dp))
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CardBg)
                                        .border(1.dp, CardStroke, RoundedCornerShape(22.dp))
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Teal.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("پ", color = Teal, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                                    }
                                    Spacer(Modifier.size(12.dp))
                                    Column {
                                        Text("پوشهٔ دریافت", fontWeight = FontWeight.Bold, color = OnBg)
                                        Text("Downloads/Rasana", color = Muted, fontSize = 12.sp)
                                    }
                                }
                                Text(
                                    "ارسال سریع",
                                    fontWeight = FontWeight.Bold, color = OnBg,
                                    modifier = Modifier.padding(top = 22.dp)
                                )
                                CatGrid { cat ->
                                    pickCategory(cat)
                                    subpage = "send"
                                }
                                Text(
                                    "آخرین انتقال‌ها",
                                    fontWeight = FontWeight.Bold, color = OnBg,
                                    modifier = Modifier.padding(top = 22.dp)
                                )
                                if (history.isEmpty()) {
                                    Text("هنوز انتقالی در این نشست انجام نشده است.", color = Muted, modifier = Modifier.padding(top = 8.dp))
                                } else {
                                    history.take(5).forEach { h ->
                                        val pName = h.peerName
                                        val pKind = when {
                                            peerBuiltins.containsKey(pName) -> "builtin:${peerBuiltins[pName]}"
                                            peerAvatars.containsKey(pName) -> "photo"
                                            else -> "letter"
                                        }
                                        HistoryRow(h, pKind, peerAvatars[pName], avatarKind, ownAvatarBitmap, deviceName.take(1))
                                    }
                                }
                                Text(
                                    "رسانا · نسخهٔ ۱٫۰٫۹ · بدون تبلیغ، بدون حساب",
                                    color = Muted, fontSize = 10.sp,
                                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 18.dp, bottom = 8.dp)
                                )
                            }

                            "history" -> {
                                Text("انتقال‌ها", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = OnBg)
                                Text(
                                    "انتقال‌های این گوشی اینجا می‌مانند. روی فایل گرفته‌شده بزن تا باز شود.",
                                    color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)
                                )
                                OutlinedTextField(
                                    value = historyQuery,
                                    onValueChange = { historyQuery = it },
                                    label = { Text("جست‌وجو در انتقال‌ها") },
                                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                                )
                                val visibleHistory = if (historyQuery.isBlank()) history.toList()
                                    else history.filter { it.title.contains(historyQuery, ignoreCase = true) || it.peerName.contains(historyQuery, ignoreCase = true) || it.subtitle.contains(historyQuery, ignoreCase = true) }
                                if (visibleHistory.isEmpty()) {
                                    Text(
                                        if (history.isEmpty()) "هنوز چیزی ثبت نشده است." else "موردی با این جست‌وجو پیدا نشد.",
                                        color = Muted, modifier = Modifier.padding(top = 14.dp)
                                    )
                                } else {
                                    visibleHistory.asReversed().forEach { h ->
                                        val pName = h.peerName
                                        val pKind = when {
                                            peerBuiltins.containsKey(pName) -> "builtin:${peerBuiltins[pName]}"
                                            peerAvatars.containsKey(pName) -> "photo"
                                            else -> "letter"
                                        }
                                        HistoryRow(h, pKind, peerAvatars[pName], avatarKind, ownAvatarBitmap, deviceName.take(1))
                                    }
                                }
                                Spacer(Modifier.height(20.dp))
                            }

                            else -> {
                                Text("تنظیمات", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = OnBg)
                                Text("دستگاه، حریم خصوصی و تنظیمات", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CardBg)
                                        .border(1.dp, CardStroke, RoundedCornerShape(22.dp))
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AvatarView(avatarKind, ownAvatarBitmap, deviceName.take(1), 54)
                                    Spacer(Modifier.size(12.dp))
                                    Column {
                                        Text(deviceName, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = OnBg)
                                        Text("نامی که دستگاه‌های نزدیک می‌بینند", color = Muted, fontSize = 11.sp)
                                    }
                                }
                                OutlinedTextField(
                                    value = nameDraft,
                                    onValueChange = { nameDraft = it },
                                    label = { Text("نام جدید دستگاه") },
                                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
                                )
                                GradientButton(
                                    text = "ذخیره نام",
                                    brush = PurpleBrush,
                                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                                ) {
                                    val v = nameDraft.trim().ifBlank { "گوشی من" }
                                    deviceName = v
                                    nameDraft = v
                                    prefs.edit().putString("deviceName", v).apply()
                                    status = "نام ذخیره شد"
                                }
                                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                    TextButton(onClick = { photoAvatarLauncher.launch("image/*") }) { Text("انتخاب عکس من", color = Teal, fontWeight = FontWeight.Bold) }
                                    TextButton(onClick = { showAvatarPicker = true }) { Text("آواتار آماده", color = Muted) }
                                }

                                Text("انتقال و فایل‌ها", fontWeight = FontWeight.Bold, color = OnBg, modifier = Modifier.padding(top = 22.dp))
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CardBg)
                                        .border(1.dp, CardStroke, RoundedCornerShape(22.dp))
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clickable { receiveTreeLauncher.launch(null) }
                                            .padding(vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Teal.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                            Text("پ", color = Teal, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.size(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text("پوشهٔ دریافت", fontWeight = FontWeight.Bold, color = OnBg)
                                            val recvLabel = remember(receiveTree) {
                                                val t = receiveTree
                                                if (t == null) "Downloads/Rasana" else runCatching {
                                                    DocumentFile.fromTreeUri(context, Uri.parse(t))?.name
                                                }.getOrNull() ?: "پوشهٔ انتخاب‌شده"
                                            }
                                            Text(recvLabel, color = Muted, fontSize = 11.sp)
                                        }
                                        Text("‹", color = Muted, fontSize = 22.sp)
                                    }
                                    if (receiveTree != null) {
                                        TextButton(onClick = {
                                            receiveTree = null
                                            prefs.edit().remove("receiveTree").apply()
                                            status = "پوشهٔ دریافت به پیش‌فرض برگشت"
                                        }) { Text("بازگردانی به Downloads/Rasana", color = Muted, fontSize = 11.sp) }
                                    }
                                    Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF8B7CFF).copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                                            Text("ن", color = Color(0xFFB79CFF), fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.size(12.dp))
                                        Text("پیشنهاد نصب برنامه پس از دریافت", color = OnBg, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = apkPrompt,
                                            onCheckedChange = {
                                                apkPrompt = it
                                                prefs.edit().putBoolean("apkPrompt", it).apply()
                                            }
                                        )
                                    }
                                    Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF8B7CFF).copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                                            Text("ب", color = Color(0xFFB79CFF), fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.size(12.dp))
                                        Text("ارسال خودکار آپدیت به گوشی‌های قدیمی‌تر", color = OnBg, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = autoUpdateSend,
                                            onCheckedChange = {
                                                autoUpdateSend = it
                                                prefs.edit().putBoolean("autoUpdateSend", it).apply()
                                            }
                                        )
                                    }
                                    Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Teal.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                            Text("ب", color = Teal, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.size(12.dp))
                                        Text("دریافت خودکار آپدیت از گوشی‌های جدیدتر", color = OnBg, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = autoUpdateReceive,
                                            onCheckedChange = {
                                                autoUpdateReceive = it
                                                prefs.edit().putBoolean("autoUpdateReceive", it).apply()
                                            }
                                        )
                                    }
                                    Row(
                                        Modifier.fillMaxWidth().clickable {
                                            if (Build.VERSION.SDK_INT >= 30) {
                                                val intent = Intent(
                                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                                    Uri.parse("package:${context.packageName}")
                                                )
                                                runCatching { context.startActivity(intent) }
                                                    .onFailure { status = "بازکردن تنظیمات ناموفق: ${it.message}" }
                                            } else {
                                                status = "دسترسی کامل در این نسخه‌ی اندروید لازم نیست"
                                            }
                                        }.padding(vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Amber.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                            Text("د", color = Amber, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.size(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text("دسترسی کامل فایل‌ها", fontWeight = FontWeight.Bold, color = OnBg)
                                            Text("فقط برای دیتای بازی‌ها؛ اختیاری", color = Muted, fontSize = 11.sp)
                                        }
                                        Text("‹", color = Muted, fontSize = 22.sp)
                                    }
                                }

                                Text("حریم خصوصی و امنیت", fontWeight = FontWeight.Bold, color = OnBg, modifier = Modifier.padding(top = 22.dp))
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(Color(0xFF0F2F31))
                                        .border(1.dp, Teal.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                                        .padding(16.dp)
                                ) {
                                    Text("چرا انتقال امن است؟", fontWeight = FontWeight.Bold, color = OnBg)
                                    Text(
                                        "کد اتصال روی هر دو گوشی مقایسه می‌شود. درست‌رسیدن فایل قبل از ذخیره بررسی می‌شود و برای APK، اثر انگشت امضای سازنده قبل از نصب نمایش داده می‌شود.",
                                        color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                                Text("وضعیت مجوزها", fontWeight = FontWeight.Bold, color = OnBg, modifier = Modifier.padding(top = 22.dp))
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CardBg)
                                        .border(1.dp, CardStroke, RoundedCornerShape(22.dp))
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    val permRows = listOf(
                                        "دستگاه‌های نزدیک و بلوتوث" to (
                                            if (Build.VERSION.SDK_INT >= 31)
                                                ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                                            else true
                                            ),
                                        "اعلانِ پیشرفت انتقال" to (
                                            if (Build.VERSION.SDK_INT >= 33)
                                                ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                                            else true
                                            ),
                                        "دوربین (فقط اسکن QR)" to (
                                            ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                            )
                                    )
                                    permRows.forEach { (label, granted) ->
                                        Row(
                                            Modifier.fillMaxWidth().padding(vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(label, color = OnBg, modifier = Modifier.weight(1f))
                                            Text(
                                                if (granted) "داده شده" else "داده نشده",
                                                color = if (granted) Teal else Amber,
                                                fontSize = 12.sp, fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    if (permRows.any { !it.second }) {
                                        OutlinedButton(
                                            onClick = {
                                                val intent = Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    Uri.parse("package:${context.packageName}")
                                                )
                                                runCatching { context.startActivity(intent) }
                                                    .onFailure { status = "بازکردن تنظیمات ناموفق بود" }
                                            },
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                            shape = RoundedCornerShape(14.dp)
                                        ) { Text("رفتن به تنظیمات برنامه") }
                                    }
                                }
                                Text("تشخیص دستگاه و تست", fontWeight = FontWeight.Bold, color = OnBg, modifier = Modifier.padding(top = 22.dp))
                                val clipboard = LocalClipboardManager.current
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(CardBg)
                                        .border(1.dp, CardStroke, RoundedCornerShape(22.dp))
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    val appVersion = remember {
                                        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—"
                                    }
                                    val freeDev = remember {
                                        runCatching { formatSize(StatFs(appContext.filesDir.absolutePath).availableBytes) }.getOrNull() ?: "—"
                                    }
                                    val btOn = remember {
                                        runCatching { bluetoothEnabled(context) }.getOrDefault(false)
                                    }
                                    val diagRows = listOf(
                                        "نسخه برنامه" to appVersion,
                                        "مدل گوشی" to "${Build.MANUFACTURER} ${Build.MODEL}",
                                        "نسخه اندروید" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                                        "بلوتوث" to if (btOn) "روشن" else "خاموش",
                                        "رادیوها (وای‌فای/بلوتوث)" to if (radiosOn(context)) "روشن" else "خاموش — Nearby کار نمی‌کند",
                                        "فضای خالی داخلی" to freeDev
                                    )
                                    diagRows.forEach { (label, value) ->
                                        Row(
                                            Modifier.fillMaxWidth().padding(vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(label, color = Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                            Text(value, color = OnBg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (diagLog.isNotEmpty()) {
                                        Text("آخرین رویدادها", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
                                        diagLog.take(6).forEach { line ->
                                            Text(line, color = Muted, fontSize = 10.sp, modifier = Modifier.padding(top = 3.dp))
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val report = buildString {
                                                appendLine("رسانا — گزارش تشخیص")
                                                diagRows.forEach { (l, v) -> appendLine("$l: $v") }
                                                appendLine("رویدادها:")
                                                if (diagLog.isEmpty()) appendLine("(خالی)") else diagLog.forEach { appendLine(it) }
                                            }
                                            clipboard.setText(AnnotatedString(report))
                                            status = "گزارش کپی شد"
                                        },
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) { Text("کپی گزارش برای ارسال") }
                                }
                                LogSection(diagLog = diagLog, onStatus = { status = it }, onClear = { diagLog.clear(); status = "لاگ پاک شد" })
                                Text(
                                    "رسانا ۱٫۰٫۹ · بدون سرور، بدون حساب کاربری",
                                    color = Muted, fontSize = 10.sp,
                                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp, bottom = 8.dp)
                                )
                            }
                        }
                    }
                }

            }

            /* نوار ارسال چسبان (فقط صفحه ارسال) */
            if (subpage == "send") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(CardBg)
                        .border(1.dp, CardStroke)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                sending -> phaseText.ifBlank { "در حال ارسال…" }
                                selectedItems.isEmpty() -> "چیزی انتخاب نشده"
                                selectedItems.size == 1 -> selectedItems[0].relativePath ?: selectedItems[0].name
                                else -> "${faDigits(selectedItems.size.toString())} فایل در سبد"
                            },
                            fontWeight = FontWeight.Bold, color = OnBg, maxLines = 1
                        )
                        Text(
                            if (selectedItems.isEmpty()) "یک دسته را انتخاب کن"
                            else formatSize(selectedItems.sumOf { it.size }),
                            color = Muted, fontSize = 11.sp
                        )
                    }
                    GradientButton(
                        text = when {
                            sending -> "در حال ارسال…"
                            connectedId != null -> "ارسال"
                            else -> "ارسال به…"
                        },
                        brush = PurpleBrush,
                        enabled = !sending && (connectedId == null || selectedItems.isNotEmpty()),
                        modifier = Modifier.width(140.dp)
                    ) {
                        if (connectedId != null) startSend() else beginDiscovery()
                    }
                }
            }

            /* نوار ناوبری شناور */
            if (subpage == null) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(CardBg)
                            .border(1.dp, CardStroke, RoundedCornerShape(24.dp))
                            .padding(8.dp)
                    ) {
                        NavItem("خانه", Icons.Filled.Home, tab == "home", Modifier.weight(1f)) { tab = "home" }
                        NavItem("انتقال‌ها", Icons.AutoMirrored.Filled.List, tab == "history", Modifier.weight(1f)) { tab = "history" }
                        
                    }
                }
            }
        }
    }

    /* ── خوشامد اولین اجرا ──────────────────────────────────── */
    if (showOnboarding) {
        val missingNow = requiredPermissions().filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        OnboardingDialog(
            step = onboardingStep,
            onStepNext = { onboardingStep = 1 },
            onFinish = {
                prefs.edit().putBoolean("seenOnboarding", true).apply()
                showOnboarding = false
            },
            missingPerms = missingNow,
            allPerms = requiredPermissions().distinct().toList(),
            isGranted = { p -> ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED },
            onAllow = { perms ->
                pendingAction.value = null
                permLauncher.launch(perms.toTypedArray())
            }
        )
    }

    /* ── توضیح مجوز قبل از دیالوگ سیستمی ──────────────────── */
    if (showPermRationale) {
        AlertDialog(
            onDismissRequest = {
                showPermRationale = false
                pendingAction.value = null
                status = "بدون این مجوزها انتقال شروع نمی‌شود"
            },
            containerColor = Color(0xFF171E3D),
            title = { Text("چرا این مجوزها لازم‌اند؟", color = OnBg, fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    "رسانا برای پیدا کردن و وصل شدن به گوشی نزدیک، با اجازه‌ی تو بلوتوث و وای‌فای را روشن می‌کند و از مجوزهای «دستگاه‌های نزدیک» استفاده می‌کند. مجوز اعلان فقط برای نشان‌دادن پیشرفت و لغو انتقال است. هیچ اطلاعاتی به اینترنت فرستاده نمی‌شود.",
                    color = Muted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPermRationale = false
                        permLauncher.launch(permMissing.toTypedArray())
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("ادامه و دادن مجوز", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPermRationale = false
                    pendingAction.value = null
                    status = "بدون این مجوزها انتقال شروع نمی‌شود"
                }) { Text("فعلاً نه", color = Muted) }
            }
        )
    }

    if (showPermDenied) {
        AlertDialog(
            onDismissRequest = { showPermDenied = false },
            containerColor = Color(0xFF171E3D),
            title = { Text("مجوز رد شده است", color = OnBg, fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    "اندروید دیگر دیالوگ مجوز را نشان نمی‌دهد. از تنظیمات برنامه می‌توانی مجوزها را دوباره بدهی.",
                    color = Muted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPermDenied = false
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")
                        )
                        runCatching { context.startActivity(intent) }
                            .onFailure { status = "بازکردن تنظیمات ناموفق بود" }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("باز کردن تنظیمات برنامه", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showPermDenied = false }) { Text("بعداً", color = Muted) }
            }
        )
    }

    /* ── دیالوگ جفت‌سازی: مد Nearby (QR مسیر جدای پیش‌از اتصال است) ── */
    pairRequest?.let { req ->
        AlertDialog(
            onDismissRequest = {
                transport.reject(req.endpointId)
                pairRequest = null
            },
            containerColor = Color(0xFF171E3D),
            title = {
                Text(
                    "کد اتصال را مقایسه کن",
                    color = OnBg, fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CodeBox("این گوشی", faDigits(req.digits), Modifier.weight(1f))
                        CodeBox(req.name, faDigits(req.digits), Modifier.weight(1f))
                    }
                    Text(
                        "روی هر دو گوشی همین کد دیده می‌شود. اگر روی گوشی دیگر فرق دارد، «رد کردن» را بزن و متصل نشو.",
                        color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        connectedName = req.name
                        transport.accept(req.endpointId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("یکسان‌اند؛ اتصال", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    transport.reject(req.endpointId)
                    pairRequest = null
                }) { Text("رد کردن", color = Muted) }
            }
        )
    }

    /* ── دیالوگ قبول سبد: قبل از هر دانلود ─────────────────── */
    pendingOffer?.let { po ->
        val totalSize = po.items.sumOf { it.sizeBytes }
        val freeBytes = runCatching { StatFs(appContext.filesDir.absolutePath).availableBytes }
            .getOrDefault(Long.MAX_VALUE)
        val notEnoughSpace = totalSize > freeBytes
        AlertDialog(
            onDismissRequest = {
                transport.rejectOffer(po.endpointId, po.sessionId)
                pendingOffer = null
                transferActive = false
                status = "دریافت رد شد؛ چیزی دانلود نشد"
            },
            containerColor = Color(0xFF171E3D),
            title = { Text("درخواست دریافت فایل", color = OnBg, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    val dataByPkg = po.items.filter { it.name.startsWith("game-data/") }
                        .groupBy { it.name.removePrefix("game-data/").split('/').getOrNull(0) ?: "نامشخص" }
                    val regularItems = po.items.filterNot { it.name.startsWith("game-data/") }
                    Text(
                        "$connectedName می‌خواهد ${faDigits(po.items.size.toString())} فایل بفرستد · ${formatSize(totalSize)}",
                        color = OnBg, fontWeight = FontWeight.Bold
                    )
                    LazyColumn(Modifier.heightIn(max = 300.dp).padding(top = 10.dp)) {
                        // یافتهٔ ۹: فایل‌های هم‌نامِ پوشه‌های متفاوت باید پیش از پذیرش قابل تفکیک باشند
                        val nameCounts = po.items.groupingBy { it.name.substringAfterLast('/') }.eachCount()
                        items(regularItems) { meta ->
                            val baseName = meta.name.substringAfterLast('/')
                            val parentPath = meta.name.substringBeforeLast('/', "")
                            val isDuplicate = (nameCounts[baseName] ?: 0) > 1
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(baseName, color = OnBg, fontSize = 13.sp)
                                    if (isDuplicate && parentPath.isNotBlank()) {
                                        Text("در: $parentPath", color = Muted, fontSize = 11.sp)
                                    }
                                }
                                Text(formatSize(meta.sizeBytes), color = Muted, fontSize = 12.sp)
                            }
                        }
                        items(dataByPkg.entries.toList()) { entry ->
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.padding(horizontal = 4.dp).size(10.dp).clip(CircleShape)
                                        .background(Color(0xFFFF8A3D))
                                )
                                Text(
                                    "دیتای بازی ${entry.key} · ${faDigits(entry.value.size.toString())} فایل",
                                    color = Color(0xFFFF8A3D), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(formatSize(entry.value.sumOf { it.sizeBytes }), color = Muted, fontSize = 12.sp)
                            }
                        }
                    }
                    if (notEnoughSpace) {
                        Text(
                            "فضای خالی گوشی برای این فایل‌ها کافی نیست؛ کمی جا خالی کن و از فرستنده دوباره بخواه.",
                            color = Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    } else {
                        Text(
                            "هنوز چیزی دانلود نشده است. با قبول، دانلود شروع می‌شود و فایل فقط وقتی ذخیره می‌شود که درست‌رسیدنش تأیید شود.",
                            color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        transport.acceptOffer(po.endpointId, po.sessionId)
                        pendingOffer = null
                        phaseText = "در حال دریافت…"
                    },
                    enabled = !notEnoughSpace,
                    colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = Color(0xFF06231F)),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("قبول و دریافت", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    transport.rejectOffer(po.endpointId, po.sessionId)
                    pendingOffer = null
                    transferActive = false
                    status = "دریافت رد شد؛ چیزی دانلود نشد"
                }) { Text("رد کردن", color = Muted) }
            }
        )
    }

    /* ── مرورگر برنامه‌های نصب‌شده ─────────────────────────── */
    if (showAppsBrowser) {
        val filtered = if (appSearch.isBlank()) installedApps.toList()
        else {
            val q = Safety.normalizeDigits(appSearch.lowercase())
            installedApps.filter {
                Safety.normalizeDigits(it.label.lowercase()).contains(q) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showAppsBrowser = false },
            containerColor = Color(0xFF171E3D),
            title = { Text("ارسال یک برنامهٔ نصب‌شده", color = OnBg, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = appSearch,
                        onValueChange = { appSearch = it },
                        label = { Text("جست‌وجوی برنامه") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!hasAllFilesAccess) {
                        Text(
                            "نکته: با «دسترسی کامل فایل‌ها»، بازی‌های دارای دیتا (data و obb) با نشان نارنجی مشخص می‌شوند و می‌توانید دیتایشان را همراه برنامه بفرستید.",
                            color = Amber, fontSize = 11.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        TextButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(intent) }
                                    .onFailure { status = "بازکردن تنظیمات ناموفق: ${it.message}" }
                            }
                        ) { Text("دادن دسترسی کامل فایل‌ها", color = Teal, fontWeight = FontWeight.Bold) }
                    } else if (installedApps.any { it.dataBytes > 0 }) {
                        Text(
                            "● نارنجی یعنی برنامه دیتای بازی دارد؛ با لمسش می‌توانید دیتا را هم همراه برنامه بفرستید.",
                            color = Color(0xFFFF8A3D), fontSize = 11.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    if (appsLoading) {
                        Text("در حال خواندن برنامه‌ها…", color = Muted, modifier = Modifier.padding(top = 12.dp))
                    } else if (filtered.isEmpty()) {
                        Text("برنامه‌ای پیدا نشد.", color = Muted, modifier = Modifier.padding(top = 12.dp))
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier.heightIn(max = 440.dp).padding(top = 8.dp)
                        ) {
                            items(filtered) { app ->
                                Column(
                                    Modifier
                                        .padding(5.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(CardBg)
                                        .border(1.dp, CardStroke, RoundedCornerShape(16.dp))
                                        .clickable {
                                            appDetail = app
                                            appDetailWithData = false
                                            appDetailData = null
                                        }
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(Modifier.size(46.dp)) {
                                        if (app.icon != null) {
                                            Image(
                                                bitmap = app.icon.asImageBitmap(),
                                                contentDescription = app.label,
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                                            )
                                        } else {
                                            Box(
                                                Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(Purple.copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(app.label.take(1), color = Purple2, fontWeight = FontWeight.ExtraBold)
                                            }
                                        }
                                        if (app.dataBytes > 0) {
                                            Box(
                                                Modifier.size(14.dp).clip(CircleShape)
                                                    .background(Color(0xFFFF8A3D))
                                                    .align(Alignment.TopEnd)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.size(7.dp))
                                    Text(
                                        app.label, color = OnBg,
                                        fontWeight = FontWeight.Bold, fontSize = 10.sp,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        when {
                                            app.isSplit -> "چندبخشی"
                                            app.dataBytes > 0 -> "دیتا دارد · ${formatSize(app.dataBytes)}"
                                            app.isSystem -> "${formatSize(app.sizeBytes)} · سیستمی"
                                            else -> formatSize(app.sizeBytes)
                                        },
                                        color = if (!app.isSplit && app.dataBytes > 0) Color(0xFFFF8A3D) else Muted,
                                        fontSize = 9.sp, maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppsBrowser = false }) { Text("بستن", color = Muted) }
            },
            dismissButton = {}
        )
    }

    /* ── انتخاب آواتار آماده ─────────────────────────────────── */
    if (showAvatarPicker) {
        AvatarPickerDialog(
            onDismiss = { showAvatarPicker = false },
            onPick = { id ->
                avatarKind = "builtin:$id"
                prefs.edit().putString("avatarKind", avatarKind).apply()
                showAvatarPicker = false
                status = "آواتار انتخاب شد"
            }
        )
    }

    /* ── جزئیات برنامه: افزودن APK و دیتای بازی به سبد ─────── */
    appDetail?.let { app ->
        LaunchedEffect(app, hasAllFilesAccess) {
            val granted = Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()
            hasAllFilesAccess = granted
            appDetailData = if (granted) {
                withContext(Dispatchers.IO) { gameDataStats(app.packageName) }
            } else null
            if ((appDetailData?.first ?: 0L) > 0L) appDetailWithData = true
        }
        AlertDialog(
            onDismissRequest = { appDetail = null },
            containerColor = Color(0xFF171E3D),
            title = { Text(app.label, color = OnBg, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Text(
                        "${app.packageName}\nحجم برنامه: ${formatSize(app.sizeBytes)}" +
                            if (app.isSplit) "\nاین برنامه چندبخشی است؛ همهٔ بخش‌هایش با هم فرستاده می‌شوند و روی گوشی گیرنده یکجا نصب می‌شود." else "",
                        color = Muted, fontSize = 12.sp
                    )
                    if (hasAllFilesAccess) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = appDetailWithData,
                                onCheckedChange = { appDetailWithData = it },
                                enabled = (appDetailData?.first ?: 0L) > 0L
                            )
                            Text("دیتای بازی هم فرستاده شود (data و obb)", color = OnBg, modifier = Modifier.weight(1f))
                        }
                        Text(
                            when {
                                appDetailData == null -> "در حال محاسبهٔ دیتا…"
                                appDetailData!!.second == 0 -> "دیتایی روی حافظه پیدا نشد."
                                else -> "دیتای بازی شناسایی شد: ${formatSize(appDetailData!!.first)} در ${faDigits(appDetailData!!.second.toString())} فایل؛ با تیک بالا همراه برنامه فرستاده می‌شود."
                            },
                            color = Muted, fontSize = 11.sp
                        )
                    } else {
                        Text(
                            "برای ارسال دیتای بازی، «دسترسی کامل فایل‌ها» را بدهید؛ بعد برگردید و دیتا خودکار شناسایی می‌شود.",
                            color = Amber, fontSize = 11.sp,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                        TextButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(intent) }
                                    .onFailure { status = "بازکردن تنظیمات ناموفق: ${it.message}" }
                            }
                        ) { Text("دادن دسترسی کامل فایل‌ها", color = Teal, fontWeight = FontWeight.Bold) }
                    }
                }
            },
            confirmButton = {
                val showData = appDetailWithData && hasAllFilesAccess && (appDetailData?.first ?: 0L) > 0L
                val totalBytes = app.sizeBytes + if (showData) (appDetailData?.first ?: 0L) else 0L
                TextButton(
                    onClick = {
                        val target = app
                        appDetail = null
                        showAppsBrowser = false
                        addAppToBasket(target, showData)
                    }
                ) { Text("افزودن به سبد · ${formatSize(totalBytes)}", color = Teal, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { appDetail = null }) { Text("لغو", color = Muted) }
            }
        )
    }

    /* ── فایل ذخیره شد: باز کردن فایل/پوشه ──────────────────── */
    if (bundleReadyPkg.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { bundleReadyPkg = "" },
            containerColor = Color(0xFF171E3D),
            title = { Text("برنامه آمادهٔ نصب است", color = OnBg, fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    "«$bundleReadyPkg» به‌طور کامل دریافت شد و همهٔ بخش‌هایش کنار هم است. با دکمهٔ زیر یکجا نصبش کن.",
                    color = OnBg
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pkg = bundleReadyPkg
                        val base = bundleReadySrcBase
                        bundleReadyPkg = ""
                        installBundle(pkg, base)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = Color(0xFF06231F)),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("نصب برنامه", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { bundleReadyPkg = "" }) { Text("بعداً", color = Muted) }
            }
        )
    }

    savedInfo?.let { info ->
        AlertDialog(
            onDismissRequest = { savedInfo = null },
            containerColor = Color(0xFF171E3D),
            title = { Text("ذخیره شد", color = OnBg, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Text(
                        "${info.name.substringAfterLast('/')}\nDownloads/Rasana",
                        color = Muted
                    )
                    if (info.name.startsWith("game-data/")) {
                        Text(
                            if (hasAllFilesAccess) "این دیتای بازی است؛ بعد از اتمام دریافت خودکار به پوشهٔ بازی منتقل می‌شود. اگر نشد، دکمهٔ زیر را بزن." else "این دیتای بازی است و در پوشهٔ game-data ذخیره شد؛ برای انتقال به پوشهٔ بازی، دسترسی کامل فایل‌ها را بده.",
                            color = Amber, fontSize = 12.sp,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                        TextButton(
                            onClick = {
                                if (hasAllFilesAccess) {
                                    moveGameDataToAndroid(info.name, receivedTreeBase(receiveTree, "game-data"))
                                    savedInfo = null
                                } else {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    runCatching { context.startActivity(intent) }
                                        .onFailure { status = "بازکردن تنظیمات ناموفق: ${it.message}" }
                                }
                            }
                        ) {
                            Text(
                                if (hasAllFilesAccess) "انتقال خودکار به پوشهٔ بازی" else "دادن دسترسی کامل فایل‌ها",
                                color = Teal, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        val folderUri = Uri.parse(
                            "content://com.android.externalstorage.documents/document/primary%3ADownload%2FRasana"
                        )
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(folderUri, "vnd.android.document/directory")
                        }
                        runCatching { context.startActivity(intent) }
                            .onFailure { status = "بازکردن پوشه ناموفق بود؛ Downloads/Rasana را در فایل‌ها باز کن" }
                        savedInfo = null
                    }) { Text("باز کردن پوشه", color = Muted) }
                    Button(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(info.uri, info.mime.ifBlank { "application/octet-stream" })
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching { context.startActivity(intent) }
                                .onFailure { status = "بازکردن فایل ناموفق بود: ${it.message}" }
                            savedInfo = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = Color(0xFF06231F)),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text("باز کردن فایل", fontWeight = FontWeight.Bold) }
                }
            },
            dismissButton = {
                TextButton(onClick = { savedInfo = null }) { Text("بعداً", color = Muted) }
            }
        )
    }

    /* ── دیالوگ پیشنهاد دریافت ─────────────────────────── */
    signerReviews.firstOrNull()?.let { o ->
        val ext = o.meta.name.substringAfterLast('.', "").uppercase().ifBlank { "FILE" }
        // F3 (A-05): گارد با publishInFlight (عضو کلاس) — لمس دوباره/بستن حین انتشار نادیده گرفته می‌شود
        AlertDialog(
            onDismissRequest = {
                if (!publishInFlight.value) {
                    runCatching { o.staged.delete() }
                    signerReviews.removeAt(0)
                    if (signerReviews.isEmpty() && receivingDoneFiles >= receivingTotalFiles) {
                        transferActive = false
                        TransferService.stop(context)
                    }
                }
            },
            containerColor = Color(0xFF171E3D),
            title = { Text("درخواست دریافت فایل", color = OnBg, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(InnerBg)
                            .border(1.dp, CardStroke, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (ext == "APK") Amber.copy(alpha = 0.2f) else Purple.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(ext.take(4), color = if (ext == "APK") Amber else Color(0xFFB79CFF), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(o.meta.name, fontWeight = FontWeight.Bold, color = OnBg)
                            Text(formatSize(o.meta.sizeBytes), color = Muted, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (o.verified) Color(0xFF0F2F31) else Color(0xFF3A1626))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (o.verified) "✓" else "!",
                            color = if (o.verified) Teal else Danger,
                            fontWeight = FontWeight.ExtraBold, fontSize = 17.sp
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (o.verified) "درست‌رسیدن فایل تأیید شد" else "فایل ناقص رسید؛ ذخیره نمی‌شود",
                            color = if (o.verified) Teal else Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    if (o.signerFingerprint != null) {
                        Spacer(Modifier.height(12.dp))
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF2B2110))
                                .padding(12.dp)
                        ) {
                            Text("اثر انگشت امضای سازنده:", color = Amber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                o.signerFingerprint,
                                color = Amber, fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            if (o.packageName != null) {
                                Text("بسته: ${o.packageName}", color = Amber, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                            }
                            when (o.signerMatchesInstalled) {
                                true -> Text("امضا با نسخهٔ نصب‌شده یکی است.", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                                false -> Text(
                                    "هشدار: امضا با نسخهٔ نصب‌شده نمی‌خواند. نصب نکن مگر از منبع مطمئن.",
                                    color = Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp)
                                )
                                null -> Text("نسخهٔ نصب‌شده‌ای از این بسته نیست.", color = Amber, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (!o.verified) {
                            runCatching { o.staged.delete() }
                            signerReviews.removeAt(0)
                            status = "فایل به‌خاطر عدم تطابق هش ذخیره نشد"
                            return@Button
                        }
                        if (publishInFlight.value) return@Button // F3: لمس دوباره حین انتشار
                        publishInFlight.value = true
                        scope.launch(Dispatchers.IO) {
                            try {
                                val uri = receiveTree?.let {
                                    MediaStorePublisher.publishToTree(context, o.staged, it, o.meta.name, o.meta.mime)
                                } ?: MediaStorePublisher.publish(context, o.staged, o.meta.name, o.meta.mime)
                                o.staged.delete()
                                withContext(Dispatchers.Main) {
                                    signerReviews.removeAt(0)
                                    // ack ذخیره موفق (یافتهٔ ۱) + خروج از دفترچهٔ در انتظار ذخیره (یافتهٔ ۴)
                                    transport.ackFileSaved(o.endpointId, o.meta.id)
                                    transport.currentRecvSession(o.endpointId)?.let { sess ->
                                        StagingJournal.remove(appContext, sess, o.meta.id)
                                    }
                                    history.add(
                                        0,
                                        HistoryEntry(
                                            title = o.meta.name,
                                            subtitle = "دریافت شد · ${formatSize(o.meta.sizeBytes)}",
                                            outgoing = false, peerName = connectedName
                                        )
                                    )
                                    persistHistory()
                                    status = "ذخیره شد: Downloads/Rasana/${o.meta.name}"
                                    TransferService.stop(context)
                                    signerInstallWarning = if (o.signerMatchesInstalled == false)
                                        "هشدار: امضای این فایل با نسخهٔ نصب‌شده نمی‌خواند. فقط اگر از منبع مطمئن گرفتی نصب کن."
                                    else null
                                    if (o.meta.name.endsWith(".apk", ignoreCase = true) && apkPrompt) {
                                        installUri = uri
                                    } else {
                                        savedInfo = SavedInfo(uri, o.meta.name, o.meta.mime)
                                    }
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) {
                                    // P0: شکست انتشار ≠ حذف داده؛ قلم در صف می‌ماند تا «پذیرفتن و ذخیره» دوباره تلاش کند
                                    // ack منفی (یافتهٔ ۱): فرستنده منتظر نماند
                                    transport.ackFileFailed(o.endpointId, o.meta.id, "publish")
                                    status = "خطا در ذخیره: ${e.message} — برای تلاش مجدد «پذیرفتن و ذخیره» را بزن"
                                }
                            } finally {
                                publishInFlight.value = false // بدون withContext: حتی با لغو job هم قفل باز می‌شود
                            }
                        }
                    },
                    enabled = o.verified,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Teal,
                        contentColor = Color(0xFF06231F),
                        disabledContainerColor = Color(0xFF1D4A44),
                        disabledContentColor = Color(0xFF8A93B8)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("پذیرفتن و ذخیره", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (publishInFlight.value) return@TextButton // F3: لغو حین انتشار مجاز نیست
                    runCatching { o.staged.delete() }
                    // ack رد کاربر (یافتهٔ ۱): فرستنده بداند این قلم هرگز ذخیره نشد
                    transport.ackFileFailed(o.endpointId, o.meta.id, "reject")
                    // از دفترچهٔ در انتظار ذخیره هم خارج شد (یافتهٔ ۴)
                    transport.currentRecvSession(o.endpointId)?.let { sess ->
                        StagingJournal.remove(appContext, sess, o.meta.id)
                    }
                    signerReviews.removeAt(0)
                    if (signerReviews.isEmpty() && receivingDoneFiles >= receivingTotalFiles) {
                        transferActive = false
                        TransferService.stop(context)
                    }
                    status = "دریافت رد شد"
                }) { Text("رد کردن", color = Muted) }
            }
        )
    }

    /* ── پیشنهاد نصب APK ذخیره‌شده ──────────────────────── */
    installUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { installUri = null },
            containerColor = Color(0xFF171E3D),
            title = { Text("برنامه ذخیره شد", color = OnBg, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column {
                    Text("برنامهٔ دریافتی ذخیره شده است. امضای سازنده را قبل از نصب بررسی کن.", color = Muted)
                    signerInstallWarning?.let { w ->
                        Text(w, color = Danger, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching { context.startActivity(intent) }
                            .onFailure { status = "بازکردن نصاب ناموفق: ${it.message}" }
                        installUri = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = Color(0xFF06231F)),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("نصب", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { installUri = null }) { Text("بعداً", color = Muted) }
            }
        )
    }
}

@Composable
private fun CodeBox(label: String, digitsFa: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(InnerBg)
            .border(1.dp, CardStroke, RoundedCornerShape(18.dp))
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            digitsFa, color = Color(0xFFC9BFFF), fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp, fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun NavItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .then(if (selected) Modifier.background(PurpleBrush) else Modifier)
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) Color.White else Muted, modifier = Modifier.size(22.dp))
        Text(label, color = if (selected) Color.White else Muted, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun TransferProgressCard(
    title: String,
    detail: String,
    percent: Int,
    speedText: String,
    etaText: String,
    bytesText: String,
    onCancel: () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(CardBg)
            .border(1.dp, CardStroke, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontWeight = FontWeight.ExtraBold, color = OnBg, modifier = Modifier.weight(1f))
            Text("${faDigits(percent.toString())}٪", color = Purple2, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        }
        if (detail.isNotBlank()) {
            Text(detail, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { percent / 100f },
            modifier = Modifier.fillMaxWidth(),
            color = Purple,
            trackColor = InnerBg
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(bytesText, color = Muted, fontSize = 11.sp, modifier = Modifier.weight(1f))
            if (speedText.isNotBlank()) Text(speedText, color = Muted, fontSize = 11.sp)
            if (etaText.isNotBlank()) Text(" · $etaText", color = Muted, fontSize = 11.sp)
        }
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            shape = RoundedCornerShape(14.dp)
        ) { Text("لغو انتقال", color = Danger) }
    }
}

@Composable
private fun OnboardingDialog(
    step: Int,
    onStepNext: () -> Unit,
    onFinish: () -> Unit,
    missingPerms: List<String>,
    allPerms: List<String>,
    isGranted: (String) -> Boolean,
    onAllow: (List<String>) -> Unit
) {
    AlertDialog(
        onDismissRequest = {
            onFinish()
        },
        containerColor = Color(0xFF171E3D),
        title = { Text(if (step == 0) "به رسانا خوش آمدی" else "فقط یک قدم تا شروع", color = OnBg, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column {
                if (step == 0) {
                    Text("رسانا فایل‌ها را مستقیم و بدون اینترنت، گوشی‌به‌گوشی می‌فرستد.", color = OnBg, modifier = Modifier.padding(bottom = 10.dp))
                    Text("۱) فایل‌ها را از دسته‌ها انتخاب کن: عکس، ویدیو، موسیقی، برنامه یا پوشه.", color = OnBg, modifier = Modifier.padding(bottom = 8.dp))
                    Text("۲) «ارسال به…» را بزن و گوشی گیرنده را از رادار انتخاب کن — یا با QR وصل شو.", color = OnBg, modifier = Modifier.padding(bottom = 8.dp))
                    Text("۳) گیرنده قبل از دانلود، فایل‌ها را می‌بیند و تأیید می‌کند. هیچ‌چیز بدون اجازه‌اش دانلود نمی‌شود.", color = OnBg, modifier = Modifier.padding(bottom = 8.dp))
                    Text("۴) بازیِ نصب‌شده را با دیتایش بفرست (مپ، اسکین و مود)؛ گیرنده خودش دیتا را سر جای بازی می‌گذارد.", color = OnBg, modifier = Modifier.padding(bottom = 8.dp))
                    Text("بدون حساب کاربری، بدون تبلیغ، بدون اینترنت.", color = Muted, fontSize = 12.sp)
                } else {
                    Text("برای پیدا کردن گوشی‌های نزدیک و اتصال امن، رسانا به چند اجازه نیاز دارد. همین‌جا با یک دکمه بده؛ لازم نیست دنبالشان در تنظیمات بگردی.", color = Muted, modifier = Modifier.padding(bottom = 10.dp))
                    allPerms.forEach { p ->
                        val granted = isGranted(p)
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(permLabelFor(p), color = OnBg, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            Text(if (granted) "داده شده" else "داده نشده", color = if (granted) Teal else Amber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (step == 0) {
                Button(
                    onClick = { onStepNext() },
                    colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("ادامه", fontWeight = FontWeight.Bold) }
            } else if (missingPerms.isEmpty()) {
                Button(
                    onClick = {
                        onFinish()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = Color(0xFF06231F)),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("شروع کنیم", fontWeight = FontWeight.Bold) }
            } else {
                Button(
                    onClick = {
                            
                        onAllow(missingPerms)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Purple, contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("اجازه می‌دهم", fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            if (step == 1) {
                TextButton(onClick = {
                    onFinish()
                }) { Text("بعداً", color = Muted) }
            }
        }
    )
}

private fun permLabelFor(p: String): String = when (p) {
    android.Manifest.permission.BLUETOOTH_SCAN,
    android.Manifest.permission.BLUETOOTH_ADVERTISE,
    android.Manifest.permission.BLUETOOTH_CONNECT -> "دستگاه‌های نزدیک (بلوتوث و وای‌فای)"
    android.Manifest.permission.NEARBY_WIFI_DEVICES -> "اتصال مستقیم وای‌فای"
    android.Manifest.permission.ACCESS_FINE_LOCATION -> "موقعیت (برای کشف گوشی‌های نزدیک)"
    android.Manifest.permission.POST_NOTIFICATIONS -> "اعلان پیشرفت انتقال"
    android.Manifest.permission.READ_MEDIA_AUDIO -> "خواندن موسیقی‌های گوشی"
    android.Manifest.permission.READ_EXTERNAL_STORAGE -> "خواندن موسیقی‌های گوشی"
    else -> "اجازهٔ سیستم"
}

@Composable
private fun MusicPage(
    musicLoading: Boolean,
    musicItems: List<MusicItem>,
    musicChecked: MutableList<Uri>,
    onSystemPick: () -> Unit,
    onAddChecked: () -> Unit
) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Text("موسیقی", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = OnBg)
        Text("آهنگ‌های این گوشی؛ روی هر آهنگ بزن تا به سبد اضافه یا حذف شود.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp, bottom = 8.dp))
        if (musicLoading) {
            Text("در حال خواندن موسیقی‌ها…", color = Muted, modifier = Modifier.padding(top = 12.dp))
        } else if (musicItems.isEmpty()) {
            Text("آهنگی فهرست نشد؛ شاید اجازه‌ی خواندن موسیقی داده نشده باشد، یا آهنگی روی این گوشی نباشد. از مرورگر فایل هم می‌توانی انتخاب کنی.", color = Muted, modifier = Modifier.padding(top = 12.dp))
            OutlinedButton(onClick = { onSystemPick() }, modifier = Modifier.padding(top = 12.dp)) { Text("انتخاب از مرورگر فایل") }
        } else {
            musicItems.forEach { m ->
                val checked = musicChecked.contains(m.uri)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (checked) Purple.copy(alpha = 0.16f) else CardBg)
                        .border(1.dp, if (checked) Purple.copy(alpha = 0.55f) else CardStroke, RoundedCornerShape(16.dp))
                        .clickable {
                            if (checked) musicChecked.remove(m.uri) else musicChecked.add(m.uri)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Teal.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                        Text("♪", color = Teal, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.title, fontWeight = FontWeight.Bold, color = OnBg, maxLines = 1)
                        Text("${m.artist} · ${formatDuration(m.durationMs)} · ${formatSize(m.size)}", color = Muted, fontSize = 11.sp, maxLines = 1)
                    }
                    if (checked) {
                        Icon(Icons.Filled.Check, contentDescription = "انتخاب شده", tint = Teal)
                    }
                }
            }
            GradientButton(
                text = "افزودن ${faDigits(musicChecked.size.toString())} آهنگ به سبد",
                brush = PurpleBrush,
                enabled = musicChecked.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
            ) {
                onAddChecked()
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun LogSection(
    diagLog: List<String>,
    onStatus: (String) -> Unit,
    onClear: () -> Unit
) {
    Text("لاگ رویدادها", fontWeight = FontWeight.Bold, color = OnBg, modifier = Modifier.padding(top = 22.dp))
    val logClipboard = LocalClipboardManager.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(CardBg)
            .border(1.dp, CardStroke, RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        if (diagLog.isEmpty()) {
            Text("هنوز رویدادی ثبت نشده است.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 10.dp))
        } else {
            LazyColumn(Modifier.heightIn(max = 180.dp).padding(top = 6.dp)) {
                items(diagLog) { line ->
                    Text(line, color = Muted, fontSize = 10.sp, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            TextButton(
                onClick = {
                    val all = if (diagLog.isEmpty()) "(خالی)" else diagLog.reversed().joinToString("\n")
                    logClipboard.setText(AnnotatedString(all))
                    onStatus("لاگ کپی شد")
                }
            ) { Text("کپی لاگ", color = Teal, fontWeight = FontWeight.Bold) }
            TextButton(onClick = {
                onClear()
                                            
            }) { Text("پاک‌کردن لاگ", color = Muted) }
        }
    }
}

@Composable
private fun AvatarPickerDialog(
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF171E3D),
        title = { Text("آواتار آماده", color = OnBg, fontWeight = FontWeight.ExtraBold) },
        text = {
            LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.heightIn(max = 320.dp)) {
                items(BuiltinAvatars) { b ->
                    Box(
                        Modifier.padding(6.dp).clip(CircleShape)
                            .clickable {
                                onPick(b.id)
                            }
                    ) { AvatarArt(b.id, Modifier.size(64.dp).clip(CircleShape)) }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = Muted) }
        }
    )
}

@Composable
private fun HistoryRow(
    h: HistoryEntry,
    peerKind: String,
    peerPhoto: Bitmap?,
    ownKind: String,
    ownPhoto: Bitmap?,
    ownLetter: String
) {
    val ctx = LocalContext.current
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.forLanguageTag("fa")) }
    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp, topEnd = 18.dp,
        bottomEnd = if (h.outgoing) 4.dp else 18.dp,
        bottomStart = if (h.outgoing) 18.dp else 4.dp
    )
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        if (!h.outgoing) {
            AvatarView(peerKind, peerPhoto, h.peerName.take(1).ifBlank { "؟" }, 38)
            Spacer(Modifier.size(8.dp))
        } else {
            Spacer(Modifier.weight(1f))
        }
        Column(
            Modifier
                .weight(1f, fill = false)
                .clip(bubbleShape)
                .background(if (h.outgoing) Purple.copy(alpha = 0.92f) else CardBg)
                .border(1.dp, if (h.outgoing) Purple.copy(alpha = 0.55f) else CardStroke, bubbleShape)
                .then(
                    if (h.savedUri != null) Modifier.clickable {
                        val uri = runCatching { Uri.parse(h.savedUri) }.getOrNull()
                        if (uri != null) {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, "application/octet-stream")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching { ctx.startActivity(intent) }
                        }
                    } else Modifier
                )
                .padding(horizontal = 13.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (h.outgoing) "فرستادی" else "گرفتی",
                    color = if (h.outgoing) Color.White.copy(alpha = 0.75f) else Muted,
                    fontSize = 10.sp, modifier = Modifier.weight(1f)
                )
                Text(
                    timeFmt.format(Date(h.timestamp)),
                    color = if (h.outgoing) Color.White.copy(alpha = 0.75f) else Muted,
                    fontSize = 10.sp
                )
            }
            Text(
                h.title,
                fontWeight = FontWeight.Bold,
                color = if (h.outgoing) Color.White else OnBg,
                fontSize = 13.sp,
                maxLines = 2,
                modifier = Modifier.padding(top = 3.dp)
            )
            Text(
                listOfNotNull(
                    h.peerName.ifBlank { null },
                    if (h.sizeBytes > 0) formatSize(h.sizeBytes) else null,
                    h.subtitle.takeIf { it.isNotBlank() }
                ).joinToString(" · "),
                color = if (h.outgoing) Color.White.copy(alpha = 0.85f) else Muted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        if (h.outgoing) {
            Spacer(Modifier.size(8.dp))
            AvatarView(ownKind, ownPhoto, ownLetter, 38)
        }
    }
}
