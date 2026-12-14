# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users
A Brazilian trip organizer (family member or friend coordinating a rented house, beach trip, country sítio, Réveillon, or holiday weekend) who tracks group expenses offline on their Android smartphone and shares clear settlement summaries via WhatsApp with the rest of the group.

## Product Purpose
SplitTrip (renamed from Split Sítio) tracks shared group-trip expenses, shopping lists, and receipts, calculates fair shares across participants who stay different numbers of days, and resolves who pays whom via Pix with the minimum number of transfers — including mid-trip early checkouts ("acerto de saída") for guests who leave before the trip ends.

## Positioning
Unlike generic bill-splitters that treat a trip as a flat list of expenses or a single end-of-trip split, SplitTrip models real calendar trip days and daily headcounts: shared multi-day costs (such as a 7-day house rental) split per calendar day among whoever is present on each day, and early-departing guests or couples can settle up and lock out mid-trip with their verified Pix transfers automatically accounted for in the final closing ledger — all 100% offline where beach houses and rural sítios lack reliable connectivity.

## Operating Context
- Used primarily on Android smartphones (portrait primary, cleanly adaptive on larger widths), 100% offline-first on a single organizer's device (no login or cloud sync).
- Currency and settlement culture: Brazilian Portuguese (pt-BR), Brazilian Real (R$), and Pix transfers.
- Companions in daily use: WhatsApp (receiving formatted partial-checkout and final-settlement summaries), device camera and gallery (photographing supermarket receipts for on-device ML Kit OCR), and real-world group trip rituals (pre-trip shopping lists, mid-trip departures, end-of-trip closing).
- Repository sync target: `https://github.com/rhlambertucci/SplitTrip.git`.

## Capabilities and Constraints
- **Trips:** Name, start date, total days (mapped to explicit calendar days Dia 1..Dia N).
- **Participants & Groups:** Name, optional family/couple group name (consolidates group net balance and elects a representative for Pix transfers), specific days present (e.g., Days 1–2 vs. Days 1–7), participation weight (default 1.0x adult, configurable e.g. 0.5x child or 0x exempt), and default category opt-outs (e.g., excludes alcoholic drinks).
- **Flexible Categories:** Practical trip defaults (Hospedagem, Alimentação, Bebidas, Churrasco, Transporte, Passeios, Outros) plus user-created custom categories.
- **Scoped Expense Ledger:** Individual expenses with description, amount (R$), payer, category, and split scope:
  - *By trip days (`BY_DAYS`):* Expense amount divided equally across selected covered days, and each day's cost split by weight among eligible participants present on that day (immutable even if headcount changes on other days).
  - *Equal among selected people (`EQUAL_PEOPLE`):* Split by weight among explicitly chosen participants regardless of days.
- **Early Checkout / Partial Settlement ("Acerto de Saída"):** Select one or more departing participants or a whole group; calculates their exact net balance across expenses covering their days plus anything they paid; suggests the minimum Pix transfer(s) to/from current trip creditors/debtors; allows editing who actually received/sent the Pix before confirming; locks the participant/group as settled (`Quitado`) with the ability to undo/reopen if a forgotten receipt surfaces; automatically factors recorded partial transfers into the final end-of-trip closing (`paid - share + settledOut - settledIn`).
- **Shopping List:** Items with name, quantity, estimated price, status (Pendente, Comprado, Sobrou, Faltou), notes for leftover/missing items; marking as bought creates/syncs a real linked expense with payer, category, and day scope.
- **Receipts & OCR:** Attach receipt photos via camera or gallery (stored safely in app `filesDir`, not `cacheDir`), run on-device ML Kit text recognition to import items/expenses without losing payer/category/status.
- **WhatsApp Sharing:** Formatted text summaries for both partial checkouts and final settlements (final summary transparently lists already-completed partial transfers plus remaining transfers).
- **Technical Constraints:** Native Android (Kotlin, Jetpack Compose, Material 3, Navigation 3, Kotlinx Serialization, ML Kit Text Recognition), `minSdk 24`, `targetSdk 36`, new `applicationId` `com.rhlambertucci.splittrip`, fresh local storage (no migration from legacy `com.example.splitsitio` installs).

## Brand Commitments
- Product name: **SplitTrip** (replacing Split Sítio).
- New app icon designed for SplitTrip (replacing the legacy house-and-chart icon).
- Preserve a subtle author credit: "Desenvolvido por Rafael Lambertucci".
- Full redesign requested via Impeccable (replace the legacy visual identity rather than polishing it).

## Evidence on Hand
- Legacy Android source code under `app/src/main/java/com/example/splitsitio/` (models, repository, split logic, ViewModel, Compose screens, unit tests).
- Legacy launcher icon at `app/src/main/res/drawable/ic_launcher.png` (anti-reference only).
- Root Gradle build files (`settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`, `gradlew`, `gradlew.bat`, `gradle.properties`, `.gitignore`) are currently missing and must be recreated to match `gradle/libs.versions.toml` and `gradle/wrapper/gradle-wrapper.properties`.
- Android SDK (`android-34`, `android-36`, `android-37.0`), `adb`, and emulator AVD `medium_phone` are installed locally.

## Product Principles
1. **Calendar-Day Fairness:** Every shared day's cost belongs strictly to the people present on that day, so early departures never shift retroactively when plans change later in the week.
2. **Zero-Awkwardness Money Clarity:** Show exact math, per-day breakdowns, and minimum Pix transfers so family and friends trust the numbers immediately when shared on WhatsApp.
3. **Offline-First Resilience:** Every workflow—logging expenses, scanning receipts via OCR, checking out departing guests, and sharing text summaries—works reliably without internet.
4. **Reversible Confidence:** Partial checkouts lock departing guests cleanly out of subsequent expenses while remaining editable and reopenable if a forgotten receipt appears.
5. **Fast Organizer Ergonomics:** One person manages the whole trip on a phone while enjoying the trip; common actions take minimal taps and keep totals scannable at a glance.

## Accessibility & Inclusion
- Standard Android accessibility: Material 3 semantics, minimum 48x48 dp touch targets, system font scaling support (tested up to 1.3x `font_scale`), first-class light and dark themes with compliant contrast, and predictable system Back navigation.
