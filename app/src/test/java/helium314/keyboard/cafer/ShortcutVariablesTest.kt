// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import java.util.Calendar
import kotlin.test.Test
import kotlin.test.assertEquals

class ShortcutVariablesTest {
    // 05.03.2026 09:07
    private val now = Calendar.getInstance().apply { clear(); set(2026, Calendar.MARCH, 5, 9, 7) }.time

    @Test fun date() = assertEquals("05.03.2026", ShortcutExpander.fillVariables("%tarih%", now))
    @Test fun time() = assertEquals("09:07", ShortcutExpander.fillVariables("%saat%", now))
    @Test fun inSentence() = assertEquals(
        "Tutanak 05.03.2026 günü saat 09:07'de düzenlenmiştir.",
        ShortcutExpander.fillVariables("Tutanak %tarih% günü saat %saat%'de düzenlenmiştir.", now))
    @Test fun plainTextUnchanged() = assertEquals("Selamünaleyküm", ShortcutExpander.fillVariables("Selamünaleyküm", now))
    @Test fun clip() = assertEquals("Bak: https://ornek.com (05.03.2026)",
        ShortcutExpander.fillVariables("Bak: %pano% (%tarih%)", now) { "https://ornek.com" })
    @Test fun clipContentIsNotFilledAgain() = assertEquals("%tarih% %pano%", ShortcutExpander.fillVariables("%pano%", now) { "%tarih% %pano%" })
    @Test fun emptyClipLeavesNothing() = assertEquals("Bak: ", ShortcutExpander.fillVariables("Bak: %pano%", now))
    @Test fun clipIsReadOnlyWhenAsked() = assertEquals("05.03.2026", ShortcutExpander.fillVariables("%tarih%", now) { error("pano okunmamali") })
    @Test fun unknownVariableUnchanged() = assertEquals("%yil%", ShortcutExpander.fillVariables("%yil%", now))
}
