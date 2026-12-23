// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

/** Catallandigimiz HeliBoard 4.2; ondan onceki gecis adimlari bizim ayarlarda hic gerekmez. */
private const val HELIBOARD_BASE = 4200

/**
 * Bizim surum kodlarimiz 1'den basladigi icin HeliBoard'un "eski surumden gecis" adimlari her guncellemede
 * calisiyor, tus araligi gibi secilmis ayarlari eziyordu. HeliBoard yedeginden gelen gercek kodlar (1000+) aynen kalir.
 */
fun heliboardVersion(stored: Int) = if (stored in 1..999) HELIBOARD_BASE else stored
