package com.nexora.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexora.android.runtime.preferences.AppTheme
import com.nexora.android.ui.screens.NexoraHomeRoute
import com.nexora.android.ui.settings.GlobalSettingsViewModel
import com.nexora.android.ui.theme.NexoraTheme
import com.nexora.android.ui.theme.WindowBrightnessEffect

/**
 * Actividad única de NEXORA.
 *
 * Toda la UI se compone en `NexoraHomeRoute`; la Activity solo aporta el
 * contenedor, el tema y el brillo de ventana. Los efectos que dependen del ciclo
 * de vida (selector de carpetas del sistema, petición de permisos) viven en la
 * ruta, no aquí.
 *
 * El tema y el brillo salen de `GlobalSettingsViewModel`: al no haber Navigation
 * Compose, el `ViewModelStoreOwner` es la Activity, así que la misma instancia
 * que usan los Ajustes Globales es la que decide aquí el esquema de color. Un
 * cambio de tema se ve al instante y sin reiniciar.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settingsViewModel: GlobalSettingsViewModel = viewModel()
            val settings by settingsViewModel.state.collectAsStateWithLifecycle()
            val preferences = settings.preferences

            // `SYSTEM` se resuelve a oscuro: NEXORA es oscura por identidad y el
            // tema del sistema en Android no distingue un launcher de juegos.
            val darkTheme = preferences.theme != AppTheme.LIGHT

            WindowBrightnessEffect(brightness = preferences.brightness)

            NexoraTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    NexoraHomeRoute()
                }
            }
        }
    }
}
