// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import kotlin.test.Test
import kotlin.test.assertEquals

class BottomStripTest {
    @Test fun slimWhenStripHidden() = assertEquals(45, BottomStrip.slimPadding(135, false, 45))
    @Test fun nothingWhenStripStillVisible() = assertEquals(0, BottomStrip.slimPadding(135, true, 45))
    @Test fun nothingWithoutStrip() = assertEquals(0, BottomStrip.slimPadding(0, false, 45))
    @Test fun neverThickerThanStrip() = assertEquals(30, BottomStrip.slimPadding(30, false, 45))
}
