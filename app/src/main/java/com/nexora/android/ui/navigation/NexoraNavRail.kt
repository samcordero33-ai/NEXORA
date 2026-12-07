package com.nexora.android.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexora.android.ui.theme.NexoraAccent
import com.nexora.android.ui.theme.NexoraAccentAlt
import com.nexora.android.ui.theme.NexoraMonoStyle

/** Ancho del riel. Fijo: la biblioteca necesita el resto para sus dos columnas. */
val NAV_RAIL_WIDTH = 88.dp

/**
 * Riel de navegación lateral izquierdo.
 *
 * Es compacto y **fijo**: no se colapsa ni se desliza, porque en una tableta
 * horizontal siempre hay sitio y porque un riel que aparece y desaparece obliga
 * a recordar dónde estaba cada cosa. El logo "N" cierra la esquina superior y
 * actúa como marca, no como botón: volver a la biblioteca ya lo hace su icono.
 *
 * @param selected Destino activo.
 * @param onSelect Se invoca al tocar un destino distinto del activo.
 */
@Composable
fun NexoraNavRail(
    selected: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val surface = MaterialTheme.colorScheme.surface
    val border = MaterialTheme.colorScheme.outline

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(NAV_RAIL_WIDTH)
            .background(surface)
            .drawBehind {
                // Filo derecho de 1 px: separa el riel del contenido sin una
                // línea dura a todo lo alto.
                drawRect(
                    color = border,
                    topLeft = Offset(size.width - 1.dp.toPx(), 0f),
                    size = androidx.compose.ui.geometry.Size(1.dp.toPx(), size.height),
                )
            }
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NexoraLogo()

        Spacer(modifier = Modifier.height(22.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppDestination.entries.forEach { destination ->
                NavRailItem(
                    destination = destination,
                    selected = destination == selected,
                    onClick = { if (destination != selected) onSelect(destination) },
                )
            }
        }
    }
}

/**
 * Marca de la aplicación: una "N" en celeste sobre un cuadrado redondeado.
 *
 * El halo se dibuja con un degradado radial en vez de una sombra: `shadow` en
 * Compose no admite color, y un halo azul es justo lo que hace que la marca se
 * lea como "encendida" sobre el fondo oscuro.
 */
@Composable
private fun NexoraLogo(modifier: Modifier = Modifier) {
    val glow = NexoraAccentAlt.copy(alpha = 0.30f)
    Box(
        modifier = modifier
            .size(48.dp)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glow, Color.Transparent),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension,
                    ),
                    radius = size.minDimension,
                )
            }
            .background(
                color = NexoraAccentAlt.copy(alpha = 0.10f),
                shape = RoundedCornerShape(14.dp),
            )
            .border(
                width = 1.dp,
                color = NexoraAccentAlt.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "N",
            style = NexoraMonoStyle.copy(
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.sp,
            ),
            color = NexoraAccentAlt,
        )
    }
}

/**
 * Una entrada del riel: icono, etiqueta y barra de estado.
 *
 * La barra vertical de la izquierda es el único indicador de selección que no
 * depende del color del icono, así que sigue funcionando para quien no distingue
 * el azul del gris.
 */
@Composable
private fun NavRailItem(
    destination: AppDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val tint by animateColorAsState(
        targetValue = if (selected) NexoraAccentAlt else scheme.onSurfaceVariant,
        animationSpec = tween(durationMillis = 180),
        label = "rail-tint",
    )
    val background by animateColorAsState(
        targetValue = if (selected) NexoraAccent.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "rail-bg",
    )
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(66.dp)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(color = background, shape = RoundedCornerShape(14.dp))
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick,
                )
                .drawBehind {
                    if (!selected) return@drawBehind
                    // Barra de 3 dp pegada al borde izquierdo del riel.
                    drawRoundRect(
                        color = NexoraAccentAlt,
                        topLeft = Offset(-8.dp.toPx(), size.height * 0.28f),
                        size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height * 0.44f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()),
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = destination.icon,
                contentDescription = destination.label,
                tint = tint,
                modifier = Modifier.size(23.dp),
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = destination.shortLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.3.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = tint,
            )
        }
    }
}
