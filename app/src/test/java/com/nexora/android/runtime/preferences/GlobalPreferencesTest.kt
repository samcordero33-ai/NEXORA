package com.nexora.android.runtime.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pruebas de las preferencias globales.
 *
 * El brillo y la RAM vienen de una base de datos y de dos `Slider` que redondean
 * a enteros: los límites tienen que estar en el modelo, no en la UI, o un valor
 * corrupto deja la pantalla en negro o pide 64 GB.
 */
class GlobalPreferencesTest {

    @Test
    fun `los valores de fabrica son brillo completo y cuatro gigas`() {
        val prefs = GlobalPreferences.DEFAULT

        assertEquals(1f, prefs.brightness, 0.001f)
        assertEquals(GlobalPreferences.DEFAULT_RAM_GB, prefs.ramGb)
        assertEquals(AppTheme.DARK, prefs.theme)
    }

    @Test
    fun `un brillo fuera de rango se recorta`() {
        assertEquals(
            GlobalPreferences.MIN_BRIGHTNESS,
            GlobalPreferences.DEFAULT.copy(brightness = -3f).normalized().brightness,
            0.001f,
        )
        assertEquals(
            1f,
            GlobalPreferences.DEFAULT.copy(brightness = 8f).normalized().brightness,
            0.001f,
        )
    }

    @Test
    fun `la ram se recorta a los limites del selector`() {
        assertEquals(
            GlobalPreferences.MIN_RAM_GB,
            GlobalPreferences.DEFAULT.copy(ramGb = 0).normalized().ramGb,
        )
        assertEquals(
            GlobalPreferences.MAX_RAM_GB,
            GlobalPreferences.DEFAULT.copy(ramGb = 64).normalized().ramGb,
        )
    }

    @Test
    fun `normalizar no toca los valores validos`() {
        val prefs = GlobalPreferences(brightness = 0.6f, ramGb = 6, theme = AppTheme.LIGHT)

        assertEquals(prefs, prefs.normalized())
    }
}
