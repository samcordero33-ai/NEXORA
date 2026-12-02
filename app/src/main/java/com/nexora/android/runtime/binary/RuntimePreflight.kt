package com.nexora.android.runtime.binary

import java.io.File

/**
 * Diagnóstico previo a lanzar un binario del runtime.
 *
 * `ProcessBuilder` en Android resume cualquier fallo de `execve` en un
 * `error=2, No such file or directory` que no distingue entre tres causas muy
 * distintas:
 *
 * 1. el ejecutable no se extrajo,
 * 2. el ejecutable está pero perdió el bit de ejecución,
 * 3. el ejecutable está, es correcto, y **lo que falta es el intérprete**
 *    grabado en su `PT_INTERP` — que no aparece en ninguna ruta del proyecto.
 *
 * Este objeto recorre las tres y devuelve frases concretas, con la ruta exacta
 * que falla, para que el error en pantalla diga qué arreglar en vez de repetir
 * el mensaje del sistema.
 */
object RuntimePreflight {

    /** Resultado del diagnóstico. */
    data class Report(
        val problems: List<String>,
        val interpreter: String?,
    ) {
        val ok: Boolean get() = problems.isEmpty()

        /** Texto para la UI: los problemas, uno por línea. */
        fun summary(): String = problems.joinToString(separator = "\n")
    }

    /** Nombres posibles del cargador glibc aarch64 dentro del paquete. */
    private val LOADER_NAMES = listOf("ld-linux-aarch64.so.1")

    /** Bibliotecas sin las cuales el cargador no arranca nada. */
    private val REQUIRED_LIBS = listOf("libc.so.6")

    /**
     * Revisa los binarios declarados en [layout].
     *
     * @param expectAarch64 Si es `true`, un binario que no sea ARM64 se
     *   reporta como problema: en un móvil ARM64 un ejecutable x86_64 lanzado
     *   directamente no arranca.
     */
    fun inspect(layout: RuntimeLayout, expectAarch64: Boolean = true): Report {
        val problems = mutableListOf<String>()
        var interpreter: String? = null

        for ((component, path) in layout.binaries) {
            val binary = File(path)

            if (!binary.exists()) {
                problems += "Falta el ejecutable de ${component.label}: $path"
                continue
            }
            if (!binary.isFile) {
                problems += "La ruta de ${component.label} no es un archivo: $path"
                continue
            }
            if (binary.length() == 0L) {
                problems += "El ejecutable de ${component.label} está vacío (0 bytes): $path"
                continue
            }
            if (!ElfImage.isElf(binary)) {
                problems += "El archivo de ${component.label} no es un ELF válido: $path"
                continue
            }
            if (!binary.canExecute()) {
                problems += "El ejecutable de ${component.label} no tiene permiso de ejecución: $path"
            }
            if (expectAarch64 && component == BinaryComponent.BOX64) {
                val machine = ElfImage.machine(binary)
                if (machine != null && machine != ElfImage.EM_AARCH64) {
                    problems += "Box64 no es ARM64 (e_machine=$machine): $path"
                }
            }

            // El intérprete solo importa para el binario que el kernel ejecuta
            // directamente. Los que van por debajo del traductor (Wine) los
            // carga él y su PT_INTERP es decorativo.
            if (component != BinaryComponent.BOX64) continue
            val declared = ElfImage.interpreter(binary) ?: continue
            interpreter = declared
            val loader = File(declared)
            if (!loader.isFile) {
                problems += "Falta el intérprete «$declared» que box64 necesita para arrancar"
                continue
            }
            if (!loader.canExecute()) {
                problems += "El intérprete «$declared» no tiene permiso de ejecución"
            }
            val libDir = loader.parentFile
            for (lib in REQUIRED_LIBS) {
                val file = File(libDir, lib)
                if (!file.isFile) {
                    problems += "Falta la biblioteca «$lib» junto al intérprete ($declared)"
                }
            }
        }

        return Report(problems = problems, interpreter = interpreter)
    }

    /**
     * Ruta del cargador que acompaña a un binario, si el paquete lo trae.
     *
     * Se busca junto al ejecutable (`<dir>/lib/...`), que es como lo empaqueta
     * `tools/fetch-runtime.sh`. Devolver `null` no es un error: significa que
     * hay que lanzar el binario directamente y confiar en su `PT_INTERP`.
     */
    fun loaderFor(binaryPath: String): String? {
        val dir = File(binaryPath).parentFile ?: return null
        val libDir = File(dir, "lib")
        for (name in LOADER_NAMES) {
            val candidate = File(libDir, name)
            if (candidate.isFile) return candidate.absolutePath
        }
        return null
    }
}
