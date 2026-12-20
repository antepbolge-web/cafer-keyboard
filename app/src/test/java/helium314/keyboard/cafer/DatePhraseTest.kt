// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import helium314.keyboard.latin.SuggestedWords
import helium314.keyboard.latin.SuggestedWords.SuggestedWordInfo
import java.util.Calendar
import java.util.GregorianCalendar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DatePhraseTest {
    private val sunday = GregorianCalendar(2026, Calendar.DECEMBER, 20)
    private val monday = GregorianCalendar(2026, Calendar.DECEMBER, 21)

    private fun dates(text: String, today: Calendar = sunday) = DatePhrase.find(text, today)?.dates

    @Test fun phrases() {
        assertEquals(listOf("21.12.2026"), dates("Toplantı yarın"))
        assertEquals(listOf("23.12.2026"), dates("3 gün sonra"))
        assertEquals(listOf("10.01.2027"), dates("üç hafta sonra"))
        assertEquals(listOf("15.12.2026"), dates("geçen salı"))
        assertEquals(listOf("31.12.2026"), dates("ay sonu"))
    }

    @Test fun ambiguousWeekShowsBoth() {
        assertEquals(listOf("22.12.2026", "29.12.2026"), dates("Görüşelim, haftaya salı"))
        assertEquals(listOf("29.12.2026"), dates("haftaya sali", monday))
    }

    @Test fun otherWordsAreLeftAlone() {
        for (t in listOf("salı", "düğün", "yarınki", "odun", "bu hafta", "ya")) assertNull(dates(t), t)
    }

    private fun info(word: String) = SuggestedWordInfo(word, "", 0, SuggestedWordInfo.KIND_TYPED, null, 0, 0)
    private fun strip(autoCorrect: Boolean, vararg words: String) =
        SuggestedWords(words.mapTo(ArrayList()) { info(it) }, null, info(words[0]), false, autoCorrect, false, 0, 0)
    private fun SuggestedWords.list() = (0 until size()).map { getWord(it) }

    @Test fun offerKeepsTypedWordAndCorrection() {
        val phrase = DateOffers.add(strip(false, "salı", "salıver"), "haftaya salı", sunday)
        assertEquals(listOf("salı", "22.12.2026", "29.12.2026", "salıver"), phrase.list())
        assertEquals(listOf("sali", "salı", "29.12.2026"), DateOffers.add(strip(true, "sali", "salı"), "haftaya sali", monday).list())
        assertEquals(listOf("yarın", "yarına", "21.12.2026"), DateOffers.add(strip(false, "yarın", "yarına"), "yarın", sunday).list())
        assertEquals(12, DateOffers.lengthToReplace(phrase.getInfo(1), "haftaya salı", sunday))
        assertEquals(0, DateOffers.lengthToReplace(phrase.getInfo(0), "haftaya salı", sunday))
        assertEquals(0, DateOffers.lengthToReplace(phrase.getInfo(1), "başka", sunday))
    }
}
