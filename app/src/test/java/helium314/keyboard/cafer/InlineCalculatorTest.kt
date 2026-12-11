// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class InlineCalculatorTest {
    private fun r(s: String) = InlineCalculator.resultFor(s)

    @Test fun basic() {
        assertEquals("100", r("25*4="))
        assertEquals("8", r("5+3="))
        assertEquals("14", r("2+3*4="))
        assertEquals("20", r("(2+3)*4="))
        assertEquals("-2", r("-5+3="))
        assertEquals("12", r("3×4="))
        assertEquals("5", r("10÷2="))
    }

    @Test fun turkishDecimals() {
        assertEquals("25", r("12,5*2="))
        assertEquals("2.501", r("1.250,5*2="))
        assertEquals("1.250,5", r("2.501/2="))
        assertEquals("1.000.000", r("1000*1000="))
        assertEquals("-1.500", r("500-2000="))
        assertEquals("999", r("1000-1="))
        assertEquals("3", r("1.5*2="))
        assertEquals("2.500", r("1.250*2="))       // 3'lu grup: binlik
        assertEquals("6,28318", r("3.14159*2="))  // 5 hane: ondalik
        assertEquals("3.750", r("1.250+2.500="))
        assertEquals("3,3333333333", r("10/3="))
    }

    @Test fun insideSentence() {
        assertEquals("1.500", r("Yurt aidati toplam 250*6="))
        assertEquals("8", r("Toplam: 5 + 3 ="))
    }

    @Test fun notACalculation() {
        assertNull(r("25="))        // islem yok
        assertNull(r("a=b"))       // '=' sonda degil
        assertNull(r("x="))        // sayi yok
        assertNull(r("5/0="))      // sifira bolme
        assertNull(r("5+="))       // yarim islem
        assertNull(r("(2+3="))     // kapanmayan parantez
        assertNull(r("25*4"))      // '=' yok
    }
}
