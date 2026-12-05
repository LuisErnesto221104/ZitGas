package com.example.zitgas.data.map

import com.example.zitgas.BuildConfig
import org.osmdroid.tileprovider.tilesource.XYTileSource

/**
 * Fuente de teselas del mapa: MapTiler (estilo streets-v2).
 * La clave se lee de local.properties (maptiler.key) y no se versiona en git.
 * Los datos son de OpenStreetMap: la atribución es obligatoria.
 */
object TileSources {
    const val ATRIBUCION = "© MapTiler © OpenStreetMap contributors"

    val MAPTILER_DARK: XYTileSource = XYTileSource(
        "MapTilerDark",
        0,
        20,
        512,
        ".png?key=${BuildConfig.MAPTILER_KEY}",
        arrayOf("https://api.maptiler.com/maps/streets-v2-dark/"),
        ATRIBUCION
    )

    /** Estilo oscuro en modo oscuro y claro en modo claro. */
    fun paraTema(oscuro: Boolean): XYTileSource = if (oscuro) MAPTILER_DARK else MAPTILER_STREETS

    val MAPTILER_STREETS: XYTileSource = XYTileSource(
        "MapTilerStreets",
        0,
        20,
        512,
        ".png?key=${BuildConfig.MAPTILER_KEY}",
        arrayOf("https://api.maptiler.com/maps/streets-v2/"),
        ATRIBUCION
    )
}
