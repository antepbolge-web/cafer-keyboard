// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.Context
import android.database.ContentObserver
import android.provider.UserDictionary.Words
import helium314.keyboard.latin.DictionaryFacilitator
import helium314.keyboard.latin.SuggestedWords
import helium314.keyboard.latin.SuggestedWords.SuggestedWordInfo
import helium314.keyboard.latin.WordComposer
import helium314.keyboard.latin.dictionary.Dictionary
import helium314.keyboard.latin.settings.Settings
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
        val seen = HashMap<String, Int>()
        val lexicon = TurkishCorrector.Lexicon { seen.getOrPut(it) { facilitator.getWordFrequency(it) } }
        val word = typed.lowercase(TurkishCorrector.TR)
        val lettersOnly = word.all { it.isLetter() }
        val doubtful = RedPen.doubtful(word)
        if (doubtful != null && lexicon.frequency(word) != 255) { // "bende": seritte "ben de" cikar, bosluk yazilani birakir
            put(suggestions, capitalize(doubtful), autoCorrect = false)
            return false
        }
        val written = Settings.getValues().mWrittenStyle
        if (lettersOnly && lexicon.frequency(word) != 255)
            RedPen.rewrite(word, isName, written, lexicon)?.let { return put(suggestions, capitalize(it), autoCorrect = true) }
        val result = TurkishCorrector.correct(typed, isName, lexicon)
        if (lettersOnly && lexicon.frequency(word) != 255)
            RedPen.looseParticle(word, isName, written, result, lexicon)?.let { return put(suggestions, capitalize(it), autoCorrect = true) }
        return when (result.action) {
            TurkishCorrector.Action.KEEP -> false
            TurkishCorrector.Action.REPLACE -> {
                val corrected = capitalize(result.word)
                if (corrected == typed) return false
                put(suggestions, corrected, autoCorrect = true)
            }
            else -> hasAutoCorrection
        }
    }

    /** Kelimeyi listenin basina koyar; kendiliginden yazilip yazilmayacagini dondurur. */
    private fun put(suggestions: ArrayList<SuggestedWordInfo>, word: String, autoCorrect: Boolean): Boolean {
        suggestions.removeAll { it.mWord == word }
        val kind = SuggestedWordInfo.KIND_CORRECTION or
            if (autoCorrect) SuggestedWordInfo.KIND_FLAG_APPROPRIATE_FOR_AUTO_CORRECTION else 0
        suggestions.add(0, SuggestedWordInfo(word, "", SuggestedWordInfo.MAX_SCORE, kind,
            Dictionary.DICTIONARY_HARDCODED, SuggestedWordInfo.NOT_AN_INDEX, SuggestedWordInfo.NOT_A_CONFIDENCE))
        return autoCorrect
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

    @Volatile private var observing = false

    /** Kelime Kisisel sozluk'ten silinince kilit de hemen kalksin. */
    private fun observe(app: Context) {
        if (observing) return
        observing = true
        try {
            app.contentResolver.registerContentObserver(Words.CONTENT_URI, true, object : ContentObserver(null) {
                override fun onChange(selfChange: Boolean) {
                    val saved = HashSet<String>()
                    try {
                        app.contentResolver.query(Words.CONTENT_URI, arrayOf(Words.WORD), null, null, null)?.use { c ->
                            while (c.moveToNext()) c.getString(0)?.let { saved.add(it) }
                        } ?: return
                    } catch (_: Exception) { return }
                    retainSaved(saved)
                }
            })
        } catch (_: Exception) { observing = false }
    }

    /** Sozlukte artik olmayan kelimelerin kilidini kaldirir. */
    fun retainSaved(saved: Collection<String>) {
        val keys = saved.mapTo(HashSet()) { key(it) }
        synchronized(recent) { recent.retainAll(keys) }
    }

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
        observe(ctx.applicationContext)
        try {
            Words.addWord(ctx, word, FREQUENCY, null, null)
        } catch (_: Exception) { // sozluk saglayicisina erisilemezse bu oturumda yine gecerli
        }
    }
}
