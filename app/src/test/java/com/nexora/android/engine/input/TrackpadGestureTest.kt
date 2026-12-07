package com.nexora.android.engine.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del modo trackpad y del botón de clic conmutable.
 *
 * El modo directo ya está cubierto en [TouchGestureInterpreterTest]; aquí se
 * fija lo que cambia cuando el dedo deja de ser un ratón absoluto y pasa a ser
 * la superficie de un portátil.
 */
class TrackpadGestureTest {

    private fun interpreter(
        sensitivity: Float = 2f,
        bounds: Vec2? = null,
    ) = TouchGestureInterpreter(
        GestureConfig(
            touchSlopPx = 10f,
            longPressMs = 400L,
            tapMaxMs = 300L,
            dragBoxEnabled = true,
            pointerMode = PointerMode.TRACKPAD,
            trackpadSensitivity = sensitivity,
        ),
    ).also { it.surfaceBounds = bounds }

    @Test
    fun `el primer toque coloca el cursor si aun no existe`() {
        val interpreter = interpreter()

        val down = interpreter.onPointerDown(1L, Vec2(500f, 500f), 0L)

        assertEquals(listOf(InputEvent.CursorMove(Vec2(500f, 500f))), down)
        assertEquals(Vec2(500f, 500f), interpreter.cursor)
    }

    @Test
    fun `apoyar el dedo otra vez no arrastra el cursor al punto tocado`() {
        val interpreter = interpreter()
        interpreter.onPointerDown(1L, Vec2(500f, 500f), 0L)
        interpreter.onPointerUp(1L, Vec2(500f, 500f), 100L)

        val down = interpreter.onPointerDown(2L, Vec2(100f, 100f), 200L)

        assertEquals(emptyList<InputEvent>(), down)
        assertEquals(Vec2(500f, 500f), interpreter.cursor)
    }

    @Test
    fun `arrastrar mueve el cursor de forma relativa y multiplicada`() {
        val interpreter = interpreter(sensitivity = 2f)
        interpreter.onPointerDown(1L, Vec2(500f, 500f), 0L)

        val events = interpreter.onPointerMove(1L, Vec2(520f, 500f), 10L)

        // 20 px de dedo × 2 de sensibilidad.
        assertEquals(listOf(InputEvent.CursorMove(Vec2(540f, 500f))), events)
        assertEquals(Vec2(540f, 500f), interpreter.cursor)
    }

    @Test
    fun `arrastrar en trackpad no dibuja recuadro de seleccion`() {
        val interpreter = interpreter()
        interpreter.onPointerDown(1L, Vec2(500f, 500f), 0L)

        interpreter.onPointerMove(1L, Vec2(600f, 500f), 10L)

        assertNull(interpreter.selectionBox)
    }

    @Test
    fun `soltar tras arrastrar no hace clic`() {
        val interpreter = interpreter()
        interpreter.onPointerDown(1L, Vec2(500f, 500f), 0L)
        interpreter.onPointerMove(1L, Vec2(600f, 500f), 10L)

        val up = interpreter.onPointerUp(1L, Vec2(600f, 500f), 120L)

        assertEquals(emptyList<InputEvent>(), up)
    }

    @Test
    fun `tocar sin mover hace clic donde esta el cursor`() {
        val interpreter = interpreter()
        interpreter.onPointerDown(1L, Vec2(500f, 500f), 0L)

        val up = interpreter.onPointerUp(1L, Vec2(502f, 500f), 100L)

        assertEquals(
            listOf(
                InputEvent.CursorMove(Vec2(500f, 500f)),
                InputEvent.PrimaryClick(Vec2(500f, 500f)),
            ),
            up,
        )
    }

    @Test
    fun `el cursor se recorta al lienzo en modo trackpad`() {
        val interpreter = interpreter(bounds = Vec2(600f, 600f))
        interpreter.onPointerDown(1L, Vec2(500f, 500f), 0L)

        interpreter.onPointerMove(1L, Vec2(700f, 500f), 10L)

        // 200 px de dedo × 2 = 400 px de cursor, pero el lienzo acaba en 600.
        assertEquals(600f, interpreter.cursor!!.x, 0.01f)
    }

    @Test
    fun `el boton de clic conmuta entre izquierdo y derecho`() {
        val interpreter = interpreter()
        interpreter.primaryIsSecondary = true
        interpreter.onPointerDown(1L, Vec2(500f, 500f), 0L)

        val up = interpreter.onPointerUp(1L, Vec2(500f, 500f), 100L)

        assertEquals(
            listOf(
                InputEvent.CursorMove(Vec2(500f, 500f)),
                InputEvent.SecondaryClick(Vec2(500f, 500f)),
            ),
            up,
        )
    }

    @Test
    fun `mantener pulsado en trackpad sigue siendo clic derecho`() {
        val interpreter = interpreter()
        interpreter.onPointerDown(1L, Vec2(500f, 500f), 0L)

        val events = interpreter.onPointerMove(1L, Vec2(501f, 500f), 450L)

        assertEquals(
            listOf(
                InputEvent.CursorMove(Vec2(500f, 500f)),
                InputEvent.SecondaryClick(Vec2(500f, 500f)),
            ),
            events,
        )
    }

    @Test
    fun `dos dedos siguen desplazando la camara en modo trackpad`() {
        val interpreter = interpreter()
        interpreter.onPointerDown(1L, Vec2(400f, 400f), 0L)
        interpreter.onPointerDown(2L, Vec2(600f, 400f), 10L)

        // Los dos dedos avanzan lo mismo, 20 px por evento. El desplazamiento se
        // reparte entre dos llamadas porque `evdev` entrega un puntero cada vez;
        // con pasos mayores, el primer evento parece un pellizco y el gesto se
        // clasificaría como zoom.
        val events = interpreter.onPointerMove(1L, Vec2(420f, 400f), 30L) +
            interpreter.onPointerMove(2L, Vec2(620f, 400f), 30L)

        assertTrue(
            "el arrastre de dos dedos debe producir un paneo",
            events.any { it is InputEvent.CameraPan },
        )
    }

    @Test
    fun `el modo directo mantiene el comportamiento anterior`() {
        val directo = TouchGestureInterpreter(
            GestureConfig(touchSlopPx = 10f, dragBoxEnabled = true),
        )

        val down = directo.onPointerDown(1L, Vec2(120f, 120f), 0L)
        val up = directo.onPointerUp(1L, Vec2(121f, 120f), 80L)

        assertEquals(listOf(InputEvent.CursorMove(Vec2(120f, 120f))), down)
        assertEquals(
            listOf(
                InputEvent.CursorMove(Vec2(121f, 120f)),
                InputEvent.PrimaryClick(Vec2(121f, 120f)),
            ),
            up,
        )
    }
}
