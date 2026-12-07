// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/** Kisayol ekle / duzenle / toplu ekle ekrani. Klavye panelinden (⚡) acilir. */
class ShortcutEditActivity : Activity() {
    companion object {
        const val EXTRA_MODE = "mode"
        const val EXTRA_SHORTCUT = "shortcut"
        const val EXTRA_TEXT = "text"
        const val MODE_ADD = "add"
        const val MODE_EDIT = "edit"
        const val MODE_BULK = "bulk"
        private const val REQ_CSV = 41
    }

    private lateinit var bulkBox: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_ADD
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(24), dp(20), dp(20)) }
        setContentView(ScrollView(this).apply { addView(root) })
        if (mode == MODE_BULK) buildBulk(root) else buildSingle(root, mode)
    }

    private fun buildSingle(root: LinearLayout, mode: String) {
        val old = if (mode == MODE_EDIT) Shortcut(intent.getStringExtra(EXTRA_SHORTCUT) ?: "", intent.getStringExtra(EXTRA_TEXT) ?: "") else null
        root.addView(title(if (old != null) "Kısayolu düzenle" else "Yeni kısayol"))
        root.addView(label("Kısayol (boşluksuz, ör. slm)"))
        val key = edit(singleLine = true).apply { setText(old?.shortcut ?: "") }
        root.addView(key)
        root.addView(label("Yazılacak metin"))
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
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_CSV || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val text = try {
            contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        } catch (e: Exception) { null }
        if (text == null) toast("Dosya okunamadı.") else importText(text)
    }

    private fun importText(text: String) {
        val result = ShortcutBulkParser.parse(text)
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

    private fun title(t: String) = TextView(this).apply { text = t; setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f); typeface = Typeface.DEFAULT_BOLD; setPadding(0, 0, 0, dp(12)) }
    private fun label(t: String) = TextView(this).apply { text = t; setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f); setPadding(0, dp(12), 0, dp(4)) }
    private fun edit(singleLine: Boolean) = EditText(this).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
        inputType = if (singleLine) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        else InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
    }
    private fun button(t: String, onClick: () -> Unit) = Button(this).apply {
        text = t; setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f); isAllCaps = false
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) }
    }
    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
