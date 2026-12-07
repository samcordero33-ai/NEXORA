package com.nexora.android.control.model

import com.nexora.android.control.data.local.ControlButtonEntity
import com.nexora.android.control.data.local.ControlProfileEntity
import com.nexora.android.control.data.local.layoutFrom
import com.nexora.android.control.data.local.toEntities
import com.nexora.android.engine.input.PointerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del modelo de la disposición táctil y de su paso por base de datos.
 *
 * Kotlin puro: las entidades no necesitan el código generado por Room para
 * construirse, así que el mapeo se prueba igual que el modelo.
 */
class ControlLayoutTest {

    @Test
    fun `la disposicion por defecto es el perfil de raton`() {
        val layout = ControlLayout.defaults("game")

        // Desde la Fase 16 la ficha de la biblioteca abre con el perfil de
        // ratón: es el que necesita un juego de estrategia recién escaneado.
        assertEquals(ControlPreset.MOUSE_RTS_CLICKS, layout.preset)
        assertEquals(ControlPreset.DEFAULT, layout.preset)
        assertEquals(
            listOf(ControlAction.CLICK_MODE, ControlAction.ESCAPE),
            layout.controls.map { it.action },
        )
        assertEquals(2, layout.visibleCount)
    }

    @Test
    fun `el perfil clasico conserva todas sus acciones`() {
        val layout = ControlLayout.defaults("game", ControlPreset.CLASSIC)

        assertEquals(ControlPreset.CLASSIC.actions, layout.controls.map { it.action })
        assertTrue(layout.controlFor(ControlAction.DPAD)?.visible == true)
        assertFalse(layout.controlFor(ControlAction.JOYSTICK)?.visible == true)
    }

    @Test
    fun `las coordenadas y el tamano se recortan a limites utilizables`() {
        val control = HudControl(
            action = ControlAction.SHIFT,
            centerX = 1.8f,
            centerY = -0.4f,
            size = 2f,
        ).clamped()

        assertEquals(1f, control.centerX)
        assertEquals(0f, control.centerY)
        assertEquals(ControlLayout.MAX_SIZE, control.size)
    }

    @Test
    fun `cambiar un boton conserva el orden de la lista`() {
        val layout = ControlLayout.defaults("game", ControlPreset.CLASSIC)
        val moved = layout.controlFor(ControlAction.ATTACK_MOVE)!!.copy(centerX = 0.5f)

        val updated = layout.withControl(moved)

        assertEquals(ControlPreset.CLASSIC.actions, updated.controls.map { it.action })
        assertEquals(0.5f, updated.controlFor(ControlAction.ATTACK_MOVE)!!.centerX)
        assertEquals(layout.controls.size, updated.controls.size)
    }

    // --- Perfil "Mouse RTS (Solo Clics)" ------------------------------------

    @Test
    fun `el perfil Mouse RTS trae solo dos botones visibles`() {
        val layout = ControlLayout.defaults("game", ControlPreset.MOUSE_RTS_CLICKS)

        assertEquals(
            listOf(ControlAction.CLICK_MODE, ControlAction.ESCAPE),
            layout.controls.map { it.action },
        )
        assertEquals(2, layout.visibleCount)
        // Sin teclado: los botones de grupo no deben existir siquiera.
        assertEquals(null, layout.controlFor(ControlAction.CONTROL_GROUP_1))
    }

    @Test
    fun `el perfil Mouse RTS es mas transparente y activa el desplazamiento por bordes`() {
        val layout = ControlLayout.defaults("game", ControlPreset.MOUSE_RTS_CLICKS)

        assertTrue(layout.overlayOpacity < ControlLayout.DEFAULT_OPACITY)
        assertTrue(layout.edgeScrollEnabled)
        assertTrue(layout.dragBoxEnabled)
        assertEquals(PointerMode.DIRECT, layout.pointerMode)
    }

    @Test
    fun `los dos botones del perfil RTS van a la esquina inferior derecha`() {
        val layout = ControlLayout.defaults("game", ControlPreset.MOUSE_RTS_CLICKS)

        layout.controls.forEach { control ->
            assertTrue(
                "${control.action.id} deberia estar a la derecha",
                control.centerX > 0.8f,
            )
            assertTrue(
                "${control.action.id} deberia estar abajo",
                control.centerY > 0.6f,
            )
            // Pequeños: no pueden tapar el campo de batalla.
            assertTrue("${control.action.id} es demasiado grande", control.size <= 0.12f)
        }
    }

    @Test
    fun `cambiar de perfil respeta la transparencia que el usuario ajusto`() {
        val personalizado = ControlLayout.defaults("game")
            .copy(overlayOpacity = 0.42f)

        val cambiado = personalizado.withPreset(ControlPreset.MOUSE_RTS_CLICKS)

        assertEquals(0.42f, cambiado.overlayOpacity)
        assertEquals(ControlPreset.MOUSE_RTS_CLICKS, cambiado.preset)
        assertEquals(
            ControlPreset.MOUSE_RTS_CLICKS.actions,
            cambiado.controls.map { it.action },
        )
    }

    @Test
    fun `cambiar de perfil con la transparencia intacta adopta la del preset`() {
        val intacto = ControlLayout.defaults("game", ControlPreset.MOUSE_RTS_CLICKS)

        val cambiado = intacto.withPreset(ControlPreset.CLASSIC)

        assertEquals(ControlLayout.DEFAULT_OPACITY, cambiado.overlayOpacity)
        assertEquals(PointerMode.DIRECT, cambiado.pointerMode)
    }

    // --- Persistencia -------------------------------------------------------

    @Test
    fun `una accion desconocida en la base de datos se descarta sin romper la lectura`() {
        val layout = layoutFrom(
            gameId = "game",
            profile = ControlProfileEntity(
                gameId = "game",
                presetId = ControlPreset.CLASSIC.id,
                pointerMode = PointerMode.DIRECT.id,
                overlayOpacity = ControlLayout.DEFAULT_OPACITY,
                dragBoxEnabled = true,
                updatedAt = 1L,
            ),
            buttons = listOf(
                ControlButtonEntity(
                    gameId = "game",
                    actionId = "group_1",
                    centerX = 0.4f,
                    centerY = 0.6f,
                    size = 0.2f,
                    visible = false,
                ),
                ControlButtonEntity(
                    gameId = "game",
                    actionId = "no_existe",
                    centerX = 0f,
                    centerY = 0f,
                    size = 0.1f,
                    visible = true,
                ),
            ),
        )

        assertEquals(ControlPreset.CLASSIC.actions.size, layout.controls.size)
        assertEquals(0.4f, layout.controlFor(ControlAction.CONTROL_GROUP_1)!!.centerX)
        assertFalse(layout.controlFor(ControlAction.CONTROL_GROUP_1)!!.visible)
        assertEquals(
            ControlAction.SHIFT.defaultCenterX,
            layout.controlFor(ControlAction.SHIFT)!!.centerX,
        )
    }

    @Test
    fun `guardar y leer devuelve la misma disposicion`() {
        val original = ControlLayout.defaults("game", ControlPreset.CLASSIC)
            .withControl(
                HudControl(
                    action = ControlAction.CONTROL_GROUP_2,
                    centerX = 0.31f,
                    centerY = 0.72f,
                    size = 0.18f,
                    visible = false,
                ),
            )
            .copy(overlayOpacity = 0.4f, dragBoxEnabled = false)

        val (profile, buttons) = original.toEntities(updatedAt = 1_700_000_000_000L)
        val restored = layoutFrom(
            gameId = "game",
            profile = profile,
            buttons = buttons,
        )

        assertEquals(original.controls, restored.controls)
        assertEquals(0.4f, restored.overlayOpacity)
        assertFalse(restored.dragBoxEnabled)
        assertEquals(1_700_000_000_000L, restored.updatedAtMillis)
    }

    @Test
    fun `guardar y leer conserva el perfil y el modo de puntero`() {
        val original = ControlLayout.defaults("game", ControlPreset.MOUSE_RTS_CLICKS)
            .copy(pointerMode = PointerMode.TRACKPAD)

        val (profile, buttons) = original.toEntities(updatedAt = 7L)
        val restored = layoutFrom("game", profile, buttons)

        assertEquals(ControlPreset.MOUSE_RTS_CLICKS, restored.preset)
        assertEquals(PointerMode.TRACKPAD, restored.pointerMode)
        assertEquals(original.controls, restored.controls)
        assertEquals("mouse_rts_clicks", profile.presetId)
        assertEquals("trackpad", profile.pointerMode)
    }

    @Test
    fun `un juego sin perfil guardado usa la transparencia del preset por defecto`() {
        val layout = layoutFrom(
            gameId = "game",
            profile = null,
            buttons = emptyList(),
        )

        assertEquals(ControlPreset.DEFAULT.overlayOpacity, layout.overlayOpacity)
        assertTrue(layout.dragBoxEnabled)
        assertEquals(ControlPreset.DEFAULT, layout.preset)
    }

    @Test
    fun `el perfil guardado manda sobre los valores por defecto`() {
        val layout = layoutFrom(
            gameId = "game",
            profile = ControlProfileEntity(
                gameId = "game",
                presetId = ControlPreset.MOUSE_RTS_CLICKS.id,
                pointerMode = PointerMode.TRACKPAD.id,
                overlayOpacity = 0.25f,
                dragBoxEnabled = false,
                updatedAt = 42L,
            ),
            buttons = emptyList(),
        )

        assertEquals(0.25f, layout.overlayOpacity)
        assertFalse(layout.dragBoxEnabled)
        assertEquals(ControlPreset.MOUSE_RTS_CLICKS, layout.preset)
        assertEquals(PointerMode.TRACKPAD, layout.pointerMode)
    }

    @Test
    fun `un preset desconocido cae al de fabrica en vez de romper la lectura`() {
        val layout = layoutFrom(
            gameId = "game",
            profile = ControlProfileEntity(
                gameId = "game",
                presetId = "perfil_del_futuro",
                pointerMode = "modo_raro",
                overlayOpacity = 0.5f,
                dragBoxEnabled = true,
                updatedAt = 1L,
            ),
            buttons = emptyList(),
        )

        assertEquals(ControlPreset.DEFAULT, layout.preset)
        assertEquals(PointerMode.DIRECT, layout.pointerMode)
        assertEquals(ControlPreset.DEFAULT.actions, layout.controls.map { it.action })
    }

    // --- Identificadores ----------------------------------------------------

    @Test
    fun `los identificadores de accion son estables y unicos`() {
        val ids = ControlAction.ALL.map { it.id }

        assertEquals(ids.size, ids.distinct().size)
        ControlAction.ALL.forEach { action ->
            assertEquals(action, ControlAction.fromId(action.id))
        }
        assertEquals(null, ControlAction.fromId("inventado"))
        assertEquals(null, ControlAction.fromId(null))
    }

    @Test
    fun `los identificadores de preset son estables y unicos`() {
        val ids = ControlPreset.ALL.map { it.id }

        assertEquals(ids.size, ids.distinct().size)
        ControlPreset.ALL.forEach { preset ->
            assertEquals(preset, ControlPreset.fromId(preset.id))
        }
        assertEquals(ControlPreset.DEFAULT, ControlPreset.fromId("inventado"))
        assertEquals(ControlPreset.DEFAULT, ControlPreset.fromId(null))
    }

    @Test
    fun `ningun preset comparte identificador de accion con otro`() {
        val rts = ControlPreset.MOUSE_RTS_CLICKS.actions.map { it.id }.toSet()
        val clasico = ControlPreset.CLASSIC.actions.map { it.id }.toSet()

        assertNotEquals(rts, clasico)
        assertTrue(rts.intersect(clasico).isEmpty())
    }
}
