package com.aura.tv

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView

/**
 * Builds the whole home screen in code (no XML layouts, no libraries).
 * All sizes are designed at 1920px width and scaled to the real screen, so the
 * layout looks the same on any TV density.
 */
class HomeUi(private val context: Context, private val listener: Listener) {

    interface Listener {
        fun onOpen(app: AppEntry)
        fun onMenu(app: AppEntry)
        fun onQuick(action: QuickAction)
        fun onAccent()
    }

    private val screenW = context.resources.displayMetrics.widthPixels
    private val scale = screenW / 1920f
    private val padX = px(88f)

    val root = FrameLayout(context)
    private val scroll = ScrollView(context)
    private val column = LinearLayout(context)
    private val focusTargets = LinkedHashMap<String, View>()
    private var accent: Accent = ACCENTS[0]

    init {
        scroll.isVerticalScrollBarEnabled = false
        scroll.isVerticalFadingEdgeEnabled = true
        scroll.setFadingEdgeLength(px(56f))
        scroll.overScrollMode = View.OVER_SCROLL_NEVER
        scroll.clipChildren = false
        scroll.clipToPadding = false

        column.orientation = LinearLayout.VERTICAL
        column.clipChildren = false
        column.setPadding(padX, px(40f), padX, px(100f))

        scroll.addView(column, ViewGroup.LayoutParams(MATCH, WRAP))
        root.addView(scroll, FrameLayout.LayoutParams(MATCH, MATCH))
        root.setBackgroundColor(Palette.bg)
    }

    private fun px(v: Float): Int = (v * scale + 0.5f).toInt()

    // ---------------------------------------------------------------- public API

    fun render(
        apps: List<AppEntry>,
        featured: AppEntry?,
        frequent: List<AppEntry>,
        accentIndex: Int,
        loaded: Boolean,
        focusKey: String?
    ) {
        accent = ACCENTS[accentIndex]
        root.background = background()
        column.removeAllViews()
        focusTargets.clear()

        column.addView(header(), LinearLayout.LayoutParams(MATCH, WRAP))

        val quickParams = LinearLayout.LayoutParams(MATCH, WRAP)
        quickParams.topMargin = px(34f)
        column.addView(quickRow(), quickParams)

        column.addView(sectionTitle("Featured"), titleParams())
        column.addView(hero(featured, loaded), LinearLayout.LayoutParams(MATCH, WRAP))

        if (frequent.isNotEmpty()) {
            column.addView(sectionTitle("Frequently used"), titleParams())
            addGrid(frequent, "freq")
        }
        if (apps.isNotEmpty()) {
            column.addView(sectionTitle("All apps"), titleParams())
            addGrid(apps, "all")
        }

        val wanted = if (focusKey != null) focusTargets[focusKey] else null
        val target = wanted ?: focusTargets["hero"] ?: focusTargets.values.firstOrNull()
        target?.requestFocus()
    }

    /** Frees every view and bitmap reference (used when memory is tight). */
    fun clear() {
        column.removeAllViews()
        focusTargets.clear()
    }

    /** Back / Home: jump to the top and focus the featured card. */
    fun goHome() {
        scroll.smoothScrollTo(0, 0)
        val target = focusTargets["hero"] ?: focusTargets.values.firstOrNull()
        target?.requestFocus()
    }

    // ---------------------------------------------------------------- sections

    private fun background(): Drawable {
        val base = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Palette.bgTop, Palette.bg)
        )
        val glow = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(withAlpha(accent.color, 0x30), 0x00000000)
        )
        glow.setGradientType(GradientDrawable.RADIAL_GRADIENT)
        glow.setGradientRadius(screenW * 0.65f)
        glow.setGradientCenter(0.92f, 0.0f)
        return LayerDrawable(arrayOf<Drawable>(base, glow))
    }

    private fun header(): View {
        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL

        val left = LinearLayout(context)
        left.orientation = LinearLayout.VERTICAL

        val timeRow = LinearLayout(context)
        timeRow.orientation = LinearLayout.HORIZONTAL
        timeRow.gravity = Gravity.BOTTOM

        val time = TextClock(context)
        time.format12Hour = "h:mm"
        time.format24Hour = "HH:mm"
        time.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(120f).toFloat())
        time.setTextColor(Palette.text)
        time.typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        time.includeFontPadding = false
        timeRow.addView(time)

        // AM/PM only shows in 12-hour mode (empty text in 24-hour mode).
        val ampm = TextClock(context)
        ampm.format12Hour = "a"
        ampm.format24Hour = ""
        ampm.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(34f).toFloat())
        ampm.setTextColor(Palette.textDim)
        ampm.setPadding(px(14f), 0, 0, px(16f))
        timeRow.addView(ampm)
        left.addView(timeRow)

        val date = TextClock(context)
        date.format12Hour = "EEEE, d MMMM"
        date.format24Hour = "EEEE, d MMMM"
        date.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(30f).toFloat())
        date.setTextColor(Palette.textSoft)
        date.setPadding(px(4f), px(6f), 0, 0)
        left.addView(date)

        val brand = LinearLayout(context)
        brand.orientation = LinearLayout.HORIZONTAL
        brand.gravity = Gravity.CENTER_VERTICAL
        val aura = label("AURA", 34f, Palette.text, true)
        aura.letterSpacing = 0.28f
        val tv = label("TV", 34f, accent.color, true)
        tv.letterSpacing = 0.28f
        tv.setPadding(px(12f), 0, 0, 0)
        brand.addView(aura)
        brand.addView(tv)

        row.addView(left)
        row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        row.addView(brand)
        return row
    }

    private fun quickRow(): View {
        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        row.clipChildren = false

        for (action in QUICK_ACTIONS) {
            row.addView(pill(action.label, "quick:" + action.label) { listener.onQuick(action) }, pillParams())
        }
        row.addView(pill("Accent: " + accent.name, "accent") { listener.onAccent() }, pillParams())
        return row
    }

    private fun hero(app: AppEntry?, loaded: Boolean): View {
        val height = px(202f)
        val mediaW = px(360f)

        val card = LinearLayout(context)
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = Gravity.CENTER_VERTICAL

        val bg = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(blend(accent.color, Palette.surface, 0.32f), Palette.surface)
        )
        bg.cornerRadius = px(28f).toFloat()
        card.background = bg
        card.clipToOutline = true

        val media = FrameLayout(context)
        if (app != null && app.banner != null) {
            val image = ImageView(context)
            image.setImageBitmap(app.banner)
            image.scaleType = ImageView.ScaleType.FIT_XY
            media.addView(image, FrameLayout.LayoutParams(MATCH, MATCH))
        } else if (app != null) {
            media.setBackgroundColor(Palette.surfaceHi)
            val image = ImageView(context)
            image.setImageBitmap(app.icon)
            image.scaleType = ImageView.ScaleType.FIT_CENTER
            media.addView(image, FrameLayout.LayoutParams(px(112f), px(112f), Gravity.CENTER))
        } else {
            media.setBackgroundColor(Palette.surfaceHi)
        }
        card.addView(media, LinearLayout.LayoutParams(mediaW, height))

        val textCol = LinearLayout(context)
        textCol.orientation = LinearLayout.VERTICAL
        textCol.setPadding(px(44f), 0, px(32f), 0)

        val tag = label("FEATURED", 20f, accent.color, true)
        tag.letterSpacing = 0.2f
        val name = label(
            when {
                app != null -> app.label
                loaded -> "No apps found"
                else -> "Loading apps..."
            },
            46f, Palette.text, true
        )
        name.setSingleLine(true)
        name.ellipsize = TextUtils.TruncateAt.END
        name.setPadding(0, px(8f), 0, px(8f))
        textCol.addView(tag)
        textCol.addView(name)
        if (app != null) {
            textCol.addView(label("Press OK to open  -  hold OK for options", 22f, Palette.textDim, false))
        }
        card.addView(textCol, LinearLayout.LayoutParams(0, WRAP, 1f))

        if (app != null) {
            card.isFocusable = true
            card.isClickable = true
            card.setDefaultFocusHighlightEnabled(false)
            card.tag = "hero"
            card.setOnClickListener { listener.onOpen(app) }
            card.setOnLongClickListener {
                listener.onMenu(app)
                true
            }
            card.setOnFocusChangeListener { v, hasFocus ->
                bg.setStroke(if (hasFocus) px(3f) else 0, accent.color)
                zoom(v, if (hasFocus) 1.02f else 1f)
            }
            focusTargets["hero"] = card
        }

        val wrapper = FrameLayout(context)
        wrapper.clipChildren = false
        wrapper.addView(card, FrameLayout.LayoutParams(MATCH, height))
        return wrapper
    }

    private fun addGrid(list: List<AppEntry>, section: String) {
        val cols = 6
        val gap = px(26f)
        val cardW = (screenW - 2 * padX - gap * (cols - 1)) / cols

        var i = 0
        while (i < list.size) {
            val row = LinearLayout(context)
            row.orientation = LinearLayout.HORIZONTAL
            row.clipChildren = false
            for (c in 0 until cols) {
                val index = i + c
                if (index >= list.size) break
                val app = list[index]
                val params = LinearLayout.LayoutParams(cardW, WRAP)
                if (c < cols - 1) params.rightMargin = gap
                row.addView(appCard(app, cardW, section + ":" + app.pkg), params)
            }
            val rowParams = LinearLayout.LayoutParams(MATCH, WRAP)
            rowParams.bottomMargin = px(28f)
            column.addView(row, rowParams)
            i += cols
        }
    }

    // ---------------------------------------------------------------- widgets

    private fun appCard(app: AppEntry, cardW: Int, key: String): View {
        val tileH = cardW * 9 / 16

        val card = LinearLayout(context)
        card.orientation = LinearLayout.VERTICAL
        card.clipChildren = false
        card.isFocusable = true
        card.isClickable = true
        card.setDefaultFocusHighlightEnabled(false)
        card.tag = key

        val bg = GradientDrawable()
        bg.cornerRadius = px(20f).toFloat()
        bg.setColor(Palette.surface)

        val tile = FrameLayout(context)
        tile.background = bg
        tile.clipToOutline = true

        val image = ImageView(context)
        if (app.banner != null) {
            image.setImageBitmap(app.banner)
            image.scaleType = ImageView.ScaleType.FIT_XY
            tile.addView(image, FrameLayout.LayoutParams(MATCH, MATCH))
        } else {
            val iconSize = tileH * 55 / 100
            image.setImageBitmap(app.icon)
            image.scaleType = ImageView.ScaleType.FIT_CENTER
            tile.addView(image, FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER))
        }

        val name = label(app.label, 22f, Palette.textDim, false)
        name.setSingleLine(true)
        name.ellipsize = TextUtils.TruncateAt.END
        name.setPadding(px(6f), px(12f), px(6f), 0)

        card.addView(tile, LinearLayout.LayoutParams(cardW, tileH))
        card.addView(name, LinearLayout.LayoutParams(cardW, WRAP))

        card.setOnClickListener { listener.onOpen(app) }
        card.setOnLongClickListener {
            listener.onMenu(app)
            true
        }
        card.setOnFocusChangeListener { v, hasFocus ->
            bg.setStroke(if (hasFocus) px(3f) else 0, accent.color)
            name.setTextColor(if (hasFocus) Palette.text else Palette.textDim)
            zoom(v, if (hasFocus) 1.07f else 1f)
        }
        focusTargets[key] = card
        return card
    }

    private fun pill(text: String, key: String, onClick: () -> Unit): TextView {
        val view = label(text, 24f, Palette.textDim, false)
        view.gravity = Gravity.CENTER
        view.setPadding(px(30f), px(15f), px(30f), px(15f))
        view.isFocusable = true
        view.isClickable = true
        view.setDefaultFocusHighlightEnabled(false)
        view.tag = key

        val bg = GradientDrawable()
        bg.cornerRadius = px(100f).toFloat()
        bg.setColor(Palette.surface)
        view.background = bg

        view.setOnClickListener { onClick() }
        view.setOnFocusChangeListener { v, hasFocus ->
            bg.setColor(if (hasFocus) accent.color else Palette.surface)
            view.setTextColor(if (hasFocus) Color.WHITE else Palette.textDim)
            zoom(v, if (hasFocus) 1.06f else 1f)
        }
        focusTargets[key] = view
        return view
    }

    private fun pillParams(): LinearLayout.LayoutParams {
        val params = LinearLayout.LayoutParams(WRAP, WRAP)
        params.rightMargin = px(16f)
        return params
    }

    private fun sectionTitle(text: String): TextView {
        val view = label(text.uppercase(), 22f, Palette.textDim, true)
        view.letterSpacing = 0.18f
        return view
    }

    private fun titleParams(): LinearLayout.LayoutParams {
        val params = LinearLayout.LayoutParams(WRAP, WRAP)
        params.topMargin = px(40f)
        params.bottomMargin = px(16f)
        return params
    }

    private fun label(value: String, sizePx: Float, color: Int, medium: Boolean): TextView {
        val view = TextView(context)
        view.text = value
        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(sizePx).toFloat())
        view.setTextColor(color)
        if (medium) view.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        return view
    }

    /** One short, cheap scale animation for focus; nothing runs while idle. */
    private fun zoom(view: View, to: Float) {
        view.animate().scaleX(to).scaleY(to).setDuration(130).start()
    }

    companion object {
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}
