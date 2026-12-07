package com.nexora.android.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * PALETA DE NEXORA
 * ---------------------------------------------------------------------------
 * Azul profundo sobre casi negro, con dos acentos fríos: azul eléctrico para
 * las acciones y celeste para el estado y los detalles. Es la convención de los
 * launchers de juego y la que mejor aprovecha una pantalla OLED en sesiones
 * largas: el fondo no es negro puro (evita el "hueco" cuando el panel no corta
 * del todo) y ningún color saturado ocupa grandes superficies.
 *
 * Fuente de verdad del diseño: ningún composable declara colores literales.
 * Los nombres son estables desde la Fase 1 para no tocar cien llamadas cada vez
 * que cambia el tono; lo que cambia es el valor.
 */

/** Fondo base: azul noche muy oscuro. */
val NexoraBackground = Color(0xFF0B0F17)

/** Superficie de tarjetas y paneles. */
val NexoraSurface = Color(0xFF121826)

/** Superficie elevada: chips, píldoras, botones secundarios. */
val NexoraSurfaceElevated = Color(0xFF18202F)

/** Acento principal: azul eléctrico. Acciones y estado activo. */
val NexoraAccent = Color(0xFF1A73E8)

/** Acento secundario: celeste. Detalles, selección y datos en vivo. */
val NexoraAccentAlt = Color(0xFF38BDF8)

/** Texto principal: blanco roto, no #FFFFFF (cansa menos). */
val NexoraTextPrimary = Color(0xFFF1F5F9)

/** Texto secundario / etiquetas. */
val NexoraTextSecondary = Color(0xFF94A3B8)

/** Texto deshabilitado. */
val NexoraTextDisabled = Color(0xFF64748B)

/** Borde de tarjetas y separadores. */
val NexoraBorder = Color(0xFF20293A)

/** Fondo del botón principal deshabilitado. */
val NexoraAccentMuted = Color(0xFF1E2C45)

/** Estado correcto: motor instalado, pasos completados. */
val NexoraSuccess = Color(0xFF22C55E)

/** Estado de advertencia (runtime a medias, permiso pendiente). */
val NexoraWarning = Color(0xFFF59E0B)

/** Estado crítico: fallo del motor y umbrales superados. */
val NexoraDanger = Color(0xFFEF4444)

/** Fondo de la consola del log técnico: más oscuro que el lienzo. */
val NexoraConsole = Color(0xFF070B12)

/** Texto sobre el acento: el azul eléctrico pide blanco, no negro. */
val NexoraOnAccent = Color(0xFFF8FAFC)

/*
 * TEMA CLARO
 * ---------------------------------------------------------------------------
 * NEXORA nace oscura, pero el usuario puede cambiar a claro desde Ajustes
 * Globales. El claro no es el oscuro invertido: baja la saturación del acento
 * para que el texto blanco siga teniendo contraste y el fondo es un gris azulado
 * suave en vez de blanco puro.
 */

/** Fondo del tema claro. */
val NexoraLightBackground = Color(0xFFF2F5FA)

/** Superficie de tarjetas en tema claro. */
val NexoraLightSurface = Color(0xFFFFFFFF)

/** Superficie elevada en tema claro. */
val NexoraLightSurfaceElevated = Color(0xFFE8EEF7)

/** Texto principal en tema claro. */
val NexoraLightTextPrimary = Color(0xFF0F172A)

/** Texto secundario en tema claro. */
val NexoraLightTextSecondary = Color(0xFF51607A)

/** Borde en tema claro. */
val NexoraLightBorder = Color(0xFFD5DEEB)
