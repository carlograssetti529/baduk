package com.baduklens.engine

/**
 * One neural network packed into the APK. The list comes from `assets/katago/models.json`;
 * to add or replace a network, edit that file (see engine/README.md, "Changing the neural network").
 */
data class EngineModel(
    /** Short stable name, for example "strong". Saved in the user's settings. */
    val id: String,
    /** Name shown to the user when the app has no translated name for [id]. */
    val title: String,
    /** One sentence about speed and strength. */
    val summary: String,
    /** File name inside `assets/katago/models/`. */
    val fileName: String,
    val sizeBytes: Long,
    /** A sensible number of playouts for this network on a phone. */
    val recommendedVisits: Int,
)
