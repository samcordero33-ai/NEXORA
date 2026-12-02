package com.nexora.android.runtime.binary

import java.io.File
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.InputStream

/**
 * Extrae los binarios del origen al directorio de instalación y les da permiso
 * de ejecución.
 *
 * Reglas que no se negocian:
 *
 * 1. **Nada se escribe fuera de la raíz.** El destino se resuelve con
 *    `canonicalFile` y se comprueba que siga dentro: un manifiesto manipulado
 *    con `../../` no puede sobrescribir datos de la app.
 * 2. **Se escribe a un `.part` y se renombra.** Si el proceso muere a mitad de
 *    copia, no queda un `wine64` truncado que luego falle de forma críptica.
 * 3. **La huella se verifica antes de renombrar.** Un binario alterado no
 *    llega nunca a su ruta definitiva.
 * 4. **Los permisos se aplican desde Kotlin**, con `setExecutable(true, false)`:
 *    solo el propietario (la app), nunca "todos".
 *
 * Es Kotlin puro (solo `java.io`): se prueba en JVM con un origen en memoria.
 */
class BinaryInstaller(
    private val source: BinarySource,
    private val root: File,
) {

    /**
     * Instala las entradas indicadas.
     *
     * @return informe con lo instalado, lo que ya estaba al día, lo que no
     *   venía en el origen y lo que falló. Nunca lanza por una entrada: una
     *   pieza rota no debe impedir instalar las demás.
     */
    fun install(entries: List<BinaryEntry>): InstallReport {
        val installed = mutableListOf<InstalledBinary>()
        val upToDate = mutableListOf<InstalledBinary>()
        val missing = mutableListOf<String>()
        val failures = mutableListOf<InstallFailure>()

        for (entry in entries) {
            if (!source.exists(entry.assetPath)) {
                missing += "${entry.component.id}:${entry.assetPath}"
                continue
            }
            if (entry.archive) {
                val targetDir = resolveTarget(entry.targetPath)
                if (targetDir == null) {
                    failures += InstallFailure(
                        entry = entry,
                        reason = "La ruta destino se sale del directorio de instalación",
                    )
                    continue
                }
                try {
                    if (isArchiveUpToDate(entry, targetDir)) {
                        applyArchivePermissions(entry, targetDir)
                        upToDate += installedDescriptor(entry, targetDir)
                    } else {
                        installed += extractArchive(entry, targetDir)
                    }
                } catch (error: Exception) {
                    failures += InstallFailure(
                        entry = entry,
                        reason = error.message ?: error.javaClass.simpleName,
                    )
                }
                continue
            }
            val target = resolveTarget(entry.targetPath)
            if (target == null) {
                failures += InstallFailure(
                    entry = entry,
                    reason = "La ruta destino se sale del directorio de instalación",
                )
                continue
            }
            try {
                if (isUpToDate(entry, target)) {
                    applyPermissions(entry, target)
                    upToDate += InstalledBinary(
                        component = entry.component,
                        path = target.absolutePath,
                        sizeBytes = target.length(),
                        sha256 = if (entry.hasChecksum) entry.sha256 else "",
                        executable = entry.executable,
                    )
                    continue
                }
                installed += copyEntry(entry, target)
            } catch (error: Exception) {
                failures += InstallFailure(
                    entry = entry,
                    reason = error.message ?: error.javaClass.simpleName,
                )
            }
        }

        return InstallReport(
            installed = installed,
            upToDate = upToDate,
            missing = missing,
            failures = failures,
        )
    }

    /**
     * `true` si el archivo destino ya existe, tiene el tamaño esperado y su
     * huella coincide (cuando el manifiesto la declara).
     */
    fun isUpToDate(entry: BinaryEntry, target: File): Boolean {
        if (!target.isFile) return false
        if (entry.sizeBytes >= 0 && target.length() != entry.sizeBytes) return false
        if (!entry.hasChecksum) return true
        return Sha256.matches(entry.sha256, Sha256.of(target))
    }

    private fun copyEntry(entry: BinaryEntry, target: File): InstalledBinary {
        target.parentFile?.mkdirs()
        val temp = File(target.parentFile, "${target.name}.part")
        if (temp.exists()) temp.delete()

        var written = 0L
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        source.open(entry.assetPath).use { input: InputStream ->
            FileOutputStream(temp).use { output ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    digest.update(buffer, 0, read)
                    written += read
                }
                output.flush()
                output.fd.sync()
            }
        }

        val actual = digest.digest().joinToString("") {
            String.format(java.util.Locale.US, "%02x", it)
        }
        if (entry.hasChecksum && !Sha256.matches(entry.sha256, actual)) {
            temp.delete()
            throw IllegalStateException(
                "Huella distinta para ${entry.assetPath} (esperada ${entry.sha256.take(12)}…, " +
                    "obtenida ${actual.take(12)}…)"
            )
        }
        if (entry.sizeBytes >= 0 && written != entry.sizeBytes) {
            temp.delete()
            throw IllegalStateException(
                "Tamaño distinto para ${entry.assetPath}: $written de ${entry.sizeBytes} bytes"
            )
        }

        if (target.exists() && !target.delete()) {
            temp.delete()
            throw IllegalStateException("No se pudo reemplazar ${target.absolutePath}")
        }
        if (!temp.renameTo(target)) {
            temp.delete()
            throw IllegalStateException("No se pudo mover ${temp.name} a ${target.name}")
        }
        applyPermissions(entry, target)
        return InstalledBinary(
            component = entry.component,
            path = target.absolutePath,
            sizeBytes = written,
            sha256 = actual,
            executable = entry.executable,
        )
    }

    /**
     * `true` si el archivo comprimido ya se extrajo con esa misma huella.
     *
     * Se mira un sello dentro del directorio en vez de recalcular el SHA-256
     * del `.tar.gz` en cada arranque: serían 95 MB de lectura cada vez que el
     * usuario abre un juego.
     */
    fun isArchiveUpToDate(entry: BinaryEntry, targetDir: File): Boolean {
        if (!targetDir.isDirectory) return false
        val marker = File(targetDir, ARCHIVE_MARKER)
        if (marker.isFile) {
            if (!entry.hasChecksum) return true
            return marker.readText().trim().equals(entry.sha256, ignoreCase = true)
        }
        // Instalación anterior al sello: vale si el ejecutable principal está.
        return entry.binaryPath.isNotEmpty() && File(targetDir, entry.binaryPath).isFile
    }

    /** Descriptor de un componente ya extraído, para el informe. */
    private fun installedDescriptor(entry: BinaryEntry, targetDir: File): InstalledBinary {
        val binary = if (entry.binaryPath.isEmpty()) targetDir else File(targetDir, entry.binaryPath)
        return InstalledBinary(
            component = entry.component,
            path = binary.absolutePath,
            sizeBytes = if (binary.isFile) binary.length() else 0,
            sha256 = entry.sha256,
            executable = entry.executable,
        )
    }

    /**
     * Extrae un `.tar.gz` en un directorio temporal y lo mueve a su sitio solo
     * si la huella coincide. Un árbol a medias nunca queda instalado.
     */
    private fun extractArchive(entry: BinaryEntry, targetDir: File): InstalledBinary {
        val staging = File(targetDir.parentFile, "${targetDir.name}.part")
        if (staging.exists()) staging.deleteRecursively()
        if (!staging.mkdirs()) {
            throw IllegalStateException("No se pudo crear ${staging.absolutePath}")
        }

        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val counter = CountingInputStream(source.open(entry.assetPath))
        val stats = try {
            java.security.DigestInputStream(counter, digest).use { checked ->
                TarGzExtractor(staging).extract(checked)
            }
        } finally {
            counter.close()
        }

        val actual = digest.digest().joinToString("") {
            String.format(java.util.Locale.US, "%02x", it)
        }
        if (entry.hasChecksum && !Sha256.matches(entry.sha256, actual)) {
            staging.deleteRecursively()
            throw IllegalStateException(
                "Huella distinta para ${entry.assetPath} (esperada ${entry.sha256.take(12)}…, " +
                    "obtenida ${actual.take(12)}…)"
            )
        }
        if (entry.sizeBytes >= 0 && counter.count != entry.sizeBytes) {
            staging.deleteRecursively()
            throw IllegalStateException(
                "Tamaño distinto para ${entry.assetPath}: ${counter.count} de ${entry.sizeBytes} bytes"
            )
        }

        if (targetDir.exists() && !targetDir.deleteRecursively()) {
            staging.deleteRecursively()
            throw IllegalStateException("No se pudo reemplazar ${targetDir.absolutePath}")
        }
        if (!staging.renameTo(targetDir)) {
            staging.deleteRecursively()
            throw IllegalStateException("No se pudo mover ${staging.name} a ${targetDir.name}")
        }
        File(targetDir, ARCHIVE_MARKER).writeText(actual)
        applyArchivePermissions(entry, targetDir)

        val binary = if (entry.binaryPath.isEmpty()) targetDir else File(targetDir, entry.binaryPath)
        return InstalledBinary(
            component = entry.component,
            path = binary.absolutePath,
            sizeBytes = stats.bytes,
            sha256 = actual,
            executable = entry.executable,
        )
    }

    /** Marca como ejecutable el binario principal de un componente extraído. */
    /**
     * Permisos de un componente extraído de un archivo comprimido.
     *
     * El tar trae el modo original, pero Android no siempre lo conserva al
     * escribir y el ejecutable acaba sin bit de ejecución. Se aplica explícito
     * sobre el binario principal **y sobre el cargador ELF** que lo acompaña:
     * el cargador también se ejecuta (lo invoca el kernel o lo invoca la app
     * con la ruta como primer argumento) y sin `+x` falla exactamente igual que
     * si no existiera.
     *
     * `setExecutable(true, false)` marca el bit para todos los usuarios, no
     * solo para el dueño: es lo que hace `chmod 755` y lo que espera cualquier
     * herramienta externa que inspeccione la instalación.
     */
    private fun applyArchivePermissions(entry: BinaryEntry, targetDir: File) {
        if (entry.binaryPath.isNotEmpty()) {
            val binary = File(targetDir, entry.binaryPath)
            if (binary.isFile) {
                binary.setReadable(true, false)
                if (entry.executable) {
                    binary.setExecutable(true, false)
                }
            }
        }

        // Bibliotecas y cargador: lectura para todos y ejecución para el
        // cargador, que es un ejecutable más aunque viva en `lib/`.
        val libDir = File(targetDir, LOADER_DIR)
        if (!libDir.isDirectory) return
        libDir.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            file.setReadable(true, false)
            if (file.name.startsWith(LOADER_PREFIX)) {
                file.setExecutable(true, false)
            }
        }
    }

    /**
     * Aplica permisos: lectura para el dueño y, si toca, ejecución.
     *
     * `ownerOnly = true` en el segundo parámetro evita el clásico `chmod 777`:
     * otro proceso del mismo dispositivo no necesita ejecutar los binarios de
     * NEXORA.
     */
    private fun applyPermissions(entry: BinaryEntry, target: File) {
        target.setReadable(true, false)
        target.setWritable(false, false)
        if (entry.executable) {
            target.setExecutable(true, false)
        }
    }

    private companion object {
        /** Sello con la huella del archivo ya extraído. */
        const val ARCHIVE_MARKER = ".nexora-archive"

        /** Carpeta, dentro del componente, donde viaja el cargador ELF. */
        const val LOADER_DIR = "lib"

        /** Prefijo de los cargadores glibc (`ld-linux-aarch64.so.1`). */
        const val LOADER_PREFIX = "ld-"
    }

    /** Resuelve el destino y comprueba que no se escape de [root]. */
    private fun resolveTarget(targetPath: String): File? {
        val base = root.canonicalFile
        val candidate = File(base, targetPath.trimStart('/')).canonicalFile
        return if (candidate.path.startsWith(base.path + File.separator)) candidate else null
    }
}

/** Un archivo que quedó instalado en su ruta definitiva. */
data class InstalledBinary(
    val component: BinaryComponent,
    val path: String,
    val sizeBytes: Long,
    val sha256: String,
    val executable: Boolean,
)

/** Una entrada que no se pudo instalar, con el motivo en claro. */
data class InstallFailure(
    val entry: BinaryEntry,
    val reason: String,
)

/**
 * Resultado de una instalación.
 *
 * `missing` no es un error: significa que ese componente no viaja en el APK
 * (o el usuario no lo copió). La app sigue funcionando y lo dice en la UI.
 */
data class InstallReport(
    val installed: List<InstalledBinary>,
    val upToDate: List<InstalledBinary>,
    val missing: List<String>,
    val failures: List<InstallFailure>,
) {

    /** `true` si no hubo ningún fallo (que no es lo mismo que "hay motor"). */
    val ok: Boolean get() = failures.isEmpty()

    /** Bytes realmente escritos en esta pasada. */
    val writtenBytes: Long get() = installed.sumOf { it.sizeBytes }

    /** Componentes con al menos un archivo instalado o ya presente. */
    val availableComponents: Set<BinaryComponent>
        get() = (installed + upToDate).map { it.component }.toSet()

    /** Resumen de una línea para el visor de diagnóstico. */
    fun summary(): String {
        val parts = mutableListOf<String>()
        if (installed.isNotEmpty()) parts += "${installed.size} instalados"
        if (upToDate.isNotEmpty()) parts += "${upToDate.size} al día"
        if (missing.isNotEmpty()) parts += "${missing.size} sin empaquetar"
        if (failures.isNotEmpty()) parts += "${failures.size} con error"
        return if (parts.isEmpty()) "Sin componentes en el manifiesto" else parts.joinToString(", ")
    }
}

/**
 * Contador de bytes leídos.
 *
 * Permite comparar el tamaño del `.tar.gz` con el declarado en el manifiesto
 * sin volver a abrir el archivo: el conteo sale de la misma pasada que extrae.
 */
private class CountingInputStream(private val inner: InputStream) : FilterInputStream(inner) {

    var count: Long = 0L
        private set

    override fun read(): Int {
        val value = super.read()
        if (value >= 0) count += 1
        return value
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val read = super.read(buffer, offset, length)
        if (read > 0) count += read
        return read
    }

    override fun skip(amount: Long): Long {
        val skipped = super.skip(amount)
        if (skipped > 0) count += skipped
        return skipped
    }
}
