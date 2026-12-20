// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

/** Soran kalip: "Merhaba {Kime?}, {Hangi gün?} gelecek." Ayni soru bir kez sorulur. Ekrandan bagimsiz. */
class QuestionForm(private val template: String) {
    val questions: List<String> = QUESTION.findAll(template).map { it.groupValues[1] }.distinct().toList()
    private val answers = HashMap<String, String>()
    private val typed = StringBuilder()
    var index = 0
        private set

    val question get() = questions[index]
    val answer get() = typed.toString()
    val isLast get() = index == questions.size - 1

    fun append(text: String) { typed.append(text) }

    /** Son harfi siler; emoji gibi iki parcali harf bolunmez. */
    fun delete() {
        if (typed.isNotEmpty()) typed.setLength(typed.offsetByCodePoints(typed.length, -1))
    }

    fun replace(text: String) { typed.setLength(0); typed.append(text) }

    /** Cevabi alir, siradaki soruya gecer. Sorular bittiyse true. */
    fun next(): Boolean {
        answers[question] = typed.toString().trim()
        typed.setLength(0)
        if (isLast) return true
        index++
        return false
    }

    /** Cevaplar yerlerinde; cevaplanmamis soru "{Kime?}" olarak kalir. */
    fun text() = QUESTION.replace(template) { answers[it.groupValues[1]] ?: it.value }

    companion object {
        private val QUESTION = Regex("""\{([^{}\n]{1,40}\?)\}""")
        @JvmStatic fun hasQuestions(text: String) = QUESTION.containsMatchIn(text)
    }
}
