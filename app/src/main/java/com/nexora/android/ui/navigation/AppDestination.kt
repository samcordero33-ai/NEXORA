package com.nexora.android.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Destinos del riel de navegación lateral.
 *
 * Son tres y no van a crecer: NEXORA no es una app de pestañas, es un lanzador
 * con una biblioteca, un motor y unos ajustes. Todo lo demás (editor del HUD,
 * partidas guardadas, diagnóstico, ejecución) se abre **encima** de estos tres y
 * se cierra con atrás, que es lo que el usuario espera de una pantalla de
 * detalle.
 *
 * El orden del enum es el orden del riel: de arriba abajo.
 */
enum class AppDestination(
    /** Texto del riel y título de la pantalla. */
    val label: String,
    /** Etiqueta corta para el riel, que mide 88 dp de ancho. */
    val shortLabel: String,
    val icon: ImageVector,
) {

    LIBRARY(
        label = "Biblioteca",
        shortLabel = "Juegos",
        icon = Icons.Outlined.SportsEsports,
    ),

    RUNTIME(
        label = "Motor Nativo",
        shortLabel = "Motor",
        icon = Icons.Outlined.Memory,
    ),

    SETTINGS(
        label = "Ajustes Globales",
        shortLabel = "Ajustes",
        icon = Icons.Outlined.Settings,
    ),
    ;

    companion object {

        /** Destino inicial al abrir la aplicación. */
        val START: AppDestination = LIBRARY
    }
}
