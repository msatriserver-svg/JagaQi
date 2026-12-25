package com.satriaweb.jagaqi

import android.content.Context
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Id kamera yang sedang dibuka aplikasi mana pun. Android memberi tahu ini ke semua aplikasi
 * tanpa izin apa pun, tapi tidak menyebut siapa pemakainya (lihat [Pelacak]).
 */
fun kameraAktif(ctx: Context): Flow<Set<String>> = callbackFlow {
    val cm = ctx.getSystemService(CameraManager::class.java)
    // Hanya disentuh di main looper
    val aktif = sortedSetOf<String>()
    val pendengar = object : CameraManager.AvailabilityCallback() {
        override fun onCameraAvailable(cameraId: String) {
            aktif.remove(cameraId)
            trySend(aktif.toSet())
        }

        override fun onCameraUnavailable(cameraId: String) {
            aktif.add(cameraId)
            trySend(aktif.toSet())
        }
    }
    trySend(emptySet())
    runCatching { cm.registerAvailabilityCallback(pendengar, Handler(Looper.getMainLooper())) }
        .onFailure { Log.w("JagaQi", "Tidak bisa mengamati kamera", it) }
    awaitClose { runCatching { cm.unregisterAvailabilityCallback(pendengar) } }
}.distinctUntilChanged()
