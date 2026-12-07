package com.nexora.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexora.android.runtime.preferences.AppTheme
import com.nexora.android.runtime.preferences.GlobalPreferences
import com.nexora.android.ui.components.NexoraPanel
import com.nexora.android.ui.components.NexoraPill
import com.nexora.android.ui.components.NexoraSectionLabel
import com.nexora.android.ui.settings.GlobalSettingsViewModel
import com.nexora.android.ui.theme.NexoraAccent
import com.nexora.android.ui.theme.NexoraAccentAlt
import com.nexora.android.ui.theme.NexoraScreenTitleStyle
import com.nexora.android.ui.theme.NexoraWarning
import kotlin.math.roundToInt

/**
 * Ruta de los Ajustes Globales.
 *
 * @param appVersion Versión que se muestra en la tarjeta "Sistema". La pasa la
 *   Activity porque sale de `PackageManager`, no del estado de la pantalla.
 */
@Composable
fun GlobalSettingsRoute(
    appVersion: String,
    modifier: Modifier = Modifier,
    viewModel: GlobalSettingsViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val prefs = state.preferences

    GlobalSettingsScreen(
        appVersion = appVersion,
        theme = prefs.theme,
        brightness = prefs.brightness,
        ramGb = prefs.ramGb,
        animationsEnabled = prefs.animationsEnabled,
        autoExportLogs = prefs.autoExportLogs,
        defaultBackend = prefs.defaultBackend,
        infoMessage = state.infoMessage,
        errorMessage = state.errorMessage,
        onThemeChange = viewModel::setTheme,
        onBrightnessChange = viewModel::setBrightness,
        onRamChange = viewModel::setRamGb,
        onAnimationsChange = viewModel::setAnimationsEnabled,
        onAutoExportChange = viewModel::setAutoExportLogs,
        onBackendChange = viewModel::setDefaultBackend,
        onReset = viewModel::resetAll,
        onDismissMessages = viewModel::dismissMessages,
        modifier = modifier,
    )
}

/**
 * Pantalla "Ajustes Globales".
 *
 * Tres tarjetas y nada más: apariencia, rendimiento y sistema. Lo que antes
 * estaba repartido en cinco secciones con encabezados sueltos cabe aquí porque
 * cada tarjeta es un bloque cerrado con su título, y en tableta horizontal los
 * tres se ven casi sin desplazar.
 */
@Composable
fun GlobalSettingsScreen(
    appVersion: String,
    theme: AppTheme,
    brightness: Float,
    ramGb: Int,
    animationsEnabled: Boolean,
    autoExportLogs: Boolean,
    defaultBackend: String,
    infoMessage: String?,
    errorMessage: String?,
    onThemeChange: (AppTheme) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onRamChange: (Int) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onAutoExportChange: (Boolean) -> Unit,
    onBackendChange: (String) -> Unit,
    onReset: () -> Unit,
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 24.dp),
    ) {
        Text(
            text = "Ajustes Globales",
            style = NexoraScreenTitleStyle,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Preferencias que se aplican a todos los juegos.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (infoMessage != null || errorMessage != null) {
            Spacer(modifier = Modifier.height(14.dp))
            SettingsMessage(
                message = infoMessage ?: errorMessage.orEmpty(),
                isError = errorMessage != null,
                onDismiss = onDismissMessages,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Column(
            modifier = Modifier.widthIn(max = 960.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SettingsCard(icon = Icons.Outlined.Palette, title = "Apariencia") {
                BrightnessRow(brightness = brightness, onBrightnessChange = onBrightnessChange)

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Tema",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NexoraPill(
                        label = "Claro",
                        selected = theme == AppTheme.LIGHT,
                        onClick = { onThemeChange(AppTheme.LIGHT) },
                    )
                    NexoraPill(
                        label = "Oscuro",
                        selected = theme != AppTheme.LIGHT,
                        onClick = { onThemeChange(AppTheme.DARK) },
                    )
                }
            }

            SettingsCard(icon = Icons.Outlined.Memory, title = "Rendimiento") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "RAM asignada",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    // El indicador numérico va a la derecha y en celeste: es el
                    // dato que se mira mientras se arrastra el dedo.
                    Text(
                        text = "$ramGb GB",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        ),
                        color = NexoraAccentAlt,
                    )
                }

                Slider(
                    value = ramGb.toFloat(),
                    onValueChange = { onRamChange(it.roundToInt()) },
                    valueRange = GlobalPreferences.MIN_RAM_GB.toFloat()..
                        GlobalPreferences.MAX_RAM_GB.toFloat(),
                    steps = GlobalPreferences.MAX_RAM_GB - GlobalPreferences.MIN_RAM_GB - 1,
                    colors = sliderColors(),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${GlobalPreferences.MIN_RAM_GB} GB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${GlobalPreferences.MAX_RAM_GB} GB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Se guarda con el perfil del motor. Wine no impone un límite " +
                        "duro de memoria: el valor orienta la configuración del prefijo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsCard(icon = Icons.Outlined.Info, title = "Sistema") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Versión actual",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Paquete com.nexora.android",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "v$appVersion Beta",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                        ),
                        color = NexoraAccentAlt,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(modifier = Modifier.height(12.dp))

                NexoraSectionLabel(text = "Avanzado")
                Spacer(modifier = Modifier.height(6.dp))

                SwitchRow(
                    label = "Animaciones",
                    description = "Transiciones entre pantallas.",
                    checked = animationsEnabled,
                    onCheckedChange = onAnimationsChange,
                )
                SwitchRow(
                    label = "Exportar logs al fallar",
                    description = "Guarda un .txt cuando el motor se cae.",
                    checked = autoExportLogs,
                    onCheckedChange = onAutoExportChange,
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Backend de audio",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("pulse", "aaudio", "opensles").forEach { backend ->
                        NexoraPill(
                            label = backend,
                            selected = defaultBackend == backend,
                            onClick = { onBackendChange(backend) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                TextButton(onClick = onReset) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        tint = NexoraWarning,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Restablecer todo de fábrica",
                        style = MaterialTheme.typography.labelSmall,
                        color = NexoraWarning,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

/* ------------------------------------------------------------------------- */
/* Piezas                                                                     */
/* ------------------------------------------------------------------------- */

/**
 * Tarjeta de ajustes: cabecera con icono y título, y el contenido debajo.
 *
 * El contenido va dentro del mismo `NexoraPanel` a propósito: si cada bloque
 * fuera su propia tarjeta, tres ajustes se leerían como seis.
 */
@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    NexoraPanel(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        color = NexoraAccent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NexoraAccentAlt,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        content()
    }
}

@Composable
private fun BrightnessRow(
    brightness: Float,
    onBrightnessChange: (Float) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Outlined.Brightness6,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Brillo",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "${(brightness * 100).roundToInt()} %",
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = NexoraAccentAlt,
        )
    }

    Slider(
        value = brightness,
        onValueChange = onBrightnessChange,
        valueRange = GlobalPreferences.MIN_BRIGHTNESS..1f,
        colors = sliderColors(),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NexoraAccent,
            ),
        )
    }
}

@Composable
private fun SettingsMessage(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit,
) {
    val tint = if (isError) NexoraWarning else NexoraAccent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = tint.copy(alpha = 0.12f), shape = RoundedCornerShape(12.dp))
            .border(width = 1.dp, color = tint.copy(alpha = 0.35f), shape = RoundedCornerShape(12.dp))
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onDismiss) {
            Text("OK", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun sliderColors() = SliderDefaults.colors(
    thumbColor = NexoraAccent,
    activeTrackColor = NexoraAccent,
    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
    activeTickColor = Color.Transparent,
    inactiveTickColor = Color.Transparent,
)
