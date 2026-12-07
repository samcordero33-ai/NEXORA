package com.nexora.android.engine.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del cursor del perfil "Mouse RTS".
 *
 * Es aritmética pura, pero es la aritmética que decide **dónde cae cada clic**:
 * un error de un píxel en el recorte se convierte en órdenes dadas en el sitio
 * equivocado del mapa.
 */
class RtsPointerTest {

    private val surface = Vec2(1000f, 600f)

    @Test
    fun `la primera superficie coloca el cursor en el centro`() {
        val pointer = RtsPointer()

        pointer.onSurfaceChanged(surface)

        assertEquals(500f, pointer.cursor.x, 0.01f)
        assertEquals(300f, pointer.cursor.y, 0.01f)
    }

    @Test
    fun `un toque absoluto mueve el cursor al punto`() {
        val pointer = RtsPointer()
        pointer.onSurfaceChanged(surface)

        pointer.moveTo(Vec2(120f, 80f))

        assertEquals(120f, pointer.cursor.x, 0.01f)
        assertEquals(80f, pointer.cursor.y, 0.01f)
    }

    @Test
    fun `el cursor no se sale de la superficie por la izquierda ni por arriba`() {
        val pointer = RtsPointer()
        pointer.onSurfaceChanged(surface)

        pointer.moveTo(Vec2(-40f, -90f))

        assertEquals(0f, pointer.cursor.x, 0.01f)
        assertEquals(0f, pointer.cursor.y, 0.01f)
    }

    @Test
    fun `el cursor no se sale por la derecha ni por abajo`() {
        val pointer = RtsPointer()
        pointer.onSurfaceChanged(surface)

        pointer.moveTo(Vec2(5000f, 5000f))

        // Se resta un píxel para que un clic en el borde siga dentro del juego.
        assertEquals(999f, pointer.cursor.x, 0.01f)
        assertEquals(599f, pointer.cursor.y, 0.01f)
    }

    @Test
    fun `el movimiento relativo aplica la sensibilidad`() {
        val pointer = RtsPointer(sensitivity = 2f)
        pointer.onSurfaceChanged(surface)
        pointer.moveTo(Vec2(100f, 100f))

        pointer.moveBy(Vec2(10f, -5f))

        assertEquals(120f, pointer.cursor.x, 0.01f)
        assertEquals(90f, pointer.cursor.y, 0.01f)
    }

    @Test
    fun `varios arrastres cortos acumulan desplazamiento`() {
        val pointer = RtsPointer(sensitivity = 1f)
        pointer.onSurfaceChanged(surface)
        pointer.moveTo(Vec2(10f, 10f))

        repeat(5) { pointer.moveBy(Vec2(4f, 2f)) }

        assertEquals(30f, pointer.cursor.x, 0.01f)
        assertEquals(20f, pointer.cursor.y, 0.01f)
    }

    @Test
    fun `redimensionar recorta el cursor en vez de recentrarlo`() {
        val pointer = RtsPointer()
        pointer.onSurfaceChanged(surface)
        pointer.moveTo(Vec2(900f, 500f))

        pointer.onSurfaceChanged(Vec2(400f, 300f))

        assertEquals(399f, pointer.cursor.x, 0.01f)
        assertEquals(299f, pointer.cursor.y, 0.01f)
    }

    @Test
    fun `reset devuelve el cursor al centro de la superficie actual`() {
        val pointer = RtsPointer()
        pointer.onSurfaceChanged(surface)
        pointer.moveTo(Vec2(0f, 0f))

        pointer.reset()

        assertEquals(500f, pointer.cursor.x, 0.01f)
        assertEquals(300f, pointer.cursor.y, 0.01f)
    }

    @Test
    fun `sin superficie conocida el cursor se queda en el origen`() {
        val pointer = RtsPointer()

        pointer.moveBy(Vec2(50f, 50f))

        assertEquals(0f, pointer.cursor.x, 0.01f)
        assertEquals(0f, pointer.cursor.y, 0.01f)
        assertTrue(pointer.surface.length() == 0f)
    }
}
