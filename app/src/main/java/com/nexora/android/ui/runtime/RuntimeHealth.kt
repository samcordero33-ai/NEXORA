package com.nexora.android.ui.runtime

import com.nexora.android.runtime.binary.BinaryComponent
import com.nexora.android.runtime.binary.BinaryEntry
import com.nexora.android.runtime.binary.InstallReport
import com.nexora.android.runtime.binary.RuntimeLayout
import com.nexora.android.runtime.binary.RuntimeManifest
import java.util.Locale

/**
 * Estado del motor nativo tal como lo ve la pantalla "Motor Nativo".
 *
 * Es un modelo **derivado**: no guarda nada, se calcula a partir del manifiesto
 * empaquetado y de lo que hay de verdad en `files/runtime`. Eso es lo que impide
 * que la interfaz prometa un motor que no existe: si el archivo no está, el
 * estado es [EngineHealth.MISSING] aunque el APK declare el componente.
 */
enum class EngineHealth {

    /** Todavía no se ha comprobado el disco. */
    UNKNOWN,

    /** No hay ningún binario instalado: el motor no puede arrancar. */
    MISSING,

    /** Hay algo instalado, pero falta un componente ejecutable. */
    PARTIAL,

    /** Están todos los componentes ejecutables: se puede lanzar. */
    INSTALLED,
    ;

    /** Etiqueta que se pinta en la cabecera. */
    val label: String
        get() = when (this) {
            UNKNOWN -> "Comprobando"
            MISSING -> "Sin instalar"
            PARTIAL -> "Incompleto"
            INSTALLED -> "Instalado"
        }
}

/**
 * Un componente del runtime, con su versión y si está en disco.
 *
 * @property component Componente del manifiesto.
 * @property version Versión declarada en el manifiesto (`0.4.4`, `11.2`…). Vacía
 *   si el manifiesto no la declara, en cuyo caso la UI muestra solo el nombre.
 * @property installed `true` si el ejecutable principal existe y es ejecutable.
 * @property sizeBytes Tamaño del archivo empaquetado; 0 si no se declara.
 */
data class EngineComponentStatus(
    val component: BinaryComponent,
    val version: String,
    val installed: Boolean,
    val sizeBytes: Long,
) {

    /** Nombre corto para las píldoras: "Box64", "Wine". */
    val shortName: String
        get() = component.label.substringBefore(' ')

    /** Texto completo: "Box64 · 0.4.4". */
    val displayName: String
        get() = if (version.isBlank()) shortName else "$shortName · $version"
}

/**
 * Fotografía del motor.
 *
 * @property health Estado global.
 * @property manifestVersion Versión del manifiesto instalado.
 * @property components Componentes ejecutables, en el orden del manifiesto.
 * @property canLaunch Si hay con qué arrancar un juego (Wine presente).
 * @property message Resumen en una línea que explica el estado.
 * @property rootPath Ruta real de la instalación, para mostrarla.
 */
data class EngineSnapshot(
    val health: EngineHealth = EngineHealth.UNKNOWN,
    val manifestVersion: String = "",
    val components: List<EngineComponentStatus> = emptyList(),
    val canLaunch: Boolean = false,
    val message: String = "Runtime sin comprobar",
    val rootPath: String = "",
) {

    val installed: List<EngineComponentStatus> get() = components.filter { it.installed }

    val missing: List<EngineComponentStatus> get() = components.filter { !it.installed }

    /** Bytes empaquetados de lo que sí está instalado. */
    val installedBytes: Long get() = installed.sumOf { it.sizeBytes }

    /** Versiones disponibles por componente, para las píldoras. */
    fun versionsOf(component: BinaryComponent): List<String> =
        components.filter { it.component == component }
            .map { it.version }
            .filter { it.isNotBlank() }
            .distinct()

    fun statusOf(component: BinaryComponent): EngineComponentStatus? =
        components.firstOrNull { it.component == component }
}

/** Nivel de una línea del log técnico. El texto se pinta como `[INFO]`. */
enum class EngineLogLevel(val tag: String) {
    INFO("INFO"),
    OK("OK"),
    WARN("WARN"),
    ERROR("ERROR"),
}

/**
 * Una línea del log técnico.
 *
 * @property timestampMs Instante en que se produjo; 0 si es una línea sin hora.
 */
data class EngineLogLine(
    val level: EngineLogLevel,
    val text: String,
    val timestampMs: Long = 0L,
) {

    /** Formato de consola: `[OK] texto`. */
    val formatted: String get() = "[${level.tag}] $text"
}

/**
 * Traduce lo que hay en disco a un estado de pantalla y a un log legible.
 *
 * Es Kotlin puro (no toca Android ni Compose), así que la decisión de "¿está
 * instalado?" y el texto que ve el usuario se prueban en JVM con manifiestos y
 * layouts fabricados a mano.
 */
object RuntimeHealth {

    /**
     * Construye la fotografía del motor.
     *
     * @param manifest Manifiesto empaquetado en el APK.
     * @param layout Layout leído del disco.
     * @param message Resumen que devolvió el instalador.
     */
    fun snapshot(
        manifest: RuntimeManifest,
        layout: RuntimeLayout,
        message: String,
    ): EngineSnapshot {
        val components = executableEntries(manifest).map { entry ->
            EngineComponentStatus(
                component = entry.component,
                version = entry.version,
                installed = layout.has(entry.component),
                sizeBytes = if (entry.sizeBytes > 0L) entry.sizeBytes else 0L,
            )
        }

        val installedCount = components.count { it.installed }
        val health = when {
            components.isEmpty() -> EngineHealth.MISSING
            installedCount == 0 -> EngineHealth.MISSING
            components.any { !it.installed } -> EngineHealth.PARTIAL
            else -> EngineHealth.INSTALLED
        }

        return EngineSnapshot(
            health = health,
            manifestVersion = manifest.version,
            components = components,
            canLaunch = layout.canLaunch,
            message = message,
            rootPath = layout.rootPath,
        )
    }

    /**
     * Genera el log técnico de una pasada de instalación.
     *
     * Cada línea corresponde a un hecho comprobable: qué se leyó, qué se
     * encontró y qué falló. No hay líneas decorativas: si el usuario envía una
     * captura de esta tarjeta, con ella se puede diagnosticar la instalación.
     */
    fun logFor(
        snapshot: EngineSnapshot,
        report: InstallReport?,
        problems: List<String>,
        nowMs: Long = System.currentTimeMillis(),
    ): List<EngineLogLine> {
        val lines = mutableListOf<EngineLogLine>()
        fun add(level: EngineLogLevel, text: String) {
            lines += EngineLogLine(level = level, text = text, timestampMs = nowMs)
        }

        add(EngineLogLevel.INFO, "Comprobando ${displayPath(snapshot.rootPath)}")
        add(
            EngineLogLevel.INFO,
            "Manifiesto v${snapshot.manifestVersion} · ${snapshot.components.size} componentes",
        )

        if (snapshot.components.isEmpty()) {
            add(EngineLogLevel.ERROR, "El manifiesto no declara componentes ejecutables")
        }

        snapshot.components.forEach { status ->
            if (status.installed) {
                add(
                    EngineLogLevel.OK,
                    "${status.displayName} · ${formatMegabytes(status.sizeBytes)}",
                )
            } else {
                add(EngineLogLevel.ERROR, "${status.displayName} · no encontrado en disco")
            }
        }

        report?.let { result ->
            if (result.installed.isNotEmpty()) {
                add(
                    EngineLogLevel.OK,
                    "${result.installed.size} archivo(s) extraído(s), " +
                        "${formatMegabytes(result.writtenBytes)} escritos",
                )
            }
            if (result.upToDate.isNotEmpty()) {
                add(EngineLogLevel.INFO, "${result.upToDate.size} archivo(s) ya estaban al día")
            }
            if (result.missing.isNotEmpty()) {
                add(
                    EngineLogLevel.WARN,
                    "${result.missing.size} archivo(s) no vienen en el APK: " +
                        result.missing.joinToString(", "),
                )
            }
            result.failures.forEach { failure ->
                add(
                    EngineLogLevel.ERROR,
                    "${failure.entry.assetPath}: ${failure.reason}",
                )
            }
        }

        problems.forEach { problem ->
            add(EngineLogLevel.WARN, "Manifiesto: $problem")
        }

        when (snapshot.health) {
            EngineHealth.INSTALLED ->
                add(EngineLogLevel.OK, "Runtime listo: ${snapshot.installed.joinToString { it.shortName }}")

            EngineHealth.PARTIAL ->
                add(
                    EngineLogLevel.WARN,
                    "Runtime incompleto: falta ${snapshot.missing.joinToString { it.shortName }}",
                )

            EngineHealth.MISSING ->
                add(
                    EngineLogLevel.ERROR,
                    "Sin binarios instalados. Copia el runtime en assets/ y vuelve a compilar.",
                )

            EngineHealth.UNKNOWN -> add(EngineLogLevel.INFO, "Estado desconocido")
        }

        return lines
    }

    /**
     * Componentes ejecutables del manifiesto, sin repetir **archivo**.
     *
     * El manifiesto declara `[tools]` sobre el mismo `.tar.gz` que `[wine]`: son
     * dos nombres para dos ejecutables del mismo paquete. Para la pantalla eso es
     * un solo componente, o el usuario vería "Wine" dos veces y el estado saldría
     * "incompleto" cuando `wineserver` no estuviera marcado como instalado pese a
     * venir en el mismo archivo.
     */
    private fun executableEntries(manifest: RuntimeManifest): List<BinaryEntry> =
        manifest.entries
            .filter { it.executable }
            .distinctBy { it.assetPath }

    /** `…/files/runtime` se muestra tal cual: es la ruta que el usuario busca. */
    private fun displayPath(path: String): String =
        if (path.isBlank()) "files/runtime" else path

    /** Tamaño en MB con coma decimal, que es como se lee en español. */
    fun formatMegabytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1000.0) {
            String.format(Locale.US, "%.2f GB", mb / 1024.0)
        } else {
            String.format(Locale.US, "%.1f MB", mb).replace('.', ',')
        }
    }
}
