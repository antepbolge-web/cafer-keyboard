// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import androidx.core.graphics.ColorUtils
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class ToolbarLookTest {
    @Test fun everyToolHasItsOwnColor() {
        assertEquals(ToolbarLook.COLORS.size, ToolbarLook.COLORS.values.map { it.first }.toSet().size)
        assertEquals(ToolbarLook.COLORS.size, ToolbarLook.COLORS.values.map { it.second }.toSet().size)
    }

    /** Android'in yuksek karsitlikli yazisi acikliga (L) bakar: 50'nin altindaki renk koyulasir, ustundeki solar. */
    @Test fun panelTextStaysDarkWithHighContrastText() = listOf(TahoeColors.LINK, TahoeColors.DELETE).forEach {
        val lab = DoubleArray(3)
        ColorUtils.colorToLAB(it, lab)
        assertTrue(lab[0] < 45, "L=${lab[0]}")
        assertTrue(ColorUtils.calculateContrast(it, 0xFFFFFFFF.toInt()) >= 4.5)
    }

    @Test fun iconsStandOutOnFamilyThemeAndDarkTheme() = ToolbarLook.COLORS.forEach { (key, c) ->
        assertTrue(ColorUtils.calculateContrast(c.first, TahoeColors.BACKGROUND) >= 2.5, "$key acik")
        assertTrue(ColorUtils.calculateContrast(c.second, CaferDesigns.find("cafer_macos_dark")!!.background) >= 4.5, "$key koyu")
    }
}
