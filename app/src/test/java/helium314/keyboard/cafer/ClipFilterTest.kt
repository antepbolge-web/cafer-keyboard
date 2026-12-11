// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ClipFilterTest {
    private fun iban(t: String) = ClipFilter.IBAN.matches(t, false)
    private fun phone(t: String) = ClipFilter.PHONE.matches(t, false)
    private fun link(t: String) = ClipFilter.LINK.matches(t, false)

    @Test fun ibanFound() {
        assertTrue(iban("TR330006100519786457841326"))
        assertTrue(iban("Vakıf IBAN: TR33 0006 1005 1978 6457 8413 26"))
        assertTrue(iban("tr33 0006 1005 1978 6457 8413 26"))
    }

    @Test fun ibanNotFound() {
        assertFalse(iban("Aidat için IBAN'ı gönderiyorum"))
        assertFalse(iban("TR33 0006 1005"))   // eksik
    }

    @Test fun phoneFound() {
        assertTrue(phone("0532 123 45 67"))
        assertTrue(phone("05321234567"))
        assertTrue(phone("+90 532 123 45 67"))
        assertTrue(phone("Yurt: 0342 215 10 20"))
        assertTrue(phone("(532) 123-45-67"))
    }

    @Test fun phoneNotFound() {
        assertFalse(phone("Toplantı yarın 10:00'da"))
        assertFalse(phone("TR33 0006 1005 1978 6457 8413 26")) // IBAN telefon sayilmasin
        assertFalse(phone("12345678901"))                    // T.C. no
    }

    @Test fun linkAndPinned() {
        assertTrue(link("https://meb.gov.tr/duyuru"))
        assertTrue(link("www.gaziantep.bel.tr"))
        assertFalse(link("Gaziantep Şehitkamil"))
        assertTrue(ClipFilter.PINNED.matches("x", true))
        assertFalse(ClipFilter.PINNED.matches("x", false))
        assertTrue(ClipFilter.ALL.matches(null, false))
    }
}
