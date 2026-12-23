// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.Context
import android.content.Intent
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
import helium314.keyboard.keyboard.KeyboardActionListener
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.settings.Settings

/**
 * Klavyenin uzerinde acilan kisayol listesi (⚡). Dokun = metni yaz, basili tut = duzenle, ✕ = sil.
 * "+ Ekle" ve "Toplu ekle" ShortcutEditActivity'yi acar.
 */
class ShortcutPanelView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private var listener: KeyboardActionListener? = null
    /** Panel kapanmak istediginde (yazi yazildi ya da ⌨) KeyboardSwitcher bunu cagirir. */
    var onClose: Runnable? = null
    /** {Kime?} gibi sorusu olan kalip: (kisayol, metin) sorulur, sonra yazilir. */
    var onAsk: ((String, String) -> Unit)? = null

    private val title = text(20f, bold = true)
    private val list = LinearLayout(context).apply { orientation = VERTICAL }
    private val ACCENT = 0xFF0A84FF.toInt()

    init {
        orientation = VERTICAL
        val pad = dp(12)
        setPadding(pad, dp(8), pad, dp(8))
        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(title, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            addView(pill("Toplu ekle", filled = false) { open(ShortcutEditActivity.MODE_BULK) })
            addView(pill("+ Ekle", filled = true) { open(ShortcutEditActivity.MODE_ADD) })
            addView(pill("⌨", filled = false) { onClose?.run() })
        }
        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(ScrollView(context).apply { addView(list) }, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
    }

    fun setKeyboardActionListener(l: KeyboardActionListener) { listener = l }

    fun show() {
        Settings.getValues().mColors.setBackground(this, ColorType.MAIN_BACKGROUND)
        reload()
        visibility = VISIBLE
    }

    override fun onWindowVisibilityChanged(v: Int) {
        super.onWindowVisibilityChanged(v)
        if (v == VISIBLE && visibility == VISIBLE) reload() // duzenleme ekranindan donunce
    }

    private fun reload() {
        val items = try { ShortcutStore.list(context) } catch (_: Exception) { emptyList() }
        title.text = "${items.size} kısayol"
        list.removeAllViews()
        if (items.isEmpty()) {
            list.addView(text(17f).apply { text = "Henüz kısayol yok. + Ekle ile başlayın."; setPadding(0, dp(16), 0, 0) })
            return
        }
        items.forEach { list.addView(row(it)) }
    }

    private fun row(s: Shortcut): View = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), dp(10), dp(8), dp(10))
        background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(0xD9FFFFFF.toInt()) }
        addView(text(17f, bold = true).apply { text = s.shortcut; setTextColor(TahoeColors.LINK); minWidth = dp(64) })
        addView(text(17f).apply {
            text = s.text.replace('\n', ' ')
            setTextColor(0xFF222222.toInt())
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
        }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        addView(text(20f).apply {
            text = "✕"; setTextColor(TahoeColors.DELETE); setPadding(dp(14), 0, dp(6), 0)
            contentDescription = "Sil"
            setOnClickListener { ShortcutStore.delete(context, s); reload() }
        })
        setOnClickListener {
            val filled = ShortcutExpander.fillVariables(s.text, java.util.Date())
            onClose?.run()
            val ask = onAsk
            if (ask != null && QuestionForm.hasQuestions(filled)) ask(s.shortcut, filled) else listener?.onTextInput(filled)
        }
        setOnLongClickListener { open(ShortcutEditActivity.MODE_EDIT, s); true }
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(7) }
    }

    private fun open(mode: String, s: Shortcut? = null) {
        val i = Intent(context, ShortcutEditActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(ShortcutEditActivity.EXTRA_MODE, mode)
        if (s != null) i.putExtra(ShortcutEditActivity.EXTRA_SHORTCUT, s.shortcut).putExtra(ShortcutEditActivity.EXTRA_TEXT, s.text)
        context.startActivity(i)
    }

    private fun pill(label: String, filled: Boolean, onClick: () -> Unit) = text(15f).apply {
        text = label
        setPadding(dp(12), dp(6), dp(12), dp(6))
        setTextColor(if (filled) 0xFFFFFFFF.toInt() else 0xFF111111.toInt())
        background = GradientDrawable().apply {
            cornerRadius = dp(16).toFloat()
            setColor(if (filled) ACCENT else 0x2E78787F)
        }
        setOnClickListener { onClick() }
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = dp(6) }
    }

    private fun text(sp: Float, bold: Boolean = false) = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(Settings.getValues().mColors.get(ColorType.KEY_TEXT))
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
