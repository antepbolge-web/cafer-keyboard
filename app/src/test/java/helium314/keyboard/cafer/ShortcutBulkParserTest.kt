// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShortcutBulkParserTest {
    @Test fun equalsSeparatorTrims() {
        val r = ShortcutBulkParser.parse("slm = Selamünaleyküm\nas=Aleykümselam")
        assertEquals(listOf(Shortcut("slm", "Selamünaleyküm"), Shortcut("as", "Aleykümselam")), r.entries)
        assertEquals(emptyList(), r.badLines)
    }

    @Test fun bomAndSemicolon() {
        val r = ShortcutBulkParser.parse("﻿slm;Selamünaleyküm")
        assertEquals(listOf(Shortcut("slm", "Selamünaleyküm")), r.entries)
    }

    @Test fun quotedCsvWithComma() {
        val r = ShortcutBulkParser.parse("yt,\"Toplantı 10:00'da, salonda\"")
        assertEquals(listOf(Shortcut("yt", "Toplantı 10:00'da, salonda")), r.entries)
    }

    @Test fun excelSemicolonQuoted() {
        val r = ShortcutBulkParser.parse("hm;\"Hayırlı mesailer; kolay gelsin\"\r\nas;Aleykümselam\r\n")
        assertEquals(listOf(Shortcut("hm", "Hayırlı mesailer; kolay gelsin"), Shortcut("as", "Aleykümselam")), r.entries)
        assertEquals(emptyList(), r.badLines)
    }

    @Test fun badLineReported() {
        val r = ShortcutBulkParser.parse("bos satir yok\n\nhm = Hayırlı mesailer")
        assertEquals(listOf(Shortcut("hm", "Hayırlı mesailer")), r.entries)
        assertEquals(listOf(1), r.badLines)
    }

    @Test fun spaceInShortcutIsBad() {
        val r = ShortcutBulkParser.parse("s l = x")
        assertEquals(emptyList(), r.entries)
        assertEquals(listOf(1), r.badLines)
    }

    @Test fun duplicateLastWins() {
        val r = ShortcutBulkParser.parse("slm = eski\nslm = Selamünaleyküm")
        assertEquals(listOf(Shortcut("slm", "Selamünaleyküm")), r.entries)
    }
}

class ShortcutExpanderTest {
    private val tr = Locale.forLanguageTag("tr")
    private val table = mapOf("slm" to "Selamünaleyküm", "ist" to "İstanbul", "iyi" to "iyi günler")

    @Test fun exact() = assertEquals("Selamünaleyküm", ShortcutExpander.expansionFor("slm", tr) { table[it] })

    @Test fun notAShortcut() = assertNull(ShortcutExpander.expansionFor("slmx", tr) { table[it] })

    @Test fun capitalizedShortcutKeepsTurkishLetters() {
        assertEquals("Selamünaleyküm", ShortcutExpander.expansionFor("Slm", tr) { table[it] })
        assertEquals("İstanbul", ShortcutExpander.expansionFor("ist", tr) { table[it] })
        // Turkce buyutme: i -> İ (I degil)
        assertEquals("İyi günler", ShortcutExpander.expansionFor("İyi", tr) { table[it] })
    }
}
