// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Serializable
data class Prompt(val ad: String, val metin: String)

/** Prompt kaliplari; klavyenin kendi ayarlarinda durur, ayar yedegine de girer. */
object PromptStore {
    private const val PREF = "cafer_prompts"
    private val json = Json { ignoreUnknownKeys = true }
    private val serializer = ListSerializer(Prompt.serializer())

    /** Liste bosken istenirse eklenir. */
    val EXAMPLES = listOf(
        Prompt("Özetle", "Şu metni 5 maddede özetle, en önemlisini başa yaz:\n"),
        Prompt("Sade anlat", "Şu konuyu teknik terim kullanmadan, günlük hayattan bir benzetmeyle anlat: {Hangi konu?}"),
        Prompt("Hata bul", "Şu metindeki yazım ve anlatım hatalarını bul, her birinin nedenini tek cümleyle söyle:\n"),
        Prompt("Karşılaştır", "{Birincisi ne?} ile {İkincisi ne?} arasındaki farkları tabloyla göster, sonunda hangisini önerdiğini söyle."),
    )

    fun decode(text: String?): List<Prompt> =
        if (text == null) emptyList() else try { json.decodeFromString(serializer, text) } catch (_: Exception) { emptyList() }

    fun encode(list: List<Prompt>): String = json.encodeToString(serializer, list)

    fun list(prefs: SharedPreferences) = decode(prefs.getString(PREF, null))

    private fun save(prefs: SharedPreferences, list: List<Prompt>) = prefs.edit { putString(PREF, encode(list)) }

    /** Ayni adli kalip yenisiyle degisir, yeri korunur. [oldName]: duzenlenen kalibin eski adi. */
    fun put(list: List<Prompt>, prompt: Prompt, oldName: String? = null): List<Prompt> {
        val at = list.indexOfFirst { it.ad == (oldName ?: prompt.ad) }
        val rest = list.filterIndexed { i, p -> i != at && p.ad != prompt.ad }.toMutableList()
        rest.add(if (at < 0) rest.size else minOf(at, rest.size), prompt)
        return rest
    }

    fun put(prefs: SharedPreferences, prompt: Prompt, oldName: String? = null) = save(prefs, put(list(prefs), prompt, oldName))
    fun delete(prefs: SharedPreferences, name: String) = save(prefs, list(prefs).filter { it.ad != name })
    fun addExamples(prefs: SharedPreferences) = save(prefs, EXAMPLES.fold(list(prefs)) { l, p -> put(l, p) })
}
