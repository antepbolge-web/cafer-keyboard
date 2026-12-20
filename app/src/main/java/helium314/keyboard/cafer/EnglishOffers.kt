// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.Context
import helium314.keyboard.latin.SuggestedWords
import helium314.keyboard.latin.SuggestedWords.SuggestedWordInfo
import helium314.keyboard.latin.dictionary.Dictionary
import java.util.concurrent.Executors

/** Ingilizce klavyede yazilan kelimenin Turkcesi seritte durur; dokununca kelimenin yerine Turkcesi yazilir. */
object EnglishOffers {
    @Volatile private var words: EnglishTurkish? = null
    @Volatile private var loading = false
    /** Seritte son gosterilen Turkce kelime ve karsiligi olan Ingilizce kelime. */
    @Volatile private var offered: Pair<String, String>? = null

    /** Sozluk ilk Ingilizce kelimede arka planda yuklenir (~0,4 MB); o ana kadar oneri cikmaz. */
    private fun dictionary(context: Context): EnglishTurkish? {
        words?.let { return it }
        if (!loading) {
            loading = true
            val app = context.applicationContext
            Executors.newSingleThreadExecutor().execute {
                words = try { app.assets.open("cafer/en-tr.tsv").use { EnglishTurkish.read(it) } } catch (_: Exception) { null }
            }
        }
        return null
    }

    /**
     * [typed]: yazilmakta olan kelime. Ozel ad (cumle icinde buyuk harfle baslayan) ve BUYUK HARFLI kelimeye oneri yok.
     * Turkcesi yazilan kelimeden (otomatik duzeltme varsa ondan) sonra gelir: bosluk tusu Turkceyi yazmaz.
     */
    @JvmStatic
    fun add(context: Context, words: SuggestedWords, typed: String, autoCapitalized: Boolean): SuggestedWords {
        offered = null
        if (typed.length < 2 || typed.any { !it.isLetter() && it != '\'' }) return words
        if (typed.length > 1 && typed.all { it.isUpperCase() }) return words
        if (typed[0].isUpperCase() && !autoCapitalized) return words
        val turkish = dictionary(context)?.find(typed) ?: return words
        if (turkish.equals(typed, ignoreCase = true)) return words
        val list = ArrayList<SuggestedWordInfo>()
        for (i in 0 until words.size()) list.add(words.getInfo(i))
        val shown = if (typed[0].isUpperCase()) turkish.replaceFirstChar { it.titlecase(TurkishCorrector.TR) } else turkish
        list.removeAll { it.mWord == shown }
        list.add(minOf(if (words.mWillAutoCorrect) 2 else 1, list.size), SuggestedWordInfo(shown, "", SuggestedWordInfo.MAX_SCORE, SuggestedWordInfo.KIND_HARDCODED,
            Dictionary.DICTIONARY_HARDCODED, SuggestedWordInfo.NOT_AN_INDEX, SuggestedWordInfo.NOT_A_CONFIDENCE))
        offered = shown to typed
        return SuggestedWords(list, words.mRawSuggestions, words.mTypedWordInfo, words.mTypedWordValid, words.mWillAutoCorrect,
            words.mIsObsoleteSuggestions, words.mInputStyle, words.mSequenceNumber)
    }

    /** Dokunulan oneri Turkce karsiliksa yerine gececegi Ingilizce kelime, degilse null. */
    @JvmStatic
    fun replacedWord(info: SuggestedWordInfo): String? {
        val o = offered ?: return null
        return if (info.isKindOf(SuggestedWordInfo.KIND_HARDCODED) && info.mWord == o.first) o.second else null
    }
}
