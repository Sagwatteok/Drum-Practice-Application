package io.github.sagwatteok.drumpractice

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModelProvider
import io.github.sagwatteok.drumpractice.feature.diagnostics.PracticeScreen
import io.github.sagwatteok.drumpractice.feature.diagnostics.PracticeViewModel

private val practiceDarkColors = darkColorScheme(
    primary = Color(0xFFCAB1D7),
    onPrimary = Color(0xFF26192E),
    primaryContainer = Color(0xFF443852),
    onPrimaryContainer = Color(0xFFF5F3EE),
    secondary = Color(0xFFCAB1D7),
    onSecondary = Color(0xFF26192E),
    secondaryContainer = Color(0xFF2D253E),
    onSecondaryContainer = Color(0xFFF5F3EE),
    background = Color(0xFF171322),
    onBackground = Color(0xFFF5F3EE),
    surface = Color(0xFF171322),
    onSurface = Color(0xFFF5F3EE),
    surfaceVariant = Color(0xFF2D253E),
    onSurfaceVariant = Color(0xFFBDB3CD),
    surfaceContainerLow = Color(0xFF211B2D),
    surfaceContainer = Color(0xFF211B2D),
    surfaceContainerHigh = Color(0xFF2D253E),
    outline = Color(0xFF9D92A6),
    outlineVariant = Color(0xFF443852),
)

internal val landscapeLessonColors = practiceDarkColors.copy(
    background = Color(0xFF191A1F),
    surface = Color(0xFF191A1F),
    surfaceContainerLow = Color(0xFF232429),
    surfaceContainer = Color(0xFF232429),
    surfaceContainerHigh = Color(0xFF2C2D33),
    outline = Color(0xFF98999F),
    outlineVariant = Color(0xFF45464D),
    onBackground = Color(0xFFF4F3F1),
    onSurface = Color(0xFFF4F3F1),
    onSurfaceVariant = Color(0xFFC6C6CA),
)

private val practiceLightColors = lightColorScheme(
    primary = Color(0xFF624472),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5D8EB),
    onPrimaryContainer = Color(0xFF26192E),
    secondary = Color(0xFF5E506B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5D8EB),
    onSecondaryContainer = Color(0xFF26192E),
    background = Color(0xFFFCF8FC),
    onBackground = Color(0xFF261E32),
    surface = Color(0xFFFCF8FC),
    onSurface = Color(0xFF261E32),
    surfaceVariant = Color(0xFFEDE4F1),
    onSurfaceVariant = Color(0xFF5E506B),
    surfaceContainerLow = Color(0xFFF6EFF7),
    surfaceContainer = Color(0xFFF0E8F3),
    surfaceContainerHigh = Color(0xFFEDE4F1),
    outline = Color(0xFF756182),
    outlineVariant = Color(0xFFCFC0D6),
)

class MainActivity : ComponentActivity() {
    private val model by lazy { ViewModelProvider(this)[PracticeViewModel::class.java] }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) practiceDarkColors else practiceLightColors) {
                PracticeScreen(model)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        model.refresh()
    }

    override fun onStop() {
        if (!isChangingConfigurations) {
            model.audio.stop()
            model.rhythm.stop()
            model.stopMock()
        }
        super.onStop()
    }
}
