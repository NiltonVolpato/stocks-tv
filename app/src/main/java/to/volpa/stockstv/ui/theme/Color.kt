package to.volpa.stockstv.ui.theme

import androidx.compose.ui.graphics.Color

object StocksColors {
    // Pure OLED black canvas
    val Background = Color(0xFF000000)

    // Muted dark-gray surfaces
    val Surface = Color(0xFF111317)
    val SurfaceElevated = Color(0xFF171B22)
    val SurfaceFocused = Color(0xFF1B202A)
    val SurfacePill = Color(0xFF151921)
    val SurfacePillSelected = Color(0xFF252D3B)

    // Borders & dividers
    val BorderSubtle = Color(0xFF222731)
    val GridLine = Color(0xFF1C2029)
    val TrackBackground = Color(0xFF252A34)

    // High-contrast D-pad focus ring (crisp without blinding OLED halation)
    val FocusRing = Color(0xFFE2E8F0)

    // Low-saturation legible text
    val TextPrimary = Color(0xFFE6EAF0)
    val TextSecondary = Color(0xFF8C95A4)
    val TextTertiary = Color(0xFF636C7B)

    // Desaturated OLED-safe gain/loss accents
    val Gain = Color(0xFF4CAF7D)
    val GainBadgeBackground = Color(0xFF12291E)
    val Loss = Color(0xFFD96B6B)
    val LossBadgeBackground = Color(0xFF2C1618)
}
