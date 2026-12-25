package com.satriaweb.jagaqi

import android.app.Application
import android.os.Build
import android.util.Log
import java.io.File
import java.util.Date

/** Menyimpan laporan crash ke berkas lokal; ditampilkan saat aplikasi dibuka lagi. */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val bawaan = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                File(filesDir, BERKAS_CRASH).writeText(
                    "JagaQi ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n" +
                        "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}\n" +
                        "${Date()}\nThread: ${t.name}\n\n" + Log.getStackTraceString(e)
                )
            }
            bawaan?.uncaughtException(t, e)
        }
    }

    companion object {
        const val BERKAS_CRASH = "crash.txt"
    }
}
