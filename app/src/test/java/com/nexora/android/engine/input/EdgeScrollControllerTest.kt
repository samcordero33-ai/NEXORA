package com.nexora.android.engine.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del desplazamiento de cámara por bordes.
 *
 * Es la parte del perfil "Mouse RTS" que no se puede comprobar a ojo: la
 * cámara se mueve sola y el jugador solo nota que el mapa se va. Aquí se fija
 * la relación entre profundidad en la franja, tiempo transcurrido y píxeles
 * desplazados.
 */
class EdgeScrollControllerTest {

    private val surface = Vec2(1000f, 1000f)

    private fun controller() = EdgeScrollController(
        EdgeScrollConfig(
            bandFraction = 0.06f,
            maxSpeedPxPerSecond = 1100f,
            maxStepSeconds = 0.05f,
        ),
    )

    @Test
    fun `el primer calculo solo fija la referencia temporal`() {
        val controller = controller()

        // Aunque el cursor ya esté en la esquina, no debe moverse nada: si no,
        // abrir el HUD con el cursor perdido arrancaría la cámara de golpe.
        val delta = controller.update(Vec2(0f, 0f), surface, nowMs = 0L)

        assertEquals(0f, delta.x, 0.001f)
        assertEquals(0f, delta.y, 0.001f)
    }

    @Test
    fun `el cursor en el centro no mueve la camara`() {
        val controller = controller()
        controller.update(Vec2(500f, 500f), surface, 0L)

        val delta = controller.update(Vec2(500f, 500f), surface, 50L)

        assertEquals(Vec2.ZERO, delta)
    }

    @Test
    fun `el borde izquierdo desplaza la camara hacia el origen`() {
        val controller = controller()
        controller.update(Vec2(0f, 500f), surface, 0L)

        val delta = controller.update(Vec2(0f, 500f), surface, 50L)

        // Franja de 60 px, cursor pegado al borde: profundidad 1, 1100 px/s
        // durante 50 ms.
        assertEquals(-55f, delta.x, 0.01f)
        assertEquals(0f, delta.y, 0.01f)
    }

    @Test
    fun `el borde derecho desplaza la camara hacia el final`() {
        val controller = controller()
        controller.update(Vec2(1000f, 500f), surface, 0L)

        val delta = controller.update(Vec2(1000f, 500f), surface, 50L)

        assertEquals(55f, delta.x, 0.01f)
        assertEquals(0f, delta.y, 0.01f)
    }

    @Test
    fun `la esquina mueve los dos ejes a la vez`() {
        val controller = controller()
        controller.update(Vec2(0f, 1000f), surface, 0L)

        val delta = controller.update(Vec2(0f, 1000f), surface, 50L)

        assertTrue("deberia ir hacia la izquierda", delta.x < 0f)
        assertTrue("deberia ir hacia abajo", delta.y > 0f)
    }

    @Test
    fun `acercarse al borde acelera de forma cuadratica`() {
        val controller = controller()

        // Profundidad 0,5: un cuarto de la velocidad máxima, hacia la izquierda
        // porque el cursor está en la mitad izquierda de la franja.
        controller.update(Vec2(30f, 500f), surface, 0L)
        val medio = controller.update(Vec2(30f, 500f), surface, 50L)

        // Profundidad 1: velocidad completa.
        controller.update(Vec2(0f, 500f), surface, 100L)
        val borde = controller.update(Vec2(0f, 500f), surface, 150L)

        assertEquals(-13.75f, medio.x, 0.01f)
        assertEquals(-55f, borde.x, 0.01f)
        assertTrue(
            "el borde debe ir mucho más rápido que media franja",
            borde.x < medio.x * 2f,
        )
    }

    @Test
    fun `el desplazamiento escala con el tiempo transcurrido`() {
        val controller = controller()
        controller.update(Vec2(0f, 500f), surface, 0L)

        val corto = controller.update(Vec2(0f, 500f), surface, 25L)
        val largo = controller.update(Vec2(0f, 500f), surface, 75L)

        assertEquals(corto.x * 2f, largo.x, 0.01f)
    }

    @Test
    fun `un salto de tiempo enorme no dispara la camara`() {
        val controller = controller()
        controller.update(Vec2(0f, 500f), surface, 0L)

        // Diez segundos después (pantalla apagada, app en segundo plano): el
        // paso se recorta a 50 ms en vez de mover 11 000 px.
        val delta = controller.update(Vec2(0f, 500f), surface, 10_000L)

        assertEquals(-55f, delta.x, 0.01f)
    }

    @Test
    fun `sin cursor o sin superficie no se mueve nada`() {
        val controller = controller()

        assertEquals(Vec2.ZERO, controller.update(null, surface, 0L))
        assertEquals(Vec2.ZERO, controller.update(Vec2(0f, 0f), Vec2.ZERO, 10L))
    }

    @Test
    fun `reset olvida la referencia temporal`() {
        val controller = controller()
        controller.update(Vec2(0f, 500f), surface, 0L)
        controller.reset()

        val delta = controller.update(Vec2(0f, 500f), surface, 50L)

        assertEquals(Vec2.ZERO, delta)
    }
}
