// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import java.util.Calendar
import java.util.GregorianCalendar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ShortcutBackupTest {
    @Test fun roundTripKeepsTurkishAndNewlines() {
        val list = listOf(
            Shortcut("slm", "Selamünaleyküm"),
            Shortcut("dua", "Allahım, \"bize\" hayırlı kapılar aç.\nÂmin."),
        )
        val back = ShortcutBackup.fromJson(ShortcutBackup.toJson(list))!!
        assertEquals(list, back.entries)
        assertEquals(emptyList(), back.badLines)
    }

    @Test fun badEntriesAreReportedAndLastDuplicateWins() {
        val text = """{"kisayollar":[{"kisayol":"a b","metin":"x"},{"kisayol":"hm","metin":"1"},{"kisayol":"","metin":"y"},{"kisayol":"hm","metin":"2"}]}"""
        val r = ShortcutBackup.fromJson(text)!!
        assertEquals(listOf(Shortcut("hm", "2")), r.entries)
        assertEquals(listOf(1, 3), r.badLines)
    }

    @Test fun notJsonGivesNull() {
        assertNull(ShortcutBackup.fromJson("slm = Selam"))
    }

    @Test fun fileNameHasDate() {
        val date = GregorianCalendar(2026, Calendar.DECEMBER, 7).time
        assertEquals("keyboard-kisayollar-2026-12-07.json", ShortcutBackup.fileName(date))
    }
}
