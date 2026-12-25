package com.satriaweb.jagaqi

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Warna keadaan kamera. Sengaja tidak ikut warna wallpaper: hijau selalu tertutup, merah selalu sedang dipakai. */
@Immutable
data class WarnaKeadaan(val latar: Color, val teks: Color, val tombol: Color, val teksTombol: Color)

@Immutable
data class WarnaKamera(val terbuka: WarnaKeadaan, val tertutup: WarnaKeadaan, val dipakai: WarnaKeadaan)

private val kameraTerang = WarnaKamera(
    terbuka = WarnaKeadaan(Color(0xFFC9EEF7), Color(0xFF001F26), Color(0xFF006879), Color.White),
    tertutup = WarnaKeadaan(Color(0xFFC9EFD0), Color(0xFF00210B), Color(0xFF1B6D37), Color.White),
    dipakai = WarnaKeadaan(Color(0xFFFFDAD6), Color(0xFF410002), Color(0xFFBA1A1A), Color.White),
)
private val kameraGelap = WarnaKamera(
    terbuka = WarnaKeadaan(Color(0xFF07404C), Color(0xFFC9EEF7), Color(0xFF54D7F2), Color(0xFF003640)),
    tertutup = WarnaKeadaan(Color(0xFF0F4423), Color(0xFFC9EFD0), Color(0xFF87D897), Color(0xFF00391A)),
    dipakai = WarnaKeadaan(Color(0xFF7A1410), Color(0xFFFFDAD6), Color(0xFFFFB4AB), Color(0xFF690005)),
)

val LocalWarnaKamera = staticCompositionLocalOf { kameraTerang }

private val terang = lightColorScheme(
    primary = Color(0xFF006879),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9EEF7),
    onPrimaryContainer = Color(0xFF001F26),
    secondary = Color(0xFF4B6269),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCEE7EF),
    onSecondaryContainer = Color(0xFF061F25),
    tertiary = Color(0xFF565D7E),
    error = Color(0xFFBA1A1A),
    background = Color(0xFFF3F8FA),
    onBackground = Color(0xFF171C1E),
    surface = Color(0xFFF3F8FA),
    onSurface = Color(0xFF171C1E),
    surfaceVariant = Color(0xFFDBE4E7),
    onSurfaceVariant = Color(0xFF3F484B),
    outline = Color(0xFF6F797B),
    outlineVariant = Color(0xFFBFC8CB),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFE9EFF1),
    surfaceContainerHigh = Color(0xFFE3E9EB),
    surfaceContainerHighest = Color(0xFFDEE3E6),
)
private val gelap = darkColorScheme(
    primary = Color(0xFF54D7F2),
    onPrimary = Color(0xFF003640),
    primaryContainer = Color(0xFF07404C),
    onPrimaryContainer = Color(0xFFC9EEF7),
    secondary = Color(0xFFB2CBD3),
    onSecondary = Color(0xFF1D343A),
    secondaryContainer = Color(0xFF334A51),
    onSecondaryContainer = Color(0xFFCEE7EF),
    tertiary = Color(0xFFBFC4EB),
    error = Color(0xFFFFB4AB),
    background = Color(0xFF0F1416),
    onBackground = Color(0xFFDEE3E6),
    surface = Color(0xFF0F1416),
    onSurface = Color(0xFFDEE3E6),
    surfaceVariant = Color(0xFF3F484B),
    onSurfaceVariant = Color(0xFFBFC8CB),
    outline = Color(0xFF899295),
    outlineVariant = Color(0xFF3F484B),
    surfaceContainerLowest = Color(0xFF0A0F11),
    surfaceContainerLow = Color(0xFF1B2022),
    surfaceContainer = Color(0xFF1B2022),
    surfaceContainerHigh = Color(0xFF252B2D),
    surfaceContainerHighest = Color(0xFF303638),
)

@Composable
fun Tema(isi: @Composable () -> Unit) {
    val malam = isSystemInDarkTheme()
    CompositionLocalProvider(LocalWarnaKamera provides if (malam) kameraGelap else kameraTerang) {
        MaterialTheme(colorScheme = if (malam) gelap else terang, content = isi)
    }
}
