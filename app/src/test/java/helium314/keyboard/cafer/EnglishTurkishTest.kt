// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EnglishTurkishTest {
    private val small = EnglishTurkish(mapOf("improve" to "geliştirmek", "go" to "gitmek", "city" to "şehir", "stop" to "durmak",
        "make" to "yapmak", "child" to "çocuk", "work" to "çalışmak", "change" to "değiştirmek", "open" to "açmak", "the" to ""))

    @Test fun formsFindTheirRoot() {
        assertEquals("geliştirmek", small.find("improved"))
        assertEquals("geliştirmek", small.find("Improving"))
        assertEquals("gitmek", small.find("went"))
        assertEquals("şehir", small.find("cities"))
        assertEquals("durmak", small.find("stopped"))
        assertEquals("yapmak", small.find("making"))
        assertEquals("çocuk", small.find("children"))
        assertEquals("çalışmak", small.find("worked"))
        assertEquals("değiştirmek", small.find("changes"))
        assertEquals("açmak", small.find("opened"))
    }

    @Test fun nothingForUnknownOrBlank() {
        assertNull(small.find("the"))
        assertNull(small.find("a"))
        assertNull(small.find("zzzz"))
        assertNull(small.find(null))
    }

    @Test fun realListCommonWords() {
        val file = File("src/main/assets/cafer/en-tr.tsv")
        val words = file.inputStream().use { EnglishTurkish.read(it) }
        val expected = mapOf("improve" to "geliştirmek", "computer" to "bilgisayar", "beautiful" to "güzel", "went" to "gitmek",
            "meeting" to "toplantı", "phone" to "telefon", "children" to "çocuk", "weather" to "hava durumu", "settings" to "ayarlar")
        for ((en, tr) in expected) assertEquals(tr, words.find(en), en)
        assertNull(words.find("the"))
        assertNull(words.find("was"))
    }
}
