package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Premium Brand Accents - Deep Teal & Safety Palette
val BrandPrimary = Color(0xFF0F766E) // Rich Deep Teal (Calm, authoritative)
val BrandSecondary = Color(0xFF0284C7) // Sky / Marine
val BrandTertiary = Color(0xFF475569) // Slate 600
val BrandAccent = Color(0xFFF97316) // Energetic Amber/Orange
val EmeraldShield = Color(0xFF10B981) // Luminous Emerald for Active Protection
val CoralAlert = Color(0xFFF43F5E) // Crisp Rose/Red for Spam Deflect
val IndigoFocus = Color(0xFF6366F1) // Indigo for Focus & Schedules

// Dark Theme Colors ("Obsidian Glass" — Deep Nocturnal Slate)
val DarkPrimary = Color(0xFF2DD4BF) // Radiant Teal 400
val DarkOnPrimary = Color(0xFF042F2E)
val DarkPrimaryContainer = Color(0xFF134E4A)
val DarkOnPrimaryContainer = Color(0xFF99F6E4)

val DarkSecondaryContainer = Color(0xFF1E293B) // Elevated Slate 800 for tonal buttons & pills
val DarkOnSecondaryContainer = Color(0xFFE2E8F0)

val DarkBackground = Color(0xFF0B1320) // Deep Midnight Navy (Slate 950)
val DarkSurface = Color(0xFF152238) // Elevated Surface (Slate 900)
val DarkSurfaceVariant = Color(0xFF1E293B) // Slate 800
val DarkOnBackground = Color(0xFFF8FAFC)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF475569) // Slate 600 for crisp dark mode hairlines
val DarkOutlineVariant = Color(0xFF334155) // Slate 700

// Light Theme Colors ("White Professional" — Stripe/Linear Architect Slate & Teal)
val LightPrimary = Color(0xFF0D6E66) // Deep Executive Teal 700
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFCCFBF1) // Teal 100
val LightOnPrimaryContainer = Color(0xFF0F534C) // Teal 900

// CRITICAL: Tonal buttons (FilledTonalButton) use SecondaryContainer!
// Never set this to pure white or buttons become invisible on white cards.
val LightSecondaryContainer = Color(0xFFDFF6F2) // Crisp Mint-Slate Tonal Button Fill
val LightOnSecondaryContainer = Color(0xFF0B4F4A) // High-contrast Deep Teal text

val LightBackground = Color(0xFFEEF2F6) // Cool Architect Slate Canvas (separates #FFFFFF cards cleanly)
val LightSurface = Color(0xFFFFFFFF) // Pure White Elevated Cards
val LightSurfaceVariant = Color(0xFFE2E8F0) // Slate 200 for inset wells, chips & icon boxes
val LightOnBackground = Color(0xFF0F172A) // Slate 900 razor-sharp primary text
val LightOnSurface = Color(0xFF0F172A) // Slate 900 card title text
val LightOnSurfaceVariant = Color(0xFF475569) // Slate 600 high-legibility secondary text
val LightOutline = Color(0xFF64748B) // Structural Slate 500 so alpha borders (0.25f..0.45f) stay crisp & visible
val LightOutlineVariant = Color(0xFFCBD5E1) // Slate 300 subtle divider hairline
