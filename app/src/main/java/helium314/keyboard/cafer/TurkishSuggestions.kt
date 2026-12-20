// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.Context
import android.provider.UserDictionary.Words
import helium314.keyboard.latin.DictionaryFacilitator
import helium314.keyboard.latin.SuggestedWords
import helium314.keyboard.latin.SuggestedWords.SuggestedWordInfo
import helium314.keyboard.latin.WordComposer
import helium314.keyboard.latin.dictionary.Dictionary
import java.util.Collections

/** TurkishCorrector'un kararini HeliBoard'un oneri listesine uygular. */
object TurkishSuggestions {
    /**
     * Listeyi gerekirse degistirir ve otomatik duzeltme yapilip yapilmayacagini dondurur.
     * [capitalize]: sozcugu yazilanin buyuk harf bicimine getirir.
     */
    fun apply(
        facilitator: DictionaryFacilitator, composer: WordComposer, suggestions: ArrayList<SuggestedWordInfo>,
        correctionEnabled: Boolean, hasAutoCorrection: Boolean, capitalize: (String) -> String
    ): Boolean {
        val typed = composer.typedWord
        if (!correctionEnabled || !composer.isComposingWord || composer.isResumed || composer.hasDigits()
            || composer.isMostlyCaps && !composer.isAllUpperCase
            || composer.isCursorFrontOrMiddleOfComposingWord
            || facilitator.mainLocale.language != "tr") return hasAutoCorrection
        if (KeptWords.contains(typed)) return false
        val isName = typed.isNotEmpty() && typed[0].isUpperCase() && !composer.wasAutoCapitalized() && !composer.isAllUpperCase
        val result = TurkishCorrector.correct(typed, isName) { facilitator.getWordFrequency(it) }
        return when (result.action) {
            TurkishCorrector.Action.KEEP -> false
            TurkishCorrector.Action.REPLACE -> {
                val word = capitalize(result.word)
                if (word == typed) return false
                suggestions.removeAll { it.mWord == word }
                suggestions.add(0, SuggestedWordInfo(word, "", SuggestedWordInfo.MAX_SCORE,
                    SuggestedWordInfo.KIND_CORRECTION or SuggestedWordInfo.KIND_FLAG_APPROPRIATE_FOR_AUTO_CORRECTION,
                    Dictionary.DICTIONARY_HARDCODED, SuggestedWordInfo.NOT_AN_INDEX, SuggestedWordInfo.NOT_A_CONFIDENCE))
                true
            }
            else -> hasAutoCorrection
        }
    }
}

/**
 * "Bir daha duzeltme" denen kelimeler. Kalici yeri Android kisisel sozlugu (ayarlardaki "Kisisel sozluk"ten silinir);
 * sozluk yeniden yuklenene kadar bellekteki kume kullanilir.
 */
object KeptWords {
    private const val MARK = "🔒 "
    private const val FREQUENCY = 250
    private val recent: MutableSet<String> = Collections.synchronizedSet(HashSet())

    private fun key(word: String) = word.lowercase(TurkishCorrector.TR)

    @JvmStatic fun contains(word: String) = key(word) in recent

    @JvmStatic fun canOffer(word: String?) = word != null && word.length in 2..40 && word.all { it.isLetter() } && !contains(word)

    /** Duzeltme geri alininca seridin ortasina (yazilan kelimeden hemen sonra) kilit onerisini ekler. */
    @JvmStatic fun withOffer(words: SuggestedWords, word: String): SuggestedWords {
        val list = ArrayList<SuggestedWordInfo>()
        for (i in 0 until words.size()) list.add(words.getInfo(i))
        list.add(minOf(1, list.size), offer(word))
        return SuggestedWords(list, words.mRawSuggestions, words.mTypedWordInfo, words.mTypedWordValid, false,
            words.mIsObsoleteSuggestions, words.mInputStyle, words.mSequenceNumber)
    }

    @JvmStatic fun offer(word: String) =
        SuggestedWordInfo(MARK + word, "", SuggestedWordInfo.MAX_SCORE, SuggestedWordInfo.KIND_HARDCODED,
            Dictionary.DICTIONARY_HARDCODED, SuggestedWordInfo.NOT_AN_INDEX, SuggestedWordInfo.NOT_A_CONFIDENCE)

    /** Dokunulan oneri bir kilit onerisiyse kelimesi, degilse null. */
    @JvmStatic fun offeredWord(info: SuggestedWordInfo): String? =
        if (info.isKindOf(SuggestedWordInfo.KIND_HARDCODED) && info.mWord.startsWith(MARK)) info.mWord.removePrefix(MARK) else null

    @JvmStatic fun keep(ctx: Context, word: String) {
        recent.add(key(word))
        try {
            Words.addWord(ctx, word, FREQUENCY, null, null)
        } catch (_: Exception) { // sozluk saglayicisina erisilemezse bu oturumda yine gecerli
        }
    }
}
