package app.albayt.core.designsystem.clip

/** A star of «ليل»: where it is in a sky of [ClipStars.WIDE] by [ClipStars.TALL], how large, and how bright. */
internal class ClipStar(val x: Float, val y: Float, val radius: Float, val share: Float, val warm: Boolean = false)

/** The sky of «ليل», star by star as the design draws it (V3). */
internal object ClipStars {
    const val WIDE = 90f
    const val TALL = 160f

    val all = listOf(
        ClipStar(23.0f, 83.5f, 0.26f, 0.7f),
        ClipStar(55.6f, 13.6f, 0.18f, 0.7f),
        ClipStar(24.8f, 38.2f, 0.36f, 1.0f),
        ClipStar(43.0f, 97.3f, 0.18f, 0.5f),
        ClipStar(75.9f, 80.4f, 0.18f, 0.5f),
        ClipStar(16.4f, 143.8f, 0.18f, 0.5f),
        ClipStar(72.2f, 43.3f, 0.36f, 0.7f),
        ClipStar(36.2f, 120.9f, 0.36f, 0.5f),
        ClipStar(76.8f, 18.2f, 0.18f, 0.7f),
        ClipStar(84.1f, 67.7f, 0.26f, 0.7f),
        ClipStar(51.2f, 82.0f, 0.36f, 0.7f),
        ClipStar(60.3f, 139.6f, 0.26f, 1.0f),
        ClipStar(61.4f, 106.0f, 0.26f, 1.0f),
        ClipStar(50.8f, 108.2f, 0.18f, 1.0f),
        ClipStar(25.4f, 22.2f, 0.36f, 0.7f),
        ClipStar(10.4f, 120.9f, 0.36f, 0.5f),
        ClipStar(27.7f, 116.2f, 0.18f, 1.0f, warm = true),
        ClipStar(67.0f, 59.2f, 0.26f, 0.7f),
        ClipStar(45.5f, 149.8f, 0.26f, 0.5f, warm = true),
        ClipStar(53.4f, 8.6f, 0.18f, 0.7f),
        ClipStar(54.3f, 26.8f, 0.18f, 0.7f),
        ClipStar(29.4f, 144.0f, 0.36f, 1.0f),
        ClipStar(35.4f, 130.6f, 0.18f, 1.0f),
        ClipStar(25.8f, 96.6f, 0.18f, 0.7f),
        ClipStar(85.1f, 80.1f, 0.26f, 0.7f, warm = true),
        ClipStar(85.9f, 50.0f, 0.36f, 1.0f),
        ClipStar(14.2f, 96.5f, 0.26f, 1.0f),
        ClipStar(80.1f, 92.9f, 0.26f, 0.5f),
        ClipStar(52.5f, 143.4f, 0.18f, 0.7f),
        ClipStar(55.7f, 47.6f, 0.26f, 0.5f),
        ClipStar(29.3f, 57.9f, 0.26f, 0.7f),
        ClipStar(11.8f, 122.7f, 0.18f, 0.5f),
        ClipStar(57.9f, 43.3f, 0.26f, 0.7f),
        ClipStar(57.6f, 18.2f, 0.26f, 1.0f),
        ClipStar(73.0f, 68.0f, 0.18f, 1.0f, warm = true),
        ClipStar(57.6f, 133.2f, 0.36f, 0.5f),
        ClipStar(5.8f, 143.8f, 0.26f, 1.0f),
        ClipStar(18.4f, 44.7f, 0.18f, 0.7f),
        ClipStar(52.5f, 65.5f, 0.26f, 1.0f),
        ClipStar(38.0f, 65.3f, 0.36f, 0.7f, warm = true),
        ClipStar(16.1f, 4.7f, 0.36f, 1.0f),
        ClipStar(21.7f, 112.8f, 0.26f, 0.5f),
        ClipStar(75.4f, 129.3f, 0.26f, 0.5f, warm = true),
        ClipStar(6.8f, 135.9f, 0.18f, 0.7f),
        ClipStar(51.5f, 5.9f, 0.18f, 0.7f),
        ClipStar(23.1f, 6.9f, 0.36f, 1.0f, warm = true),
    )
}
