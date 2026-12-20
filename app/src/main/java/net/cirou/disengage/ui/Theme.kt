package net.cirou.disengage.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp
import net.cirou.disengage.R

private val Light = lightColorScheme(
    primary = Color(0xFF1F4D3F),
    onPrimary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE8DF),
    onSecondaryContainer = Color(0xFF12332A),
    tertiaryContainer = Color(0xFFF9E5AB),
    onTertiaryContainer = Color(0xFF2B2003),
    background = Color(0xFFFAF7F1),
    onBackground = Color(0xFF1C211E),
    surface = Color(0xFFFAF7F1),
    onSurface = Color(0xFF1C211E),
    surfaceVariant = Color(0xFFE9E5DB),
    onSurfaceVariant = Color(0xFF545B56),
    outline = Color(0xFF747B76),
    outlineVariant = Color(0xFFB9C4BC),
    errorContainer = Color(0xFFF7DDD0),
    onErrorContainer = Color(0xFF54220C),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9FD3BE),
    onPrimary = Color(0xFF0B3126),
    secondaryContainer = Color(0xFF24443A),
    onSecondaryContainer = Color(0xFFD3E9DE),
    tertiaryContainer = Color(0xFFE6D49C),
    onTertiaryContainer = Color(0xFF2B2003),
    background = Color(0xFF121614),
    onBackground = Color(0xFFE4E7E3),
    surface = Color(0xFF121614),
    onSurface = Color(0xFFE4E7E3),
    surfaceVariant = Color(0xFF2B322E),
    onSurfaceVariant = Color(0xFFB2BAB4),
    outline = Color(0xFF8C948F),
    outlineVariant = Color(0xFF47514B),
    errorContainer = Color(0xFF5A2A15),
    onErrorContainer = Color(0xFFFADCCD),
)

/** Stile delle frasi durante l'attesa: il font dei titoli di cirou.app, inclinato da Compose (licenza in store/Urbanist-OFL.txt). */
val PhraseStyle = TextStyle(
    fontFamily = FontFamily(Font(R.font.urbanist_medium, FontWeight.Medium)),
    fontWeight = FontWeight.Medium,
    fontStyle = FontStyle.Italic,
    fontSize = 26.sp,
    lineHeight = 32.sp,
    lineBreak = LineBreak.Heading,
)

@Composable
fun DisengageTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)

/** 75_000 → "1:15". Arrotonda per eccesso, così lo zero compare solo alla fine. */
fun clock(ms: Long): String {
    val seconds = (ms + 999) / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
