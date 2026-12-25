package com.satriaweb.jagaqi

import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val tembolokIkon = LruCache<String, ImageBitmap>(250)

@Composable
fun IkonApp(paket: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val gambar by produceState(tembolokIkon.get(paket), paket) {
        value = tembolokIkon.get(paket) ?: withContext(Dispatchers.IO) {
            runCatching {
                ctx.packageManager.getApplicationIcon(paket).toBitmap(120, 120).asImageBitmap()
            }.getOrNull()?.also { tembolokIkon.put(paket, it) }
        }
    }
    val g = gambar
    if (g != null) {
        Image(g, contentDescription = null, modifier = modifier)
    } else {
        Box(modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant))
    }
}

/** Waktu sekarang yang ikut berjalan, supaya "5 menit lalu" tidak basi. */
@Composable
fun waktuKini(): Long {
    val kini by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(15_000)
            value = System.currentTimeMillis()
        }
    }
    return kini
}

/** Sudut baris daftar: besar di ujung kelompok, kecil di tengah. */
fun bentukBaris(i: Int, jumlah: Int): RoundedCornerShape {
    val besar = 20.dp
    val kecil = 4.dp
    val atas = if (i == 0) besar else kecil
    val bawah = if (i == jumlah - 1) besar else kecil
    return RoundedCornerShape(atas, atas, bawah, bawah)
}

@Composable
fun JudulBagian(teks: String, modifier: Modifier = Modifier) {
    Text(
        teks,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
fun Lencana(teks: String, latar: Color, warna: Color, modifier: Modifier = Modifier) {
    Text(
        teks,
        style = MaterialTheme.typography.labelMedium,
        color = warna,
        modifier = modifier.clip(CircleShape).background(latar).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
