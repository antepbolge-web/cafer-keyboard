// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.Context
import android.content.Intent
import android.util.AttributeSet
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.utils.prefs

/** Prompt paneli (✦). Dokun = yaz ({Soru?} varsa once sorar), basili tut = duzenle, ✕ = sil. */
class PromptPanelView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : CaferPanel(context, attrs) {
    override fun build() {
        val prompts = PromptStore.list(context.prefs())
        title("Promptlar")
        header.addView(pill("+ Ekle", true) { open(null) })
        if (prompts.isEmpty()) {
            note("Henüz prompt yok. + Ekle ile kendi kalıbınızı yazın.")
            list.addView(pill("4 örneği ekle", false) { PromptStore.addExamples(context.prefs()); rebuild() })
        }
        prompts.forEach { p ->
            row(p.ad, p.metin.replace('\n', ' '), true, { write(p) }, { open(p) }) { PromptStore.delete(context.prefs(), p.ad); rebuild() }
        }
    }

    private fun write(prompt: Prompt) {
        val text = ShortcutExpander.fillVariables(prompt.metin, java.util.Date())
        val latinIme = ime ?: return
        val switcher = KeyboardSwitcher.getInstance()
        close()
        if (QuestionForm.hasQuestions(text) && switcher.canAskShortcut()) switcher.askShortcut(prompt.ad, text) { latinIme.inputLogic.fillShortcut("", it) }
        else latinIme.onTextInput(text)
    }

    private fun open(prompt: Prompt?) {
        context.startActivity(Intent(context, ShortcutEditActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(ShortcutEditActivity.EXTRA_MODE, ShortcutEditActivity.MODE_PROMPT)
            .putExtra(ShortcutEditActivity.EXTRA_SHORTCUT, prompt?.ad)
            .putExtra(ShortcutEditActivity.EXTRA_TEXT, prompt?.metin))
    }
}
