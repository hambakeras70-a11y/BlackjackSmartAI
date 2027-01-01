package com.example.blackjacksmartai

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.Locale

class CardCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private lateinit var worker: HandlerThread
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private var lastText = ""
    private var busy = false

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) { stopSelf(); return START_NOT_STICKY }
        startForeground(41, notification())
        val code = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
        val data = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(EXTRA_DATA, Intent::class.java) else @Suppress("DEPRECATION") (intent.getParcelableExtra(EXTRA_DATA) as? Intent)
        if (code == 0 || data == null) { stopSelf(); return START_NOT_STICKY }
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = manager.getMediaProjection(code, data)
        worker = HandlerThread("card-screen-reader").apply { start() }
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION") (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        val w = metrics.widthPixels; val h = metrics.heightPixels; val density = metrics.densityDpi
        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        reader?.setOnImageAvailableListener({ source ->
            val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener
            if (busy) { image.close(); return@setOnImageAvailableListener }
            busy = true
            try {
                val plane = image.planes[0]
                val paddedWidth = plane.rowStride / plane.pixelStride
                val bitmap = Bitmap.createBitmap(paddedWidth, h, Bitmap.Config.ARGB_8888)
                bitmap.copyPixelsFromBuffer(plane.buffer)
                val cropped = Bitmap.createBitmap(bitmap, 0, 0, w, h)
                bitmap.recycle()
                image.close()
                recognizer.process(InputImage.fromBitmap(cropped, 0))
                    .addOnSuccessListener { result ->
                        val candidates = mutableListOf<Pair<String, Float>>()
                        val rankRegex = Regex("(?i)(?<![A-Z0-9])(10|[2-9]|A|J|Q|K)(?![A-Z0-9])")
                        result.textBlocks.forEach { block ->
                            block.lines.forEach { line ->
                                val y = (line.boundingBox?.centerY()?.toFloat() ?: 0f) / h
                                rankRegex.findAll(line.text.uppercase(Locale.US)).forEach { match ->
                                    candidates.add(match.value to y)
                                }
                            }
                        }
                        val dealer = candidates.filter { it.second < 0.48f }.map { it.first }.distinct().take(5)
                        val player = candidates.filter { it.second >= 0.48f }.map { it.first }.distinct().take(8)
                        val summary = if (dealer.isEmpty() && player.isEmpty()) {
                            "SCAN AKTIF\nBelum menemukan tulisan nilai kartu. Pastikan kartu terlihat jelas."
                        } else {
                            "SCAN AKTIF • KANDIDAT OCR\nDealer (area atas): ${dealer.joinToString().ifBlank { "?" }}\nPemain (area bawah): ${player.joinToString().ifBlank { "?" }}\nPeriksa posisi: deteksi berdasarkan letak tulisan, belum memahami semua desain meja."
                        }
                        if (summary != lastText) { lastText = summary; FloatingOverlayService.instance?.showScan(summary) }
                        cropped.recycle()
                    }
                    .addOnFailureListener { FloatingOverlayService.instance?.showScan("OCR gagal membaca layar. Coba lagi.") }
                    .addOnCompleteListener { busy = false }
            } catch (_: Exception) { image.close(); busy = false }
        }, Handler(worker.looper))
        display = projection?.createVirtualDisplay("BlackjackCardScan", w, h, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader?.surface, null, Handler(worker.looper))
        projection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { stopSelf() }
        }, Handler(worker.looper))
        return START_NOT_STICKY
    }

    private fun notification(): Notification {
        val channel = "blackjack_capture"
        if (Build.VERSION.SDK_INT >= 26) {
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(
                NotificationChannel(channel, "Blackjack screen reading", NotificationManager.IMPORTANCE_LOW))
        }
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channel) else Notification.Builder(this)
        return builder.setContentTitle("Blackjack Smart AI")
            .setContentText("Izin tangkap layar aktif untuk membaca kandidat kartu.")
            .setSmallIcon(android.R.drawable.ic_menu_view).build()
    }

    override fun onDestroy() {
        display?.release(); reader?.close(); projection?.stop()
        if (::worker.isInitialized) worker.quitSafely()
        recognizer.close()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "projection_data"
    }
}