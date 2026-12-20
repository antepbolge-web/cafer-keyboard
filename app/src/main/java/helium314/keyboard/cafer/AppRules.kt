// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.Context
import android.content.SharedPreferences
import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.utils.ToolbarKey
import helium314.keyboard.latin.utils.prefs
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Uygulamaya gore klavye: yazilan uygulamaya gore bir arac tusu one gelir, yazi dili ya da rakam takimi acilir. */
object AppRules {
    enum class Action(val label: String, val key: ToolbarKey? = null) {
        EMOJI("☺ Emoji öne", ToolbarKey.EMOJI),
        WRITTEN("Aa Yazı dili açık"),
        NUMPAD("123 Rakam takımı"),
        PROMPTS("✦ Promptlar öne", ToolbarKey.PROMPTS);

        fun next() = entries[(ordinal + 1) % entries.size]
    }

    @Serializable
    data class Rule(val paket: String, val ad: String, val is_: String) {
        val action get() = Action.entries.find { it.name == is_ }
    }

    @Serializable
    data class State(val acik: Boolean = true, val kurallar: List<Rule> = DEFAULTS) {
        fun actionFor(packageName: String?) = if (acik) kurallar.find { it.paket == packageName }?.action else null
        fun with(rule: Rule) = copy(kurallar =
            if (kurallar.any { it.paket == rule.paket }) kurallar.map { if (it.paket == rule.paket) rule else it } else kurallar + rule)
        fun without(packageName: String) = copy(kurallar = kurallar.filter { it.paket != packageName })
    }

    private const val PREF = "cafer_app_rules"
    private val DEFAULTS = listOf(
        Rule("com.whatsapp", "WhatsApp", Action.EMOJI.name),
        Rule("com.google.android.gm", "Gmail", Action.WRITTEN.name),
        Rule("com.korhesap.makine.onizleme", "Hesap Makinesi", Action.NUMPAD.name),
        Rule("com.anthropic.claude", "Claude", Action.PROMPTS.name),
    )
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun decode(text: String?): State =
        if (text == null) State() else try { json.decodeFromString(State.serializer(), text) } catch (_: Exception) { State() }
    fun encode(state: State): String = json.encodeToString(State.serializer(), state)

    fun read(prefs: SharedPreferences) = decode(prefs.getString(PREF, null))
    fun save(prefs: SharedPreferences, state: State) = prefs.edit { putString(PREF, encode(state)) }

    /** Su an yazilan uygulamanin kurali. */
    @Volatile var current: Action? = null
        private set

    /** Yeni bir kutuya gecilince, serit ve duzen kurulmadan once. */
    @JvmStatic fun onStartInput(context: Context, editor: EditorInfo) {
        current = read(context.prefs()).actionFor(editor.packageName)
        WrittenStyle.forApp = if (current == Action.WRITTEN) true else null
    }

    /** Duzen kurulduktan sonra; kutu zaten sayi ya da telefon istiyorsa HeliBoard'un duzeni kalir. */
    @JvmStatic fun showLayout(editor: EditorInfo) {
        if (current == Action.NUMPAD && editor.inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_TEXT)
            KeyboardSwitcher.getInstance().setNumpadLayout()
    }
}
