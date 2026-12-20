// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.Context
import android.util.AttributeSet
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.utils.prefs

/** Uygulamaya gore klavye ayari. Satira dokununca davranis degisir, ✕ satiri siler; "+" su an yazilan uygulamayi ekler. */
class AppRulesPanelView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : CaferPanel(context, attrs) {
    override fun build() {
        val state = AppRules.read(context.prefs())
        title("Uygulamaya göre")
        header.addView(pill(if (state.acik) "Açık" else "Kapalı", state.acik) { change(state.copy(acik = !state.acik)) })
        val packageName = ime?.currentInputEditorInfo?.packageName
        if (packageName != null && state.kurallar.none { it.paket == packageName }) {
            val name = label(packageName)
            list.addView(pill("+ $name", true) { change(state.with(AppRules.Rule(packageName, name, AppRules.Action.EMOJI.name))) })
        }
        state.kurallar.forEach { rule ->
            val action = rule.action ?: AppRules.Action.EMOJI
            row(rule.ad, action.label, false, { change(state.with(rule.copy(is_ = action.next().name))) }, null) { change(state.without(rule.paket)) }
        }
        note("Satıra dokunun: davranış değişir. Yeni uygulama için o uygulamada yazarken bu paneli açın.")
    }

    private fun change(state: AppRules.State) {
        AppRules.save(context.prefs(), state)
        ime?.currentInputEditorInfo?.let { AppRules.onStartInput(context, it) }
        KeyboardSwitcher.getInstance().updateStripKeys()
        rebuild()
    }

    private fun label(packageName: String) = try {
        val manager = context.packageManager
        manager.getApplicationLabel(manager.getApplicationInfo(packageName, 0)).toString()
    } catch (_: Exception) { packageName }
}
