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

    @Test fun iconsStandOutOnFamilyThemeAndDarkTheme() = ToolbarLook.COLORS.forEach { (key, c) ->
        assertTrue(ColorUtils.calculateContrast(c.first, TahoeColors.BACKGROUND) >= 2.5, "$key acik")
        assertTrue(ColorUtils.calculateContrast(c.second, CaferDesigns.find("cafer_macos_dark")!!.background) >= 4.5, "$key koyu")
    }
}
