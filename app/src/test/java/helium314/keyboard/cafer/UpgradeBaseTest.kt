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
    @Test fun freshInstallUnchanged() = assertEquals(0, heliboardVersion(0))
}
