// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.cafer

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import helium314.keyboard.latin.R
import helium314.keyboard.settings.IconOrImage

/** Ayar ekranlarinin macOS Tahoe gorunumu: gri zemin, beyaz yuvarlak kartlar, renkli simge kareleri. */
private val lightTahoe = lightColorScheme(
    primary = Color(0xFF0062CC), onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E8FB), onPrimaryContainer = Color(0xFF003A7A),
    secondary = Color(0xFF5C5C63), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE1E6EF), onSecondaryContainer = Color(0xFF1D1D1F),
    tertiary = Color(0xFF0062CC), onTertiary = Color.White,
    background = Color(0xFFF3F3F7), onBackground = Color(0xFF1D1D1F),
    surface = Color(0xFFF3F3F7), onSurface = Color(0xFF1D1D1F),
    surfaceVariant = Color(0xFFE4E6EC), onSurfaceVariant = Color(0xFF5F6068),
    surfaceTint = Color(0xFF0062CC),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF3F3F7), surfaceContainerHigh = Color(0xFFE9EBF1),
    surfaceContainerHighest = Color(0xFFE1E4EB),
    outline = Color(0xFF8E8E93), outlineVariant = Color(0xFFE0E2E8),
    error = Color(0xFFC9252D), onError = Color.White,
)

private val darkTahoe = darkColorScheme(
    primary = Color(0xFF6CAFFF), onPrimary = Color(0xFF00264D),
    primaryContainer = Color(0xFF1B3A5E), onPrimaryContainer = Color(0xFFD6E8FF),
    secondary = Color(0xFFB0B0B8), onSecondary = Color(0xFF1C1C1E),
    secondaryContainer = Color(0xFF33353C), onSecondaryContainer = Color(0xFFF2F2F7),
    tertiary = Color(0xFF6CAFFF), onTertiary = Color(0xFF00264D),
    background = Color(0xFF121215), onBackground = Color(0xFFF2F2F7),
    surface = Color(0xFF121215), onSurface = Color(0xFFF2F2F7),
    surfaceVariant = Color(0xFF2C2C31), onSurfaceVariant = Color(0xFFB0B0B8),
    surfaceTint = Color(0xFF6CAFFF),
    surfaceContainerLowest = Color(0xFF222226), surfaceContainerLow = Color(0xFF222226),
    surfaceContainer = Color(0xFF121215), surfaceContainerHigh = Color(0xFF2C2C31),
    surfaceContainerHighest = Color(0xFF37373D),
    outline = Color(0xFF8E8E93), outlineVariant = Color(0xFF38383E),
    error = Color(0xFFFF6961), onError = Color(0xFF3A0005),
)

fun tahoeColorScheme(dark: Boolean) = if (dark) darkTahoe else lightTahoe

val TahoeShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val cardShape = RoundedCornerShape(20.dp)

/** Bir ayar grubunun beyaz karti. */
@Composable
fun TahoeCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) { Column(content = content) }
}

/** Uzun listede tek satir: ilk ve son satirin koseleri yuvarlaktir, liste tek kart gibi gorunur. */
@Composable
fun TahoeListRow(first: Boolean, last: Boolean, content: @Composable () -> Unit) {
    val none = CornerSize(0.dp)
    Surface(
        modifier = Modifier.fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = if (first) 6.dp else 0.dp, bottom = if (last) 12.dp else 0.dp),
        shape = cardShape.copy(
            topStart = if (first) cardShape.topStart else none,
            topEnd = if (first) cardShape.topEnd else none,
            bottomStart = if (last) cardShape.bottomStart else none,
            bottomEnd = if (last) cardShape.bottomEnd else none,
        ),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column {
            if (!first) TahoeDivider()
            content()
        }
    }
}

@Composable
fun TahoeDivider() =
    HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outlineVariant)

private val tileColors = mapOf(
    R.drawable.ic_settings_languages to Color(0xFF007AFF),
    R.drawable.ic_settings_preferences to Color(0xFF6E6E76),
    R.drawable.ic_settings_appearance to Color(0xFF7D5BD9),
    R.drawable.ic_settings_toolbar to Color(0xFFE07A00),
    R.drawable.ic_settings_gesture to Color(0xFF2E9E4F),
    R.drawable.ic_settings_correction to Color(0xFFDB3B34),
    R.drawable.ic_settings_layout to Color(0xFF16909B),
    R.drawable.ic_dictionary to Color(0xFF9A6B3F),
    R.drawable.ic_settings_advanced to Color(0xFF4A4A52),
    R.drawable.ic_settings_about to Color(0xFF3A6FD8),
)

/** Ana sayfa simgeleri renkli kare ustunde beyaz; digerleri eskisi gibi. */
@Composable
fun TahoeIcon(@DrawableRes resId: Int, name: String?) {
    val tile = tileColors[resId]
    if (tile == null) {
        IconOrImage(resId, name, 32)
        return
    }
    Box(Modifier.size(34.dp).background(tile, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
        Icon(painterResource(resId), name, Modifier.size(22.dp), tint = Color.White)
    }
}
