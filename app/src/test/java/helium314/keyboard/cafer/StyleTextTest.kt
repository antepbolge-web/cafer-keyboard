// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StyleTextTest {
    @Test fun splitsSentences() {
        val s = StyleText.sentences("Hayırlı cumalar olsun. Allah kabul etsin!\nSelam ve dua ile")
        assertEquals(listOf("Hayırlı cumalar olsun", "Allah kabul etsin", "Selam ve dua ile"), s.map { it.text })
        assertTrue(s[0].startsCapitalized)
    }

    @Test fun skipsLinksNumbersAndShortParts() {
        val s = StyleText.sentences("Bakınız https://ornek.com sayfası güzel. 2026 yılında 3 kez. Tamam. \"Merhaba\", dedi Ali.")
        assertEquals(listOf("sayfası güzel", "Merhaba dedi Ali"), s.map { it.text })
        assertEquals(5, StyleText.wordCount(s))
    }

    @Test fun capitalOnlyAtSentenceStartCounts() {
        assertEquals(false, StyleText.sentences("TBMM bugün toplandı").first().startsCapitalized)
        assertEquals(false, StyleText.sentences("yarın görüşürüz").first().startsCapitalized)
    }
}
