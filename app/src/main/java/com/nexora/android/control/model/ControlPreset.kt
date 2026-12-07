package com.nexora.android.control.model

import com.nexora.android.engine.input.PointerMode

/**
 * Perfiles de control que NEXORA ofrece de fábrica.
 *
 * Un preset no es solo "qué botones se ven": fija también cómo se comporta el
 * dedo sobre el mapa y qué transparencia tiene la capa. Eso importa porque el
 * mismo juego se controla de forma distinta según el género, y cambiar de
 * preset tiene que ser un toque, no reconfigurar diez ajustes a mano.
 *
 * @property id Identificador estable: se guarda en base de datos.
 * @property label Nombre que ve el usuario.
 * @property summary Para qué sirve, en una línea.
 * @property actions Botones que incluye, en orden de dibujado.
 * @property pointerMode Cómo se mueve el cursor con el dedo.
 * @property overlayOpacity Transparencia con la que nace el HUD.
 * @property dragBoxEnabled Si arrastrar con un dedo dibuja el recuadro.
 * @property edgeScrollEnabled Si acercar el cursor a un borde desplaza la
 *   cámara, que es como se recorre un mapa grande sin gestos adicionales.
 */
enum class ControlPreset(
    val id: String,
    val label: String,
    val summary: String,
    val actions: List<ControlAction>,
    val pointerMode: PointerMode,
    val overlayOpacity: Float,
    val dragBoxEnabled: Boolean,
    val edgeScrollEnabled: Boolean,
) {

    /**
     * Disposición completa: teclas de grupo, modificadora, ataque en movimiento,
     * ir al evento y una cruz de dirección. Es la que traía NEXORA y sigue
     * siendo la buena para jugar con teclado.
     */
    CLASSIC(
        id = "classic",
        label = "Clásico",
        summary = "Teclado y ratón: grupos, Shift, ataque en movimiento y D-Pad.",
        actions = listOf(
            ControlAction.CONTROL_GROUP_1,
            ControlAction.CONTROL_GROUP_2,
            ControlAction.CONTROL_GROUP_3,
            ControlAction.SHIFT,
            ControlAction.ATTACK_MOVE,
            ControlAction.GOTO_EVENT,
            ControlAction.DPAD,
            ControlAction.JOYSTICK,
        ),
        pointerMode = PointerMode.DIRECT,
        overlayOpacity = ControlLayout.DEFAULT_OPACITY,
        dragBoxEnabled = true,
        edgeScrollEnabled = false,
    ),

    /**
     * Solo ratón, para juegos de estrategia que no piden teclado —La Batalla
     * por la Tierra Media II entre ellos—.
     *
     * Deja la pantalla casi limpia: dos botones pequeños en la esquina inferior
     * derecha (alternar clic y Escape) y todo lo demás en el dedo. El cursor se
     * mueve tocando el mapa, el recuadro de selección sale de mantener pulsado
     * y arrastrar, y la cámara se desplaza con dos dedos o llevando el cursor
     * al borde.
     */
    MOUSE_RTS_CLICKS(
        id = "mouse_rts_clicks",
        label = "Mouse RTS (Solo Clics)",
        summary = "Solo ratón: mover, seleccionar con recuadro y dar órdenes.",
        actions = listOf(
            ControlAction.CLICK_MODE,
            ControlAction.ESCAPE,
        ),
        pointerMode = PointerMode.DIRECT,
        // Más transparente que el perfil clásico: aquí solo hay dos botones y
        // el jugador necesita ver el terreno, no la interfaz.
        overlayOpacity = 0.55f,
        dragBoxEnabled = true,
        edgeScrollEnabled = true,
    ),
    ;

    /** Botones que se dibujan de entrada, sin contar los ocultos. */
    val defaultControls: List<HudControl>
        get() = actions.map { HudControl.defaultOf(it) }

    companion object {

        /** Todos los presets, en el orden en que se ofrecen. */
        val ALL: List<ControlPreset> = entries.toList()

        /**
         * Preset de fábrica para un juego recién añadido.
         *
         * Desde la Fase 16 es el de ratón: la ficha de la biblioteca abre con
         * "Perfil: Mouse RTS (Solo Clics)" y es el que necesita un juego de
         * estrategia recién escaneado. El clásico sigue disponible en el
         * desplegable para quien juegue con teclado.
         */
        val DEFAULT: ControlPreset = MOUSE_RTS_CLICKS

        /** Traduce el identificador guardado; el de fábrica si no se reconoce. */
        fun fromId(id: String?): ControlPreset =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
