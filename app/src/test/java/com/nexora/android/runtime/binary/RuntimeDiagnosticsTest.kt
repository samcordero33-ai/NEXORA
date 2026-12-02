package com.nexora.android.runtime.binary

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Pruebas del diagnóstico previo al lanzamiento.
 *
 * Todas trabajan sobre archivos de verdad en un directorio temporal: el punto
 * de estas clases es justamente leer el disco, así que simularlo no probaría
 * nada.
 */
class RuntimeDiagnosticsTest {

    private lateinit var root: File

    @Before
    fun setUp() {
        root = Files.createTempDirectory("nexora-preflight").toFile()
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    // --- ElfImage ------------------------------------------------------------

    @Test
    fun `lee el interprete grabado en PT_INTERP`() {
        val path = "/data/user/0/com.nexora.android/files/runtime/box64/lib/ld-linux-aarch64.so.1"
        val elf = writeElf(File(root, "box64"), interpreter = path)

        assertEquals(path, ElfImage.interpreter(elf))
        assertEquals(ElfImage.EM_AARCH64, ElfImage.machine(elf))
        assertTrue(ElfImage.isElf(elf))
    }

    @Test
    fun `un ELF estatico no declara interprete`() {
        val elf = writeElf(File(root, "estatico"), interpreter = null)

        assertNull(ElfImage.interpreter(elf))
        assertTrue(ElfImage.isElf(elf))
    }

    @Test
    fun `un archivo de texto no se confunde con un ELF`() {
        val texto = File(root, "notas.txt")
        texto.writeText("esto no es un binario")

        assertFalse(ElfImage.isElf(texto))
        assertNull(ElfImage.interpreter(texto))
        assertNull(ElfImage.machine(texto))
    }

    @Test
    fun `un archivo vacio no rompe el lector`() {
        val vacio = File(root, "vacio")
        vacio.writeBytes(ByteArray(0))

        assertFalse(ElfImage.isElf(vacio))
        assertNull(ElfImage.interpreter(vacio))
    }

    // --- RuntimePreflight ----------------------------------------------------

    @Test
    fun `un runtime completo no reporta problemas`() {
        val (binary, loader) = writeInstalledBox64()

        val report = RuntimePreflight.inspect(
            RuntimeLayout(
                rootPath = root.absolutePath,
                version = "10",
                binaries = mapOf(BinaryComponent.BOX64 to binary.absolutePath),
            ),
        )

        assertTrue(report.problems.toString(), report.ok)
        assertEquals(loader.absolutePath, report.interpreter)
    }

    @Test
    fun `el ejecutable ausente se nombra con su ruta`() {
        val report = RuntimePreflight.inspect(
            RuntimeLayout(
                rootPath = root.absolutePath,
                version = "10",
                binaries = mapOf(BinaryComponent.BOX64 to File(root, "box64/box64").absolutePath),
            ),
        )

        assertFalse(report.ok)
        assertTrue(report.problems.first().contains("Falta el ejecutable"))
        assertTrue(report.problems.first().contains("box64/box64"))
    }

    @Test
    fun `el interprete ausente se reporta aparte del ejecutable`() {
        val binary = writeElf(File(root, "box64"), interpreter = "${root.absolutePath}/lib/ld-linux-aarch64.so.1")

        val report = RuntimePreflight.inspect(
            RuntimeLayout(
                rootPath = root.absolutePath,
                version = "10",
                binaries = mapOf(BinaryComponent.BOX64 to binary.absolutePath),
            ),
        )

        assertFalse(report.ok)
        assertTrue(
            report.problems.toString(),
            report.problems.any { it.contains("Falta el intérprete") },
        )
    }

    @Test
    fun `un binario sin permiso de ejecucion se detecta`() {
        val (binary, _) = writeInstalledBox64()
        binary.setExecutable(false, false)

        val report = RuntimePreflight.inspect(
            RuntimeLayout(
                rootPath = root.absolutePath,
                version = "10",
                binaries = mapOf(BinaryComponent.BOX64 to binary.absolutePath),
            ),
        )

        assertFalse(report.ok)
        assertTrue(
            report.problems.toString(),
            report.problems.any { it.contains("permiso de ejecución") },
        )
    }

    @Test
    fun `un binario de otra arquitectura se rechaza`() {
        val (binary, _) = writeInstalledBox64(machine = ElfImage.EM_X86_64)

        val report = RuntimePreflight.inspect(
            RuntimeLayout(
                rootPath = root.absolutePath,
                version = "10",
                binaries = mapOf(BinaryComponent.BOX64 to binary.absolutePath),
            ),
        )

        assertFalse(report.ok)
        assertTrue(report.problems.toString(), report.problems.any { it.contains("no es ARM64") })
    }

    @Test
    fun `loaderFor encuentra el cargador junto al binario`() {
        val (binary, loader) = writeInstalledBox64()

        assertEquals(loader.absolutePath, RuntimePreflight.loaderFor(binary.absolutePath))
    }

    @Test
    fun `loaderFor devuelve null si el paquete no trae cargador`() {
        val binary = writeElf(File(root, "box64"), interpreter = null)

        assertNull(RuntimePreflight.loaderFor(binary.absolutePath))
    }

    // --- utilidades ----------------------------------------------------------

    /** Instala un box64 falso con su cargador y su libc. */
    private fun writeInstalledBox64(machine: Int = ElfImage.EM_AARCH64): Pair<File, File> {
        val dir = File(root, "box64")
        val libDir = File(dir, "lib")
        libDir.mkdirs()
        val loader = File(libDir, "ld-linux-aarch64.so.1")
        writeElf(loader, interpreter = null)
        loader.setExecutable(true, false)
        File(libDir, "libc.so.6").writeBytes(ByteArray(64))

        val binary = writeElf(dir.resolve("box64"), interpreter = loader.absolutePath, machine = machine)
        binary.setExecutable(true, false)
        return binary to loader
    }

    /**
     * Escribe un ELF mínimo con un `PT_INTERP` opcional.
     *
     * No pretende ser un ejecutable: solo tener la cabecera y la tabla de
     * segmentos donde el lector mira. Con eso se prueba el parser sin
     * depender de un binario real de 30 MB.
     */
    private fun writeElf(
        file: File,
        interpreter: String?,
        machine: Int = ElfImage.EM_AARCH64,
    ): File {
        file.parentFile?.mkdirs()
        val headerSize = 64
        val phdrSize = 56
        val interpBytes = interpreter?.toByteArray(Charsets.US_ASCII)
        val interpOffset = headerSize + phdrSize
        val total = interpOffset + (interpBytes?.size ?: 0)

        val buffer = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put(0x7F)
        buffer.put('E'.code.toByte())
        buffer.put('L'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.put(2) // ELFCLASS64
        buffer.put(1) // ELFDATA2LSB
        buffer.put(1) // EV_CURRENT
        buffer.position(16)
        buffer.putShort(2) // ET_EXEC
        buffer.putShort(machine.toShort())
        buffer.putInt(1)
        buffer.putLong(0) // e_entry
        buffer.putLong(headerSize.toLong()) // e_phoff
        buffer.putLong(0) // e_shoff
        buffer.putInt(0) // e_flags
        buffer.putShort(headerSize.toShort())
        buffer.putShort(phdrSize.toShort())
        buffer.putShort(if (interpBytes == null) 0 else 1)
        buffer.putShort(0)
        buffer.putShort(0)
        buffer.putShort(0)

        if (interpBytes != null) {
            buffer.position(headerSize)
            buffer.putInt(3) // PT_INTERP
            buffer.putInt(4) // PF_R
            buffer.putLong(interpOffset.toLong())
            buffer.putLong(interpOffset.toLong())
            buffer.putLong(interpOffset.toLong())
            buffer.putLong(interpBytes.size.toLong())
            buffer.putLong(interpBytes.size.toLong())
            buffer.putLong(1)
            buffer.position(interpOffset)
            buffer.put(interpBytes)
        }

        file.writeBytes(buffer.array())
        return file
    }
}
