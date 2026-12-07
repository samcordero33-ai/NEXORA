package com.nexora.android.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/*
 * NEXORA nace oscura: es un launcher de juegos y un fondo claro arruina tanto la
 * estética como el consumo en pantallas OLED durante sesiones largas. Aun así,
 * el tema claro existe porque hay quien usa la tableta a pleno sol y lo pide en
 * Ajustes Globales. Los dos esquemas comparten acento: el azul eléctrico
 * funciona igual sobre #0B0F17 y sobre #F2F5FA.
 */
private val NexoraDarkColorScheme = darkColorScheme(
    primary = NexoraAccent,
    onPrimary = NexoraOnAccent,
    primaryContainer = NexoraAccent.copy(alpha = 0.18f),
    onPrimaryContainer = NexoraAccentAlt,

    secondary = NexoraAccentAlt,
    onSecondary = NexoraBackground,
    secondaryContainer = NexoraAccentAlt.copy(alpha = 0.14f),
    onSecondaryContainer = NexoraAccentAlt,

    tertiary = NexoraSuccess,
    onTertiary = NexoraBackground,

    background = NexoraBackground,
    onBackground = NexoraTextPrimary,

    surface = NexoraSurface,
    onSurface = NexoraTextPrimary,
    surfaceVariant = NexoraSurfaceElevated,
    onSurfaceVariant = NexoraTextSecondary,
    surfaceTint = Color.Transparent,

    outline = NexoraBorder,
    outlineVariant = NexoraBorder,

    error = NexoraDanger,
    onError = NexoraOnAccent,
)

private val NexoraLightColorScheme = lightColorScheme(
    primary = NexoraAccent,
    onPrimary = NexoraOnAccent,
    primaryContainer = Color(0xFFDCE9FB),
    onPrimaryContainer = Color(0xFF0B3D8C),

    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF075985),

    tertiary = Color(0xFF15803D),
    onTertiary = Color.White,

    background = NexoraLightBackground,
    onBackground = NexoraLightTextPrimary,

    surface = NexoraLightSurface,
    onSurface = NexoraLightTextPrimary,
    surfaceVariant = NexoraLightSurfaceElevated,
    onSurfaceVariant = NexoraLightTextSecondary,
    surfaceTint = Color.Transparent,

    outline = NexoraLightBorder,
    outlineVariant = NexoraLightBorder,

    error = Color(0xFFB91C1C),
    onError = Color.White,
)

/**
 * Tokens semánticos de NEXORA.
 *
 * Se mantienen para el código que necesita un color fuera de un `@Composable`
 * (por ejemplo `colorForStatus`). Dentro de la composición conviene
 * `MaterialTheme.colorScheme`, que sí responde al tema claro.
 */
@Immutable
object NexoraTokens {
    val background: Color get() = NexoraBackground
    val card: Color get() = NexoraSurface
    val cardBorder: Color get() = NexoraBorder
    val textPrimary: Color get() = NexoraTextPrimary
    val textSecondary: Color get() = NexoraTextSecondary
    val accent: Color get() = NexoraAccent
    val accentAlt: Color get() = NexoraAccentAlt
    val warning: Color get() = NexoraWarning
    val success: Color get() = NexoraSuccess
    val danger: Color get() = NexoraDanger
    val console: Color get() = NexoraConsole
}

/**
 * Tema de la aplicación.
 *
 * @param darkTheme `true` para el esquema oscuro (por defecto), `false` para el
 *   claro. Lo decide Ajustes Globales y lo aplica `MainActivity`.
 */
@Composable
fun NexoraTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) NexoraDarkColorScheme else NexoraLightColorScheme,
        typography = NexoraTypography,
        content = content,
    )
}
