package com.nexora.android.ui.runtime

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexora.android.runtime.binary.RuntimeBinaryLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Estado de la pantalla "Motor Nativo".
 *
 * @property loading `true` mientras se comprueba el disco por primera vez.
 * @property installing `true` mientras se extraen binarios.
 * @property snapshot Estado derivado del manifiesto y del disco.
 * @property log Log técnico de la última pasada.
 */
data class NativeEngineUiState(
    val loading: Boolean = true,
    val installing: Boolean = false,
    val snapshot: EngineSnapshot = EngineSnapshot(),
    val log: List<EngineLogLine> = emptyList(),
) {
    /** Hay trabajo en curso: el botón de reinstalar se deshabilita. */
    val busy: Boolean get() = loading || installing
}

/**
 * ViewModel del motor nativo.
 *
 * Reutiliza [RuntimeBinaryLoader], la misma pieza que usa el motor al lanzar un
 * juego: la pantalla no instala por su cuenta ni con otro criterio, así que lo
 * que se ve aquí es exactamente lo que se va a encontrar el runtime al arrancar.
 *
 * La comprobación corre en IO porque leer el manifiesto y recorrer `files/runtime`
 * toca disco; reinstalar además extrae cientos de megabytes.
 */
class NativeEngineViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val loader = RuntimeBinaryLoader(application.applicationContext)

    private val mutableState = MutableStateFlow(NativeEngineUiState())
    val state: StateFlow<NativeEngineUiState> = mutableState.asStateFlow()

    init {
        refresh(force = false)
    }

    /** Comprueba el runtime. `force` vuelve a extraer aunque el sello coincida. */
    fun refresh(force: Boolean = false) {
        if (mutableState.value.busy) return

        mutableState.update {
            it.copy(
                loading = !force,
                installing = force,
                log = if (force) {
                    listOf(
                        EngineLogLine(
                            level = EngineLogLevel.INFO,
                            text = "Reinstalación solicitada por el usuario",
                            timestampMs = System.currentTimeMillis(),
                        ),
                    )
                } else {
                    it.log
                },
            )
        }

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching { loader.ensureInstalled(force) }
            }

            outcome.onSuccess { result ->
                val snapshot = RuntimeHealth.snapshot(
                    manifest = result.manifest,
                    layout = result.layout,
                    message = result.message,
                )
                mutableState.update {
                    it.copy(
                        loading = false,
                        installing = false,
                        snapshot = snapshot,
                        log = RuntimeHealth.logFor(
                            snapshot = snapshot,
                            report = result.report,
                            problems = result.problems,
                        ),
                    )
                }
            }.onFailure { error ->
                mutableState.update {
                    it.copy(
                        loading = false,
                        installing = false,
                        log = it.log + EngineLogLine(
                            level = EngineLogLevel.ERROR,
                            text = error.message ?: error.javaClass.simpleName,
                            timestampMs = System.currentTimeMillis(),
                        ),
                    )
                }
            }
        }
    }

    /** Acción del botón "REINSTALAR RUNTIME". */
    fun reinstall() = refresh(force = true)
}
