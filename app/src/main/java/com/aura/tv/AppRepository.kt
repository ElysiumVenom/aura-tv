package com.aura.tv

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable

/** Discovers launchable apps. Runs on a worker thread; never touches views. */
class AppRepository(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    /** TV launcher entries first, then regular launcher entries; one entry per package. */
    private fun query(): List<ResolveInfo> {
        val seen = LinkedHashMap<String, ResolveInfo>()
        val categories = arrayOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
        for (category in categories) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
            for (info in pm.queryIntentActivities(intent, 0)) {
                val pkg = info.activityInfo.packageName
                if (pkg != context.packageName && !seen.containsKey(pkg)) {
                    seen[pkg] = info
                }
            }
        }
        return seen.values.toList()
    }

    /** Cheap signature of the installed-app set, used to skip needless reloads. */
    fun fingerprint(): Int =
        query().joinToString("|") { it.activityInfo.packageName }.hashCode()

    fun load(): List<AppEntry> {
        val result = ArrayList<AppEntry>()
        for (info in query()) {
            val ai = info.activityInfo
            val label = info.loadLabel(pm).toString()
            val icon = render(info.loadIcon(pm), ICON_PX, ICON_PX, false)
            val bannerDrawable: Drawable? = try {
                ai.loadBanner(pm)
            } catch (e: Exception) {
                null
            }
            val banner = bannerDrawable?.let { render(it, BANNER_W, BANNER_H, true) }
            result.add(
                AppEntry(ai.packageName, label, ComponentName(ai.packageName, ai.name), banner, icon)
            )
        }
        return result.sortedBy { it.label.lowercase() }
    }

    /** Draws a drawable into a small bitmap (optionally centre-cropped to fill). */
    private fun render(drawable: Drawable, w: Int, h: Int, crop: Boolean): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val iw = drawable.intrinsicWidth
        val ih = drawable.intrinsicHeight
        if (crop && iw > 0 && ih > 0) {
            val scale = maxOf(w.toFloat() / iw, h.toFloat() / ih)
            val dw = (iw * scale).toInt()
            val dh = (ih * scale).toInt()
            val left = (w - dw) / 2
            val top = (h - dh) / 2
            drawable.setBounds(left, top, left + dw, top + dh)
        } else {
            drawable.setBounds(0, 0, w, h)
        }
        drawable.draw(canvas)
        return bitmap
    }

    companion object {
        private const val ICON_PX = 112
        private const val BANNER_W = 320
        private const val BANNER_H = 180
    }
}
