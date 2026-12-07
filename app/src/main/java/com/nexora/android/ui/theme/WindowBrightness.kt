package com.nexora.android.ui.theme

import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.nexora.android.ui.runner.findActivity

/**
 * Aplica el brillo elegido en Ajustes Globales a la ventana de la Activity.
 *
 * Se usa `WindowManager.LayoutParams.screenBrightness`, que **solo afecta a esta
 * aplicación** y no toca el brillo del sistema: bajar el brillo de NEXORA no
 * debe dejar el móvil a oscuras al salir. `-1f` significa "lo que diga el
 * sistema" y es a lo que se vuelve al salir de la pantalla.
 *
 * Es un efecto real y no un filtro negro encima: el filtro ahorra batería en
 * OLED, pero también lava los colores del juego y no se puede desactivar desde
 * el panel del sistema.
 */
@Composable
fun WindowBrightnessEffect(brightness: Float) {
    val context = LocalContext.current
    val window = remember(context) { context.findActivity()?.window }

    DisposableEffect(window, brightness) {
        val previous = window?.attributes?.screenBrightness
        if (window != null) {
            window.attributes = window.attributes.apply {
                screenBrightness = brightness.coerceIn(0.01f, 1f)
            }
        }
        onDispose {
            if (window != null) {
                window.attributes = window.attributes.apply {
                    screenBrightness = previous ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
    }
}
