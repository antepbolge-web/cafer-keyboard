// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.Colors

/**
 * Keyboard (Cafer): pano suzgeci (CleverKeys'teki arama fikrinin sade hali). Yazi yazmadan,
 * hazir dugmelerle: Tumu, Sabit (📌), IBAN, Telefon, Baglanti.
 */
enum class ClipFilter(val label: String) {
    ALL("Tümü"), PINNED("📌"), IBAN("IBAN"), PHONE("Telefon"), LINK("Bağlantı");

    fun matches(text: String?, pinned: Boolean): Boolean = when (this) {
        ALL -> true
        PINNED -> pinned
        IBAN -> text != null && IBAN_RX.containsMatchIn(text)
        PHONE -> text != null && PHONE_RX.containsMatchIn(text)
        LINK -> text != null && LINK_RX.containsMatchIn(text)
    }

    companion object {
        // TR + 2 kontrol + 22 hane; arada bosluk olabilir
        private val IBAN_RX = Regex("""(?i)\bTR\s?\d{2}(?:\s?\d){22}\b""")
        // cep (05xx) ve sabit (0342 gibi), +90 olabilir; 10 hane, bosluk/tire/parantezli
        private val PHONE_RX = Regex("""(?<![\d])(?:\+?90[\s-]?|0)?\(?[2-5]\d{2}\)?[\s-]?\d{3}[\s-]?\d{2}[\s-]?\d{2}(?![\d])""")
        private val LINK_RX = Regex("""(?i)\bhttps?://|\bwww\.""")
    }
}

/** Pano seridine suzgec dugmelerini ekler; secilen dugme vurgu renginde. */
object ClipFilterChips {
    private val chips = mutableListOf<TextView>()
    private var search: TextView? = null
    var current = ClipFilter.ALL
        private set

    fun addTo(strip: ViewGroup, colors: Colors, onSearch: () -> Unit, onChange: (ClipFilter) -> Unit) {
        chips.clear()
        val ctx = strip.context
        val dp = ctx.resources.displayMetrics.density
        fun chip(label: String, onClick: () -> Unit) = TextView(ctx).apply {
            text = label
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setPadding((14 * dp).toInt(), 0, (14 * dp).toInt(), 0)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, (34 * dp).toInt())
                .apply { setMargins((3 * dp).toInt(), 0, (3 * dp).toInt(), 0); gravity = Gravity.CENTER_VERTICAL }
            setOnClickListener { onClick() }
        }
        search = chip("🔍", onSearch).apply {
            contentDescription = "Panoda ara"
            background = GradientDrawable().apply { cornerRadius = 17 * dp; setColor(colors.get(ColorType.KEY_BACKGROUND)) }
        }.also { strip.addView(it) }
        ClipFilter.entries.forEach { f ->
            val button = chip(f.label) { select(f, colors); onChange(f) }.apply { tag = f }
            chips.add(button)
            strip.addView(button)
        }
        select(ClipFilter.ALL, colors)
    }

    /** Seridin solunda kopyala/yapistir gibi araclar durur; acilista 🔍 en solda gorunsun. */
    @JvmStatic fun scrollToSearch(scroll: HorizontalScrollView) {
        search?.let { scroll.scrollTo((it.left - 3 * it.resources.displayMetrics.density).toInt(), 0) }
    }

    fun select(f: ClipFilter, colors: Colors) {
        current = f
        val dp = chips.firstOrNull()?.resources?.displayMetrics?.density ?: return
        chips.forEach { chip ->
            val on = chip.tag == f
            chip.background = GradientDrawable().apply {
                cornerRadius = 17 * dp
                setColor(colors.get(if (on) ColorType.ACTION_KEY_BACKGROUND else ColorType.KEY_BACKGROUND))
            }
            chip.setTextColor(colors.get(if (on) ColorType.ACTION_KEY_ICON else ColorType.KEY_TEXT))
        }
    }
}
