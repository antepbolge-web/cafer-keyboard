// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.View
import android.view.WindowInsets
import androidx.annotation.RequiresApi
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.ToolbarMode
import helium314.keyboard.latin.utils.dpToPx

/**
 * Hareketle gezinmede Android klavyenin altina kapatma ve klavye degistirme dugmeli bir serit cizer (captionBar).
 * Onu gizleyip yerine ince bir pay birakir; kapatma dugmesi ust cubuga gecer.
 */
object BottomStrip {
    private const val SLIM_DP = 16

    /** Ust cubuk yoksa kapatma dugmesine yer kalmaz, yuzen klavyede de alttaki serit yerinde durur. */
    private fun wanted() = Settings.getValues().let { !it.mIsFloatingKeyboard && it.mToolbarMode != ToolbarMode.HIDDEN }

    /** Alt pay: sistem seridi gercekten gizlendiyse ince pay (seritten kalin olamaz), yoksa 0. */
    fun slimPadding(stripHeight: Int, stripVisible: Boolean, slim: Int) =
        if (stripVisible || stripHeight <= 0) 0 else minOf(slim, stripHeight)

    @JvmStatic
    fun attach(ime: InputMethodService, inputView: View) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        inputView.setOnApplyWindowInsetsListener { view, insets ->
            update(view)
            view.onApplyWindowInsets(insets)
        }
        request(ime)
    }

    @JvmStatic
    fun request(ime: InputMethodService) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val controller = ime.window.window?.insetsController ?: return
        if (wanted()) controller.hide(WindowInsets.Type.captionBar())
        else controller.show(WindowInsets.Type.captionBar())
    }

    @JvmStatic
    fun paddingOf(inputView: View) = inputView.findViewById<View>(R.id.main_keyboard_frame)?.paddingBottom ?: 0

    @RequiresApi(Build.VERSION_CODES.R)
    private fun update(inputView: View) {
        val insets = inputView.rootWindowInsets ?: return
        val type = WindowInsets.Type.captionBar()
        val padding = slimPadding(insets.getInsetsIgnoringVisibility(type).bottom, insets.isVisible(type), SLIM_DP.dpToPx(inputView.resources))
        inputView.findViewById<View>(R.id.hide_keyboard_key)?.isVisible = padding > 0
        inputView.findViewById<View>(R.id.main_keyboard_frame)?.let { if (it.paddingBottom != padding) it.updatePadding(bottom = padding) }
    }
}
