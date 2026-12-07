// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.text.InputType
import kotlin.test.Test
import kotlin.test.assertEquals

class AutoCapsEverywhereTest {
    private val text = InputType.TYPE_CLASS_TEXT
    private val sentences = InputType.TYPE_TEXT_FLAG_CAP_SENTENCES

    @Test fun plainTextGetsSentenceCaps() {
        // WhatsApp / arama kutusu gibi: TEXT, buyuk harf bayragi yok (Mesajlar arama 0x10001)
        assertEquals(0x10001 or sentences, AutoCapsEverywhere.apply(0x10001))
        assertEquals(text or sentences, AutoCapsEverywhere.apply(text))
    }

    @Test fun existingCapsFlagsUnchanged() {
        assertEquals(0x24001, AutoCapsEverywhere.apply(0x24001)) // Mesajlar yazi kutusu
        val words = text or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        assertEquals(words, AutoCapsEverywhere.apply(words))
    }

    @Test fun passwordEmailUrlAndNumbersUnchanged() {
        for (v in listOf(InputType.TYPE_TEXT_VARIATION_PASSWORD, InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD, InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_URI)) {
            assertEquals(text or v, AutoCapsEverywhere.apply(text or v))
        }
        assertEquals(InputType.TYPE_CLASS_NUMBER, AutoCapsEverywhere.apply(InputType.TYPE_CLASS_NUMBER))
        assertEquals(InputType.TYPE_CLASS_PHONE, AutoCapsEverywhere.apply(InputType.TYPE_CLASS_PHONE))
    }
}
