// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

/**
 * Tahoe (iOS/macOS 26 tarzi) acik tema renkleri. Zemin buzlu acik gri, tuslar beyaz,
 * islev tuslari gri-mavi, vurgu iOS mavisi. Okunaklilik icin zemin opak (bkz. tasarim: cam okunaksiz olmasin).
 */
object TahoeColors {
    const val ACCENT = 0xFF0A84FF.toInt()
    /** Beyaz ustunde yazi: Android "yuksek karsitlikli yazi" acikken orta tonlari soldurur, bu yuzden koyu. */
    const val LINK = 0xFF0B4FC4.toInt()
    const val DELETE = 0xFFB3261E.toInt()
    const val BACKGROUND = 0xFFE4E8EF.toInt()
    const val KEY = 0xFFFFFFFF.toInt()
    const val FUNCTIONAL_KEY = 0xFFC4CAD6.toInt()
    const val SPACE_BAR = 0xFFFFFFFF.toInt()
    const val KEY_TEXT = 0xFF111111.toInt()
    const val KEY_HINT_TEXT = 0xFF6E6E73.toInt()
}
