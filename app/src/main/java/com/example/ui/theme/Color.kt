package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Global Carbon Fiber + Dark Anthracite + Neon Orange + Metallic Gray Palette
val KaplanObsidianBg = Color(0xFF060709)
val KaplanAnthraciteCard = Color(0xFF111317)
val KaplanSteelSurface = Color(0xFF181A20)
val KaplanSteelSurfaceElevated = Color(0xFF21242B)

val KaplanAnthracite = KaplanAnthraciteCard
val KaplanDarkSurface = KaplanAnthraciteCard
val KaplanDarkSurfaceVariant = KaplanSteelSurfaceElevated
val KaplanNavy = Color(0xFF0C0D10)
val KaplanNavyDeep = KaplanObsidianBg

// Primary Neon Orange & Metallic Gray Accents
val KaplanOrangePrimary = Color(0xFFFF8A00)
val KaplanOrangeGlow = Color(0xFFFFAA33)
val KaplanMetallicSilver = Color(0xFFD4D8DF)
val KaplanMetallicGray = Color(0xFF9CA3AF)
val KaplanMetallicLight = Color(0xFFEAECEF)

// Legacy accent aliases mapped strictly to Metallic Gray / Steel / Orange (no blue or turquoise)
val KaplanElectricSky = Color(0xFFB8C0CC)
val KaplanElectricBlue = Color(0xFF363B46)
val KaplanElectricBlueVariant = Color(0xFF282C35)
val KaplanTurquoise = KaplanMetallicGray
val KaplanTurquoiseAccent = KaplanOrangeGlow
val KaplanCyanBright = KaplanMetallicSilver

// Carbon & Metallic Borders
val KaplanBorderGray = Color(0xFF2D3139)
val KaplanSteelBorder = Color(0xFF3C414D)

// Status / Result Colors (Pass = Green, Warning = Orange, Fail = Red)
val KaplanSuccessGreen = Color(0xFF22C55E)
val KaplanWarningAmber = Color(0xFFF59E0B)
val KaplanWarningOrange = KaplanOrangePrimary
val KaplanErrorRed = Color(0xFFEF4444)

// Dashboard Pro Specification Palette
val KaplanDashboardBg = KaplanObsidianBg
val KaplanDashboardCard = KaplanAnthraciteCard
val KaplanDashboardCardBorder = Color(0xFF2C3038)
val KaplanDashboardAccentPrimary = KaplanOrangePrimary
val KaplanDashboardAccentSecondary = KaplanMetallicSilver
val KaplanDashboardTitle = Color(0xFFFFFFFF)
val KaplanDashboardSubtitle = Color(0xFFB0B6C2)

// Light Theme Palette (neutral carbon-gray & orange, zero blue/cyan)
val KaplanLightBackground = Color(0xFFF6F7F9)
val KaplanLightSurface = Color(0xFFFFFFFF)
val KaplanLightSurfaceVariant = Color(0xFFECEEF2)
val KaplanLightPrimary = Color(0xFFE07000)
val KaplanLightSecondary = Color(0xFF525866)
val KaplanLightText = Color(0xFF090A0D)
val KaplanLightTextSecondary = Color(0xFF4B5563)
