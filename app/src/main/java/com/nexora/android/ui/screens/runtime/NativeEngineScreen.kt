package com.nexora.android.ui.screens.runtime

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexora.android.runtime.binary.BinaryComponent
import com.nexora.android.ui.components.NexoraPanel
import com.nexora.android.ui.components.NexoraPill
import com.nexora.android.ui.components.NexoraSectionLabel
import com.nexora.android.ui.components.StatusDot
import com.nexora.android.ui.runtime.EngineComponentStatus
import com.nexora.android.ui.runtime.EngineHealth
import com.nexora.android.ui.runtime.EngineLogLevel
import com.nexora.android.ui.runtime.EngineLogLine
import com.nexora.android.ui.runtime.EngineSnapshot
import com.nexora.android.ui.runtime.NativeEngineUiState
import com.nexora.android.ui.runtime.NativeEngineViewModel
import com.nexora.android.ui.theme.NexoraAccent
import com.nexora.android.ui.theme.NexoraAccentAlt
import com.nexora.android.ui.theme.NexoraConsole
import com.nexora.android.ui.theme.NexoraDanger
import com.nexora.android.ui.theme.NexoraMonoLargeStyle
import com.nexora.android.ui.theme.NexoraScreenTitleStyle
import com.nexora.android.ui.theme.NexoraSuccess
import com.nexora.android.ui.theme.NexoraWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Ruta de la pantalla "Motor Nativo": conecta el ViewModel con la pantalla pura.
 */
@Composable
fun NativeEngineRoute(
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NativeEngineViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    NativeEngineScreen(
        state = state,
        onReinstall = viewModel::reinstall,
        onRefresh = { viewModel.refresh(force = false) },
        onOpenDiagnostics = onOpenDiagnostics,
        modifier = modifier,
    )
}

/**
 * Pantalla "Motor Nativo".
 *
 * Responde a una sola pregunta —¿puedo lanzar un juego o no?— y a su continuación
 * natural: si no puedo, ¿por qué? Por eso el estado vive en la cabecera, el
 * detalle en las píldoras y la explicación en el log.
 */
@Composable
fun NativeEngineScreen(
    state: NativeEngineUiState,
    onReinstall: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snapshot = state.snapshot

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 24.dp),
    ) {
        EngineHeader(
            health = snapshot.health,
            busy = state.busy,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = snapshot.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
        )

        Spacer(modifier = Modifier.height(20.dp))

        ComponentPills(snapshot = snapshot, onRefresh = onRefresh)

        Spacer(modifier = Modifier.height(20.dp))

        LogPanel(
            log = state.log,
            loading = state.loading,
            modifier = Modifier.weight(1f),
        )

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onReinstall,
            enabled = !state.busy,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NexoraAccent,
                contentColor = Color.White,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            if (state.installing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White,
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (state.installing) "INSTALANDO…" else "REINSTALAR RUNTIME",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                ),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Ruta: ${snapshot.rootPath.ifBlank { "files/runtime" }}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            FooterLink(
                text = "Diagnóstico",
                enabled = true,
                onClick = onOpenDiagnostics,
            )
            Spacer(modifier = Modifier.width(8.dp))
            FooterLink(
                text = "Comprobar de nuevo",
                enabled = !state.busy,
                onClick = onRefresh,
            )
        }
    }
}

/**
 * Enlace del pie de la pantalla.
 *
 * Es texto y no botón porque estas acciones son secundarias: el único botón con
 * peso de la pantalla es "REINSTALAR RUNTIME".
 */
@Composable
private fun FooterLink(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = if (enabled) NexoraAccentAlt else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (enabled) NexoraAccentAlt.copy(alpha = 0.10f) else Color.Transparent,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/**
 * Cabecera con el título y el indicador de estado.
 *
 * El estado va a la derecha y no debajo del título porque es lo primero que se
 * mira al entrar: "¿está instalado?".
 */
@Composable
private fun EngineHeader(
    health: EngineHealth,
    busy: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Motor Nativo",
                style = NexoraScreenTitleStyle,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Wine y Box64 empaquetados en la aplicación",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        StatusBadge(health = health, busy = busy)
    }
}

/** Indicador "Instalado" con punto verde, o ámbar/rojo si falta algo. */
@Composable
private fun StatusBadge(
    health: EngineHealth,
    busy: Boolean,
    modifier: Modifier = Modifier,
) {
    val color = colorFor(health)
    val label = if (busy && health == EngineHealth.UNKNOWN) "Comprobando" else health.label

    Row(
        modifier = modifier
            .background(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(50))
            .border(width = 1.dp, color = color.copy(alpha = 0.45f), shape = RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusDot(color = color, size = 8.dp)
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                letterSpacing = 0.3.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = color,
        )
    }
}

/**
 * Píldoras de Box64 y Wine.
 *
 * Cada píldora muestra la versión declarada en el manifiesto y se marca en azul
 * si ese componente está en disco. Con una sola versión empaquetada la píldora
 * es informativa; el día que convivan dos, elegir una será seleccionarla. Tocar
 * vuelve a comprobar el disco, que es la única acción con sentido hoy.
 */
@Composable
private fun ComponentPills(
    snapshot: EngineSnapshot,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ComponentGroup(
            status = snapshot.statusOf(BinaryComponent.BOX64),
            fallback = "Box64",
            onRefresh = onRefresh,
        )
        ComponentGroup(
            status = snapshot.statusOf(BinaryComponent.WINE),
            fallback = "Wine",
            onRefresh = onRefresh,
        )
    }
}

@Composable
private fun ComponentGroup(
    status: EngineComponentStatus?,
    fallback: String,
    onRefresh: () -> Unit,
) {
    val installed = status?.installed == true
    val label = status?.displayName ?: "$fallback · —"

    NexoraPill(
        label = label,
        selected = installed,
        onClick = onRefresh,
        dotColor = if (installed) NexoraSuccess else NexoraWarning,
    )
}

/**
 * Tarjeta del log técnico.
 *
 * Fondo de consola, tipografía monoespaciada y auto-scroll al final mientras el
 * usuario no haya subido a leer: un log que se mueve solo cuando intentas leer
 * el principio es peor que no tener log.
 */
@Composable
private fun LogPanel(
    log: List<EngineLogLine>,
    loading: Boolean,
    modifier: Modifier = Modifier,
) {
    NexoraPanel(modifier = modifier.fillMaxWidth(), padding = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NexoraSectionLabel(text = "Log Técnico", color = NexoraAccentAlt)
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${log.size} líneas",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .padding(horizontal = 10.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(NexoraConsole)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(14.dp),
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            when {
                loading && log.isEmpty() -> ConsolePlaceholder("Leyendo el manifiesto del runtime…")
                log.isEmpty() -> ConsolePlaceholder("Sin eventos todavía.")
                else -> LogLines(log = log)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ConsolePlaceholder(text: String) {
    Text(
        text = text,
        style = NexoraMonoLargeStyle,
        color = Color(0xFF64748B),
    )
}

@Composable
private fun LogLines(log: List<EngineLogLine>) {
    val listState = rememberLazyListState()

    LaunchedEffect(log.size) {
        if (log.isNotEmpty()) listState.scrollToItem(log.lastIndex)
    }

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        items(items = log, key = { it.timestampMs.toString() + it.text.hashCode() }) { line ->
            LogLine(line)
        }
    }
}

@Composable
private fun LogLine(line: EngineLogLine) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = formatClock(line.timestampMs),
            style = NexoraMonoLargeStyle,
            color = Color(0xFF475569),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "[${line.level.tag}]",
            style = NexoraMonoLargeStyle.copy(fontWeight = FontWeight.Bold),
            color = colorFor(line.level),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = line.text,
            style = NexoraMonoLargeStyle,
            color = Color(0xFFCBD5E1),
            modifier = Modifier.weight(1f),
        )
    }
}

/** Animación de entrada del estado: evita el parpadeo "sin instalar" al abrir. */
private val CLOCK_FORMAT = SimpleDateFormat("HH:mm:ss", Locale.ROOT)

private fun formatClock(epochMs: Long): String =
    if (epochMs <= 0L) "--:--:--" else CLOCK_FORMAT.format(Date(epochMs))

private fun colorFor(health: EngineHealth): Color = when (health) {
    EngineHealth.INSTALLED -> NexoraSuccess
    EngineHealth.PARTIAL -> NexoraWarning
    EngineHealth.MISSING -> NexoraDanger
    EngineHealth.UNKNOWN -> NexoraAccentAlt
}

private fun colorFor(level: EngineLogLevel): Color = when (level) {
    EngineLogLevel.INFO -> NexoraAccentAlt
    EngineLogLevel.OK -> NexoraSuccess
    EngineLogLevel.WARN -> NexoraWarning
    EngineLogLevel.ERROR -> NexoraDanger
}
