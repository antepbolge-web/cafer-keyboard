// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import helium314.keyboard.event.Event
import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode

/** Oneri seridinin yerinde acilip yazilan harfleri kendine alan panel (soran kalip, pano aramasi). */
interface TypingPanel {
    /** Tus panelde kaldiysa true; false ise uygulamaya gider. */
    fun take(event: Event): Boolean
    fun takeText(text: String)
    fun close()
}

/** Ayni anda tek panel acik olur; LatinIME ve KeyboardSwitcher yalniz buraya sorar. */
object TypingPanels {
    /** Klavyenin kendi duzen tuslari: panel acik kalir, duzeni KeyboardSwitcher degistirir. */
    val LAYOUT_KEYS = intArrayOf(KeyCode.SHIFT, KeyCode.CAPS_LOCK, KeyCode.SYMBOL, KeyCode.ALPHA, KeyCode.SYMBOL_ALPHA, KeyCode.NUMPAD)
    private var active: TypingPanel? = null

    @JvmStatic val isOpen get() = active != null

    fun opened(panel: TypingPanel) {
        if (active !== panel) active?.close()
        active = panel
    }

    fun closed(panel: TypingPanel) { if (active === panel) active = null }

    @JvmStatic fun takes(event: Event) = active?.take(event) == true

    @JvmStatic fun takesText(text: String): Boolean {
        val panel = active ?: return false
        panel.takeText(text)
        return true
    }

    @JvmStatic fun closeOpen() { active?.close() }
}
