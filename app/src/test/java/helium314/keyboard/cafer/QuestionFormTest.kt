// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuestionFormTest {
    @Test fun asksInOrderAndFills() {
        val f = QuestionForm("Merhaba {Kime?}, kargonuz {Hangi gün?} gelecek. {Kime?}, iyi günler.")
        assertEquals(listOf("Kime?", "Hangi gün?"), f.questions)
        f.append("Ahmet Beyy")
        f.delete()
        assertFalse(f.next())
        assertEquals("Hangi gün?", f.question)
        assertEquals("", f.answer)
        f.replace("salı ")
        assertTrue(f.next())
        assertEquals("Merhaba Ahmet Bey, kargonuz salı gelecek. Ahmet Bey, iyi günler.", f.text())
    }

    @Test fun deleteKeepsEmojiWhole() {
        val f = QuestionForm("{Ne?}")
        f.delete()
        f.append("a😀")
        f.delete()
        assertEquals("a", f.answer)
    }

    @Test fun answerIsNotAskedAgain() {
        val f = QuestionForm("{Ne?}")
        f.append("{Kim?} \$1")
        assertTrue(f.next())
        assertEquals("{Kim?} \$1", f.text())
    }

    @Test fun onlyQuestionMarksAsk() {
        assertTrue(QuestionForm.hasQuestions("Sayın {Kime?}"))
        for (t in listOf("{kod}", "{}", "Kime?", "%tarih%", "{ad\n?}")) assertFalse(QuestionForm.hasQuestions(t), t)
    }
}
