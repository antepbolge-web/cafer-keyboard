// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

/** Yapistirilan metni ogrenilecek cumlelere boler. Baglanti, e-posta ve rakamli parcalar atlanir. */
object StyleText {
    const val MAX_LENGTH = 30000
    private val SENTENCE_END = Regex("""[.!?…;:\n\r]+""")
    private val WORD = Regex("""^\p{L}[\p{L}\p{M}'’]*$""")
    /** Baglanti ve e-posta icindeki nokta cumleyi bolmesin diye once bunlar cikarilir; yerleri cumle sonu sayilir. */
    private val LINK = Regex("""\S*(://|@|www\.)\S*""")

    class Sentence(val words: List<String>, val startsCapitalized: Boolean) {
        val text get() = words.joinToString(" ")
    }

    fun sentences(text: String): List<Sentence> =
        text.take(MAX_LENGTH).replace(LINK, "\n").split(SENTENCE_END).mapNotNull { part ->
            val words = ArrayList<String>()
            for (raw in part.split(Regex("""\s+"""))) {
                val word = raw.trim('"', '\'', '“', '”', '‘', '’', '(', ')', '[', ']', ',', '«', '»', '-', '–', '—', '*')
                if (word.isEmpty()) continue
                if (!WORD.matches(word)) { if (words.size >= 2) break else { words.clear(); continue } }
                words.add(word)
            }
            if (words.size < 2) null
            else Sentence(words, words[0][0].isUpperCase() && words[0].drop(1).none { it.isUpperCase() })
        }

    fun wordCount(sentences: List<Sentence>) = sentences.sumOf { it.words.size }
}
