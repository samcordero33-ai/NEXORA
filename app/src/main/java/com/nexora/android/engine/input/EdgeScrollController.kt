package com.nexora.android.engine.input

/**
 * Ajustes del desplazamiento de cámara por bordes.
 *
 * @property bandFraction Ancho de la franja sensible, como fracción del lado
 *   correspondiente. Un 6 % de una pantalla de 1080 px son 65 px: suficiente
 *   para llegar con el pulgar sin robarle sitio al mapa.
 * @property maxSpeedPxPerSecond Velocidad de la cámara con el cursor pegado al
 *   borde.
 * @property maxStepSeconds Tope del intervalo que se tiene en cuenta. Si la
 *   pantalla se apaga o la app pasa a segundo plano, el primer cálculo no debe
 *   dar un salto de medio mapa.
 */
data class EdgeScrollConfig(
    val bandFraction: Float = 0.06f,
    val maxSpeedPxPerSecond: Float = 1100f,
    val maxStepSeconds: Float = 0.05f,
)

/**
 * Desplaza la cámara cuando el cursor se acerca al borde de la pantalla.
 *
 * Es el gesto que usan todos los RTS de escritorio: llevar el puntero a la
 * esquina y esperar a que el mapa se mueva. Aquí no hay puntero de verdad, así
 * que el cálculo es **por tiempo**: cada llamada a [update] devuelve cuánto
 * debe moverse la cámara desde la anterior.
 *
 * Es una clase pura y con estado mínimo (solo el instante del último cálculo),
 * así que se prueba en JVM sin pantalla ni reloj real.
 *
 * La velocidad crece con el cuadrado de la profundidad: rozar la franja mueve
 * la cámara despacio y pegar el cursor a la esquina la mueve rápido. Con una
 * rampa lineal, cualquier toque mínimamente cerca del borde ya disparaba el
 * mapa a toda velocidad y era imposible colocar una unidad con precisión.
 */
class EdgeScrollController(
    private val config: EdgeScrollConfig = EdgeScrollConfig(),
) {

    private var lastUpdateMs: Long? = null

    /**
     * Calcula el desplazamiento desde la llamada anterior.
     *
     * @param cursor Posición del cursor en píxeles; `null` si aún no hay cursor.
     * @param surface Tamaño del área de juego en píxeles.
     * @param nowMs Instante actual, en milisegundos monótonos.
     * @return Desplazamiento de cámara en píxeles; [Vec2.ZERO] si el cursor está
     *   en zona muerta o no hay datos.
     */
    fun update(cursor: Vec2?, surface: Vec2, nowMs: Long): Vec2 {
        if (cursor == null || surface.x <= 0f || surface.y <= 0f) {
            lastUpdateMs = nowMs
            return Vec2.ZERO
        }

        val previous = lastUpdateMs
        lastUpdateMs = nowMs

        // El primer cálculo solo sirve para fijar la referencia temporal: si se
        // devolviera movimiento, abrir el HUD con el cursor en una esquina
        // arrancaría la cámara de golpe.
        if (previous == null) return Vec2.ZERO

        val elapsedSeconds = ((nowMs - previous).coerceAtLeast(0L) / 1000f)
            .coerceAtMost(config.maxStepSeconds)
        if (elapsedSeconds <= 0f) return Vec2.ZERO

        val horizontal = axisVelocity(cursor.x, surface.x)
        val vertical = axisVelocity(cursor.y, surface.y)
        if (horizontal == 0f && vertical == 0f) return Vec2.ZERO

        return Vec2(
            x = horizontal * elapsedSeconds,
            y = vertical * elapsedSeconds,
        )
    }

    /** Olvida la referencia temporal (al pausar, salir o mover el HUD). */
    fun reset() {
        lastUpdateMs = null
    }

    /**
     * Velocidad de un eje, en píxeles por segundo, con signo.
     *
     * Negativo = la cámara se mueve hacia el origen (el contenido se desplaza a
     * la derecha); positivo = hacia el final del eje.
     */
    private fun axisVelocity(position: Float, length: Float): Float {
        if (length <= 0f) return 0f
        val band = length * config.bandFraction
        if (band <= 0f) return 0f

        val depth = when {
            position < band -> (band - position) / band
            position > length - band -> (position - (length - band)) / band
            else -> 0f
        }.coerceIn(0f, 1f)

        if (depth <= 0f) return 0f

        val direction = when {
            position < band -> -1f
            else -> 1f
        }
        return direction * depth * depth * config.maxSpeedPxPerSecond
    }
}
