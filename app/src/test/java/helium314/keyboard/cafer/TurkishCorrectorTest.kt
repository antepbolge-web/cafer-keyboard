// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import helium314.keyboard.cafer.TurkishCorrector.Action
import kotlin.test.Test
import kotlin.test.assertEquals

class TurkishCorrectorTest {
    // sikliklar main_tr.dict icindeki gercek degerler
    private val words = mapOf(
        "güzel" to 152, "çok" to 184, "yarın" to 100, "yarin" to 68, "için" to 191,
        "teşekkürler" to 99, "toplantı" to 121, "bugün" to 148, "hava" to 150, "geliyorum" to 87,
        "klavye" to 116, "klavyede" to 92, "yurttaki" to 68, "yurtta" to 94, "yurt" to 139,
        "telefon" to 171, "öğretmen" to 137, "öğretmenlerimizden" to 60, "başlamak" to 113, "başlayacak" to 106,
        "gelmek" to 115, "yapmak" to 144, "donmak" to 68, "döndük" to 68, "istanbul" to 157,
        "bir" to 206, "şey" to 147, "her" to 172, "gün" to 161, "yalnız" to 137,
        "yanlız" to 102, "merhaba" to 93, "kar" to 140, "ac" to 120, "on" to 155,
        "inşallah" to 98, "mektup" to 124,
    )

    private fun result(typed: String, isName: Boolean = false) =
        TurkishCorrector.correct(typed, isName) { words[it] ?: -1 }

    private fun assertReplaced(expected: String, typed: String, isName: Boolean = false) {
        assertEquals(expected, result(typed, isName).word, typed)
    }

    private fun assertAction(expected: Action, typed: String, isName: Boolean = false) =
        assertEquals(expected, result(typed, isName).action, typed)

    @Test fun turkishLetters() {
        assertReplaced("güzel", "guzel")
        assertReplaced("çok", "cok")
        assertReplaced("yarın", "yarin") // ikisi de sozlukte, biri cok daha sik
        assertReplaced("teşekkürler", "tesekkurler")
        assertReplaced("geliyorum", "gelıyorum")
        assertReplaced("istanbul", "Istanbul", true)
        assertReplaced("öğretmenlerimizden", "ogretmenlerimizden")
    }

    @Test fun inflectedWordsAreKept() {
        assertAction(Action.KEEP, "yurttakilerden")
        assertAction(Action.KEEP, "telefonumdaki")
        assertAction(Action.KEEP, "gelmedim")
        assertAction(Action.KEEP, "yapamadım")
        assertAction(Action.KEEP, "donduk")
        assertReplaced("yurttakilerden", "yurttakılerden")
    }

    @Test fun typos() {
        assertReplaced("geliyorum", "gelyiorum")
        assertReplaced("teşekkürler", "tşekkürler")
        assertReplaced("merhaba", "merhba")
        assertReplaced("başlayacak", "basliyacak")
        assertReplaced("yalnız", "yanlız")
    }

    @Test fun joinedWords() {
        assertReplaced("bugün hava", "bugünhava")
        assertReplaced("bir şey", "birşey")
        assertReplaced("her gün", "hergün")
    }

    @Test fun leftAlone() {
        assertAction(Action.NONE, "kar")
        assertAction(Action.NONE, "on")
        assertAction(Action.NONE, "a")
        assertAction(Action.NONE, "cafer@x.com")
        assertAction(Action.NONE, "12a")
        assertAction(Action.KEEP, "Merhba", true) // ilk harfi kullanici buyuttu: ad olabilir
    }

    @Test fun ownDictionaryWins() {
        assertEquals(Action.KEEP, TurkishCorrector.correct("guzel", false) { if (it == "guzel") 255 else words[it] ?: -1 }.action)
        assertEquals(Action.KEEP, TurkishCorrector.correct("herkez", false) { if (it == "herkez") 255 else -1 }.action)
    }
}
