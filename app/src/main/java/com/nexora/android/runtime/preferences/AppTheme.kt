package com.nexora.android.runtime.preferences

/**
 * Tema de la aplicación.
 *
 * - [DARK] fuerza el tema oscuro (recomendado en sesiones largas de juego).
 * - [LIGHT] fuerza el tema claro (útil en exteriores, pantallas muy reflectantes).
 * - [SYSTEM] sigue la preferencia del sistema.
 */
enum class AppTheme(val wireValue: String, val label: String) {
    DARK("dark", "Oscuro"),
    LIGHT("light", "Claro"),
    SYSTEM("system", "Sigue el sistema");

    companion object {
        val DEFAULT: AppTheme = DARK

        fun fromWireValue(value: String?): AppTheme = when (value) {
            DARK.wireValue -> DARK
            LIGHT.wireValue -> LIGHT
            SYSTEM.wireValue -> SYSTEM
            else -> DEFAULT
        }
    }
}

/**
 * Preferencias globales inmutables.
 *
 * @property theme Tema visual aplicado por la raíz de Compose.
 * @property animationsEnabled Si `false`, las transiciones de pantalla se
 *   hacen instantáneas (mejor en dispositivos muy antiguos).
 * @property autoExportLogs Si `true`, cuando el motor marca estado `Failed`,
 *   NEXORA exporta automáticamente un `.txt` con el log a la carpeta de
 *   documentos. El usuario también puede hacerlo a mano.
 * @property defaultBackend Backend de audio por defecto que se usará cuando
 *   un título no tenga override propio (suele ser `pulse`).
 * @property brightness Brillo de ventana, de [MIN_BRIGHTNESS] a 1. Se aplica
 *   sobre la Activity con `screenBrightness`; no toca el brillo del sistema.
 * @property ramGb RAM asignada al motor, en gigabytes. Se guarda como
 *   preferencia del usuario aunque el motor todavía no la imponga.
 */
data class GlobalPreferences(
    val theme: AppTheme = AppTheme.DEFAULT,
    val animationsEnabled: Boolean = true,
    val autoExportLogs: Boolean = false,
    val defaultBackend: String = "pulse",
    val brightness: Float = 1f,
    val ramGb: Int = DEFAULT_RAM_GB,
) {
    companion object {
        val DEFAULT: GlobalPreferences = GlobalPreferences()

        /** Brillo mínimo utilizable: por debajo, la pantalla es ilegible. */
        const val MIN_BRIGHTNESS = 0.15f

        /** Límites del selector de RAM, en GB. */
        const val MIN_RAM_GB = 2
        const val MAX_RAM_GB = 8
        const val DEFAULT_RAM_GB = 4
    }

    /**
     * Copia normalizada.
     *
     * Los límites se aplican aquí y no en la UI: un valor corrupto en la base de
     * datos no puede dejar la pantalla en negro ni pedir 64 GB de RAM.
     */
    fun normalized(): GlobalPreferences = copy(
        brightness = brightness.coerceIn(MIN_BRIGHTNESS, 1f),
        ramGb = ramGb.coerceIn(MIN_RAM_GB, MAX_RAM_GB),
    )
}