// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode
import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode.checkAndConvertCode
import helium314.keyboard.latin.utils.ToolbarKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PromptAndAppRulesTest {
    private val two = listOf(Prompt("A", "bir"), Prompt("B", "iki"))

    @Test fun promptsSurviveSaving() {
        val list = listOf(Prompt("Özetle", "5 madde \"tırnak\"\nsatır {Ne?}"))
        assertEquals(list, PromptStore.decode(PromptStore.encode(list)))
        assertEquals(emptyList(), PromptStore.decode("bozuk"))
        assertEquals(emptyList(), PromptStore.decode(null))
    }

    @Test fun editingKeepsPlaceAndNamesUnique() {
        assertEquals(listOf("A", "B", "C"), PromptStore.put(two, Prompt("C", "üç")).map { it.ad })
        assertEquals(listOf(Prompt("A2", "x"), two[1]), PromptStore.put(two, Prompt("A2", "x"), "A"))
        assertEquals(listOf(Prompt("B", "x")), PromptStore.put(two, Prompt("B", "x"), "A"))
        assertEquals(listOf(two[0], Prompt("B", "x")), PromptStore.put(two, Prompt("B", "x")))
    }

    @Test fun rulesPerApp() {
        val state = AppRules.decode(null)
        assertEquals(AppRules.Action.EMOJI, state.actionFor("com.whatsapp"))
        assertEquals(ToolbarKey.PROMPTS, state.actionFor("com.anthropic.claude")?.key)
        assertNull(state.actionFor("baska.uygulama"))
        assertNull(state.actionFor(null))
        assertNull(state.copy(acik = false).actionFor("com.whatsapp"))
        val changed = state.with(AppRules.Rule("com.whatsapp", "WhatsApp", AppRules.Action.WRITTEN.name)).without("com.google.android.gm")
        assertEquals(changed, AppRules.decode(AppRules.encode(changed)))
        assertEquals(AppRules.Action.WRITTEN, changed.actionFor("com.whatsapp"))
        assertEquals(state.kurallar.size - 1, changed.kurallar.size)
    }

    @Test fun actionsCycle() {
        assertEquals(AppRules.Action.WRITTEN, AppRules.Action.EMOJI.next())
        assertEquals(AppRules.Action.EMOJI, AppRules.Action.entries.last().next())
    }

    @Test fun keyCodes() {
        assertEquals(KeyCode.PROMPTS, KeyCode.PROMPTS.checkAndConvertCode())
        assertEquals(KeyCode.APP_RULES, KeyCode.APP_RULES.checkAndConvertCode())
    }
}
