// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.text.InputType

/**
 * Keyboard (Cafer): uygulama istemese de yazi kutularinda cumle basi buyuk harf.
 * Sifre, e-posta ve internet adresi kutulari oldugu gibi kalir.
 */
object AutoCapsEverywhere {
    private const val CAP_FLAGS = InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or
            InputType.TYPE_TEXT_FLAG_CAP_WORDS or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES

    private val SKIPPED_VARIATIONS = setOf(
        InputType.TYPE_TEXT_VARIATION_PASSWORD,
        InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
        InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
        InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
        InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS,
        InputType.TYPE_TEXT_VARIATION_URI,
    )

    @JvmStatic
    fun apply(inputType: Int): Int {
        if (inputType and InputType.TYPE_MASK_CLASS != InputType.TYPE_CLASS_TEXT) return inputType
        if (inputType and InputType.TYPE_MASK_VARIATION in SKIPPED_VARIATIONS) return inputType
        if (inputType and CAP_FLAGS != 0) return inputType
        return inputType or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
    }
}
