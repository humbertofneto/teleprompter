package com.humbertofneto.teleprompter.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * App color palette
 * Centralized color definitions to maintain consistency across the app
 */
object AppColors {
    // Primary colors
    val Primary = Color(0xFF43A047)  // Green
    val PrimaryDark = Color(0xFF388E3C)  // Dark Green

    // Background colors
    val BackgroundDark = Color(0xFF121212)  // Main background
    val SurfaceDark = Color(0xFF1E1E1E)  // Cards, elevated surfaces
    val SurfaceDarker = Color(0xFF2E2E2E)  // Input fields

    // Text colors
    val TextPrimary = Color.White
    val TextSecondary = Color(0xFF9E9E9E)  // Gray
    val TextTertiary = Color(0xFF616161)  // Darker gray
    val TextDisabled = Color(0xFF757575)

    // Accent colors
    val AccentBlue = Color(0xFF64B5F6)  // Chords color
    val AccentRed = Color(0xFFE57373)  // Delete/error color
}
