// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.ClipboardManager
import android.content.Context
import android.util.AttributeSet
import android.widget.Toast
import helium314.keyboard.latin.NgramContext
import helium314.keyboard.latin.settings.Settings

/**
 * Uslubunuzdan ogrenme: panodaki metni klavyenin ogrenme sozlugune verir, sonraki kelime onerisi size gore olur.
 * Metnin kendisi saklanmaz; "Unut" klavyenin ogrendigi her seyi siler.
 */
class StylePanelView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : CaferPanel(context, attrs) {
    private var confirmForget = false

    override fun build() {
        title("Üslup")
        val clip = clipboardText()
        val sentences = clip?.let { StyleText.sentences(it) }.orEmpty()
        val words = StyleText.wordCount(sentences)
        note("Kendi yazdığınız bir metni kopyalayın. Klavye sık kullandığınız söz dizilerini öğrenir, sonraki kelimeyi size göre önerir. Metin saklanmaz.")
        when {
            !Settings.getValues().mUsePersonalizedDicts -> note("Ayarlar › Metin düzeltme › Kişiselleştirilmiş öneriler kapalı: önce onu açın.")
            Settings.getValues().mIncognitoModeEnabled -> note("Gizli modda öğrenilmez.")
            words == 0 -> note("Panoda öğrenilecek metin yok. Bir yazınızı kopyalayıp bu paneli yeniden açın.")
            else -> list.addView(pill("📋 Panodaki metni öğret · $words kelime", true) { learn(sentences) })
        }
        list.addView(pill(if (confirmForget) "Emin misiniz? Öğrenilenlerin hepsi silinir" else "Unut", false) { forget() })
    }

    private fun clipboardText(): String? = try {
        val clip = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip
        if (clip == null || clip.itemCount == 0) null else clip.getItemAt(0).coerceToText(context)?.toString()
    } catch (_: Exception) { null }

    /** Cumleler ana is parcaciginda, 20'serli parcalarla verilir; klavye bu arada donmaz. */
    private fun learn(sentences: List<StyleText.Sentence>) {
        val facilitator = ime?.inputLogic?.mDictionaryFacilitator ?: return
        val time = System.currentTimeMillis() / 1000
        val block = Settings.getValues().mBlockPotentiallyOffensive
        close()
        fun step(from: Int) {
            val to = minOf(from + 20, sentences.size)
            for (s in sentences.subList(from, to))
                facilitator.addToUserHistory(s.text, s.startsCapitalized, NgramContext.BEGINNING_OF_SENTENCE, time, block)
            if (to < sentences.size) post { step(to) }
            else toast("${StyleText.wordCount(sentences)} kelime öğrenildi")
        }
        step(0)
    }

    private fun forget() {
        if (!confirmForget) { confirmForget = true; rebuild(); return }
        confirmForget = false
        ime?.inputLogic?.mDictionaryFacilitator?.clearUserHistoryDictionary(context)
        toast("Öğrenilenler silindi")
        close()
    }

    override fun onDetachedFromWindow() { confirmForget = false; super.onDetachedFromWindow() }

    private fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
}
