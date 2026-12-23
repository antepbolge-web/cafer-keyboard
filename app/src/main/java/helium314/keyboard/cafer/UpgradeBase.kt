// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import helium314.keyboard.latin.common.Constants.Separators
import helium314.keyboard.latin.utils.ToolbarKey

/** Catallandigimiz HeliBoard 4.2; ondan onceki gecis adimlari bizim ayarlarda hic gerekmez. */
private const val HELIBOARD_BASE = 4200

/**
 * Bizim surum kodlarimiz 1'den basladigi icin HeliBoard'un "eski surumden gecis" adimlari her guncellemede
 * calisiyor, tus araligi gibi secilmis ayarlari eziyordu. HeliBoard yedeginden gelen gercek kodlar (1000+) aynen kalir.
 */
fun heliboardVersion(stored: Int) = if (stored in 1..999) HELIBOARD_BASE else stored

/** Pano araci bu surumde arac cubuguna eklendi (Cafer Bey, 23.12.2026). */
const val CLIPBOARD_KEY_VERSION = 24

/** Yalniz bu surume gecerken bir kez: pano araci kapaliysa acilir ve ⚡'in yanina gelir. Sonradan kapatilirsa kapali kalir. */
fun withClipboardKey(toolbar: String, storedVersion: Int): String {
    if (storedVersion !in 1 until CLIPBOARD_KEY_VERSION) return toolbar
    val on = ToolbarKey.CLIPBOARD.name + Separators.KV + true
    val keys = toolbar.split(Separators.ENTRY).toMutableList()
    if (on in keys) return toolbar
    keys.removeAll { it.startsWith(ToolbarKey.CLIPBOARD.name + Separators.KV) }
    keys.add(keys.indexOfFirst { it.startsWith(ToolbarKey.SHORTCUTS.name + Separators.KV) } + 1, on)
    return keys.joinToString(Separators.ENTRY)
}
