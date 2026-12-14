---
name: SplitTrip
description: Caderno de Pousada — native Android Material 3 design system for calendar-accurate group trip expense splitting and early-checkout Pix settlements.
colors:
  limestone-linen: "#F6F3EC"
  warm-card: "#FFFDF9"
  sand-clay: "#ECE6DA"
  sand-clay-high: "#E3DBCC"
  atlantic-ink: "#172126"
  slate-muted: "#515B60"
  hairline-warm: "#D8D0C2"
  burnt-terracotta: "#B54A2A"
  terracotta-tint: "#FBE3DA"
  terracotta-ink: "#5C1E0B"
  botanical-sage: "#2A6B4F"
  sage-tint: "#E2F1E9"
  sage-ink: "#154731"
  sunlit-ochre: "#8E6319"
  ochre-tint: "#FAF0DA"
  ochre-ink: "#543908"
  brick-crimson: "#B33A3A"
  crimson-tint: "#FCE5E4"
  crimson-ink: "#6B1818"
  espresso-night: "#161412"
  warm-card-dark: "#1E1B18"
  sand-clay-dark: "#26221E"
  warm-ivory: "#F2ECE3"
  terracotta-night: "#EA8B6D"
  sage-night: "#72C79E"
typography:
  display:
    fontFamily: "Roboto, sans-serif"
    fontSize: "2rem"
    fontWeight: 700
    lineHeight: 1.19
    letterSpacing: "-0.015em"
    fontFeature: "tnum"
  headline:
    fontFamily: "Roboto, sans-serif"
    fontSize: "1.5rem"
    fontWeight: 700
    lineHeight: 1.25
    letterSpacing: "-0.01em"
    fontFeature: "tnum"
  title:
    fontFamily: "Roboto, sans-serif"
    fontSize: "1.1875rem"
    fontWeight: 600
    lineHeight: 1.32
    fontFeature: "tnum"
  body:
    fontFamily: "Roboto, sans-serif"
    fontSize: "0.875rem"
    fontWeight: 400
    lineHeight: 1.43
    fontFeature: "tnum"
  label:
    fontFamily: "Roboto, sans-serif"
    fontSize: "0.75rem"
    fontWeight: 500
    lineHeight: 1.33
    fontFeature: "tnum"
rounded:
  xs: "6dp"
  sm: "10dp"
  md: "14dp"
  lg: "20dp"
  xl: "26dp"
spacing:
  xs: "4dp"
  sm: "8dp"
  md: "12dp"
  lg: "16dp"
  xl: "20dp"
components:
  button-primary:
    backgroundColor: "{colors.burnt-terracotta}"
    textColor: "#FFFFFF"
    rounded: "{rounded.xl}"
    height: "48dp"
    padding: "10dp 16dp"
  button-tonal:
    backgroundColor: "{colors.sage-tint}"
    textColor: "{colors.sage-ink}"
    rounded: "{rounded.xl}"
    height: "48dp"
    padding: "10dp 16dp"
  card-ledger:
    backgroundColor: "{colors.warm-card}"
    textColor: "{colors.atlantic-ink}"
    rounded: "{rounded.lg}"
    padding: "16dp"
  ribbon-cell-settled:
    backgroundColor: "{colors.sage-tint}"
    textColor: "{colors.sage-ink}"
    rounded: "{rounded.xs}"
    height: "28dp"
  ribbon-cell-open:
    backgroundColor: "{colors.terracotta-tint}"
    textColor: "{colors.terracotta-ink}"
    rounded: "{rounded.xs}"
    height: "28dp"
  status-pill-debt:
    backgroundColor: "{colors.crimson-tint}"
    textColor: "{colors.crimson-ink}"
    rounded: "{rounded.sm}"
    padding: "10dp 12dp"
---

# Design System: SplitTrip

## Overview
**Creative North Star: "Caderno de Pousada"**

SplitTrip treats shared trip accounting like a warm, well-kept Brazilian guesthouse register rather than a cold spreadsheet or generic fintech split clone. Surfaces rest on warm limestone-linen paper and sand-clay structural chrome, letting deep Atlantic ink and burnt terracotta establish calm daylight readability under harsh sun at a beach house or country sítio, while transitioning effortlessly to a warm espresso dark scheme ("Noite na Varanda") for late-night closing math.

Every layout choice favors scannable arithmetic and unambiguous state: who stayed which calendar days, what each day cost, who already settled mid-trip ("Quitado"), and who still owes Pix transfers. Material 3 components, touch targets, Edge-to-Edge window insets, and adaptive compact/expanded navigation remain strictly native Android.

**Key Characteristics:**
- Warm limestone-linen (`#F6F3EC`) and sand-clay (`#ECE6DA`) tonal layers replacing generic stark-white or mint-green finance defaults
- Single Roboto typographic system in `sp` with tabular numerals (`tnum`) enforced across all currency, date, and day-count roles
- Borderless ledger dividers and tonal separation replacing nested bordered cards
- Signature `OccupancyTimelineRibbon` (`D1..DN`) encoding exact calendar presence and early-checkout settlement per group
- Light theme ("Linho & Terracota") set as the default regardless of system dark mode, with an in-app Light/Dark toggle persisted locally alongside explicit `inversePrimary` Snackbar tokens and zero M3 purple fallback hues

## Colors
The palette anchors structural surfaces in sun-bleached limestone and clay while reserving saturated burnt terracotta for primary actions and botanical sage, sunlit ochre, and brick crimson strictly for semantic financial states and category encoding.

### Primary
- **Burnt Terracotta** (`#B54A2A` light / `#EA8B6D` dark): Primary FAB, primary action buttons (`Acerto final`, `Confirmar acerto de saída`, `Compartilhar resumo final no WhatsApp`), active day indicators, and Snackbar `inversePrimary` actions.
- **Terracotta Tint** (`#FBE3DA` light / `#5C2615` dark): Active unsettled day cells in `OccupancyTimelineRibbon`, paired with `#5C1E0B` (light) and `#FFD8CE`/`#FFDBD0` (dark) ink.

### Secondary & Semantic States
- **Botanical Sage** (`#2A6B4F` light / `#72C79E` dark): Credits ("A receber"), settled early-checkout badges (`Quitado`), settled `D1..DN ✓` ribbon cells, and shopping completion progress (`#E2F1E9` light / `#1A4633` dark containers).
- **Sunlit Ochre** (`#8E6319` light / `#E6BA66` dark): Partial-checkout warning tags and post-checkout drift alerts (`Alterado após saída`, `#FAF0DA` light / `#4B3711` dark containers).
- **Brick Crimson** (`#B33A3A` light / `#F08A86` dark): Net debt pills ("A pagar", "Saldo a pagar na saída"), missing shopping items, and destructive delete icons (`#FCE5E4` light / `#5B1F1E` dark containers).

### Neutral & Category Series
- **Limestone Linen** (`#F6F3EC` light / `#161412` dark): App background and scrolling canvas.
- **Warm Card Surface** (`#FFFDF9` light / `#1E1B18` dark): Elevated primary cards and modal bottom sheets.
- **Sand Clay Chrome** (`#ECE6DA` light / `#26221E` dark): `TopAppBar`, `NavigationBar`, and `NavigationRail` structural chrome.
- **Atlantic Ink & Muted Slate** (`#172126` / `#515B60` light; `#F2ECE3` / `#C0B6A8` dark): Primary and secondary text ink, always used at full opacity to guarantee ≥ 4.5:1 contrast.
- **Category Proportion Colors:** Lodging (`#1E4E68` / `#78B4D4`), Food (`#B54A2A` / `#EA8B6D`), Drinks (`#8E6319` / `#E6BA66`), BBQ (`#6D4C3D` / `#D47B96`), Transport (`#396552` / `#72C79E`), Activities (`#6A558A` / `#B8A3DC`), Other (`#66645E` / `#B4ADA3`).

### Named Rules
**The Semantic State Discipline Rule.** Never spend terracotta, sage, ochre, or crimson as arbitrary card decoration; sage always signifies settled/positive credit, crimson signifies owed debt/error, and ochre signifies partial/warning state.

**The Full-Opacity Ink Rule.** Never lower alpha on `onSurfaceVariant` below 1.0 inside cards, credit footers, or absent ribbon cells; use `surfaceContainerLow` vs `surfaceContainerLowest` shifts for subtle hierarchy while keeping ≥ 4.5:1 text contrast.

## Typography
**Display / Body / Label-Mono Fonts:** `FontFamily.SansSerif` (system Android Roboto) rendered strictly in `sp` units with `fontFeatureSettings = "tnum"` enabled across Display, Headline, Title, Body, and Label styles so multi-column BRL amounts and calendar figures align cleanly.

### Hierarchy
- **Display Small** (`700`, `32sp`, `38sp` line-height, `-0.5sp` tracking, `tnum`): Hero trip total and pending closing balance figures (`R$ 9.000,00`, `R$ 4.250,00`).
- **Headline Medium / Small** (`700`/`600`, `24sp`/`20sp`, `30sp`/`26sp` line-height, `tnum`): Bottom sheet titles, settlement transfer totals, and card summary metrics.
- **Title Large / Medium / Small** (`600`, `19sp`/`16sp`/`14sp`, `tnum`): TopAppBar titles (`SplitTrip`, `Réveillon na Praia`), section headings (`Pessoas e Grupos`), and card item titles.
- **Body Large / Medium / Small** (`400`, `16sp`/`14sp`/`12sp`, `tnum`): Expense metadata, inline mathematical proof (`Parte R$ 2.016,67 · Pago R$ 7.000,00`), and date/day counts.
- **Label Large / Medium / Small** (`600`/`500`, `14sp`/`12sp`/`11sp`, `tnum`): Action buttons, status badges, `D1..DN` ribbon cells, and filter chips.

## Layout
- **Edge-to-Edge Native Scaffold:** `enableEdgeToEdge()` with Material 3 `Scaffold` insets, `imePadding()` on scrolling form lists and bottom sheets, and `96.dp` bottom list padding to clear floating action buttons.
- **Adaptive Navigation:** Compact screens (`< 600dp` width) use a 4-destination bottom `NavigationBar` (`Resumo`, `Despesas`, `Compras`, `Notas`); expanded screens (`>= 600dp` width, verified in landscape) swap cleanly to a start-side `NavigationRail` on `surfaceContainer`.
- **Spacing Rhythm:** `16.dp` horizontal screen margins, `12.dp`–`14.dp` vertical card gaps, `8.dp` minimum spacing between adjacent interactive touch targets, and `>= 48.dp` minimum touch height on all interactive buttons, chips, and icon controls.
- **Font-Scale Resilience:** `TripOverviewHeroCard` checks `LocalDensity.current.fontScale >= 1.2f` and stacks primary settlement actions vertically so Brazilian Portuguese labels never truncate at `1.3x` system font scaling.

## Elevation & Depth
Flat tonal layering with crisp `1.dp` hairline borders (`#D8D0C2` light / `#3D362E` dark) defines surface boundaries instead of heavy drop shadows. Primary cards sit on `surfaceContainerLowest` (`#FFFDF9` / `#1E1B18`) over the `surface` canvas (`#F6F3EC` / `#161412`), structural navigation sits on `surfaceContainer` (`#ECE6DA` / `#26221E`), and settled cards recede subtly onto `settledSurface` (`#F0EFEA` / `#1A1916`). Only Material 3 FABs (`ExtendedFloatingActionButton` / `FloatingActionButton`) and modal sheets use standard Material elevation.

## Shapes
Consistent rounded geometry scales cleanly by container hierarchy: `6.dp` (`extraSmall`) for `OccupancyTimelineRibbon` day cells and compact badges; `10.dp` (`small`) for inline balance proof pills, progress tags, and secondary form buttons; `14.dp` (`medium`) for category icon containers and daily occupancy strip items; `20.dp` (`large`) for all primary trip, participant, expense, shopping, receipt, and settlement cards; and `26.dp` (`extraLarge`) / pill corners for Material 3 buttons and FABs.

## Components
- **OccupancyTimelineRibbon (Signature Component):** A full-width calendar stay strip (`D1..DN` cells at `minHeight = 28.dp` for `<= 12` days, switching to a segmented proportional bar + day-range badge for `> 12` days). Open present days use `primaryContainer`; settled early-checkout days shift to `creditContainer` with an inline `Check` glyph (or explicit check-capped pill above 7 days); absent days use `surfaceContainerLow` with full-opacity `onSurfaceVariant` labels.
- **Ledger Cards (Trip, Group, Expense, Settlement):** `20.dp` rounded `surfaceContainerLowest` cards with `1.dp` `outlineVariant` borders. Never nest bordered sub-cards inside a card; divide internal metrics with `1.dp` `HorizontalDivider` and `VerticalDivider` hairlines.
- **Primary & Tonal Buttons:** `48.dp` minimum height pill buttons; `FilledTonalButton` (`secondaryContainer` / `onSecondaryContainer`) for secondary actions like `Acerto de saída`, `Button` (`primary` / `onPrimary`) for primary closing/confirmation actions, and `OutlinedButton` with trailing `ArrowDropDown` for counterparty selectors.
- **Shopping Status Selector:** Compact single `FilterChip` with `ArrowDropDown` opening a 4-state `DropdownMenu` (`Pendente`, `Comprado`, `Sobrou`, `Faltou`), paired with a single `Registrar compra` action button on pending items and `AnimatedVisibility` for leftover/missing notes.
- **Motion:** Purposeful `AnimatedContent` crossfade transitions (`180ms` in / `140ms` out) on detail tab switches and settlement mode toggles, automatically respecting Android's system animation scale.

## Do's and Don'ts
### Do:
- **Do** enable `fontFeatureSettings = "tnum"` on all currency, percentage, date, and day-count typography roles so columns align vertically.
- **Do** separate adjacent interactive `IconButton`s and action controls by at least `8.dp` and keep every touch target at least `48.dp` tall.
- **Do** use `AnimatedContent` and `AnimatedVisibility` with short durations (`140ms–200ms`) to signal tab, mode, and status state changes.
- **Do** replace nested bordered boxes inside cards with borderless columns separated by `1.dp` `HorizontalDivider` / `VerticalDivider` hairlines.
- **Do** explicitly define `inverseSurface`, `inverseOnSurface`, and `inversePrimary` in both light and dark Material 3 color schemes so `Snackbar` actions render in terracotta instead of baseline purple.

### Don't:
- **Don't** place emojis or Unicode arrows (`→`) in screen titles, dialog headers, or transfer cards — always use `Icons.Rounded.*` and `Icons.AutoMirrored.Rounded.*` vector icons.
- **Don't** duplicate whole-card click listeners alongside an explicit Edit pencil `IconButton` on single-item cards.
- **Don't** lower text alpha on `onSurfaceVariant` inside footers or absent day cells below `1.0f`.
- **Don't** embed four-button status chip strips inside every repeating list card when a compact dropdown status chip handles all four states cleanly.
- **Don't** omit `.imePadding()` on scrolling lists containing inline `OutlinedTextField` inputs under `enableEdgeToEdge()`.
