// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.widget.ImageButton
import android.widget.ImageView
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.Colors
import helium314.keyboard.latin.utils.ToolbarKey
import helium314.keyboard.latin.utils.dpToPx
import helium314.keyboard.latin.utils.isBrightColor

/** Arac cubugu simgeleri: 24 yerine 32 birim, sik kullanilan araclarin her biri kendi renginde. */
object ToolbarLook {
    private const val ICON_DP = 32
    private const val NUMPAD_ICON_DP = 38 // 1234 simgesinin kendi kenar boslugu var, ayni gorunsun

    /** Acik zemin rengi, koyu zemin rengi. Listede olmayan araclar tema renginde kalir. */
    val COLORS: Map<ToolbarKey, Pair<Int, Int>> = mapOf(
        ToolbarKey.SETTINGS to (0xFF5B6675.toInt() to 0xFFB4BECC.toInt()),
        ToolbarKey.NUMPAD to (0xFF0A6CFF.toInt() to 0xFF6CB0FF.toInt()),
        ToolbarKey.SHORTCUTS to (0xFFD97706.toInt() to 0xFFFFB547.toInt()),
        ToolbarKey.RED_PEN to (0xFFE11D2E.toInt() to 0xFFFF7A80.toInt()),
        ToolbarKey.WRITTEN_STYLE to (0xFF7C3AED.toInt() to 0xFFC4A5FF.toInt()),
        ToolbarKey.APP_RULES to (0xFF15803D.toInt() to 0xFF5FD38A.toInt()),
        ToolbarKey.STYLE_LEARN to (0xFF0E7490.toInt() to 0xFF5CCBE3.toInt()),
        ToolbarKey.VOICE to (0xFFC2185B.toInt() to 0xFFFF8AB8.toInt()),
        ToolbarKey.CLIPBOARD to (0xFF92400E.toInt() to 0xFFE0A97A.toInt()),
        ToolbarKey.PROMPTS to (0xFF4338CA.toInt() to 0xFFA5A8FF.toInt()),
    )

    fun apply(button: ImageButton, colors: Colors) {
        enlarge(button)
        tint(button, colors)
    }

    /** Simge, cubugun yuksekliginden kalan pay kadar iceriden cizilir; dar yerde kendiliginden kuculur. */
    fun enlarge(button: ImageButton) {
        val strip = button.resources.getDimensionPixelSize(R.dimen.config_suggestions_strip_height)
        val icon = (if (button.tag == ToolbarKey.NUMPAD) NUMPAD_ICON_DP else ICON_DP).dpToPx(button.resources)
        val space = ((strip - icon) / 2).coerceAtLeast(0)
        button.scaleType = ImageView.ScaleType.FIT_CENTER
        button.setPadding(0, space, 0, space)
    }

    fun tint(button: ImageButton, colors: Colors) {
        val (light, dark) = COLORS[button.tag as? ToolbarKey] ?: return
        button.drawable?.mutate()?.setTint(if (isBrightColor(colors.get(ColorType.MAIN_BACKGROUND))) light else dark)
    }
}
