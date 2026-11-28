package com.carplay.music.ui.player

/** Coarse genre buckets that drive the dancing-cat motion (not beat-synced). */
enum class GenreCatStyle {
    Pop,
    HipHop,
    Rock,
    Jazz,
    Ambient,
    Default,
}

data class CatDanceParams(
    val style: GenreCatStyle,
    /** Bounce period in ms (lower = faster). */
    val periodMs: Int,
    val bounceDp: Float,
    val swayDp: Float,
    /** How often the cat hops to a new spot while playing. */
    val roamIntervalMs: Long,
)

fun catDanceStyleFor(genre: String?): GenreCatStyle {
    val g = genre?.trim()?.lowercase().orEmpty()
    if (g.isEmpty()) return GenreCatStyle.Default
    return when {
        g.contains("pop") || g.contains("dance") || g.contains("edm") || g.contains("electro") ->
            GenreCatStyle.Pop
        g.contains("hip") || g.contains("rap") || g.contains("r&b") || g.contains("rnb") ->
            GenreCatStyle.HipHop
        g.contains("rock") || g.contains("metal") || g.contains("punk") ->
            GenreCatStyle.Rock
        g.contains("jazz") || g.contains("blues") || g.contains("soul") ->
            GenreCatStyle.Jazz
        g.contains("ambient") || g.contains("chill") || g.contains("lofi") ||
            g.contains("classical") || g.contains("piano") ->
            GenreCatStyle.Ambient
        else -> GenreCatStyle.Default
    }
}

fun catDanceParamsFor(genre: String?): CatDanceParams {
    return when (catDanceStyleFor(genre)) {
        GenreCatStyle.Pop -> CatDanceParams(
            style = GenreCatStyle.Pop,
            periodMs = 420,
            bounceDp = 10f,
            swayDp = 4f,
            roamIntervalMs = 3_200L,
        )
        GenreCatStyle.HipHop -> CatDanceParams(
            style = GenreCatStyle.HipHop,
            periodMs = 640,
            bounceDp = 6f,
            swayDp = 12f,
            roamIntervalMs = 4_200L,
        )
        GenreCatStyle.Rock -> CatDanceParams(
            style = GenreCatStyle.Rock,
            periodMs = 320,
            bounceDp = 14f,
            swayDp = 3f,
            roamIntervalMs = 2_600L,
        )
        GenreCatStyle.Jazz -> CatDanceParams(
            style = GenreCatStyle.Jazz,
            periodMs = 900,
            bounceDp = 5f,
            swayDp = 8f,
            roamIntervalMs = 5_500L,
        )
        GenreCatStyle.Ambient -> CatDanceParams(
            style = GenreCatStyle.Ambient,
            periodMs = 1400,
            bounceDp = 3f,
            swayDp = 5f,
            roamIntervalMs = 7_000L,
        )
        GenreCatStyle.Default -> CatDanceParams(
            style = GenreCatStyle.Default,
            periodMs = 700,
            bounceDp = 7f,
            swayDp = 5f,
            roamIntervalMs = 4_000L,
        )
    }
}
