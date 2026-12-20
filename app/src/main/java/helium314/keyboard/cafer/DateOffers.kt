// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import helium314.keyboard.latin.SuggestedWords
import helium314.keyboard.latin.SuggestedWords.SuggestedWordInfo
import helium314.keyboard.latin.dictionary.Dictionary
import java.util.Calendar

/** Sozle yazilan tarihin karsiligini oneri seridine ekler; dokununca ifadenin yerine tarih yazilir. */
object DateOffers {
    private val DATE = Regex("""\d{2}\.\d{2}\.\d{4}""")

    /** Yazilan kelime ve otomatik duzeltme yerinde kalir; tek kelimelik "yarın" icin ilk oneri de kalir. */
    @JvmStatic @JvmOverloads
    fun add(words: SuggestedWords, before: CharSequence?, today: Calendar = Calendar.getInstance()): SuggestedWords {
        if (words.isEmpty) return words
        val phrase = DatePhrase.find(before, today) ?: return words
        val list = ArrayList<SuggestedWordInfo>()
        for (i in 0 until words.size()) list.add(words.getInfo(i))
        val single = ' ' !in before!!.substring(before.length - phrase.length)
        val at = minOf(if (words.mWillAutoCorrect || single) 2 else 1, list.size)
        list.addAll(at, phrase.dates.map {
            SuggestedWordInfo(it, "", SuggestedWordInfo.MAX_SCORE, SuggestedWordInfo.KIND_HARDCODED,
                Dictionary.DICTIONARY_HARDCODED, SuggestedWordInfo.NOT_AN_INDEX, SuggestedWordInfo.NOT_A_CONFIDENCE)
        })
        return SuggestedWords(list, words.mRawSuggestions, words.mTypedWordInfo, words.mTypedWordValid, words.mWillAutoCorrect,
            words.mIsObsoleteSuggestions, words.mInputStyle, words.mSequenceNumber)
    }

    /** Dokunulan oneri tarihse imlecten once silinecek harf sayisi, degilse 0. */
    @JvmStatic @JvmOverloads
    fun lengthToReplace(info: SuggestedWordInfo, before: CharSequence?, today: Calendar = Calendar.getInstance()): Int {
        if (!info.isKindOf(SuggestedWordInfo.KIND_HARDCODED) || !DATE.matches(info.mWord)) return 0
        val phrase = DatePhrase.find(before, today) ?: return 0
        return if (info.mWord in phrase.dates) phrase.length else 0
    }
}
