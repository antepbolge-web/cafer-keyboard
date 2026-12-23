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

    /** Kisayolun metninde ya da adinda arar; vurgu yalniz metindedir. */
    fun findShortcut(s: Shortcut, query: String): List<IntRange>? {
        val text = s.text.take(MAX_LENGTH - 100)
        return find(text + "\n" + s.shortcut, query)?.filter { it.last < text.length }
    }

    /** Eslesen kisayollar: once adi tam ayni, sonra adi oyle baslayan, sonra digerleri. */
    fun shortcuts(all: List<Shortcut>, query: String): List<Pair<Shortcut, List<IntRange>>> {
        val q = fold(query.trim())
        return all.mapNotNull { s -> findShortcut(s, query)?.let { s to it } }.sortedBy { (s, _) ->
            val name = fold(s.shortcut)
            if (q.isEmpty()) 0 else if (name == q) 0 else if (name.startsWith(q)) 1 else 2
        }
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
