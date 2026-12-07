package com.nexora.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexora.android.ui.theme.NexoraAccent
import com.nexora.android.ui.theme.NexoraAccentAlt
import com.nexora.android.ui.theme.NexoraOverlineStyle
import com.nexora.android.ui.theme.NexoraSuccess

/*
 * Piezas compartidas del rediseño (Fase 16).
 *
 * Tres o cuatro formas bastan para que las tres pantallas nuevas se lean como
 * una sola aplicación: el panel, la píldora, la etiqueta de bloque y el halo de
 * selección. Todo lo demás es composición de esas piezas.
 */

/** Radio de las tarjetas grandes. */
val PANEL_SHAPE = RoundedCornerShape(20.dp)

/** Radio de las píldoras y chips. */
val PILL_SHAPE = RoundedCornerShape(50)

/**
 * Tarjeta base del rediseño.
 *
 * Usa `MaterialTheme.colorScheme.surface` en vez de un color fijo para que el
 * tema claro funcione sin duplicar la pieza.
 */
@Composable
fun NexoraPanel(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .background(color = scheme.surface, shape = PANEL_SHAPE)
            .border(
                width = 1.dp,
                color = borderColor ?: scheme.outline,
                shape = PANEL_SHAPE,
            )
            .padding(padding),
        content = content,
    )
}

/**
 * Etiqueta en versalitas que abre un bloque ("CONTROL PERFIL", "LOGROS").
 */
@Composable
fun NexoraSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
    Text(
        text = text.uppercase(),
        style = NexoraOverlineStyle,
        color = color ?: MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/**
 * Píldora seleccionable.
 *
 * Es el control que sustituye a los desplegables en todo lo que tenga dos o
 * tres opciones: se ve el estado sin abrir nada y se cambia con un toque.
 *
 * @param selected Pinta el fondo con el acento y el texto en blanco.
 * @param dotColor Punto de estado opcional a la izquierda (verde = activo).
 */
@Composable
fun NexoraPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            selected -> NexoraAccent
            else -> scheme.surfaceVariant
        },
        animationSpec = tween(durationMillis = 160),
        label = "pill-bg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> scheme.onSurfaceVariant.copy(alpha = 0.5f)
            selected -> Color.White
            else -> scheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 160),
        label = "pill-fg",
    )
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .background(color = background, shape = PILL_SHAPE)
            .border(
                width = 1.dp,
                color = if (selected) NexoraAccent else scheme.outline,
                shape = PILL_SHAPE,
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(color = dotColor, shape = CircleShape),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                letterSpacing = 0.2.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = contentColor,
        )
    }
}

/**
 * Halo de selección.
 *
 * `shadow` con color propio existe desde Compose 1.2, pero el color solo se
 * respeta en API 28+; por debajo queda una sombra negra que sigue separando la
 * tarjeta del fondo.
 *
 * **No pinta el borde**: el orden de los modificadores importa, y un borde
 * aplicado antes de un `background` queda tapado por él. Quien quiera las dos
 * cosas tiene que poner el borde después del fondo (ver `GameListItem`).
 */
fun Modifier.selectionGlow(
    shape: Shape = PANEL_SHAPE,
    color: Color = NexoraAccentAlt,
    elevation: Dp = 14.dp,
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = color.copy(alpha = 0.55f),
        spotColor = color.copy(alpha = 0.55f),
    )

/** Separador vertical de 1 dp entre las dos columnas de la biblioteca. */
@Composable
fun VerticalHairline(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(1.dp)
            .background(MaterialTheme.colorScheme.outline),
    )
}

/** Fila de etiqueta y valor, alineada a los extremos. */
@Composable
fun NexoraKeyValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = valueColor ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Punto de estado con halo, para "Instalado" / "Falta instalar". */
@Composable
fun StatusDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 8.dp,
) {
    val animatedSize by animateDpAsState(targetValue = size, label = "dot-size")
    Box(
        modifier = modifier
            .size(animatedSize + 6.dp)
            .background(color = color.copy(alpha = 0.18f), shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(animatedSize)
                .background(color = color, shape = CircleShape),
        )
    }
}

/** Verde de "todo listo". Se expone aquí para no repetir el import. */
val NexoraOk: Color get() = NexoraSuccess
