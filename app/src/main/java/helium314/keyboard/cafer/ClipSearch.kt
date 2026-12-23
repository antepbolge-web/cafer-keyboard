// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

/**
 * Pano gecmisinde arama (fikir: CleverKeys, GPL-3.0; kod bizim). Buyuk/kucuk harf ve Turkce harf farki
 * gozetilmez: "ornek" -> "Örnek". Icinde rakam olan kelime bosluksuz da aranir: "tr1234" -> "TR12 34".
 */
object ClipSearch {
    private const val MAX_LENGTH = 5000
    private const val FROM = "ıİIöÖüÜşŞğĞçÇâÂîÎûÛ"
    private const val TO = "iiioouussggccaaiiuu"

    /** Harf sayisi degismez, bulunan yer asil metinde de aynidir. */
    fun fold(text: String): String = String(CharArray(text.length) {
        val i = FROM.indexOf(text[it])
        if (i >= 0) TO[i] else text[it].lowercaseChar()
    })

    /** Butun kelimeler gecmiyorsa null; geciyorsa vurgulanacak yerler (bos aramada bos liste). */
    fun find(text: String, query: String): List<IntRange>? {
        val folded = fold(text.take(MAX_LENGTH))
        val words = fold(query).split(' ').filter { it.isNotEmpty() }
        return words.map { findWord(folded, it) ?: return null }
    }

    private fun findWord(folded: String, word: String): IntRange? {
        val at = folded.indexOf(word)
        if (at >= 0) return at until at + word.length
        if (word.none { it.isDigit() }) return null
        val kept = folded.indices.filter { !folded[it].isWhitespace() && folded[it] != '-' }
        val compactAt = String(CharArray(kept.size) { folded[kept[it]] }).indexOf(word.replace("-", "").ifEmpty { return null })
        if (compactAt < 0) return null
        return kept[compactAt]..kept[compactAt + word.replace("-", "").length - 1]
    }
}
