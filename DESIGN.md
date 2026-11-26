# DESIGN.md — Availo Dual-Theme Design System (White Professional & Obsidian Glass)

> Inspired by [VoltAgent/awesome-design-md](https://github.com/VoltAgent/awesome-design-md) (Stripe, Linear, Raycast & Vercel precision design systems).

## 1. Visual Direction & Dual-Theme Philosophy
Availo is an executive, 100% on-device Android Telecom & WhatsApp Focus Command Center. Many users prefer a crisp, high-authority **White Professional** theme for daytime office productivity, while others prefer a deep **Obsidian Glass** dark theme at night. Both themes are engineered with razor-sharp structural borders, unmistakable canvas-to-card separation, and tactile spring physics.

### Theme A: "White Professional" (Stripe / Linear Architect Slate)
- **Canvas Background (`LightBackground`)**: `#EEF2F6` (Cool Architect Slate 100) — never a washed-out near-white, ensuring `#FFFFFF` cards pop immediately off the canvas.
- **Card Surface (`LightSurface`)**: `#FFFFFF` (Pure Crisp White) with `1.2dp` structural borders.
- **Inset Wells & Icon Containers (`LightSurfaceVariant`)**: `#E2E8F0` (Slate 200) with `1dp` inner borders.
- **Tonal Action Buttons (`LightSecondaryContainer`)**: `#DFF6F2` (Rich Mint-Slate Fill) with `#0B4F4A` text — ensuring `FilledTonalButton` components never blend into white cards.
- **Structural Border Token (`LightOutline`)**: `#64748B` (Slate 500) so alpha-blended borders (`0.35f..0.45f`) render as crisp, visible `#CBD5E1`–`#94A3B8` hairlines.

### Theme B: "Obsidian Glass" (Raycast / Linear Nocturnal Slate)
- **Canvas Background (`DarkBackground`)**: `#0B1320` (Midnight Obsidian Slate 950)
- **Elevated Surface (`DarkSurface`)**: `#152238` (Obsidian Slate 900)
- **Interactive Pill / Tile (`DarkSurfaceVariant`)**: `#1E293B` (Slate 800)
- **Structural Hairline Border (`DarkOutline`)**: `#475569` (Slate 600)

### Semantic Status Accents (Shared Across Both Themes)
- **Active Protection / WhatsApp Auto-Reply**: `#10B981` (Luminous Emerald)
- **Call Guard / Unknown Caller Deflection**: `#E11D48` / `#F43F5E` (Crimson Rose)
- **Dual-SIM Work/Personal DND**: `#0284C7` / `#38BDF8` (Electric Sky)
- **1-Hour Deep Focus / VIP Breakthrough**: `#D97706` / `#F59E0B` (Amber Gold)

## 2. Fluid Physics & Micro-Interactions (`FluidDesign.kt`)
- **Spring Touch Compression (`Modifier.fluidClickable`)**: Every interactive card, quick-toggle tile, and pillar card compresses smoothly to `0.96f–0.97f` using `Spring.DampingRatioNoBouncy` and `Spring.StiffnessMedium` with zero lag.
- **Top-Edge Accent Line & Radial Glow (`Modifier.ambientTopGlow`)**: Cards render a crisp `2.5dp` horizontal gradient accent bar along their top edge paired with a subtle radial glow in the top-right corner.
- **Live Pulse Indicator (`LivePulseDot`)**: Active shields display a dual-layer pulsing status dot (`1500ms` infinite ease-out wave) so users can verify active protection in <200ms.
- **Zero-Truncation Navigation**: Bottom navigation pills use a `1.2dp` structural border, `primaryContainer` active indicator, and precision `10.5sp` typography so all 5 tabs (`Overview`, `DND`, `Calls`, `Auto-Reply`, `Reports`) fit on one line with zero ellipsis truncation.
