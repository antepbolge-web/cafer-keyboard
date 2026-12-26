// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import helium314.keyboard.latin.utils.prefs

/** Kisayol ekle / duzenle / toplu ekle ekrani. Klavye panelinden (⚡) acilir. */
class ShortcutEditActivity : Activity() {
    companion object {
        const val EXTRA_MODE = "mode"
        const val EXTRA_SHORTCUT = "shortcut"
        const val EXTRA_TEXT = "text"
        const val MODE_ADD = "add"
        const val MODE_EDIT = "edit"
        const val MODE_BULK = "bulk"
        const val MODE_PROMPT = "prompt"
        private const val INK = 0xFF1D1D1F.toInt()
        private const val DIM = 0xFF5F6068.toInt()
        private const val BLUE = 0xFF0062CC.toInt()
        private const val GROUND = 0xFFF3F3F7.toInt()
        private const val REQ_CSV = 41
        private const val REQ_BACKUP = 42
        private const val REQ_RESTORE = 43
    }

    private lateinit var bulkBox: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_ADD
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(24), dp(20), dp(20)) }
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        window.decorView.setBackgroundColor(GROUND)
        setContentView(ScrollView(this).apply { fitsSystemWindows = true; addView(root) })
        when (mode) {
            MODE_BULK -> buildBulk(root)
            MODE_PROMPT -> buildPrompt(root)
            else -> buildSingle(root, mode)
        }
    }

    private fun buildPrompt(root: LinearLayout) {
        val oldName = intent.getStringExtra(EXTRA_SHORTCUT)
        root.addView(title(if (oldName != null) "Promptu düzenle" else "Yeni prompt"))
        root.addView(label("Kısa adı (ör. Özetle)"))
        val name = edit(singleLine = true).apply { setText(oldName ?: "") }
        root.addView(name)
        root.addView(label("Prompt\nSormasını istediğiniz yere {Hangi konu?} gibi bir soru yazın."))
        val value = edit(singleLine = false).apply { setText(intent.getStringExtra(EXTRA_TEXT) ?: ""); minLines = 5; gravity = Gravity.TOP }
        root.addView(value)
        root.addView(button("Kaydet") {
            val n = name.text.toString().trim()
            val v = value.text.toString()
            if (n.isEmpty() || v.isBlank()) { toast("Ad ve prompt boş olamaz."); return@button }
            PromptStore.put(prefs(), Prompt(n, v), oldName)
            toast("Kaydedildi: $n")
            finish()
        })
    }

    private fun buildSingle(root: LinearLayout, mode: String) {
        val old = if (mode == MODE_EDIT) Shortcut(intent.getStringExtra(EXTRA_SHORTCUT) ?: "", intent.getStringExtra(EXTRA_TEXT) ?: "") else null
        root.addView(title(if (old != null) "Kısayolu düzenle" else "Yeni kısayol"))
        root.addView(label("Kısayol (boşluksuz, ör. slm)"))
        val key = edit(singleLine = true).apply { setText(old?.shortcut ?: "") }
        root.addView(key)
        root.addView(label("Yazılacak metin\nSormasını istediğiniz yere {Kime?} yazın. Tarih için %tarih%, saat için %saat%, son kopyaladığınız yazı için %pano%."))
        val value = edit(singleLine = false).apply { setText(old?.text ?: ""); minLines = 3 }
        root.addView(value)
        root.addView(button("Kaydet") {
            val k = key.text.toString().trim()
            val v = value.text.toString().trim()
            when {
                k.isEmpty() || v.isEmpty() -> toast("Kısayol ve metin boş olamaz.")
                k.any { it.isWhitespace() } -> toast("Kısayolda boşluk olamaz.")
                else -> {
                    val new = Shortcut(k, v)
                    if (old != null) ShortcutStore.update(this, old, new) else ShortcutStore.add(this, new)
                    toast("Kaydedildi: $k")
                    finish()
                }
            }
        })
    }

    private fun buildBulk(root: LinearLayout) {
        root.addView(title("Toplu ekle"))
        root.addView(label("Her satıra bir kısayol yazın:\nslm = Selamünaleyküm\nExcel'den: \"CSV UTF-8\" olarak kaydedip Dosyadan seçin (A sütunu kısayol, B sütunu metin)."))
        bulkBox = edit(singleLine = false).apply { minLines = 8; gravity = Gravity.TOP }
        root.addView(bulkBox)
        root.addView(button("Ekle") { importText(bulkBox.text.toString()) })
        root.addView(button("Dosyadan (CSV)") {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/vnd.ms-excel"))
            startActivityForResult(i, REQ_CSV)
        })
        // Yedek: butun kisayollar tek JSON dosyasinda (Drive'a kaydedilir)
        root.addView(title("Yedek").apply { setPadding(0, dp(28), 0, 0) })
        root.addView(label("Bütün kısayollar tek dosyada (Drive'a kaydedin)."))
        val count = ShortcutStore.list(this).size
        root.addView(button("Yedekle ($count kısayol)") {
            if (count == 0) { toast("Yedeklenecek kısayol yok."); return@button }
            val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/json").putExtra(Intent.EXTRA_TITLE, ShortcutBackup.fileName())
            startActivityForResult(i, REQ_BACKUP)
        })
        root.addView(button("Yedekten yükle") {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/plain", "application/octet-stream"))
            startActivityForResult(i, REQ_RESTORE)
        })
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        if (requestCode == REQ_BACKUP) {
            val list = ShortcutStore.list(this)
            val ok = try {
                contentResolver.openOutputStream(uri, "wt")?.use { it.write(ShortcutBackup.toJson(list).toByteArray(Charsets.UTF_8)) } != null
            } catch (e: Exception) { false }
            toast(if (ok) "${list.size} kısayol yedeklendi." else "Yedek kaydedilemedi.")
            return
        }
        if (requestCode != REQ_CSV && requestCode != REQ_RESTORE) return
        val text = try {
            contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        } catch (e: Exception) { null }
        if (text == null) { toast("Dosya okunamadı."); return }
        if (requestCode == REQ_CSV) { importText(text); return }
        val result = ShortcutBackup.fromJson(text)
        if (result == null) toast("Bu dosya Keyboard yedeği değil.") else importResult(result)
    }

    private fun importText(text: String) = importResult(ShortcutBulkParser.parse(text))

    private fun importResult(result: BulkResult) {
        if (result.entries.isEmpty()) {
            toast("Okunabilen satır yok." + badInfo(result.badLines))
            return
        }
        val existing = ShortcutStore.existing(this, result.entries.map { it.shortcut })
        if (existing.isEmpty()) {
            save(result, overwrite = true, existing)
            return
        }
        AlertDialog.Builder(this)
            .setMessage("${existing.size} kısayol zaten var, üzerine yazılsın mı?")
            .setPositiveButton("Evet") { _, _ -> save(result, overwrite = true, existing) }
            .setNegativeButton("Atla") { _, _ -> save(result, overwrite = false, existing) }
            .show()
    }

    private fun save(result: BulkResult, overwrite: Boolean, existing: Set<String>) {
        var added = 0
        var skipped = 0
        result.entries.forEach {
            if (!overwrite && it.shortcut in existing) skipped++
            else { ShortcutStore.add(this, it); added++ }
        }
        AlertDialog.Builder(this)
            .setMessage("$added eklendi, $skipped atlandı, ${result.badLines.size} satır okunamadı" + badInfo(result.badLines))
            .setPositiveButton("Tamam") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun badInfo(lines: List<Int>) = if (lines.isEmpty()) "" else " (satır: ${lines.take(10).joinToString(", ")}${if (lines.size > 10) "…" else ""})"

    private fun title(t: String) = TextView(this).apply { text = t; setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f); setTextColor(INK); typeface = Typeface.DEFAULT_BOLD; setPadding(0, 0, 0, dp(12)) }
    private fun label(t: String) = TextView(this).apply { text = t; setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f); setTextColor(DIM); setPadding(dp(4), dp(12), dp(4), dp(6)) }
    private fun edit(singleLine: Boolean) = EditText(this).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
        setTextColor(INK)
        background = pill(0xFFFFFFFF.toInt(), 16, 0xFFD5D8E0.toInt())
        setPadding(dp(16), dp(12), dp(16), dp(12))
        inputType = if (singleLine) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
    }
    private fun button(t: String, onClick: () -> Unit) = Button(this).apply {
        text = t; setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f); isAllCaps = false
        setTextColor(0xFFFFFFFF.toInt())
        background = RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), pill(BLUE, 26), null)
        minHeight = dp(52); stateListAnimator = null
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
    }
    private fun pill(color: Int, radius: Int, line: Int? = null) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat(); if (line != null) setStroke(dp(1), line)
    }
    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
