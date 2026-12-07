package com.nexora.android.engine.input

/**
 * Cursor de un juego de estrategia sobre una superficie táctil.
 *
 * En el perfil "Mouse RTS" el dedo no es el puntero: el puntero es un cursor que
 * se mueve de forma **relativa** desde un trackpad. Eso obliga a llevar la
 * cuenta de dónde está en todo momento, porque cada clic —el del trackpad y el
 * de los dos botones flotantes— ocurre *en la posición del cursor*, no donde
 * toca el dedo.
 *
 * Es Kotlin puro y sin Compose a propósito: la aritmética del cursor (recorte a
 * los bordes, acumulación de deltas, recentrado al cambiar de tamaño) es lo que
 * más fácil se rompe y lo que peor se depura en un dispositivo, así que se
 * prueba en JVM.
 *
 * @param sensitivity Multiplicador del movimiento relativo. El trackpad es
 *   pequeño y la pantalla grande: con 1:1 habría que levantar el dedo cinco
 *   veces para cruzar el mapa.
 */
class RtsPointer(
    private val sensitivity: Float = DEFAULT_SENSITIVITY,
) {

    /** Posición actual del cursor, en píxeles de la superficie de juego. */
    var cursor: Vec2 = Vec2.ZERO
        private set

    /** Tamaño de la superficie; [Vec2.ZERO] mientras no se sepa. */
    var surface: Vec2 = Vec2.ZERO
        private set

    private var centered = false

    /**
     * Actualiza el tamaño de la superficie.
     *
     * La primera vez coloca el cursor en el centro; después solo lo recorta, para
     * que rotar la tableta o redimensionar la ventana no mande el cursor a una
     * esquina.
     */
    fun onSurfaceChanged(size: Vec2) {
        surface = size
        cursor = if (centered) clamp(cursor) else center()
        centered = true
    }

    /** Coloca el cursor en un punto absoluto (toque directo sobre el mapa). */
    fun moveTo(position: Vec2) {
        cursor = clamp(position)
    }

    /** Mueve el cursor de forma relativa (arrastre sobre el trackpad). */
    fun moveBy(delta: Vec2) {
        cursor = clamp(cursor + delta * sensitivity)
    }

    /** Devuelve el cursor al centro de la superficie. */
    fun reset() {
        cursor = center()
    }

    private fun center(): Vec2 = Vec2(surface.x / 2f, surface.y / 2f)

    /**
     * Recorta a la superficie.
     *
     * Se resta un píxel al máximo para que un clic en el borde derecho o inferior
     * siga cayendo dentro del área del juego y no en el marco de la ventana.
     */
    private fun clamp(point: Vec2): Vec2 = Vec2(
        x = point.x.coerceIn(0f, (surface.x - 1f).coerceAtLeast(0f)),
        y = point.y.coerceIn(0f, (surface.y - 1f).coerceAtLeast(0f)),
    )

    companion object {

        /** Sensibilidad por defecto del trackpad. */
        const val DEFAULT_SENSITIVITY = 1.8f
    }
}
