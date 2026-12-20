// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.edit
import androidx.core.view.isVisible
import helium314.keyboard.event.Event
import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.Constants
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs

/**
 * Soran kalip paneli: oneri seridinin yerinde, tuslarin ustunde acilir. Acikken yazilan harfler uygulamaya degil
 * buradaki kutuya gider. Bitince [onDone] doldurulmus metni alir; kapatilirsa metne dokunulmaz.
 */
class ShortcutAskView(context: Context, private val strip: ViewGroup) : LinearLayout(context) {
    private val title = label(18f).apply { typeface = Typeface.DEFAULT_BOLD }
    private val template = label(14f).apply { setTextColor(0xFF5B6270.toInt()); maxLines = 2; ellipsize = TextUtils.TruncateAt.END }
    private val input = label(19f).apply {
        setTextColor(0xFF111111.toInt())
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.START // yazilan son harfler gorunsun
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), 0, dp(14), 0)
        background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setStroke(dp(2), ACCENT); setColor(0xFFFFFFFF.toInt()) }
    }
    private val next = pill("✓", true) { advance() }
    private val recent = LinearLayout(context).apply { orientation = HORIZONTAL }
    private val recentRow = HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false; addView(recent) }
    private var form: QuestionForm? = null
    private var source = ""
    private var name = ""
    private var onDone: ((String) -> Unit)? = null
    private var closedHeight = 0

    init {
        orientation = VERTICAL
        isClickable = true // alttaki oneri seridine dokunulmasin
        setPadding(dp(8), dp(4), dp(8), dp(6))
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(title, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(8) })
            addView(pill("✕", false) { close() }.apply { contentDescription = "Vazgeç" }, LayoutParams(dp(48), dp(32)))
        }, LayoutParams(LayoutParams.MATCH_PARENT, dp(36)))
        addView(LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply { cornerRadius = dp(16).toFloat(); setColor(0xFFFFFFFF.toInt()) }
            addView(template)
            addView(LinearLayout(context).apply {
                addView(input, LayoutParams(0, dp(42), 1f))
                addView(next.apply { contentDescription = "Tamam" }, LayoutParams(dp(56), dp(42)).apply { marginStart = dp(8) })
            }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
            addView(recentRow, LayoutParams(LayoutParams.MATCH_PARENT, dp(34)).apply { topMargin = dp(6) })
        }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })
    }

    fun open(shortcut: String, text: String, done: (String) -> Unit) {
        close()
        val questions = QuestionForm(text)
        if (questions.questions.isEmpty()) return done(text)
        form = questions
        source = text
        name = shortcut
        onDone = done
        val colors = Settings.getValues().mColors
        colors.setBackground(this, ColorType.STRIP_BACKGROUND)
        title.setTextColor(colors.get(ColorType.KEY_TEXT))
        active = this
        closedHeight = strip.layoutParams.height
        strip.addView(this, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        render()
    }

    fun close() {
        if (active === this) active = null
        if (form == null) return
        form = null
        onDone = null
        strip.removeView(this)
        setStripHeight(closedHeight)
    }

    private fun render() {
        val f = form ?: return
        title.text = "⚡ $name · ${f.index + 1}/${f.questions.size}"
        val mark = "{${f.question}}"
        val from = source.indexOf(mark)
        template.text = SpannableString(source.replace('\n', ' ')).apply {
            setSpan(StyleSpan(Typeface.BOLD), from, from + mark.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(ACCENT), from, from + mark.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        next.text = if (f.isLast) "✓" else "›"
        showInput()
        recent.removeAllViews()
        val answers = saved(f.question)
        answers.forEach { answer ->
            recent.addView(pill(answer, false) { f.replace(answer); advance() }.apply {
                textSize = 15f
                setPadding(dp(12), 0, dp(12), 0)
                maxWidth = dp(180); maxLines = 1; ellipsize = TextUtils.TruncateAt.END
                (background as GradientDrawable).setColor(0xFFE9EDF3.toInt())
            }, LayoutParams(LayoutParams.WRAP_CONTENT, dp(32)).apply { marginEnd = dp(6) })
        }
        recentRow.isVisible = answers.isNotEmpty()
        measure(MeasureSpec.makeMeasureSpec(resources.displayMetrics.widthPixels, MeasureSpec.AT_MOST), MeasureSpec.UNSPECIFIED)
        setStripHeight(measuredHeight)
    }

    private fun showInput() { input.text = (form?.answer ?: "") + "|" }

    private fun advance() {
        val f = form ?: return
        remember(f.question, f.answer.trim())
        if (!f.next()) return render()
        val done = onDone
        val text = f.text()
        close()
        done?.invoke(text)
    }

    private fun setStripHeight(height: Int) {
        strip.layoutParams = strip.layoutParams.apply { this.height = height }
    }

    /** Uygulamaya gitmemesi gereken tusu alir. Klavyenin kendi tuslari (⇧, 123) da burada biter, duzeni KeyboardSwitcher degistirir. */
    private fun take(event: Event): Boolean {
        val f = form ?: return false
        when {
            event.codePoint == Constants.CODE_ENTER -> advance()
            event.codePoint >= Constants.CODE_SPACE -> { f.append(String(Character.toChars(event.codePoint))); showInput() }
            event.keyCode == KeyCode.DELETE -> { f.delete(); showInput() }
            event.keyCode in LAYOUT_KEYS -> {}
            else -> { close(); return false }
        }
        return true
    }

    private fun saved(question: String) =
        context.prefs().getString(PREF_PREFIX + question, null)?.split('\n')?.filter { it.isNotEmpty() } ?: emptyList()

    /** Son dort cevap; gizli modda yazilmaz. */
    private fun remember(question: String, answer: String) {
        if (answer.isEmpty() || Settings.getValues().mIncognitoModeEnabled) return
        val list = (listOf(answer) + saved(question)).distinct().take(4)
        context.prefs().edit { putString(PREF_PREFIX + question, list.joinToString("\n")) }
    }

    private fun pill(sign: String, filled: Boolean, onClick: () -> Unit) = label(19f).apply {
        text = sign
        gravity = Gravity.CENTER
        setTextColor(if (filled) 0xFFFFFFFF.toInt() else 0xFF111111.toInt())
        background = GradientDrawable().apply { cornerRadius = dp(21).toFloat(); setColor(if (filled) ACCENT else 0xFFFFFFFF.toInt()) }
        setOnClickListener { onClick() }
    }

    private fun label(sp: Float) = TextView(context).apply { setTextSize(TypedValue.COMPLEX_UNIT_SP, sp) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    companion object {
        private const val ACCENT = 0xFF0A84FF.toInt()
        private const val PREF_PREFIX = "cafer_answers_"
        private val LAYOUT_KEYS = intArrayOf(KeyCode.SHIFT, KeyCode.CAPS_LOCK, KeyCode.SYMBOL, KeyCode.ALPHA, KeyCode.SYMBOL_ALPHA, KeyCode.NUMPAD)
        private var active: ShortcutAskView? = null

        @JvmStatic val isOpen get() = active != null
        @JvmStatic fun takes(event: Event) = active?.take(event) == true
        @JvmStatic fun takesText(text: String): Boolean {
            val view = active ?: return false
            view.form?.append(text)
            view.showInput()
            return true
        }
        @JvmStatic fun closeOpen() { active?.close() }
    }
}
