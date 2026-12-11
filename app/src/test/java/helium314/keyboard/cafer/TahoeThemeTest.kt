// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.settings.Defaults
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TahoeThemeTest {
    @Test fun tahoeIsDefault() {
        assertEquals(KeyboardTheme.THEME_TAHOE, Defaults.PREF_THEME_COLORS)
        assertEquals(KeyboardTheme.STYLE_ROUNDED, Defaults.PREF_THEME_STYLE)
        assertTrue(Defaults.PREF_THEME_KEY_BORDERS)
    }

    @Test fun bigLetters() = assertEquals(1.2f, Defaults.PREF_FONT_SCALE)

    // WCAG kontrast orani; yazi hem tus hem zemin uzerinde okunakli olmali
    @Test fun tahoeFallbackContrast() {
        assertTrue(contrast(TahoeColors.KEY_TEXT, TahoeColors.KEY) >= 4.5)
        assertTrue(contrast(TahoeColors.KEY_TEXT, TahoeColors.FUNCTIONAL_KEY) >= 4.5)
        assertTrue(contrast(TahoeColors.KEY_TEXT, TahoeColors.BACKGROUND) >= 4.5)
        assertTrue(contrast(TahoeColors.KEY_HINT_TEXT, TahoeColors.KEY) >= 4.5)
    }

    // Tasarim listesi: 6 tasarim, kimlikler tekil, hepsi renk listesinde, hepsi okunakli
    @Test fun designsListed() {
        assertEquals(6, CaferDesigns.IDS.toSet().size)
        assertEquals(KeyboardTheme.THEME_TAHOE, CaferDesigns.DEFAULT)
        assertEquals("Windows 11", CaferDesigns.find("cafer_win11")?.name)
        assertEquals(false, Defaults.PREF_THEME_DAY_NIGHT)
    }

    @Test fun designsContrast() = CaferDesigns.ALL.forEach { d ->
        assertTrue(contrast(d.keyText, d.key) >= 4.5, d.id + " tus")
        assertTrue(contrast(d.keyText, d.functionalKey) >= 4.5, d.id + " islev tusu")
        assertTrue(contrast(d.keyText, d.background) >= 4.5, d.id + " zemin")
        assertTrue(contrast(d.hintText, d.key) >= 4.5, d.id + " ipucu")
    }

    private fun contrast(a: Int, b: Int): Double {
        val la = luminance(a); val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun luminance(c: Int): Double {
        fun ch(v: Int): Double { val s = v / 255.0; return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * ch((c shr 16) and 0xFF) + 0.7152 * ch((c shr 8) and 0xFF) + 0.0722 * ch(c and 0xFF)
    }
}
