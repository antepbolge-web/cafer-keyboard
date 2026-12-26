// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class SettingGroupsTest {
    @Test fun splitsAtTitlesAndKeepsHiddenSettings() = assertEquals(
        listOf(null to listOf("a", null), 1 to listOf("b"), 2 to listOf<Any?>()),
        settingGroups(listOf("a", null, 1, "b", 2))
    )

    @Test fun emptyListHasNoGroup() = assertEquals(emptyList(), settingGroups(emptyList()))
}
