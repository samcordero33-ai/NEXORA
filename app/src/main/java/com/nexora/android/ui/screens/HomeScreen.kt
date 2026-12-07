package com.nexora.android.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexora.android.control.model.ControlLayout
import com.nexora.android.game.model.Game
import com.nexora.android.ui.navigation.AppDestination
import com.nexora.android.ui.navigation.NexoraNavRail
import com.nexora.android.ui.scanner.GameScannerViewModel
import com.nexora.android.ui.screens.library.LibraryScreen
import com.nexora.android.ui.screens.runtime.NativeEngineRoute

/**
 * Ruta raíz de NEXORA.
 *
 * Tres destinos viven dentro del riel —biblioteca, motor y ajustes— y cuatro
 * pantallas se abren **encima** de ellos y se cierran con atrás: ejecución,
 * editor del HUD, partidas y ajustes avanzados del juego. La navegación sigue
 * siendo estado, sin Navigation Compose ni back stack propio: en una app de seis
 * pantallas, un grafo de navegación añade una dependencia y un montón de estados
 * que hay que sincronizar a mano con los ViewModel.
 *
 * Aquí viven los efectos que necesitan `Context` o ciclo de vida: el selector de
 * carpetas del sistema, el permiso clásico de lectura y la relectura del acceso
 * al almacenamiento al volver a primer plano.
 */
@Composable
fun NexoraHomeRoute(
    modifier: Modifier = Modifier,
    viewModel: GameScannerViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val appVersion = remember(context) { readAppVersion(context) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null) viewModel.onFolderSelected(treeUri)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.refreshStorageAccess() }

    LaunchedEffect(uiState.storageAccess.needsLegacyReadPermission) {
        if (uiState.storageAccess.needsLegacyReadPermission) {
            val pending = viewModel.legacyReadPermissions()
            if (pending.isNotEmpty()) permissionLauncher.launch(pending)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshStorageAccess()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val gameOf: (String?) -> Game? = { id ->
        id?.let { wanted -> uiState.games.firstOrNull { it.id == wanted } }
    }

    val selectedGame = gameOf(uiState.selectedGameId)
    val runningGame = gameOf(uiState.runningGameId)
    val savesGame = gameOf(uiState.savesGameId)
    val settingsGame = gameOf(uiState.gameSettingsGameId)
    val editingGame = gameOf(uiState.controlEditorGameId)

    val controlLayout = uiState.controlLayout ?: ControlLayout.defaults(
        gameId = selectedGame?.id.orEmpty(),
    )

    // Pantallas que ocupan toda la ventana. El orden importa: la ejecución manda
    // sobre todo lo demás, porque es la única que no puede quedar tapada.
    when {
        runningGame != null -> {
            GameRunnerRoute(
                gameId = runningGame.id,
                controlLayout = controlLayout,
                onBack = viewModel::closeGameRunner,
                modifier = modifier,
            )
            return
        }

        editingGame != null -> {
            ControlEditorScreen(
                gameName = editingGame.name,
                layout = controlLayout,
                onBack = viewModel::closeControlEditor,
                onSave = viewModel::saveControlLayout,
                onReset = viewModel::resetControlLayout,
                onOpacityChange = viewModel::setOverlayOpacity,
                onDragBoxChange = viewModel::setDragBoxEnabled,
                onPresetChange = viewModel::setControlPreset,
                onPointerModeChange = viewModel::setPointerMode,
                onMoveControl = { action, x, y -> viewModel.moveControl(action, x, y) },
                onResizeControl = viewModel::resizeControl,
                onToggleVisibility = viewModel::toggleControlVisibility,
                modifier = modifier,
            )
            return
        }

        savesGame != null -> {
            SavesManagerRoute(
                gameId = savesGame.id,
                onBack = viewModel::closeSavesManager,
                modifier = modifier,
            )
            return
        }

        settingsGame != null -> {
            GameDetailScreen(
                game = settingsGame,
                onBack = viewModel::closeGameSettings,
                profileRecommendation = uiState.profileRecommendation,
                customParameters = uiState.customParameters,
                onSelectProfile = { profile -> viewModel.selectProfile(settingsGame.id, profile) },
                controlLayout = uiState.controlLayout,
                onEditControls = { viewModel.openControlEditor(settingsGame.id) },
                onPlay = { viewModel.requestPlay(settingsGame) },
                onChangeIcon = { viewModel.cycleGameIcon(settingsGame.id) },
                onCopyPath = viewModel::notifyPathCopied,
                onRemove = { viewModel.removeGame(settingsGame.id) },
                onOpenSaves = { viewModel.openSavesManager(settingsGame.id) },
                modifier = modifier,
            )
            return
        }

        uiState.showsDiagnostics -> {
            DiagnosticsRoute(
                onBack = viewModel::closeDiagnostics,
                modifier = modifier,
            )
            return
        }
    }

    var destination by rememberSaveable { mutableStateOf(AppDestination.START) }

    // Atrás vuelve a la biblioteca; si ya estamos en ella, deselecciona.
    BackHandler(enabled = destination != AppDestination.LIBRARY) {
        destination = AppDestination.LIBRARY
    }
    BackHandler(enabled = destination == AppDestination.LIBRARY && selectedGame != null) {
        viewModel.closeGameDetail()
    }

    NexoraShell(
        destination = destination,
        onDestinationSelected = { destination = it },
        modifier = modifier,
    ) { target ->
        when (target) {
            AppDestination.LIBRARY -> LibraryScreen(
                uiState = uiState,
                selectedGame = selectedGame,
                controlLayout = uiState.controlLayout,
                onSelectGame = viewModel::openGameDetail,
                onLaunch = viewModel::requestPlay,
                onPresetChange = viewModel::setControlPresetAndSave,
                onOpenControls = {
                    selectedGame?.let { viewModel.openControlEditor(it.id) }
                },
                onOpenSaves = {
                    selectedGame?.let { viewModel.openSavesManager(it.id) }
                },
                onOpenGameSettings = {
                    selectedGame?.let { viewModel.openGameSettings(it.id) }
                },
                onScanFolder = { folderPicker.launch(null) },
                onFindGames = viewModel::scanCommonDirectories,
                onClearLibrary = viewModel::clearLibrary,
                onGrantAllFilesAccess = {
                    viewModel.allFilesAccessIntent()?.let { context.startActivity(it) }
                },
                onDismissMessages = viewModel::dismissMessages,
            )

            AppDestination.RUNTIME -> NativeEngineRoute(
                onOpenDiagnostics = viewModel::openDiagnostics,
            )

            AppDestination.SETTINGS -> GlobalSettingsRoute(appVersion = appVersion)
        }
    }
}

/**
 * Armazón de la aplicación: riel a la izquierda y contenido a la derecha.
 *
 * El fondo lo pone aquí y no cada pantalla, para que la transición entre destinos
 * no muestre un destello del color por defecto de Compose.
 */
@Composable
private fun NexoraShell(
    destination: AppDestination,
    onDestinationSelected: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (AppDestination) -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        NexoraNavRail(
            selected = destination,
            onSelect = onDestinationSelected,
        )

        Box(modifier = Modifier.fillMaxHeight().weight(1f)) {
            AnimatedContent(
                targetState = destination,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "destination",
            ) { target ->
                content(target)
            }
        }
    }
}

/**
 * Versión de la aplicación tal como la declara el `PackageManager`.
 *
 * Se lee en vez de usar `BuildConfig` para no depender de que
 * `buildConfig = true` esté activado en el módulo.
 */
private fun readAppVersion(context: Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrNull().orEmpty().ifBlank { "0.0.0" }
