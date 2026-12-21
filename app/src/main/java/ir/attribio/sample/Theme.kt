package ir.attribio.sample

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SAMPLE_COLORS: ColorScheme = lightColorScheme(
    primary = Color(0xFF4E35BC),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE8FF),
    onPrimaryContainer = Color(0xFF2C1A75),
    secondary = Color(0xFF516477),
    background = Color(0xFFF7F8FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFEEF0F6),
    onSurface = Color(0xFF171B30),
    onSurfaceVariant = Color(0xFF52596C),
    outline = Color(0xFF757C8F),
)

@Composable
fun SampleTheme(content: @Composable () -> Unit): Unit {
    MaterialTheme(colorScheme = SAMPLE_COLORS, content = content)
}
