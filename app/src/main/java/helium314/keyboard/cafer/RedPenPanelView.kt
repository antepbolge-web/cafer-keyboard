// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.BackgroundColorSpan
import android.text.style.ClickableSpan
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.ExtractedText
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.InputTypeUtils
import java.util.concurrent.Executors

/** Kalemin baktigi metin ve kutudaki yeri. Secim varsa secim, yoksa kutudaki yazinin tamami. */
class CheckedText(val text: String, val start: Int, val end: Int, val startsSentence: Boolean) {
    /** Panel acikken metin degistiyse uzerine yazilmasin. */
    fun isStillThere(ic: InputConnection?): Boolean {
        val full = extract(ic) ?: return false
        val now = full.text ?: return false
        val from = start - full.startOffset
        val to = end - full.startOffset
        return from >= 0 && to <= now.length && now.substring(from, to) == text
    }

    companion object {
        const val MAX_LENGTH = 10000

        private fun extract(ic: InputConnection?): ExtractedText? =
            ic?.getExtractedText(ExtractedTextRequest().apply { hintMaxChars = Int.MAX_VALUE; hintMaxLines = Int.MAX_VALUE }, 0)

        fun read(ic: InputConnection?): CheckedText? {
            val full = extract(ic) ?: return null
            val text = full.text?.toString() ?: return null
            return of(text, full.startOffset, full.selectionStart, full.selectionEnd)
        }

        fun of(text: String, offset: Int, selectionStart: Int, selectionEnd: Int): CheckedText? {
            var from = minOf(selectionStart, selectionEnd)
            var to = maxOf(selectionStart, selectionEnd)
            if (from < 0 || from == to || to > text.length) { from = 0; to = text.length }
            if (text.substring(from, to).isBlank()) return null
            val before = text.substring(0, from).trimEnd()
            return CheckedText(text.substring(from, to), offset + from, offset + to,
                if (before.isEmpty()) offset == 0 else before.last() in ".!?…")
        }
    }
}

/** Parcalar ve kullanicinin her biri icin karari; ekrandan bagimsiz. */
class PenChoices(val pieces: List<RedPen.Piece>) {
    /** Kesin duzeltmeler acik, kararsizlar kapali baslar. */
    private val on = BooleanArray(pieces.size) { pieces[it].fixed != null && !pieces[it].doubt }

    fun isOn(i: Int) = on[i]
    fun toggle(i: Int) { if (pieces[i].fixed != null) on[i] = !on[i] }
    fun shown(i: Int): String = if (on[i]) pieces[i].fixed!! else pieces[i].original
    val count get() = on.count { it }
    val doubts get() = pieces.indices.count { pieces[it].doubt && !on[it] }
    val isClean get() = pieces.all { it.fixed == null }
    fun text() = pieces.indices.joinToString("") { shown(it) }
}

/**
 * Kirmizi Kalem (✎): secili metnin (secim yoksa kutunun) yazim hatalarini gosterir. ✓ basilmadan metin degismez.
 * Yesil: duzeltildi, dokununca eskisine doner. Sari: iki turlu de dogru olabilir, dokununca ayrilir.
 */
class RedPenPanelView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val title = label(18f).apply { typeface = Typeface.DEFAULT_BOLD }
    private val header = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(16), 0, dp(10), 0)
        isClickable = true // altindaki oneri seridine dokunulmasin
        addView(title, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        addView(button("⌨", "Klavyeye dön", false) { hide() }, LayoutParams(dp(48), dp(34)))
    }
    private val hint = label(13f).apply { setTextColor(0xFF5B6270.toInt()) }
    private val body = label(19f).apply {
        setTextColor(0xFF111111.toInt())
        setLineSpacing(0f, 1.2f)
        movementMethod = LinkMovementMethod.getInstance()
        highlightColor = 0
    }
    private val accept: TextView
    private val copy: TextView
    private var strip: ViewGroup? = null
    private var ime: LatinIME? = null
    private var source: CheckedText? = null
    private var choices: PenChoices? = null
    private var run = 0

    init {
        orientation = VERTICAL
        isClickable = true // alttaki tuslara dokunulmasin
        setPadding(dp(8), dp(4), dp(8), dp(8))
        val card = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply { cornerRadius = dp(16).toFloat(); setColor(0xFFFFFFFF.toInt()) }
            addView(hint)
            addView(ScrollView(context).apply { addView(body) }, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        }
        addView(card, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        copy = button("⧉", "Düzeltilmiş metni kopyala", false) { copyText() }
        accept = button("✓", "Metni değiştir", true) { apply() }
        addView(LinearLayout(context).apply {
            orientation = HORIZONTAL
            addView(button("✕", "Vazgeç", false) { hide() }, LayoutParams(0, dp(46), 1f))
            addView(copy, LayoutParams(0, dp(46), 1f).apply { marginStart = dp(8) })
            addView(accept, LayoutParams(0, dp(46), 2f).apply { marginStart = dp(8) })
        }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
    }

    fun setStrip(view: ViewGroup) { strip = view }

    fun show(latinIme: LatinIME) {
        val editor = latinIme.currentInputEditorInfo
        if (editor == null || InputTypeUtils.isPasswordInputType(editor.inputType)
            || InputTypeUtils.isVisiblePasswordInputType(editor.inputType)) return toast("Şifre kutusunda çalışmaz")
        val facilitator = latinIme.inputLogic.mDictionaryFacilitator
        if (facilitator.mainLocale.language != "tr") return toast("Türkçe klavyeye geçip yeniden deneyin")
        val text = CheckedText.read(latinIme.currentInputConnection) ?: return toast("Düzeltilecek metin yok")
        if (text.text.length > CheckedText.MAX_LENGTH) return toast("Metin çok uzun, bir bölümünü seçin")
        ime = latinIme
        source = text
        choices = null
        val colors = Settings.getValues().mColors
        colors.setBackground(this, ColorType.MAIN_BACKGROUND)
        colors.setBackground(header, ColorType.STRIP_BACKGROUND)
        title.setTextColor(colors.get(ColorType.KEY_TEXT))
        title.text = "✎ Bakılıyor…"
        hint.text = ""
        body.text = text.text
        enable(false)
        (header.parent as? ViewGroup)?.removeView(header)
        strip?.addView(header, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        visibility = VISIBLE
        val mine = ++run
        worker.execute {
            val pieces = try {
                RedPen.check(text.text, text.startsSentence) { if (KeptWords.contains(it)) 255 else facilitator.getWordFrequency(it) }
            } catch (_: Exception) { null }
            post {
                if (mine != run) return@post
                if (pieces == null) { hide(); toast("Metne bakılamadı"); return@post }
                choices = PenChoices(pieces)
                render()
            }
        }
    }

    fun hide() {
        run++
        visibility = GONE
        (header.parent as? ViewGroup)?.removeView(header)
        source = null
        choices = null
        body.text = ""
    }

    private fun render() {
        val c = choices ?: return
        title.text = if (c.isClean) "✎ Hata bulunmadı" else "✎ ${c.count} düzeltme"
        hint.text = when {
            c.isClean -> "Yazım hatası görünmüyor"
            c.doubts > 0 -> "Yeşil: eskisine dön · Sarı: emin değil, dokununca ayrılır"
            else -> "Yeşile dokunun: eskisine döner"
        }
        val s = SpannableStringBuilder()
        c.pieces.forEachIndexed { i, piece ->
            val from = s.length
            s.append(c.shown(i))
            if (piece.fixed == null) return@forEachIndexed
            val color = if (c.isOn(i)) GREEN else if (piece.doubt) YELLOW else GREY
            s.setSpan(BackgroundColorSpan(color), from, s.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            s.setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) { c.toggle(i); render() }
                override fun updateDrawState(ds: TextPaint) {}
            }, from, s.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        body.text = s
        enable(c.count > 0)
    }

    private fun enable(on: Boolean) {
        for (b in arrayOf(accept, copy)) { b.isEnabled = on; b.alpha = if (on) 1f else 0.4f }
    }

    private fun apply() {
        val c = choices ?: return
        val from = source ?: return
        val done = ime?.inputLogic?.replaceChecked(from, c.text()) == true
        hide()
        if (!done) toast("Metin bu arada değişti, yeniden deneyin")
    }

    private fun copyText() {
        val c = choices ?: return
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("metin", c.text()))
        hide()
    }

    private fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    private fun button(sign: String, description: String, filled: Boolean, onClick: () -> Unit) = label(20f).apply {
        text = sign
        contentDescription = description
        gravity = Gravity.CENTER
        setTextColor(if (filled) 0xFFFFFFFF.toInt() else 0xFF111111.toInt())
        background = GradientDrawable().apply { cornerRadius = dp(23).toFloat(); setColor(if (filled) 0xFF0A84FF.toInt() else 0xFFFFFFFF.toInt()) }
        setOnClickListener { onClick() }
    }

    private fun label(sp: Float) = TextView(context).apply { setTextSize(TypedValue.COMPLEX_UNIT_SP, sp) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private companion object {
        const val GREEN = 0xFFD0F2DA.toInt()
        const val YELLOW = 0xFFFFE9A8.toInt()
        const val GREY = 0xFFE5E7EB.toInt()
        val worker = Executors.newSingleThreadExecutor()
    }
}
