package com.resano.rasana.pair

import android.content.Context
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.zxing.BinaryBitmap
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import java.util.concurrent.Executors

/**
 * اسکنر QR با Camera2 + رمزگشای ZXing (کاملاً آفلاین، بدون سرویس گوگل).
 * مجوز دوربین باید قبل از نمایش این نما داده شده باشد.
 */
@Composable
fun QrScannerView(onDecoded: (String) -> Unit) {
    val holder = remember { QrCameraHolder() }
    DisposableEffect(holder) {
        onDispose { holder.close() }
    }
    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        holder.start(ctx, surface, onDecoded)
                    }
                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit
                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        holder.close()
                        return true
                    }
                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

private class QrCameraHolder {
    private var thread: HandlerThread? = null
    private var device: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var reader: ImageReader? = null
    @Volatile private var handled = false

    fun start(context: Context, surfaceTexture: SurfaceTexture, onDecoded: (String) -> Unit) {
        if (handled) return
        val bgThread = HandlerThread("rasana-qr-scan").also { it.start() }
        thread = bgThread
        val bgHandler = Handler(bgThread.looper)
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = manager.cameraIdList.firstOrNull { id ->
            runCatching {
                manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_BACK
            }.getOrDefault(false)
        } ?: manager.cameraIdList.firstOrNull() ?: return

        val imageReader = ImageReader.newInstance(1280, 720, ImageFormat.YUV_420_888, 2)
        reader = imageReader
        val zxingReader = QRCodeReader()
        imageReader.setOnImageAvailableListener({ readerRef ->
            val image = runCatching { readerRef.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
            try {
                if (handled) return@setOnImageAvailableListener
                val plane = image.planes[0]
                val buffer = plane.buffer
                val width = image.width
                val height = image.height
                val rowStride = plane.rowStride
                val luminance = ByteArray(width * height)
                val rowBytes = buffer.duplicate()
                for (y in 0 until height) {
                    rowBytes.position(y * rowStride)
                    val chunk = ByteArray(minOf(width, rowStride))
                    rowBytes.get(chunk)
                    System.arraycopy(chunk, 0, luminance, y * width, minOf(width, chunk.size))
                }
                val source = PlanarYUVLuminanceSource(luminance, width, height, 0, 0, width, height, false)
                val bitmap = BinaryBitmap(HybridBinarizer(source))
                val result = runCatching { zxingReader.decode(bitmap) }.getOrNull()
                if (result != null && !handled) {
                    handled = true
                    Handler(Looper.getMainLooper()).post { onDecoded(result.text) }
                }
            } catch (_: Exception) {
                // فریم نامعتبر؛ فریم بعدی امتحان می‌شود
            } finally {
                image.close()
            }
        }, bgHandler)

        val stateCallback = object : CameraDevice.StateCallback() {
            override fun onOpened(camera: CameraDevice) {
                device = camera
                runCatching {
                    surfaceTexture.setDefaultBufferSize(1280, 720)
                    val previewSurface = Surface(surfaceTexture)
                    val request = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                        addTarget(previewSurface)
                        addTarget(imageReader.surface)
                        set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                    }.build()
                    val config = SessionConfiguration(
                        SessionConfiguration.SESSION_REGULAR,
                        listOf(OutputConfiguration(previewSurface), OutputConfiguration(imageReader.surface)),
                        Executors.newSingleThreadExecutor(),
                        object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(s: CameraCaptureSession) {
                                session = s
                                runCatching { s.setRepeatingRequest(request, null, bgHandler) }
                            }
                            override fun onConfigureFailed(s: CameraCaptureSession) = Unit
                        }
                    )
                    camera.createCaptureSession(config)
                }
            }
            override fun onDisconnected(camera: CameraDevice) {
                runCatching { camera.close() }
                if (device === camera) device = null
            }
            override fun onError(camera: CameraDevice, error: Int) {
                runCatching { camera.close() }
                if (device === camera) device = null
            }
        }
        runCatching { manager.openCamera(cameraId, stateCallback, bgHandler) }
    }

    fun close() {
        runCatching { session?.close() }
        runCatching { device?.close() }
        runCatching { reader?.close() }
        session = null; device = null; reader = null
        runCatching { thread?.quitSafely() }
        thread = null
    }
}
