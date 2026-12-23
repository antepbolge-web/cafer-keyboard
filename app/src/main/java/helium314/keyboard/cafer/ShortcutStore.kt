// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.content.Context
import android.database.ContentObserver
import android.provider.UserDictionary.Words
import java.util.Locale

/**
 * Kisayollar Android kisisel sozlugunde (Words.SHORTCUT) durur; HeliBoard'un "Kisisel sozluk"
 * ekrani da ayni kayitlari gosterir. Locale null = butun diller.
 * Bosluk ile acilma icin bellekte kisayol -> metin tablosu tutulur, sozluk degisince yenilenir.
 */
object ShortcutStore {
    private const val FREQUENCY = 250
    @Volatile private var cache: Map<String, String>? = null
    @Volatile private var observing = false

    fun list(ctx: Context): List<Shortcut> {
        val out = mutableListOf<Shortcut>()
        ctx.contentResolver.query(
            Words.CONTENT_URI, arrayOf(Words.WORD, Words.SHORTCUT),
            "${Words.SHORTCUT} IS NOT NULL AND ${Words.SHORTCUT} != ''", null,
            "${Words.SHORTCUT} COLLATE NOCASE"
        )?.use { c ->
            while (c.moveToNext()) {
                val text = c.getString(0) ?: continue
                val shortcut = c.getString(1) ?: continue
                out.add(Shortcut(shortcut, text))
            }
        }
        return out
    }

    /** Ayni kisayol varsa yenisiyle degistirir. */
    fun add(ctx: Context, s: Shortcut) {
        deleteShortcut(ctx, s.shortcut)
        Words.addWord(ctx, s.text, FREQUENCY, s.shortcut, null)
        cache = null
    }

    fun update(ctx: Context, old: Shortcut, new: Shortcut) {
        deleteShortcut(ctx, old.shortcut)
        add(ctx, new)
    }

    fun delete(ctx: Context, s: Shortcut) {
        deleteShortcut(ctx, s.shortcut)
        cache = null
    }

    fun existing(ctx: Context, shortcuts: Collection<String>): Set<String> {
        val wanted = shortcuts.toSet()
        return list(ctx).map { it.shortcut }.filter { it in wanted }.toSet()
    }

    fun lookup(ctx: Context, shortcut: String): String? = (cache ?: load(ctx))[shortcut]

    private fun deleteShortcut(ctx: Context, shortcut: String) {
        ctx.contentResolver.delete(Words.CONTENT_URI, "${Words.SHORTCUT}=?", arrayOf(shortcut))
    }

    private fun load(ctx: Context): Map<String, String> {
        val app = ctx.applicationContext
        if (!observing) {
            observing = true
            app.contentResolver.registerContentObserver(Words.CONTENT_URI, true, object : ContentObserver(null) {
                override fun onChange(selfChange: Boolean) { cache = null }
            })
        }
        val map = try {
            list(app).associate { it.shortcut to it.text }
        } catch (e: Exception) { // sozluk saglayicisi yoksa ya da erisim yoksa klavye bozulmasin
            emptyMap()
        }
        cache = map
        return map
    }
}

/** Bosluk/noktalama basilinca yazilan sozcugun kisayol karsiligini bulur. */
object ShortcutExpander {
    private const val MAX_CLIP = 20_000

    /** Son acilan kisayola panodan metin girdi mi; girdiyse klavye o metni ogrenmez (sifre olabilir). */
    @JvmStatic @Volatile var lastUsedClip = false
        private set

    /** Testler icin: dolu ise ShortcutStore yerine bu tablo kullanilir. */
    @JvmStatic var testShortcuts: Map<String, String>? = null

    @JvmStatic
    fun expansionFor(ctx: Context, typed: String, locale: Locale?): String? {
        lastUsedClip = false
        val table = testShortcuts
        return expansionFor(typed, locale ?: Locale.getDefault()) { key ->
            if (table != null) table[key] else ShortcutStore.lookup(ctx, key)
        }?.let { lastUsedClip = CLIP in it; fillNow(ctx, it) }
    }

    /** Degiskenler su anki tarih, saat ve panodaki metinle dolar. */
    @JvmStatic
    fun fillNow(ctx: Context, text: String): String = fillVariables(text, java.util.Date()) { clipText(ctx) }

    private fun clipText(ctx: Context): String = try {
        val manager = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        manager.primaryClip?.takeIf { it.itemCount > 0 && it.description?.hasMimeType("text/*") == true }
            ?.getItemAt(0)?.coerceToText(ctx)?.toString()?.take(MAX_CLIP) ?: ""
    } catch (_: Exception) { "" } // pano okunamazsa kisayol yine acilsin

    /** Metindeki %tarih% (11.12.2026) ve %saat% (20:15) yerine o anki tarih ve saat, %pano% yerine son kopyalanan
     *  metin yazilir (fikir: LeanType, GPL-3.0; kod bizim). Pano en son girer: icindeki %tarih% degismez. */
    fun fillVariables(text: String, now: java.util.Date, clip: () -> String = { "" }): String {
        if ('%' !in text) return text
        return text
            .replace("%tarih%", java.text.SimpleDateFormat("dd.MM.yyyy", Locale.ROOT).format(now))
            .replace("%saat%", java.text.SimpleDateFormat("HH:mm", Locale.ROOT).format(now))
            .let { if (CLIP in it) it.replace(CLIP, clip()) else it }
    }

    private const val CLIP = "%pano%"

    /** Once birebir; olmazsa kucuk harfle arar ve yazilanin ilk harfi buyukse sonucun ilk harfini buyutur. */
    fun expansionFor(typed: String, locale: Locale, lookup: (String) -> String?): String? {
        if (typed.isEmpty()) return null
        lookup(typed)?.let { return it }
        val lower = typed.lowercase(locale)
        if (lower == typed) return null
        val text = lookup(lower) ?: return null
        return if (typed[0].isUpperCase()) text.replaceFirstChar { it.titlecase(locale) } else text
    }
}
