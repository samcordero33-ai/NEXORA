package com.nexora.android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexora.android.engine.input.EdgeScrollController
import com.nexora.android.engine.input.InputEvent
import com.nexora.android.engine.input.KeyStroke
import com.nexora.android.engine.input.RtsPointer
import com.nexora.android.engine.input.Vec2
import com.nexora.android.engine.input.VirtualKey
import com.nexora.android.ui.theme.NexoraAccentAlt
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.hypot

/*
 * Medidas del HUD. La disposición y las zonas de exclusión de gestos salen de
 * las mismas constantes: si se cambia una sin la otra, un toque en el trackpad
 * movería además el cursor al punto tocado.
 */
private val TRACKPAD_SIZE = 148.dp
private val CLICK_BUTTON_SIZE = 58.dp
private val CLUSTER_PADDING = 20.dp
private val CLICK_BUTTON_GAP = 10.dp
private val ESC_WIDTH = 66.dp
private val ESC_HEIGHT = 44.dp
private val HUD_PADDING = 18.dp

/** Distancia mínima para considerar que un toque es un arrastre. */
private const val DRAG_SLOP_PX = 18f

/** Periodo del desplazamiento por bordes (~60 Hz). */
private const val EDGE_SCROLL_FRAME_MS = 16L

/** Umbral por debajo del cual no merece la pena enviar un paneo. */
private const val EDGE_SCROLL_MIN_PX = 0.5f

/**
 * Superposición táctil del perfil "Mouse RTS (Solo Clics)".
 *
 * Sustituye al HUD genérico cuando el juego se controla solo con ratón. La
 * premisa es no tapar el mapa: un botón de Escape arriba a la izquierda, un
 * trackpad circular abajo a la derecha y dos botones de clic junto a él. Nada
 * más. Los mandos de consola (cruces, palancas, grupos) no aparecen porque en un
 * RTS no se usan y robaban la esquina donde se mira el terreno.
 *
 * Tres formas de mover el cursor, todas simultáneas:
 *
 * 1. **Trackpad**: arrastrar dentro del círculo mueve el cursor de forma
 *    relativa, así que el dedo nunca tapa lo que se quiere seleccionar.
 * 2. **Toque directo**: un toque en el mapa lleva el cursor a ese punto y hace
 *    clic; arrastrar dibuja el recuadro de selección.
 * 3. **Bordes**: llevar el cursor a una franja del borde desplaza la cámara.
 *
 * @param opacity Transparencia de los controles (viene del perfil de control).
 * @param onEvent Cada gesto traducido a ratón/teclado de escritorio.
 * @param edgeScrollEnabled Si el cursor en el borde desplaza la cámara.
 * @param dragBoxEnabled Si arrastrar en el mapa dibuja el recuadro.
 */
@Composable
fun RtsOverlay(
    opacity: Float,
    onEvent: (InputEvent) -> Unit,
    modifier: Modifier = Modifier,
    edgeScrollEnabled: Boolean = true,
    dragBoxEnabled: Boolean = true,
) {
    val pointer = remember { RtsPointer() }
    var cursor by remember { mutableStateOf(Vec2.ZERO) }
    var selection by remember { mutableStateOf<InputEvent.SelectionRect?>(null) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val surfacePx = Vec2(
            with(density) { maxWidth.toPx() },
            with(density) { maxHeight.toPx() },
        )

        LaunchedEffect(surfacePx) {
            pointer.onSurfaceChanged(surfacePx)
            cursor = pointer.cursor
        }

        // Zonas ocupadas por el HUD: un dedo que empieza ahí pertenece a un
        // botón, no al mapa.
        val exclusionRects = remember(surfacePx, density) {
            val pad = with(density) { CLUSTER_PADDING.toPx() }
            val track = with(density) { TRACKPAD_SIZE.toPx() }
            val button = with(density) { CLICK_BUTTON_SIZE.toPx() }
            val gap = with(density) { CLICK_BUTTON_GAP.toPx() }
            val escW = with(density) { ESC_WIDTH.toPx() }
            val escH = with(density) { ESC_HEIGHT.toPx() }
            val hudPad = with(density) { HUD_PADDING.toPx() }

            val trackLeft = surfacePx.x - pad - track
            val trackTop = surfacePx.y - pad - track
            listOf(
                Rect(trackLeft, trackTop, trackLeft + track, trackTop + track),
                Rect(
                    trackLeft - gap - button,
                    trackTop + track - button * 2 - gap,
                    trackLeft - gap,
                    trackTop + track,
                ),
                Rect(hudPad, hudPad, hudPad + escW, hudPad + escH),
            )
        }

        // Desplazamiento por bordes: late a 60 Hz mientras el cursor esté en la
        // franja sensible, aunque el dedo esté quieto o levantado.
        LaunchedEffect(edgeScrollEnabled, surfacePx) {
            if (!edgeScrollEnabled) return@LaunchedEffect
            val controller = EdgeScrollController()
            while (true) {
                delay(EDGE_SCROLL_FRAME_MS)
                val delta = controller.update(
                    cursor = cursor,
                    surface = surfacePx,
                    nowMs = System.nanoTime() / 1_000_000L,
                )
                if (delta.length() >= EDGE_SCROLL_MIN_PX) {
                    onEvent(InputEvent.CameraPan(delta))
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(pointer, exclusionRects, dragBoxEnabled) {
                    rtsMapGestures(
                        pointer = pointer,
                        exclusionRects = exclusionRects,
                        dragBoxEnabled = dragBoxEnabled,
                        onCursor = { cursor = it },
                        onSelection = { selection = it },
                        onEvent = onEvent,
                    )
                },
        ) {
            selection?.let { rect ->
                val left = minOf(rect.start.x, rect.end.x)
                val top = minOf(rect.start.y, rect.end.y)
                val boxSize = Size(
                    width = abs(rect.end.x - rect.start.x),
                    height = abs(rect.end.y - rect.start.y),
                )
                drawRect(
                    color = NexoraAccentAlt.copy(alpha = 0.16f),
                    topLeft = Offset(left, top),
                    size = boxSize,
                )
                drawRect(
                    color = NexoraAccentAlt,
                    topLeft = Offset(left, top),
                    size = boxSize,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }

            // Cursor: anillo con punto central. Se dibuja aquí y no como
            // composable para no añadir una capa que reciba toques.
            val center = Offset(cursor.x, cursor.y)
            drawCircle(
                color = NexoraAccentAlt.copy(alpha = 0.18f),
                radius = 16.dp.toPx(),
                center = center,
            )
            drawCircle(
                color = NexoraAccentAlt.copy(alpha = 0.85f),
                radius = 9.dp.toPx(),
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            drawCircle(color = NexoraAccentAlt, radius = 3.dp.toPx(), center = center)
        }

        EscapeButton(
            onClick = {
                onEvent(InputEvent.KeyAction(KeyStroke(VirtualKey.ESCAPE), true))
                onEvent(InputEvent.KeyAction(KeyStroke(VirtualKey.ESCAPE), false))
            },
            opacity = opacity,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(HUD_PADDING),
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(CLUSTER_PADDING)
                .alpha(opacity),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(CLICK_BUTTON_GAP),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(CLICK_BUTTON_GAP),
                horizontalAlignment = Alignment.End,
            ) {
                ClickButton(
                    label = "DER",
                    description = "Clic derecho: mover y atacar",
                    accent = true,
                    onClick = { onEvent(InputEvent.SecondaryClick(pointer.cursor)) },
                )
                ClickButton(
                    label = "IZQ",
                    description = "Clic izquierdo: seleccionar",
                    accent = false,
                    onClick = { onEvent(InputEvent.PrimaryClick(pointer.cursor)) },
                )
            }

            Trackpad(
                onDrag = { delta ->
                    pointer.moveBy(delta)
                    cursor = pointer.cursor
                    onEvent(InputEvent.CursorMove(pointer.cursor))
                },
                onTap = { onEvent(InputEvent.PrimaryClick(pointer.cursor)) },
            )
        }
    }
}

/**
 * Botón de Escape: pulsación completa (down + up) en un solo toque.
 *
 * Wine no reacciona a un `KEY_ESC` sin su liberación, así que se envían los dos
 * eventos seguidos: es lo que hace un teclado al apretar y soltar.
 */
@Composable
private fun EscapeButton(
    onClick: () -> Unit,
    opacity: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(width = ESC_WIDTH, height = ESC_HEIGHT)
            .alpha(opacity)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.38f))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.22f),
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "ESC",
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = Color.White.copy(alpha = 0.88f),
        )
    }
}

/**
 * Botón de clic.
 *
 * El derecho va en celeste y el izquierdo en blanco translúcido: en un RTS
 * confundirlos significa dar una orden de ataque donde querías seleccionar, así
 * que se distinguen por color además de por etiqueta.
 */
@Composable
private fun ClickButton(
    label: String,
    description: String,
    accent: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (accent) NexoraAccentAlt else Color.White.copy(alpha = 0.86f)
    val fill = if (accent) {
        NexoraAccentAlt.copy(alpha = 0.22f)
    } else {
        Color.Black.copy(alpha = 0.38f)
    }

    Box(
        modifier = Modifier
            .size(CLICK_BUTTON_SIZE)
            .clip(CircleShape)
            .background(fill)
            .border(
                width = 1.dp,
                color = tint.copy(alpha = 0.55f),
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = tint,
        )
    }
}

/**
 * Trackpad circular.
 *
 * Arrastrar mueve el cursor de forma relativa; tocar hace clic izquierdo donde
 * esté el cursor. La superficie es translúcida para que el mapa se siga viendo a
 * través, con una retícula tenue que da referencia de cuánto se ha movido el
 * dedo.
 */
@Composable
private fun Trackpad(
    onDrag: (Vec2) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(TRACKPAD_SIZE)
            .clip(CircleShape)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.28f),
                        Color.Black.copy(alpha = 0.46f),
                    ),
                ),
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.20f),
                shape = CircleShape,
            )
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() })
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(Vec2(dragAmount.x, dragAmount.y))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = radius * 0.62f,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = radius * 0.30f,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = 2.dp.toPx(),
            )
        }
    }
}

/**
 * Bucle de gestos del mapa.
 *
 * Se implementa a mano en vez de con `detectTapGestures` porque hay que
 * distinguir cuatro casos —toque, arrastre de selección, paneo a dos dedos y
 * dedo sobre el HUD— y eso solo lo decide una máquina de estados.
 */
private suspend fun PointerInputScope.rtsMapGestures(
    pointer: RtsPointer,
    exclusionRects: List<Rect>,
    dragBoxEnabled: Boolean,
    onCursor: (Vec2) -> Unit,
    onSelection: (InputEvent.SelectionRect?) -> Unit,
    onEvent: (InputEvent) -> Unit,
) {
    val pressed = mutableSetOf<Long>()
    val owned = mutableSetOf<Long>()
    val lastPositions = mutableMapOf<Long, Vec2>()
    var anchor = Vec2.ZERO
    var dragging = false
    var panning = false

    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent()
            for (change in event.changes) {
                val id = change.id.value
                val position = Vec2(change.position.x, change.position.y)

                when {
                    change.pressed && id !in pressed -> {
                        pressed += id
                        lastPositions[id] = position
                        val insideHud = exclusionRects.any { it.contains(change.position) }
                        if (!insideHud) {
                            owned += id
                            if (owned.size == 1) {
                                anchor = position
                                dragging = false
                                panning = false
                                pointer.moveTo(position)
                                onCursor(pointer.cursor)
                                onEvent(InputEvent.CursorMove(pointer.cursor))
                            } else {
                                // Segundo dedo: el gesto pasa a ser paneo y se
                                // cancela cualquier recuadro a medias.
                                panning = true
                                dragging = false
                                onSelection(null)
                            }
                        }
                    }

                    !change.pressed && id in pressed -> {
                        pressed -= id
                        if (id in owned) {
                            owned -= id
                            if (owned.isEmpty()) {
                                when {
                                    panning -> Unit
                                    dragging && dragBoxEnabled ->
                                        onEvent(InputEvent.SelectionRect(anchor, position))
                                    !dragging ->
                                        onEvent(InputEvent.PrimaryClick(pointer.cursor))
                                }
                                dragging = false
                                panning = false
                                onSelection(null)
                            }
                        }
                        lastPositions.remove(id)
                    }

                    change.pressed && id in owned -> {
                        val previous = lastPositions[id]
                        lastPositions[id] = position
                        if (panning) {
                            // Paneo: media de los deltas de los dedos activos.
                            if (previous != null) {
                                val delta = position - previous
                                if (hypot(delta.x, delta.y) > 0f) {
                                    onEvent(InputEvent.CameraPan(delta * 0.5f))
                                }
                            }
                        } else if (previous != null) {
                            if (!dragging && (position - anchor).length() > DRAG_SLOP_PX) {
                                dragging = true
                            }
                            if (dragging) {
                                if (dragBoxEnabled) {
                                    onSelection(InputEvent.SelectionRect(anchor, position))
                                } else {
                                    pointer.moveTo(position)
                                    onCursor(pointer.cursor)
                                    onEvent(InputEvent.CursorMove(pointer.cursor))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
