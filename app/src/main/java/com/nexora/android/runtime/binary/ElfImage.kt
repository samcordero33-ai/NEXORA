package com.nexora.android.runtime.binary

import java.io.File
import java.io.RandomAccessFile

/**
 * Lector mínimo de cabeceras ELF.
 *
 * Existe por un motivo concreto: cuando `execve` falla con `ENOENT` en Android,
 * el mensaje no dice si falta el ejecutable o si falta **su intérprete**. El
 * intérprete no aparece en ninguna ruta del proyecto: está grabado dentro del
 * binario, en el segmento `PT_INTERP`. Sin leerlo, cualquier diagnóstico es una
 * suposición.
 *
 * Solo se implementa lo que hace falta —cabecera, `e_machine` y `PT_INTERP`—
 * y sin dependencias, para que funcione igual en JVM y en Android.
 */
object ElfImage {

    /** `e_machine` de ARM64. */
    const val EM_AARCH64: Int = 183

    /** `e_machine` de x86-64. */
    const val EM_X86_64: Int = 62

    private const val PT_INTERP: Int = 3

    /** `true` si el archivo empieza por la firma `\x7fELF`. */
    fun isElf(file: File): Boolean = try {
        RandomAccessFile(file, "r").use { raf ->
            if (raf.length() < 20) return false
            val magic = ByteArray(4)
            raf.readFully(magic)
            magic[0] == 0x7F.toByte() && magic[1] == 'E'.code.toByte() &&
                magic[2] == 'L'.code.toByte() && magic[3] == 'F'.code.toByte()
        }
    } catch (_: Exception) {
        false
    }

    /** `e_machine`, o `null` si el archivo no es un ELF legible. */
    fun machine(file: File): Int? = try {
        RandomAccessFile(file, "r").use { raf ->
            if (!readIdentity(raf)) return null
            raf.seek(18)
            val low = raf.read()
            val high = raf.read()
            if (low < 0 || high < 0) null else low or (high shl 8)
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Ruta del intérprete declarada en `PT_INTERP`.
     *
     * Devuelve `null` si el ELF no declara ninguno (binario estático) o si no
     * se puede leer. Un binario estático no necesita intérprete y por tanto
     * nunca falla por esta causa.
     */
    fun interpreter(file: File): String? = try {
        RandomAccessFile(file, "r").use { raf ->
            if (!readIdentity(raf)) return null
            val is64 = is64Bit(raf)
            val littleEndian = isLittleEndian(raf)

            raf.seek(if (is64) 32 else 28)
            val phoff = readLong(raf, if (is64) 8 else 4, littleEndian)
            raf.seek(if (is64) 54 else 42)
            val phentsize = readLong(raf, 2, littleEndian).toInt()
            val phnum = readLong(raf, 2, littleEndian).toInt()

            if (phoff <= 0 || phentsize <= 0 || phnum <= 0) return null

            repeat(phnum) { index ->
                raf.seek(phoff + index.toLong() * phentsize)
                val type = readLong(raf, 4, littleEndian).toInt()
                // En ELF64 `p_flags` va entre `p_type` y `p_offset`; en ELF32
                // no existe y el desplazamiento viene inmediatamente después.
                if (is64) raf.skipBytes(4)
                if (type == PT_INTERP) {
                    val offset = readLong(raf, if (is64) 8 else 4, littleEndian)
                    // Entre `p_offset` y `p_filesz` están `p_vaddr` y
                    // `p_paddr`: 16 bytes en ELF64, 8 en ELF32.
                    raf.skipBytes(if (is64) 16 else 8)
                    val size = readLong(raf, if (is64) 8 else 4, littleEndian).toInt()
                    if (offset <= 0 || size <= 0 || size > 4096) return null
                    val bytes = ByteArray(size)
                    raf.seek(offset)
                    raf.readFully(bytes)
                    return bytes.toString(Charsets.US_ASCII).trimEnd('\u0000').trim()
                }
            }
            null
        }
    } catch (_: Exception) {
        null
    }

    /** Comprueba que la firma sea ELF y deja el puntero al principio. */
    private fun readIdentity(raf: RandomAccessFile): Boolean {
        if (raf.length() < 20) return false
        raf.seek(0)
        val magic = ByteArray(4)
        raf.readFully(magic)
        return magic[0] == 0x7F.toByte() && magic[1] == 'E'.code.toByte() &&
            magic[2] == 'L'.code.toByte() && magic[3] == 'F'.code.toByte()
    }

    private fun is64Bit(raf: RandomAccessFile): Boolean {
        raf.seek(4)
        return raf.read() == 2
    }

    private fun isLittleEndian(raf: RandomAccessFile): Boolean {
        raf.seek(5)
        return raf.read() != 2
    }

    /** Lee un entero de [size] bytes en el orden indicado. */
    private fun readLong(raf: RandomAccessFile, size: Int, littleEndian: Boolean): Long {
        val bytes = ByteArray(size)
        raf.readFully(bytes)
        var value = 0L
        if (littleEndian) {
            for (index in size - 1 downTo 0) {
                value = (value shl 8) or (bytes[index].toLong() and 0xFF)
            }
        } else {
            for (index in 0 until size) {
                value = (value shl 8) or (bytes[index].toLong() and 0xFF)
            }
        }
        return value
    }
}
