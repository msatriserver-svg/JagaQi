package com.satriaweb.umpan

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.TextView

/** Membuka kamera pertama selama tampil, lalu mencatat terang rata-rata gambarnya ke logcat (tag UMPAN). */
class UmpanActivity : Activity() {
    private lateinit var teks: TextView
    private val tangan = Handler(Looper.getMainLooper())
    private var kamera: CameraDevice? = null
    private var pembaca: ImageReader? = null
    private var bingkai = 0
    private var laporTerakhir = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        teks = TextView(this).apply { textSize = 28f; setPadding(48, 240, 48, 48) }
        setContentView(teks)
    }

    override fun onResume() {
        super.onResume()
        bukaKamera()
    }

    override fun onPause() {
        kamera?.close(); kamera = null
        pembaca?.close(); pembaca = null
        super.onPause()
    }

    private fun lapor(s: String) {
        Log.i("UMPAN", s)
        teks.text = "Umpan uji\n$s"
    }

    @SuppressLint("MissingPermission")
    private fun bukaKamera() {
        val cm = getSystemService(CameraManager::class.java)
        val id = runCatching { cm.cameraIdList.firstOrNull() }.getOrNull() ?: return lapor("GALAT tidak ada kamera")
        val pb = ImageReader.newInstance(640, 480, ImageFormat.YUV_420_888, 3).also { pembaca = it }
        pb.setOnImageAvailableListener({ r ->
            r.acquireLatestImage()?.use { g ->
                bingkai++
                val kini = System.currentTimeMillis()
                if (kini - laporTerakhir > 400) {
                    laporTerakhir = kini
                    val y = g.planes[0].buffer
                    var jumlah = 0L
                    var n = 0
                    var i = 0
                    while (i < y.limit()) { jumlah += y.get(i).toInt() and 0xff; n++; i += 97 }
                    lapor("terang=${if (n == 0) -1 else jumlah / n} bingkai=$bingkai")
                }
            }
        }, tangan)
        try {
            cm.openCamera(id, object : CameraDevice.StateCallback() {
                override fun onOpened(d: CameraDevice) { kamera = d; lapor("TERBUKA $id"); rekam(d, pb) }
                override fun onDisconnected(d: CameraDevice) { lapor("PUTUS"); d.close(); kamera = null }
                override fun onError(d: CameraDevice, e: Int) { lapor("GALAT $e"); d.close(); kamera = null }
            }, tangan)
        } catch (e: Exception) {
            lapor("GALAT ${e.javaClass.simpleName} ${e.message}")
        }
    }

    @Suppress("DEPRECATION")
    private fun rekam(d: CameraDevice, pb: ImageReader) {
        d.createCaptureSession(listOf(pb.surface), object : CameraCaptureSession.StateCallback() {
            override fun onConfigured(s: CameraCaptureSession) {
                runCatching {
                    val p = d.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply { addTarget(pb.surface) }
                    s.setRepeatingRequest(p.build(), null, tangan)
                }.onFailure { lapor("GALAT rekam ${it.message}") }
            }

            override fun onConfigureFailed(s: CameraCaptureSession) = lapor("GALAT sesi")
        }, tangan)
    }
}
