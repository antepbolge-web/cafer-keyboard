// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.Setting
import helium314.keyboard.settings.dialogs.ThreeButtonAlertDialog
import helium314.keyboard.settings.preferences.Preference

/** Keyboard (Cafer): Gorunum > Tasarim satiri; listede her tasarimin yaninda kucuk klavye ornegi. */
@Composable
fun CaferDesignPreference(setting: Setting) {
    val prefs = LocalContext.current.prefs()
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val current = CaferDesigns.find(prefs.getString(CaferDesigns.PREF_KEY, CaferDesigns.DEFAULT)!!)
    Preference(name = setting.title, description = current?.name, onClick = { showDialog = true })
    if (!showDialog) return
    ThreeButtonAlertDialog(
        onDismissRequest = { showDialog = false },
        onConfirmed = { },
        confirmButtonText = null,
        title = { Text(setting.title) },
        content = {
            CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyLarge) {
                LazyColumn {
                    items(CaferDesigns.ALL) { d ->
                        val choose = { showDialog = false; CaferDesigns.apply(prefs, d.id) }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = choose).padding(horizontal = 8.dp).heightIn(min = 52.dp)
                        ) {
                            RadioButton(selected = d.id == current?.id, onClick = choose)
                            DesignSwatch(d)
                            Text(d.name, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        },
    )
}

/** Zemin + 2 sira x 3 tus: ust sira harf tuslari, alt sira islev tusu, harf tusu, vurgu ("git"). */
@Composable
private fun DesignSwatch(d: CaferDesigns.Design) {
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.size(width = 52.dp, height = 34.dp)
            .background(Color(d.background), RoundedCornerShape(7.dp))
            .border(1.dp, Color(0x22000000), RoundedCornerShape(7.dp))
            .padding(4.dp)
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            SwatchKey(d.key); SwatchKey(d.key); SwatchKey(d.key)
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            SwatchKey(d.functionalKey); SwatchKey(d.key); SwatchKey(d.accent)
        }
    }
}

@Composable
private fun RowScope.SwatchKey(color: Int) =
    androidx.compose.foundation.layout.Box(
        Modifier.weight(1f).fillMaxHeight().background(Color(color), RoundedCornerShape(2.dp))
    )
