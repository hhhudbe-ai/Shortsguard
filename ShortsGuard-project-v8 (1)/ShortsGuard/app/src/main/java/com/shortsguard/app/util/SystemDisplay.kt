package com.shortsguard.app.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * Colour inversion is a system setting. Android only lets an app change it after the one-time
 * permission WRITE_SECURE_SETTINGS has been granted from a computer (see README). Without it
 * every call here quietly does nothing and the rest of sleep mode still works.
 */
object SystemDisplay {
    private const val KEY = "accessibility_display_inversion_enabled"

    fun canWrite(ctx: Context): Boolean =
        ctx.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun isInverted(ctx: Context): Boolean =
        try {
            Settings.Secure.getInt(ctx.contentResolver, KEY, 0) == 1
        } catch (_: Throwable) {
            false
        }

    fun setInverted(ctx: Context, on: Boolean): Boolean {
        if (!canWrite(ctx)) return false
        return try {
            Settings.Secure.putInt(ctx.contentResolver, KEY, if (on) 1 else 0)
        } catch (_: Throwable) {
            false
        }
    }
}
