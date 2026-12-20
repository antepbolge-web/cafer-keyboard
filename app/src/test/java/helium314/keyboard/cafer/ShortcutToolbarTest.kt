// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode
import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode.checkAndConvertCode
import helium314.keyboard.latin.common.Constants.Separators
import helium314.keyboard.latin.utils.ToolbarKey
import helium314.keyboard.keyboard.KeyboardElement
import helium314.keyboard.keyboard.KeyboardView
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.utils.defaultPinnedToolbarPref
import helium314.keyboard.latin.utils.defaultToolbarPref
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShortcutToolbarTest {
    @Test fun shortcutsPinnedFirstByDefault() {
        val entries = defaultPinnedToolbarPref.split(Separators.ENTRY)
        assertEquals(ToolbarKey.SHORTCUTS.name + Separators.KV + "true", entries.first())
        // ikincisi yazi dili (Aa): seritte yalniz acikken gorunur
        assertEquals(listOf(ToolbarKey.SHORTCUTS, ToolbarKey.WRITTEN_STYLE).map { it.name + Separators.KV + "true" },
            entries.filter { it.endsWith(Separators.KV + "true") })
        assertEquals(1, entries.count { it.startsWith(ToolbarKey.SHORTCUTS.name + Separators.KV) })
    }

    @Test fun shortcutsFirstInToolbarAndToolbarAutoShown() {
        val entries = defaultToolbarPref.split(Separators.ENTRY)
        assertEquals(ToolbarKey.SHORTCUTS.name + Separators.KV + "true", entries.first())
        assertEquals(1, entries.count { it.startsWith(ToolbarKey.SHORTCUTS.name + Separators.KV) })
        assertTrue(Defaults.PREF_AUTO_SHOW_TOOLBAR)
    }

    @Test fun numberLayoutTextIsSmaller() {
        assertEquals(0.8f, KeyboardView.NUMBER_LAYOUT_TEXT_SCALE)
        assertTrue(KeyboardElement.NUMPAD.isNumberLayout && KeyboardElement.PHONE.isNumberLayout)
        assertTrue(!KeyboardElement.ALPHABET.isNumberLayout)
    }

    @Test fun shortcutsCodeIsValid() {
        assertEquals(KeyCode.SHORTCUTS, KeyCode.SHORTCUTS.checkAndConvertCode())
    }
}
