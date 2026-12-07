package com.nexora.android.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexora.android.R
import com.nexora.android.control.model.ControlLayout
import com.nexora.android.control.model.ControlPreset
import com.nexora.android.game.model.Game
import com.nexora.android.game.model.GameSource
import com.nexora.android.ui.components.NexoraPanel
import com.nexora.android.ui.components.NexoraPill
import com.nexora.android.ui.components.NexoraSectionLabel
import com.nexora.android.ui.components.PANEL_SHAPE
import com.nexora.android.ui.components.PILL_SHAPE
import com.nexora.android.ui.components.selectionGlow
import com.nexora.android.ui.components.vector
import com.nexora.android.ui.scanner.ScannerUiState
import com.nexora.android.ui.theme.NexoraAccent
import com.nexora.android.ui.theme.NexoraAccentAlt
import com.nexora.android.ui.theme.NexoraScreenTitleStyle
import com.nexora.android.ui.theme.NexoraWarning
import com.nexora.android.ui.util.formatBytes

/** Ancho de la columna de la lista. */
private val LIST_COLUMN_WIDTH = 330.dp

/**
 * Pantalla "Biblioteca" en dos columnas.
 *
 * A la izquierda, la lista de juegos detectados; a la derecha, la ficha del
 * seleccionado. En una tableta horizontal caben las dos sin scroll horizontal y
 * el usuario ve el cambio de selección sin perder de vista la lista, que es
 * justo lo que no pasa con el patrón móvil de "lista → detalle → atrás".
 *
 * La pantalla es pura: todo lo que necesita saber llega por parámetro y todo lo
 * que el usuario hace sale por un callback. El escaneo, los permisos y la
 * persistencia siguen viviendo en `GameScannerViewModel`.
 */
@Composable
fun LibraryScreen(
    uiState: ScannerUiState,
    selectedGame: Game?,
    controlLayout: ControlLayout?,
    onSelectGame: (String) -> Unit,
    onLaunch: (Game) -> Unit,
    onPresetChange: (ControlPreset) -> Unit,
    onOpenControls: () -> Unit,
    onOpenSaves: () -> Unit,
    onOpenGameSettings: () -> Unit,
    onScanFolder: () -> Unit,
    onFindGames: () -> Unit,
    onClearLibrary: () -> Unit,
    onGrantAllFilesAccess: () -> Unit,
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxSize()) {
        LibraryColumn(
            uiState = uiState,
            selectedGameId = selectedGame?.id,
            onSelectGame = onSelectGame,
            onScanFolder = onScanFolder,
            onFindGames = onFindGames,
            onClearLibrary = onClearLibrary,
            onGrantAllFilesAccess = onGrantAllFilesAccess,
            onDismissMessages = onDismissMessages,
        )

        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.outline),
        )

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            if (selectedGame == null) {
                EmptySelection(
                    hasGames = uiState.games.isNotEmpty(),
                    onScanFolder = onScanFolder,
                )
            } else {
                GameDetailPanel(
                    game = selectedGame,
                    layout = controlLayout,
                    onLaunch = { onLaunch(selectedGame) },
                    onPresetChange = onPresetChange,
                    onOpenControls = onOpenControls,
                    onOpenSaves = onOpenSaves,
                    onOpenGameSettings = onOpenGameSettings,
                )
            }
        }
    }
}

/* ------------------------------------------------------------------------- */
/* Columna izquierda                                                          */
/* ------------------------------------------------------------------------- */

@Composable
private fun LibraryColumn(
    uiState: ScannerUiState,
    selectedGameId: String?,
    onSelectGame: (String) -> Unit,
    onScanFolder: () -> Unit,
    onFindGames: () -> Unit,
    onClearLibrary: () -> Unit,
    onGrantAllFilesAccess: () -> Unit,
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(LIST_COLUMN_WIDTH)
            .fillMaxHeight()
            .padding(start = 22.dp, end = 18.dp, top = 20.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Biblioteca",
                    style = NexoraScreenTitleStyle,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = when {
                        uiState.isScanning -> "Escaneando…"
                        uiState.games.isEmpty() -> "Sin juegos detectados"
                        uiState.games.size == 1 -> "1 juego detectado"
                        else -> "${uiState.games.size} juegos detectados"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ScanMenuButton(
                isScanning = uiState.isScanning,
                hasGames = uiState.games.isNotEmpty(),
                onScanFolder = onScanFolder,
                onFindGames = onFindGames,
                onClearLibrary = onClearLibrary,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (uiState.games.isEmpty()) {
            EmptyLibraryCard(
                isScanning = uiState.isScanning,
                onScanFolder = onScanFolder,
                onFindGames = onFindGames,
                modifier = Modifier.weight(1f, fill = false),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
            ) {
                items(items = uiState.games, key = { it.id }) { game ->
                    GameListItem(
                        game = game,
                        selected = game.id == selectedGameId,
                        onClick = { onSelectGame(game.id) },
                    )
                }
            }
        }

        if (uiState.infoMessage != null || uiState.errorMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            MessageStrip(
                message = uiState.infoMessage ?: uiState.errorMessage.orEmpty(),
                isError = uiState.errorMessage != null,
                onDismiss = onDismissMessages,
            )
        }

        if (!uiState.storageAccess.canReadSharedStorage) {
            Spacer(modifier = Modifier.height(10.dp))
            StorageHint(onGrant = onGrantAllFilesAccess)
        }
    }
}

/**
 * Botón "+" con las acciones de biblioteca.
 *
 * Las tres acciones que antes ocupaban dos botones de ancho completo viven aquí:
 * en una lista de 330 dp, dos botones grandes se comen la mitad de la pantalla y
 * el escaneo se hace una vez cada mucho tiempo.
 */
@Composable
private fun ScanMenuButton(
    isScanning: Boolean,
    hasGames: Boolean,
    onScanFolder: () -> Unit,
    onFindGames: () -> Unit,
    onClearLibrary: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Box(
            modifier = Modifier
                .size(42.dp)
                .background(
                    color = if (isScanning) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else {
                        NexoraAccent
                    },
                    shape = RoundedCornerShape(13.dp),
                )
                .clickable(enabled = !isScanning) { expanded = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = "Añadir juegos",
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }

        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("Escanear una carpeta") },
                leadingIcon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                onClick = {
                    expanded = false
                    onScanFolder()
                },
            )
            DropdownMenuItem(
                text = { Text("Buscar en el dispositivo") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                onClick = {
                    expanded = false
                    onFindGames()
                },
            )
            if (hasGames) {
                DropdownMenuItem(
                    text = { Text("Vaciar la biblioteca") },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = NexoraWarning,
                        )
                    },
                    onClick = {
                        expanded = false
                        onClearLibrary()
                    },
                )
            }
        }
    }
}

/**
 * Fila de la lista.
 *
 * El juego seleccionado se marca con **borde celeste y halo**, no con un fondo
 * distinto: el halo se ve de reojo, que es como se mira una lista de la que solo
 * interesa saber qué hay seleccionado.
 */
@Composable
private fun GameListItem(
    game: Game,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }

    // El orden importa: sombra → fondo → borde. Un borde antes del fondo queda
    // tapado por él, y es el error clásico al componer tarjetas con halo.
    val decoration = if (selected) {
        Modifier
            .selectionGlow(shape = shape, elevation = 12.dp)
            .background(MaterialTheme.colorScheme.surface, shape)
            .border(width = 1.5.dp, color = NexoraAccentAlt, shape = shape)
    } else {
        Modifier.background(Color.Transparent, shape)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(decoration)
            .clip(shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GameThumbnail(game = game, size = 48.dp)

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = game.name,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitleOf(game),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (selected) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(NexoraAccentAlt, CircleShape),
            )
        }
    }
}

/**
 * Miniatura del juego.
 *
 * NEXORA no lee la carátula del `.exe` (no hay un formato estándar y habría que
 * extraer recursos PE), así que dibuja un degradado con el icono elegido. Es el
 * mismo criterio que la tarjeta de la Fase 3, en pequeño.
 */
@Composable
private fun GameThumbnail(
    game: Game,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        NexoraAccent.copy(alpha = 0.55f),
                        NexoraAccentAlt.copy(alpha = 0.20f),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                color = NexoraAccentAlt.copy(alpha = 0.30f),
                shape = RoundedCornerShape(12.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = game.iconPreset.vector,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.92f),
            modifier = Modifier.size(size * 0.46f),
        )
    }
}

/* ------------------------------------------------------------------------- */
/* Columna derecha: ficha                                                     */
/* ------------------------------------------------------------------------- */

@Composable
private fun GameDetailPanel(
    game: Game,
    layout: ControlLayout?,
    onLaunch: () -> Unit,
    onPresetChange: (ControlPreset) -> Unit,
    onOpenControls: () -> Unit,
    onOpenSaves: () -> Unit,
    onOpenGameSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val effective = layout ?: ControlLayout.defaults(game.id)

    Row(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 24.dp),
        verticalAlignment = Alignment.Top,
    ) {
        GameCover(game = game)

        Spacer(modifier = Modifier.width(28.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .height(COVER_HEIGHT),
            verticalArrangement = Arrangement.Top,
        ) {
            NexoraSectionLabel(text = "Juego seleccionado", color = NexoraAccentAlt)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = game.name,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitleOf(game),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(26.dp))

            ControlProfileSelector(
                preset = effective.preset,
                onPresetChange = onPresetChange,
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = effective.preset.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.weight(1f))

            LaunchRow(
                preset = effective.preset,
                onLaunch = onLaunch,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryAction(
                    icon = Icons.Outlined.Tune,
                    label = "Controles",
                    onClick = onOpenControls,
                )
                SecondaryAction(
                    icon = Icons.Outlined.Save,
                    label = "Partidas",
                    onClick = onOpenSaves,
                )
                SecondaryAction(
                    icon = Icons.Outlined.Settings,
                    label = "Ajustes",
                    onClick = onOpenGameSettings,
                )
            }
        }
    }
}

private val COVER_WIDTH = 250.dp
private val COVER_HEIGHT = 350.dp

/**
 * Portada grande.
 *
 * Es un marco con degradado y el icono del juego en grande: no hay carátula real
 * que mostrar y una caja vacía se leería como un error de carga.
 */
@Composable
private fun GameCover(
    game: Game,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(COVER_WIDTH)
            .height(COVER_HEIGHT)
            .shadow(
                elevation = 24.dp,
                shape = PANEL_SHAPE,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = NexoraAccent.copy(alpha = 0.45f),
            )
            .clip(PANEL_SHAPE)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        NexoraAccent.copy(alpha = 0.55f),
                        Color(0xFF0E1626),
                        Color(0xFF070B12),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                color = NexoraAccentAlt.copy(alpha = 0.28f),
                shape = PANEL_SHAPE,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = game.iconPreset.vector,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.90f),
            modifier = Modifier.size(96.dp),
        )

        // Velo inferior con el origen del juego: da peso a la portada y evita
        // que el icono flote en el centro sin contexto.
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                    ),
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                text = if (game.source == GameSource.SCAN) "Detectado por escaneo" else "Añadido a mano",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = Color.White.copy(alpha = 0.75f),
            )
        }
    }
}

/**
 * Selector de perfil de control.
 *
 * Es un desplegable y no una fila de píldoras porque los perfiles van a seguir
 * creciendo; con tres opciones cabrían, con seis no. El texto siempre empieza
 * por "Perfil:" para que la etiqueta y el valor se lean como una sola frase.
 */
@Composable
private fun ControlProfileSelector(
    preset: ControlPreset,
    onPresetChange: (ControlPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    Column(modifier = modifier) {
        NexoraSectionLabel(text = "Control perfil")
        Spacer(modifier = Modifier.height(8.dp))

        Box {
            Row(
                modifier = Modifier
                    .widthIn(min = 280.dp)
                    .background(color = scheme.surfaceVariant, shape = PILL_SHAPE)
                    .border(width = 1.dp, color = scheme.outline, shape = PILL_SHAPE)
                    .clickable { expanded = true }
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.SportsEsports,
                    contentDescription = null,
                    tint = NexoraAccentAlt,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Perfil: ${preset.label}",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 14.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (expanded) "▲" else "▼",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
            }

            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                ControlPreset.ALL.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = "Perfil: ${option.label}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (option == preset) {
                                        NexoraAccentAlt
                                    } else {
                                        scheme.onSurface
                                    },
                                )
                                Text(
                                    text = option.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        onClick = {
                            expanded = false
                            if (option != preset) onPresetChange(option)
                        },
                    )
                }
            }
        }
    }
}

/**
 * Botón de lanzar: círculo azul con el triángulo de play y, al lado, la acción
 * en mayúsculas.
 *
 * El círculo hace de icono y de botón a la vez, así que toda la fila responde al
 * toque: apuntar a 64 dp con el pulgar en una tableta es incómodo si solo el
 * círculo es pulsable.
 */
@Composable
private fun LaunchRow(
    preset: ControlPreset,
    onLaunch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onLaunch)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = NexoraAccent.copy(alpha = 0.80f),
                    spotColor = NexoraAccent.copy(alpha = 0.90f),
                )
                .background(color = NexoraAccent, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.PlayArrow,
                contentDescription = stringResource(R.string.action_play),
                tint = Color.White,
                modifier = Modifier.size(30.dp),
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column {
            Text(
                text = "LANZAR JUEGO",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = preset.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Acción secundaria de la ficha: icono y etiqueta en una píldora discreta. */
@Composable
private fun SecondaryAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .background(color = scheme.surface, shape = PILL_SHAPE)
            .border(width = 1.dp, color = scheme.outline, shape = PILL_SHAPE)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                letterSpacing = 0.4.sp,
            ),
            color = scheme.onSurface,
        )
    }
}

/* ------------------------------------------------------------------------- */
/* Estados vacíos y avisos                                                    */
/* ------------------------------------------------------------------------- */

@Composable
private fun EmptySelection(
    hasGames: Boolean,
    onScanFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(
                        color = NexoraAccent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(28.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.SportsEsports,
                    contentDescription = null,
                    tint = NexoraAccentAlt,
                    modifier = Modifier.size(40.dp),
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = if (hasGames) "Elige un juego" else "Tu biblioteca está vacía",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (hasGames) {
                    "Selecciona un título de la lista para ver su ficha y lanzarlo."
                } else {
                    "Escanea la carpeta donde guardas tus juegos de Windows."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!hasGames) {
                Spacer(modifier = Modifier.height(18.dp))
                NexoraPill(
                    label = "Escanear carpeta",
                    selected = true,
                    onClick = onScanFolder,
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    isScanning: Boolean,
    onScanFolder: () -> Unit,
    onFindGames: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NexoraPanel(modifier = modifier.fillMaxWidth()) {
        Text(
            text = if (isScanning) "Buscando ejecutables…" else "Ningún juego todavía",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "NEXORA detecta los .exe de tus carpetas de juegos y guarda la " +
                "biblioteca para no volver a escanear.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NexoraPill(label = "Carpeta", selected = true, onClick = onScanFolder)
            NexoraPill(label = "Buscar", selected = false, onClick = onFindGames)
        }
    }
}

@Composable
private fun MessageStrip(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = (if (isError) NexoraWarning else NexoraAccent).copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
        TextButton(onClick = onDismiss) {
            Text("OK", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun StorageHint(onGrant: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = NexoraWarning.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Sin acceso amplio solo se puede escanear con el selector de carpetas.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onGrant) {
            Text(
                "Dar acceso",
                style = MaterialTheme.typography.labelSmall,
                color = NexoraAccentAlt,
            )
        }
    }
}

/* ------------------------------------------------------------------------- */

private fun subtitleOf(game: Game): String {
    val size = if (game.sizeBytes > 0L) formatBytes(game.sizeBytes) else "tamaño desconocido"
    val folder = game.installDirectory
        ?.trimEnd('/')
        ?.substringAfterLast('/')
        ?.takeIf { it.isNotBlank() }
    return if (folder != null) "$folder · $size" else size
}
