// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.SharedPreferences
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.ViewGroup
import android.widget.ImageButton
import androidx.core.content.edit
import androidx.core.view.isVisible
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.keyboard.internal.KeyboardIconsSet
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.ToolbarKey

/** Yazi dili (Aa): acikken "yapıcam" "yapacağım", "geliyom" "geliyorum" olur. Arac cubugundan acilip kapanir. */
object WrittenStyle {
    const val PREF = "cafer_written_style"

    @JvmStatic fun read(prefs: SharedPreferences) = prefs.getBoolean(PREF, false)

    /** Uygulama kurali acmissa ayardan once gelir; o kutuda elle kapatilabilir. */
    @Volatile var forApp: Boolean? = null

    val isOn get() = forApp ?: Settings.getValues().mWrittenStyle

    fun toggle(prefs: SharedPreferences) {
        val on = !isOn
        if (forApp != null) {
            forApp = on
            KeyboardSwitcher.getInstance().updateStripKeys()
        } else prefs.edit { putBoolean(PREF, on) }
        KeyboardSwitcher.getInstance().showToast(if (on) "Yazı dili açık" else "Yazı dili kapalı", true)
    }

    /** Acikken dugme mavi daire olur; oneri seridindeki kopyasi yalniz acikken gorunur, yer kaplamasin. */
    fun show(toolbar: ViewGroup, pinnedKeys: ViewGroup) {
        val on = isOn
        toolbar.findViewWithTag<ImageButton>(ToolbarKey.WRITTEN_STYLE)?.let { paint(it, on) }
        pinnedKeys.findViewWithTag<ImageButton>(ToolbarKey.WRITTEN_STYLE)?.let { paint(it, on); it.isVisible = on }
    }

    private fun paint(button: ImageButton, on: Boolean) {
        if ((button.drawable is LayerDrawable) == on) return
        val icon = KeyboardIconsSet.instance.getNewDrawable(ToolbarKey.WRITTEN_STYLE.name, button.context)?.mutate() ?: return
        if (!on) {
            button.setImageDrawable(icon)
            Settings.getValues().mColors.setColor(button, ColorType.TOOL_BAR_KEY)
            ToolbarLook.tint(button, Settings.getValues().mColors)
            return
        }
        val density = button.resources.displayMetrics.density
        icon.setTint(0xFFFFFFFF.toInt())
        val circle = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(0xFF0A84FF.toInt())
            setSize((34 * density).toInt(), (34 * density).toInt())
        }
        val inset = (6 * density).toInt()
        button.imageTintList = null
        button.clearColorFilter()
        button.setImageDrawable(LayerDrawable(arrayOf(circle, icon)).apply { setLayerInset(1, inset, inset, inset, inset) })
    }
}
