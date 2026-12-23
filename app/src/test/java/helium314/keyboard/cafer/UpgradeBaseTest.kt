// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import helium314.keyboard.latin.BuildConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UpgradeBaseTest {
    @Test fun ourVersionsSkipOldHeliboardSteps() {
        listOf(1, 20, 21, BuildConfig.VERSION_CODE).forEach { assertTrue(heliboardVersion(it) > 4005, "kod $it") }
    }
    @Test fun realHeliboardBackupStillUpgrades() = assertEquals(3901, heliboardVersion(3901))
    @Test fun clipboardKeyAddedOnceNextToShortcuts() {
        val old = "SETTINGS,true;SHORTCUTS,true;RED_PEN,true;CLIPBOARD,false"
            .replace(",", helium314.keyboard.latin.common.Constants.Separators.KV).replace(";", helium314.keyboard.latin.common.Constants.Separators.ENTRY)
        fun names(s: String) = s.split(helium314.keyboard.latin.common.Constants.Separators.ENTRY)
        val new = names(withClipboardKey(old, 23))
        assertEquals(listOf("SETTINGS", "SHORTCUTS", "CLIPBOARD", "RED_PEN"), new.map { it.substringBefore(helium314.keyboard.latin.common.Constants.Separators.KV) })
        assertTrue(new[2].endsWith("true"))
        assertEquals(old, withClipboardKey(old, 24)) // sonradan kapatan kapali bulur
        assertEquals(old, withClipboardKey(old, 0))
        assertEquals(old, withClipboardKey(old, 3901)) // HeliBoard yedegi
    }
    @Test fun freshInstallUnchanged() = assertEquals(0, heliboardVersion(0))
}
