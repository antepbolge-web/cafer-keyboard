// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.settings.Settings

/** Harflerin ustune acilan liste panelinin ortak govdesi: baslik satiri ve kaydirilan satirlar. */
abstract class CaferPanel(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    protected var ime: LatinIME? = null
        private set
    protected val header = LinearLayout(context).apply { orientation = HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    protected val list = LinearLayout(context).apply { orientation = VERTICAL }

    init {
        orientation = VERTICAL
        isClickable = true // alttaki tuslara dokunulmasin
        setPadding(dp(12), dp(8), dp(12), dp(8))
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(ScrollView(context).apply { addView(list) }, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
    }

    fun show(latinIme: LatinIME) {
        ime = latinIme
        Settings.getValues().mColors.setBackground(this, ColorType.MAIN_BACKGROUND)
        reload()
        visibility = VISIBLE
    }

    fun hide() { visibility = GONE }

    override fun onWindowVisibilityChanged(v: Int) {
        super.onWindowVisibilityChanged(v)
        if (v == VISIBLE && visibility == VISIBLE && ime != null) reload() // duzenleme ekranindan donunce
    }

    private fun reload() {
        header.removeAllViews()
        list.removeAllViews()
        build()
        header.addView(pill("⌨", false) { close() }.apply { contentDescription = "Klavyeye dön" })
    }

    protected fun rebuild() = reload()
    protected fun close() = KeyboardSwitcher.getInstance().hideShortcutPanel()

    /** [header] ve [list] bostur, doldurulur. */
    protected abstract fun build()

    protected fun title(value: String) =
        header.addView(text(19f, bold = true).apply { text = value; maxLines = 1; ellipsize = TextUtils.TruncateAt.END }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

    protected fun note(value: String) =
        list.addView(text(16f).apply { text = value; setPadding(dp(4), dp(12), dp(4), dp(4)) })

    /** Beyaz satir: kalin mavi ya da siyah ad, yaninda aciklama, sonda ✕. */
    protected fun row(name: String, detail: String, nameIsAccent: Boolean, onClick: () -> Unit, onLong: (() -> Unit)?, onDelete: () -> Unit) {
        val row = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(10), dp(8), dp(10))
            background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(0xD9FFFFFF.toInt()) }
            addView(text(17f, bold = nameIsAccent).apply {
                text = name; setTextColor(if (nameIsAccent) TahoeColors.LINK else INK); maxLines = 1; ellipsize = TextUtils.TruncateAt.END; maxWidth = dp(150)
            })
            addView(text(16f).apply {
                text = detail
                setTextColor(if (nameIsAccent) INK else TahoeColors.LINK)
                gravity = if (nameIsAccent) Gravity.START else Gravity.END
                maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(10) })
            addView(text(20f).apply {
                text = "✕"; setTextColor(TahoeColors.DELETE); setPadding(dp(14), 0, dp(6), 0)
                contentDescription = "Sil"
                setOnClickListener { onDelete() }
            })
            setOnClickListener { onClick() }
            if (onLong != null) setOnLongClickListener { onLong(); true }
        }
        list.addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(7) })
    }

    protected fun pill(label: String, filled: Boolean, onClick: () -> Unit): View = text(15f).apply {
        text = label
        maxLines = 1; ellipsize = TextUtils.TruncateAt.END; maxWidth = dp(190)
        setPadding(dp(12), dp(6), dp(12), dp(6))
        setTextColor(if (filled) 0xFFFFFFFF.toInt() else 0xFF111111.toInt())
        background = GradientDrawable().apply { cornerRadius = dp(16).toFloat(); setColor(if (filled) ACCENT else 0xD9FFFFFF.toInt()) }
        setOnClickListener { onClick() }
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = dp(6) }
    }

    private fun text(sp: Float, bold: Boolean = false) = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(Settings.getValues().mColors.get(ColorType.KEY_TEXT))
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    protected fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private companion object {
        const val ACCENT = 0xFF0A84FF.toInt()
        const val INK = 0xFF222222.toInt()
    }
}
