// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ClipSearchTest {
    private fun hit(text: String, query: String) = ClipSearch.find(text, query)?.map { text.substring(it) }

    @Test fun turkishLettersAndCaseDoNotMatter() {
        assertEquals(listOf("Örnek"), hit("Örnek Mah. 12. Sokak", "ornek"))
        assertEquals(listOf("ŞAHİNBEY"), hit("ŞAHİNBEY", "şahinbey"))
        assertEquals(listOf("ışık"), hit("Bir ışık", "ISIK"))
    }

    @Test fun ibanAndPhoneFoundWithoutSpaces() {
        assertEquals(listOf("TR12 3456"), hit("IBAN: TR12 3456 7890", "tr123456"))
        assertEquals(listOf("0500 000 00"), hit("Tel 0500 000 00 01", "050000000"))
        assertEquals(listOf("342-000"), hit("0 342-000 00 00", "342000"))
        assertEquals(listOf("TR12", "3456"), hit("TR12 3456 7890", "tr12 3456"))
    }

    @Test fun everyWordMustOccur() {
        assertNotNull(ClipSearch.find("Örnek Mah. 12. Sokak", "sokak ornek"))
        assertNull(ClipSearch.find("Örnek Mah. 12. Sokak", "ornek cadde"))
        assertNull(ClipSearch.find("bugün hava", "gunhava")) // rakamsiz kelime bosluk atlamaz
        assertNull(ClipSearch.find("abc", "-9"))
    }

    @Test fun emptyQueryShowsAll() {
        assertEquals(emptyList(), ClipSearch.find("herhangi", ""))
        assertEquals(emptyList(), ClipSearch.find("herhangi", "  "))
    }

    @Test fun shortcutsFoundByTextOrName() {
        val all = listOf(Shortcut("bas", "Masada hesap"), Shortcut("sal", "Salı günü"), Shortcut("sa", "Selamün aleyküm"), Shortcut("adr", "Örnek Mah."))
        assertEquals(listOf("sa", "sal", "bas"), ClipSearch.shortcuts(all, "sa").map { it.first.shortcut })
        assertEquals(listOf("adr"), ClipSearch.shortcuts(all, "ornek").map { it.first.shortcut })
        assertEquals(all, ClipSearch.shortcuts(all, "").map { it.first })
        assertEquals(emptyList(), ClipSearch.shortcuts(all, "yok"))
    }

    @Test fun shortcutNameIsNotMarkedInText() {
        assertEquals(emptyList(), ClipSearch.findShortcut(Shortcut("adr", "Örnek Mah."), "adr"))
        assertEquals(listOf(0..4), ClipSearch.findShortcut(Shortcut("adr", "Örnek Mah."), "ornek"))
    }

    @Test fun foldKeepsLength() = listOf("İIıi", "ÇĞÖŞÜ âîû", "😀 Örnek").forEach { assertEquals(it.length, ClipSearch.fold(it).length) }
}
