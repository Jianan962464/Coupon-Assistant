package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// v3.0 — iOS order + ticket identity.
// Neutral ink/gray base, brand blue only for selected/interactive accents,
// amber = expiring, red = expired. No decorative color competition.

// Brand blue, softened one step in v3.2.4 (was 0xFF2F6FED,
// too saturated/bright): 0xFF4A7DDB, white on it is 4.0:1.
val BrandBlue = Color(0xFF4A7DDB)
val BrandBlueDark = Color(0xFF7FA3E8)
val BrandBlueContainer = Color(0xFFE8EFFC)
val OnBrandBlueContainer = Color(0xFF33549C)
val BrandBlueContainerDark = Color(0xFF24344F)
val OnBrandBlueContainerDark = Color(0xFFD3E0F8)

// Neutral ink & surfaces (light)
val InkPrimary = Color(0xFF1A1D21)
val InkMuted = Color(0xFF6B7280)
val AppBackground = Color(0xFFF6F7F9)
val CardSurface = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFEEF0F3)
val HairlineLight = Color(0xFFE3E6EA)
val HairlineVariantLight = Color(0xFFECEEF1)

// Neutral ink & surfaces (dark, deep graphite, never pure black)
val InkPrimaryDark = Color(0xFFF2F4F7)
val InkMutedDark = Color(0xFF9AA3AF)
val AppBackgroundDark = Color(0xFF14171B)
val CardSurfaceDark = Color(0xFF1E2228)
val SurfaceVariantDark = Color(0xFF262B32)
val HairlineDark = Color(0xFF333A43)
val HairlineVariantDark = Color(0xFF2A3038)

// Semantic urgency (light / dark pairs, dark brightened for graphite)
// Deepened one step (was 0xFFB4690E, 3.94:1 on app background) so
// amber text clears WCAG AA 4.5:1 on light surfaces: 5.14:1 on
// background, 5.51:1 on white, 4.88:1 on WarningAmberSoft.
val WarningAmber = Color(0xFF9C580A)
val WarningAmberSoft = Color(0xFFFBF0DC)
// Expiring-card tint: paler than Soft so muted gray text on it
// still holds 4.5:1 (amber on it is 5.12:1).
val WarningAmberTint = Color(0xFFFDF6E9)
val WarningAmberDark = Color(0xFFF0B95C)
val WarningAmberSoftDark = Color(0xFF3D2C0E)
val WarningAmberTintDark = Color(0xFF2E2412)

val UrgentRed = Color(0xFFC4321F)
val UrgentRedSoft = Color(0xFFFCE9E5)
val UrgentRedDark = Color(0xFFFF9D8F)
val UrgentRedSoftDark = Color(0xFF47201A)

val UsedSlate = Color(0xFF8A919C)
val UsedSlateSoft = Color(0xFFEFF1F4)
val UsedSlateDark = Color(0xFF9AA3AF)
val UsedSlateSoftDark = Color(0xFF2A3038)
