package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val AuraDarkColorScheme = darkColorScheme(
    primary = AuraCyan,
    onPrimary = VoidBlack,
    primaryContainer = ElevatedGlassSurface,
    onPrimaryContainer = PureMist,
    secondary = AuraViolet,
    onSecondary = PureMist,
    secondaryContainer = GlassCardSurface,
    onSecondaryContainer = SoftSlate,
    tertiary = AuraMagenta,
    onTertiary = PureMist,
    background = VoidBlack,
    onBackground = PureMist,
    surface = MidnightSurface,
    onSurface = PureMist,
    surfaceVariant = GlassCardSurface,
    onSurfaceVariant = SoftSlate,
    outline = AuraOutline,
    error = AuraError,
    onError = VoidBlack
)

@Composable
fun AuraVozTheme(
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else {
        AuraDarkColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AuraTypography,
        content = content
    )
}
