package app.qurancommunity.core.designsystem.component

import androidx.compose.ui.graphics.Color

/**
 * The frame's colours: the teal, blue, coral and gold of Mushaf illumination, chosen for our own drawing (approved by
 * the owner on 2026-12-22, design-requests #47).
 */
internal data class FrameColors(
    val teal: Color,
    val deepTeal: Color,
    val blue: Color,
    val night: Color,
    val sky: Color,
    val coral: Color,
    val gold: Color,
    val white: Color,
    val ink: Color,
    val paper: Color,
) {
    companion object {
        val Light = FrameColors(
            teal = Color(0xFF1F8F86),
            deepTeal = Color(0xFF14655F),
            blue = Color(0xFF2F6FA8),
            night = Color(0xFF1F4C7A),
            sky = Color(0xFFB5DAD9),
            coral = Color(0xFFD8583A),
            gold = Color(0xFF9A7B45),
            white = Color(0xFFF7F3E8),
            ink = Color(0xFF1E2B31),
            paper = Color(0xFFF8F3E7),
        )
        val Dark = FrameColors(
            teal = Color(0xFF11514D),
            deepTeal = Color(0xFF0B3835),
            blue = Color(0xFF3D79AE),
            night = Color(0xFF14304D),
            sky = Color(0xFF7FB4B6),
            coral = Color(0xFFD2654A),
            gold = Color(0xFFAC8D55),
            white = Color(0xFFE4DDCB),
            ink = Color(0xFF090C0F),
            paper = Color(0xFF1D1F24),
        )
    }
}
