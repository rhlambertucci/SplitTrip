---
version: 1
slug: "m-rhlambertucci-splittrip-mainactivity-kt-fd0c57b8"
primary_target: "app/src/main/java/com/rhlambertucci/splittrip/MainActivity.kt"
related_targets: ["app/src/main/java/com/rhlambertucci/splittrip/ui/screens/DashboardScreen.kt","app/src/main/java/com/rhlambertucci/splittrip/ui/screens/TripDetailScreen.kt","app/src/main/java/com/rhlambertucci/splittrip/ui/screens/SettlementScreen.kt"]
---

# Surface Brief: SplitTrip Android App

- **Scope:** Full native Android application (`MainActivity`, `DashboardScreen`, `TripDetailScreen`, `SettlementScreen`)
- **Visitor Mode:** Operate (code-led build)
- **Target Primary:** `app/src/main/java/com/rhlambertucci/splittrip/MainActivity.kt`

## Direction contract

- **THESIS:** SplitTrip turns multi-day Brazilian group trips into a hospitable, calendar-accurate guest register ("Caderno de Pousada") where every person's exact stay days, daily house rate, and mid-trip early checkout are visible at a glance—refusing the category-default cold mint-green Splitwise clone and flat undifferentiated totals.
- **OWN-WORLD:** Material 3 Android surfaces anchored in warm limestone-linen (`#F6F3EC` light / `#161412` dark), sand-clay structural chrome (`#ECE6DA` / `#26221E`), warm card surfaces (`#FFFDF9` / `#1E1B18`), deep Atlantic ink (`#172126` / `#F2ECE3`), burnt terracotta primary action (`#B54A2A` / `#EA8B6D`), botanical sage credit/settled state (`#2A6B4F` / `#72C79E`), sunlit ochre partial/warning state (`#8E6319` / `#E6BA66`), and brick crimson debt/error state (`#B33A3A` / `#F08A86`); single Roboto Material 3 type scale in `sp` with `tnum` tabular numerals on every currency and day figure; signature component: **D1..DN stay-occupancy timeline ribbon** with settled check-cap inside participant/group cards.
- **STORY:** The organizer opens SplitTrip offline on an Android phone, checks active trips, inspects daily occupancy and balances, logs day-scoped expenses or scans supermarket receipts, executes a mid-trip "Acerto de saída" for early-departing guests in two taps with verifiable math, and shares clear WhatsApp Pix summaries for both partial and final closings.
- **FIRST VIEWPORT:** Native Material 3 Scaffold: warm sand-clay TopAppBar (`SplitTrip`), trip cards on limestone-linen ground displaying destination, calendar dates, guest count, tabular BRL total, and settlement progress chips, one burnt-terracotta ExtendedFloatingActionButton (`Nova viagem`), and subtle bottom credit (`Desenvolvido por Rafael Lambertucci`); inside Trip Detail, summary hero card (total spent, daily house rate, category proportional strip, quick `Acerto de saída` & `Acerto final` actions), daily headcount/cost strip, participant/group cards with the **D1..DN occupancy ribbon** and 1-line balance proof, and 4-destination Material 3 NavigationBar (`Resumo`, `Despesas`, `Compras`, `Notas`, adapting to NavigationRail on width >= 600dp).
- **FORM:** Caderno de Pousada (candidate #1 of 7 grounded directions, IMPECCABLE'S PICK), seed:45e018ff020a1b59.
- **FINISH:** unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
