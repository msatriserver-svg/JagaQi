package com.satriaweb.jagaqi

import android.content.Context
import androidx.core.content.edit

class Setelan(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("setelan", Context.MODE_PRIVATE)

    var pantau: Boolean
        get() = p.getBoolean("pantau", false)
        set(v) = p.edit { putBoolean("pantau", v) }

    /** Aplikasi yang izin kameranya dicabut lewat "Cabut semua", supaya bisa dipulihkan. */
    var dicabut: Set<String>
        get() = p.getStringSet("dicabut", null)?.toSet().orEmpty()
        set(v) = p.edit { putStringSet("dicabut", v) }
}
