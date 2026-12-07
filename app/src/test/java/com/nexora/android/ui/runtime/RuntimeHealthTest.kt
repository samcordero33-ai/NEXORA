package com.nexora.android.ui.runtime

import com.nexora.android.runtime.binary.BinaryComponent
import com.nexora.android.runtime.binary.BinaryEntry
import com.nexora.android.runtime.binary.InstallReport
import com.nexora.android.runtime.binary.RuntimeLayout
import com.nexora.android.runtime.binary.RuntimeManifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del estado del motor nativo.
 *
 * Lo que se comprueba es la regla que sostiene la pantalla: el estado sale del
 * **disco**, no del manifiesto. Un componente declarado pero ausente tiene que
 * dar "incompleto" y una línea `[ERROR]`, nunca "instalado".
 */
class RuntimeHealthTest {

    private fun entry(
        component: BinaryComponent,
        version: String,
        size: Long = 1_000_000L,
        asset: String = component.id,
    ) = BinaryEntry(
        component = component,
        assetPath = "$asset/paquete.tgz",
        targetPath = component.id,
        executable = true,
        sizeBytes = size,
        archive = true,
        binaryPath = "bin/app",
        version = version,
    )

    private fun manifest(vararg entries: BinaryEntry) =
        RuntimeManifest(version = "10", entries = entries.toList())

    private fun layout(vararg installed: BinaryComponent) = RuntimeLayout(
        rootPath = "/data/user/0/com.nexora.android/files/runtime",
        version = "10",
        binaries = installed.associate { it to "/data/user/0/com.nexora.android/files/runtime/${it.id}/bin/app" },
    )

    @Test
    fun `con los dos componentes en disco el motor esta instalado`() {
        val snapshot = RuntimeHealth.snapshot(
            manifest = manifest(
                entry(BinaryComponent.BOX64, "0.4.4", 7_366_362L),
                entry(BinaryComponent.WINE, "11.2", 93_754_616L),
            ),
            layout = layout(BinaryComponent.BOX64, BinaryComponent.WINE),
            message = "Runtime instalado",
        )

        assertEquals(EngineHealth.INSTALLED, snapshot.health)
        assertEquals("Instalado", snapshot.health.label)
        assertTrue(snapshot.canLaunch)
        assertEquals(2, snapshot.installed.size)
        assertTrue(snapshot.missing.isEmpty())
    }

    @Test
    fun `si falta Wine el estado es incompleto aunque Box64 este`() {
        val snapshot = RuntimeHealth.snapshot(
            manifest = manifest(
                entry(BinaryComponent.BOX64, "0.4.4"),
                entry(BinaryComponent.WINE, "11.2"),
            ),
            layout = layout(BinaryComponent.BOX64),
            message = "Falta Wine",
        )

        assertEquals(EngineHealth.PARTIAL, snapshot.health)
        assertEquals("Incompleto", snapshot.health.label)
        assertFalse(snapshot.canLaunch)
        assertEquals(listOf("Wine"), snapshot.missing.map { it.shortName })
    }

    @Test
    fun `sin nada instalado el estado es sin instalar`() {
        val snapshot = RuntimeHealth.snapshot(
            manifest = manifest(
                entry(BinaryComponent.BOX64, "0.4.4"),
                entry(BinaryComponent.WINE, "11.2"),
            ),
            layout = layout(),
            message = "Sin binarios",
        )

        assertEquals(EngineHealth.MISSING, snapshot.health)
        assertEquals("Sin instalar", snapshot.health.label)
    }

    @Test
    fun `un componente que se repite en el manifiesto se muestra una sola vez`() {
        // El manifiesto real declara [tools] sobre el mismo archivo que [wine]:
        // dos nombres, un paquete, una píldora.
        val snapshot = RuntimeHealth.snapshot(
            manifest = manifest(
                entry(BinaryComponent.WINE, "11.2"),
                // Mismo archivo que Wine, como en el manifiesto real.
                entry(BinaryComponent.TOOLS, "11.2", asset = "wine"),
            ),
            layout = layout(BinaryComponent.WINE),
            message = "ok",
        )

        assertEquals(1, snapshot.components.size)
        assertEquals(BinaryComponent.WINE, snapshot.components.first().component)
        assertEquals(EngineHealth.INSTALLED, snapshot.health)
    }

    @Test
    fun `el log marca OK lo instalado y ERROR lo que falta`() {
        val snapshot = RuntimeHealth.snapshot(
            manifest = manifest(
                entry(BinaryComponent.BOX64, "0.4.4"),
                entry(BinaryComponent.WINE, "11.2"),
            ),
            layout = layout(BinaryComponent.BOX64),
            message = "Falta Wine",
        )

        val log = RuntimeHealth.logFor(snapshot = snapshot, report = null, problems = emptyList())

        assertTrue(log.any { it.level == EngineLogLevel.OK && it.text.contains("Box64") })
        assertTrue(log.any { it.level == EngineLogLevel.ERROR && it.text.contains("Wine") })
        assertTrue(log.any { it.level == EngineLogLevel.WARN && it.text.contains("incompleto") })
        assertTrue(log.first().level == EngineLogLevel.INFO)
    }

    @Test
    fun `el log de una instalacion correcta termina en OK`() {
        val snapshot = RuntimeHealth.snapshot(
            manifest = manifest(entry(BinaryComponent.WINE, "11.2")),
            layout = layout(BinaryComponent.WINE),
            message = "Runtime instalado",
        )

        val log = RuntimeHealth.logFor(snapshot = snapshot, report = null, problems = emptyList())

        assertEquals(EngineLogLevel.OK, log.last().level)
        assertTrue(log.last().text.contains("listo"))
    }

    @Test
    fun `el log incluye el informe del instalador`() {
        val snapshot = RuntimeHealth.snapshot(
            manifest = manifest(entry(BinaryComponent.WINE, "11.2")),
            layout = layout(BinaryComponent.WINE),
            message = "ok",
        )
        val report = InstallReport(
            installed = emptyList(),
            upToDate = emptyList(),
            missing = listOf("wine/wine-11.2-arm64.tgz"),
            failures = emptyList(),
        )

        val log = RuntimeHealth.logFor(snapshot = snapshot, report = report, problems = emptyList())

        assertTrue(log.any { it.level == EngineLogLevel.WARN && it.text.contains("APK") })
    }

    @Test
    fun `las lineas se formatean como consola`() {
        val line = EngineLogLine(level = EngineLogLevel.OK, text = "Runtime listo")

        assertEquals("[OK] Runtime listo", line.formatted)
    }

    @Test
    fun `los tamanos se muestran en megas con coma decimal`() {
        assertEquals("7,0 MB", RuntimeHealth.formatMegabytes(7_366_362L))
        assertEquals("0 MB", RuntimeHealth.formatMegabytes(0L))
    }
}
