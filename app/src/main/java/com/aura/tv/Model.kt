package com.aura.tv

import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Color
import android.provider.Settings

/** Colours used across the launcher. Kept in one place so the look stays consistent. */
object Palette {
    val bg = 0xFF0A0B0E.toInt()
    val bgTop = 0xFF13161C.toInt()
    val surface = 0xFF171A21.toInt()
    val surfaceHi = 0xFF20242E.toInt()
    val text = 0xFFF4F6FA.toInt()
    val textSoft = 0xFFB4BCCC.toInt()
    val textDim = 0xFF8C95A8.toInt()
}

class Accent(val name: String, val color: Int)

val ACCENTS = listOf(
    Accent("Electric Blue", 0xFF2D7DFF.toInt()),
    Accent("Violet", 0xFF8B5CF6.toInt()),
    Accent("Emerald", 0xFF10B981.toInt()),
    Accent("Amber", 0xFFF59E0B.toInt()),
    Accent("Rose", 0xFFF43F5E.toInt())
)

class QuickAction(val label: String, val action: String)

val QUICK_ACTIONS = listOf(
    QuickAction("Settings", Settings.ACTION_SETTINGS),
    QuickAction("Wi-Fi", Settings.ACTION_WIFI_SETTINGS),
    QuickAction("Display", Settings.ACTION_DISPLAY_SETTINGS),
    QuickAction("Sound", Settings.ACTION_SOUND_SETTINGS),
    QuickAction("Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS),
    QuickAction("Apps", Settings.ACTION_APPLICATION_SETTINGS)
)

/** Apps we prefer to feature when the user has no usage history yet. */
val PREFERRED_FEATURED = listOf(
    "com.google.android.youtube.tv",
    "com.netflix.ninja",
    "com.amazon.amazonvideo.webapp",
    "com.disney.disneyplus"
)

/** One launchable app. Bitmaps are pre-scaled small so memory stays bounded. */
class AppEntry(
    val pkg: String,
    val label: String,
    val component: ComponentName,
    val banner: Bitmap?,
    val icon: Bitmap
)

fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha shl 24)

/** Mixes two colours; [t] is the weight of [from] (0..1). */
fun blend(from: Int, to: Int, t: Float): Int {
    val r = (Color.red(from) * t + Color.red(to) * (1f - t)).toInt()
    val g = (Color.green(from) * t + Color.green(to) * (1f - t)).toInt()
    val b = (Color.blue(from) * t + Color.blue(to) * (1f - t)).toInt()
    return Color.rgb(r, g, b)
}
