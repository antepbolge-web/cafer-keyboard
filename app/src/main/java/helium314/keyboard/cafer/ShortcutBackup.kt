// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Kisayol yedegi (JSON). Telefon degisince ya da ikinci telefonda tek dosyayla geri yuklenir. */
object ShortcutBackup {
    @Serializable
    private data class Entry(val kisayol: String, val metin: String)

    @Serializable
    private data class File(val uygulama: String = "Keyboard", val surum: Int = 1, val kisayollar: List<Entry> = emptyList())

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    fun toJson(shortcuts: List<Shortcut>): String =
        json.encodeToString(File.serializer(), File(kisayollar = shortcuts.map { Entry(it.shortcut, it.text) }))

    /** Okunamayan dosyada null. Bos ya da bosluklu kisayollar [BulkResult.badLines]'a (1 tabanli sira) gider. */
    fun fromJson(text: String): BulkResult? {
        val file = try { json.decodeFromString(File.serializer(), text.removePrefix("﻿")) } catch (e: Exception) { return null }
        val entries = LinkedHashMap<String, Shortcut>()
        val bad = mutableListOf<Int>()
        file.kisayollar.forEachIndexed { i, e ->
            val k = e.kisayol.trim()
            val m = e.metin.trim()
            if (k.isEmpty() || m.isEmpty() || k.any { it.isWhitespace() }) bad.add(i + 1)
            else { entries.remove(k); entries[k] = Shortcut(k, m) }
        }
        return BulkResult(entries.values.toList(), bad)
    }

    fun fileName(date: java.util.Date = java.util.Date()) =
        "keyboard-kisayollar-${java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(date)}.json"
}
