package com.nexora.android.engine.input

/**
 * Cómo se mueve el cursor con el dedo.
 *
 * Los dos modos existen porque un RTS no se juega igual en un móvil pequeño que
 * en una tableta, y porque el mismo juego admite las dos formas:
 *
 * - [DIRECT] imita un ratón absoluto: el cursor salta al punto tocado. Es
 *   inmediato y no necesita calibrar nada, pero el dedo tapa justo lo que se
 *   quiere seleccionar.
 * - [TRACKPAD] imita la superficie de un portátil: el dedo se apoya en
 *   cualquier sitio y el cursor se mueve **relativamente**, con lo que nunca
 *   queda debajo de la yema. A cambio hay que "empujar" el cursor y el gesto
 *   de arrastre deja de servir para el recuadro de selección.
 */
enum class PointerMode(
    /** Identificador estable: se guarda en base de datos. */
    val id: String,
    /** Nombre corto para el editor. */
    val label: String,
    /** Explicación de una línea, para el editor. */
    val description: String,
) {

    DIRECT(
        id = "direct",
        label = "Táctil directo",
        description = "El cursor salta al punto que tocas.",
    ),

    TRACKPAD(
        id = "trackpad",
        label = "Trackpad",
        description = "Arrastra para mover el cursor; toca para hacer clic.",
    ),
    ;

    companion object {

        /** Traduce el identificador guardado; [DIRECT] si no se reconoce. */
        fun fromId(id: String?): PointerMode =
            entries.firstOrNull { it.id == id } ?: DIRECT
    }
}

/**
 * Botón que dispara el toque simple de la pantalla.
 *
 * En un RTS el clic izquierdo selecciona y el derecho da órdenes (mover,
 * atacar, recoger). Con un solo dedo disponible, la capa táctil no puede
 * adivinar cuál quiere el jugador en cada momento: por eso hay un botón que
 * alterna entre los dos y el resto de gestos respeta esa elección.
 */
enum class ClickMode(
    val id: String,
    val label: String,
    /** Texto del botón flotante, que tiene que caber en un círculo pequeño. */
    val shortLabel: String,
) {

    LEFT(id = "left", label = "Clic izquierdo", shortLabel = "IZQ"),

    RIGHT(id = "right", label = "Clic derecho", shortLabel = "DER"),
    ;

    /** El otro modo: lo que hace el botón al tocarlo. */
    fun toggled(): ClickMode = if (this == LEFT) RIGHT else LEFT

    companion object {

        /** Traduce el identificador guardado; [LEFT] si no se reconoce. */
        fun fromId(id: String?): ClickMode =
            entries.firstOrNull { it.id == id } ?: LEFT
    }
}
