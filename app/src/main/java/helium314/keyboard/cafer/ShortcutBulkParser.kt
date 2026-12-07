// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

data class Shortcut(val shortcut: String, val text: String)

/** [badLines]: 1 tabanli satir numaralari (okunamayan satirlar). */
data class BulkResult(val entries: List<Shortcut>, val badLines: List<Int>)

/**
 * Toplu kisayol listesi okur. Her satir: `kisayol = metin`, `kisayol;metin` ya da `kisayol,metin`
 * (Excel "CSV UTF-8" kaydi; Turkce Excel noktali virgul kullanir). Kisayolda bosluk ve ayirici olamaz,
 * bu yuzden satirdaki ilk `=`, `;` ya da `,` ayiricidir. Tirnakli metin CSV kuraliyla acilir.
 * Ayni kisayol iki kez varsa sonuncusu gecerlidir.
 */
object ShortcutBulkParser {
    private val SEPARATORS = charArrayOf('=', ';', ',')

    fun parse(text: String): BulkResult {
        val entries = LinkedHashMap<String, Shortcut>()
        val bad = mutableListOf<Int>()
        text.removePrefix("﻿").split("\r\n", "\n", "\r").forEachIndexed { index, raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@forEachIndexed
            val sep = line.indexOfAny(SEPARATORS)
            val key = if (sep > 0) unquote(line.substring(0, sep).trim()) else ""
            val value = if (sep > 0) unquote(line.substring(sep + 1).trim()) else ""
            if (key.isEmpty() || value.isEmpty() || key.any { it.isWhitespace() }) {
                bad.add(index + 1)
            } else {
                entries.remove(key)
                entries[key] = Shortcut(key, value)
            }
        }
        return BulkResult(entries.values.toList(), bad)
    }

    private fun unquote(s: String): String =
        if (s.length >= 2 && s.startsWith('"') && s.endsWith('"')) s.substring(1, s.length - 1).replace("\"\"", "\"").trim()
        else s
}
