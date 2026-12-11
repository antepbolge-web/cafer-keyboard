// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.SharedPreferences
import android.graphics.drawable.Drawable
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.common.DefaultColors
import helium314.keyboard.latin.settings.Settings

/**
 * Keyboard (Cafer): Ayarlar > Gorunum > Tasarim. Alti hazir tasarim; her biri renk + tus bicimi (stil, kenarlik).
 * Secim gunduz ve gece icin ayni yazilir: telefon gece modunda olsa da secilen tasarim kalir.
 */
object CaferDesigns {
    const val PREF_KEY = "cafer_design"
    const val DEFAULT = KeyboardTheme.THEME_TAHOE

    class Design(
        val id: String, val name: String, val style: String,
        val accent: Int, val background: Int, val key: Int, val functionalKey: Int,
        val keyText: Int, val hintText: Int,
    )

    val ALL = listOf(
        Design(KeyboardTheme.THEME_TAHOE, "Aile teması (Tahoe)", KeyboardTheme.STYLE_ROUNDED,
            TahoeColors.ACCENT, TahoeColors.BACKGROUND, TahoeColors.KEY, TahoeColors.FUNCTIONAL_KEY,
            TahoeColors.KEY_TEXT, TahoeColors.KEY_HINT_TEXT),
        Design("cafer_ios", "iOS", KeyboardTheme.STYLE_ROUNDED,
            0xFF007AFF.toInt(), 0xFFD1D3D9.toInt(), 0xFFFFFFFF.toInt(), 0xFFABB0BA.toInt(),
            0xFF000000.toInt(), 0xFF6E6E73.toInt()),
        Design("cafer_macos_light", "macOS (açık)", KeyboardTheme.STYLE_ROUNDED,
            0xFF007AFF.toInt(), 0xFFECECEC.toInt(), 0xFFFFFFFF.toInt(), 0xFFDCDCDC.toInt(),
            0xFF1D1D1F.toInt(), 0xFF6E6E73.toInt()),
        Design("cafer_macos_dark", "macOS (koyu)", KeyboardTheme.STYLE_ROUNDED,
            0xFF0A84FF.toInt(), 0xFF2B2B2D.toInt(), 0xFF4A4A4D.toInt(), 0xFF3A3A3C.toInt(),
            0xFFF5F5F7.toInt(), 0xFFD1D1D6.toInt()),
        Design("cafer_material", "Android Material", KeyboardTheme.STYLE_ROUNDED,
            0xFF0B57D0.toInt(), 0xFFEEF0F7.toInt(), 0xFFFFFFFF.toInt(), 0xFFD3E3FD.toInt(),
            0xFF1B1B1F.toInt(), 0xFF5F6368.toInt()),
        Design("cafer_win11", "Windows 11", KeyboardTheme.STYLE_MATERIAL,
            0xFF005FB8.toInt(), 0xFFF3F3F3.toInt(), 0xFFFBFBFB.toInt(), 0xFFE6E6E6.toInt(),
            0xFF1A1A1A.toInt(), 0xFF616161.toInt()),
    )
    val IDS = ALL.map { it.id }

    fun find(id: String) = ALL.firstOrNull { it.id == id }

    fun colors(id: String, themeStyle: String, hasBorders: Boolean, keyboardBackground: Drawable?): DefaultColors {
        val d = find(id) ?: ALL.first()
        return DefaultColors(themeStyle, hasBorders, d.accent, d.background, d.key, d.functionalKey,
            d.key, d.keyText, d.hintText, keyboardBackground = keyboardBackground)
    }

    /** Tasarimi uygula: gunduz ve gece rengi ayni, tus bicimi tasarimin, kenarlik acik. */
    fun apply(prefs: SharedPreferences, id: String) {
        val d = find(id) ?: return
        prefs.edit {
            putString(PREF_KEY, d.id)
            putString(Settings.PREF_THEME_COLORS, d.id)
            putString(Settings.PREF_THEME_COLORS_NIGHT, d.id)
            putString(Settings.PREF_THEME_STYLE, d.style)
            putBoolean(Settings.PREF_THEME_KEY_BORDERS, true)
            putBoolean(Settings.PREF_THEME_DAY_NIGHT, false)
        }
        KeyboardSwitcher.getInstance().setThemeNeedsReload()
    }
}
