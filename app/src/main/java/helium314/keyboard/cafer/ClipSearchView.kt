// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.Context
import android.content.res.Configuration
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
import android.widget.LinearLayout
import android.widget.TextView
import helium314.keyboard.event.Event
import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode
import helium314.keyboard.latin.ClipboardHistoryManager
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.Constants
import helium314.keyboard.latin.settings.Settings

/**
 * Pano aramasi: panodaki 🔍 harf tuslarina doner ve bu paneli tuslarin ustunde acar. Yazilanlar uygulamaya degil
 * arama kutusuna gider; bulunan metne dokununca o metin yazilir. Aranan sey hicbir yere kaydedilmez.
 */
class ClipSearchView(context: Context, private val strip: ViewGroup, private val onPick: (String) -> Unit) :
    LinearLayout(context), TypingPanel {
    private val input = label(19f).apply {
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.START // yazilan son harfler gorunsun
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(12), 0, dp(12), 0)
        background = GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setStroke(dp(2), TahoeColors.ACCENT); setColor(WHITE) }
    }
    private val rows = List(if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) 1 else 3) {
        label(17f).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(12), 0)
        }
    }
    private var clips: List<String>? = null
    private var results: List<String> = emptyList()
    private var query = ""
    private var closedHeight = 0

    init {
        orientation = VERTICAL
        isClickable = true // alttaki oneri seridine dokunulmasin
        setPadding(dp(8), dp(6), dp(8), dp(2))
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(input, LayoutParams(0, dp(42), 1f))
            addView(label(18f).apply {
                text = "✕"
                contentDescription = "Vazgeç"
                gravity = Gravity.CENTER
                background = GradientDrawable().apply { cornerRadius = dp(18).toFloat(); setColor(WHITE) }
                setOnClickListener { close() }
            }, LayoutParams(dp(46), dp(36)).apply { marginStart = dp(8) })
        }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        rows.forEach { addView(it, LayoutParams(LayoutParams.MATCH_PARENT, dp(ROW_DP)).apply { topMargin = dp(6) }) }
    }

    fun open(history: ClipboardHistoryManager) {
        close()
        clips = (0 until history.getHistorySize()).mapNotNull { history.getHistoryEntry(it) }
            .filter { it.filename == null }.mapNotNull { it.text?.takeIf(String::isNotBlank) }
        query = ""
        TypingPanels.opened(this)
        Settings.getValues().mColors.setBackground(this, ColorType.STRIP_BACKGROUND)
        closedHeight = strip.layoutParams.height
        strip.addView(this, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        // sonuc sayisi degisince klavye ziplamasin diye yukseklik sabit
        setStripHeight(paddingTop + paddingBottom + dp(42) + rows.size * dp(ROW_DP + 6))
        render()
    }

    override fun close() {
        TypingPanels.closed(this)
        if (clips == null) return
        clips = null
        results = emptyList()
        strip.removeView(this)
        setStripHeight(closedHeight)
    }

    private fun render() {
        val all = clips ?: return
        input.text = "🔍 $query|"
        val found = all.asSequence().mapNotNull { text -> ClipSearch.find(text, query)?.let { text to it } }.take(rows.size).toList()
        results = found.map { it.first }
        rows.forEachIndexed { i, row ->
            val hit = found.getOrNull(i)
            val message = if (i > 0 || hit != null) null else if (all.isEmpty()) "Panoda yazı yok" else "Bulunamadı"
            row.text = hit?.let { styled(it.first, it.second) } ?: message ?: ""
            row.setTextColor(if (message == null) INK else Settings.getValues().mColors.get(ColorType.KEY_TEXT))
            row.background = if (hit == null) null else GradientDrawable().apply { cornerRadius = dp(12).toFloat(); setColor(WHITE) }
            if (hit == null) { row.setOnClickListener(null); row.isClickable = false }
            else row.setOnClickListener { pick(hit.first) }
        }
    }

    /** Bulunan yer satirda gorunsun: uzaktaysa metnin basi "…" ile kisalir. */
    private fun styled(text: String, marks: List<IntRange>): CharSequence {
        val first = marks.minOfOrNull { it.first } ?: 0
        val start = if (first > 24) first - 10 else 0
        val lead = if (start > 0) "…" else ""
        return SpannableString(lead + text.substring(start).take(200).replace('\n', ' ')).apply {
            marks.forEach {
                val from = it.first - start + lead.length
                val to = it.last + 1 - start + lead.length
                if (from < 0 || to > length) return@forEach
                setSpan(StyleSpan(Typeface.BOLD), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(ForegroundColorSpan(TahoeColors.LINK), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    private fun pick(text: String) {
        close() // once kapan: metin arama kutusuna degil uygulamaya gitsin
        onPick(text)
    }

    override fun take(event: Event): Boolean {
        if (clips == null) return false
        when {
            event.codePoint == Constants.CODE_ENTER -> results.firstOrNull()?.takeIf { query.isNotBlank() }?.let { pick(it) }
            event.codePoint >= Constants.CODE_SPACE -> { query += String(Character.toChars(event.codePoint)); render() }
            event.keyCode == KeyCode.DELETE -> {
                if (query.isNotEmpty()) query = query.substring(0, query.offsetByCodePoints(query.length, -1))
                render()
            }
            event.keyCode in TypingPanels.LAYOUT_KEYS -> {}
            else -> { close(); return false }
        }
        return true
    }

    override fun takeText(text: String) { query += text; render() }

    private fun setStripHeight(height: Int) {
        strip.layoutParams = strip.layoutParams.apply { this.height = height }
    }

    private fun label(sp: Float) = TextView(context).apply { setTextSize(TypedValue.COMPLEX_UNIT_SP, sp); setTextColor(INK) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private companion object {
        const val ROW_DP = 40
        const val WHITE = 0xFFFFFFFF.toInt()
        const val INK = 0xFF111111.toInt()
    }
}
