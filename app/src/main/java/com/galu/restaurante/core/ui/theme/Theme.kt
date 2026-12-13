package com.galu.restaurante.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val EsquemaClaro = lightColorScheme(
    primary = Terracota,
    onPrimary = CremaContenedorMasBajo,
    primaryContainer = TerracotaContenedor,
    onPrimaryContainer = TerracotaOscuraTexto,
    secondary = Mostaza,
    onSecondary = CremaContenedorMasBajo,
    secondaryContainer = MostazaContenedor,
    onSecondaryContainer = MostazaOscuraTexto,
    tertiary = Oliva,
    onTertiary = CremaContenedorMasBajo,
    tertiaryContainer = OlivaContenedor,
    onTertiaryContainer = OlivaOscuraTexto,
    background = Crema,
    onBackground = CremaTexto,
    surface = Crema,
    onSurface = CremaTexto,
    surfaceVariant = CremaVariante,
    onSurfaceVariant = CremaVarianteTexto,
    surfaceContainerLowest = CremaContenedorMasBajo,
    surfaceContainerLow = CremaContenedorBajo,
    surfaceContainer = CremaContenedor,
    surfaceContainerHigh = CremaContenedorAlto,
    surfaceContainerHighest = CremaContenedorMasAlto,
    outline = ContornoClaro,
    outlineVariant = ContornoVarianteClaro,
    error = ErrorClaro,
    onError = CremaContenedorMasBajo,
    errorContainer = ErrorContenedorClaro,
    onErrorContainer = ErrorTextoClaro,
)

private val EsquemaOscuro = darkColorScheme(
    primary = TerracotaClara,
    onPrimary = TerracotaClaraTexto,
    primaryContainer = TerracotaContenedorOscuro,
    onPrimaryContainer = TerracotaContenedor,
    secondary = MostazaClara,
    onSecondary = MostazaClaraTexto,
    secondaryContainer = MostazaContenedorOscuro,
    onSecondaryContainer = MostazaContenedor,
    tertiary = OlivaClara,
    onTertiary = OlivaClaraTexto,
    tertiaryContainer = OlivaContenedorOscuro,
    onTertiaryContainer = OlivaContenedor,
    background = FondoOscuro,
    onBackground = FondoOscuroTexto,
    surface = FondoOscuro,
    onSurface = FondoOscuroTexto,
    surfaceVariant = CremaVarianteTexto,
    onSurfaceVariant = ContornoVarianteClaro,
    surfaceContainerLowest = FondoOscuroContenedorMasBajo,
    surfaceContainerLow = FondoOscuroContenedorBajo,
    surfaceContainer = FondoOscuroContenedor,
    surfaceContainerHigh = FondoOscuroContenedorAlto,
    surfaceContainerHighest = FondoOscuroContenedorMasAlto,
    outline = ContornoOscuro,
    outlineVariant = CremaVarianteTexto,
    error = ErrorOscuro,
    onError = ErrorOscuroTexto,
    errorContainer = ErrorContenedorOscuro,
    onErrorContainer = ErrorContenedorClaro,
)

/** Tema de la app: cálido, con modo oscuro y sin dynamic color. */
@Composable
fun GaluTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro,
        typography = Tipografia,
        content = content,
    )
}
