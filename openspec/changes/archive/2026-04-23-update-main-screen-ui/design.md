## Context

The current `MainActivity` uses the default Material3 scaffold template generated at project creation: a purple dynamic-color theme, an `OutlinedTextField` positioned at the top of the content area, a `FloatingActionButton` in the bottom-right slot, and a `LazyColumn` of elevated `Card` items with a `Check` icon for completion. The `TodoViewModel` already exposes all necessary state and actions (`activeTodos`, `addTask`, `completeTask`), so no changes to the ViewModel or any layer below it are required.

The Stitch design ("Task Board (Refined)" / "Focused Intent" design system) specifies a different layout and a fixed visual identity: Deep Indigo primary, off-white surface, Inter typeface, and a bottom-anchored input bar that keeps the task list as the dominant element.

## Goals / Non-Goals

**Goals:**
- Replace the Compose layout in `MainActivity.kt` with the Stitch task-board design.
- Update the Material3 theme (`Color.kt`, `Theme.kt`, `Type.kt`) to the "Focused Intent" design-system tokens.
- Ensure the bottom input bar clears the system navigation bar (edge-to-edge insets).
- Enforce the spec requirement that unimplemented UI elements (history navigation, calendar controls) are entirely absent from the rendered layout.

**Non-Goals:**
- ViewModel or data-layer changes — `addTask` and `completeTask` are already correct.
- History view, date/deadline input, or any other deferred feature.
- Dark mode — the app is light-mode only. No dark color scheme will be defined or wired up.
- Extracting Composables into separate files — `MainActivity.kt` stays as the single UI file for now.

## Decisions

### 1. Force light mode; disable dynamic color

**Decision**: Remove the `darkTheme` and `dynamicColor` parameters from `TODOAppTheme`. The theme always applies the single static `LightColorScheme`. The `darkColorScheme` definition and all dynamic-color branches are deleted.

**Rationale**: The app is light-mode only by product decision — there is no dark design to implement. Keeping the `isSystemInDarkTheme()` branch would silently activate the unthemed Material3 dark defaults when the device is in dark mode, producing an inconsistent and unintended appearance. Deleting the branch entirely makes the intent explicit and avoids any accidental dark-mode fallback. Dynamic color is removed for the same reason — it would override the Deep Indigo brand identity with wallpaper-derived colors on API 31+.

**Alternative considered**: Keep the dark-mode parameter but never provide a dark color scheme, relying on Material3 defaults. Rejected — defaults would produce a visually broken purple/grey dark theme with no design backing it.

---

### 2. Define the full M3 light color scheme statically

**Decision**: Replace the three-slot `lightColorScheme(primary, secondary, tertiary)` stub in `Color.kt` with a full M3 color role mapping using the hex values from the "Focused Intent" design system.

**Key tokens** (from the Stitch design):
- `primary` → `#1A237E` (Deep Indigo)
- `onPrimary` → `#FFFFFF`
- `surface` / `background` → `#F9F9FB` (off-white)
- `onSurface` → `#1A1C1D`
- `surfaceContainerLowest` → `#FFFFFF` (task card background)
- `outline` → `#767683`
- `outlineVariant` → `#C6C5D4`

**Rationale**: Defining all roles avoids accidental fallback to Material defaults (which would reintroduce purple in untouched roles like `primaryContainer`).

---

### 3. Inter font via Compose downloadable fonts

**Decision**: Load Inter through `androidx.compose.ui.text.googlefonts.GoogleFont` and configure `Typography` in `Type.kt` with Inter for all relevant roles (`bodyLarge`, `titleLarge`, `labelSmall`, etc.).

**Rationale**: Downloadable fonts avoid bundling a ~300 kB font file in the APK and are the standard Compose approach. The Compose downloadable-font runtime automatically falls back to the system sans-serif font when Inter is unavailable (e.g., first launch on a device without Play Services, or in Robolectric tests) — no explicit fallback declaration is possible or needed inside the `FontFamily(...)` constructor for downloadable fonts.

**Alternative considered**: Bundle the Inter TTF as an asset. Rejected — increases APK size and requires manual license management.

---

### 4. Bottom input bar via `Scaffold` `bottomBar` slot

**Decision**: Move the task input and submit button into the `Scaffold`'s `bottomBar` slot, removing the `floatingActionButton` slot entirely. The bar contains a pill-shaped `BasicTextField` / `OutlinedTextField` with `RoundedCornerShape(50%)` and a circular `FilledIconButton` beside it.

**Rationale**: Using `bottomBar` gives the bar correct insets behaviour for free — Material3 applies `WindowInsets.navigationBars` padding to the bottom bar automatically when `enableEdgeToEdge()` is active. This prevents the bar from being obscured by the gesture navigation strip.

**Alternative considered**: A `Box` overlay with manual `navigationBarsPadding()`. Rejected — more fragile and duplicates what Scaffold already handles.

---

### 5. Task card as a bordered surface, not an elevated Card

**Decision**: Render task cards using `Card` with `colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)`, `border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)`, and `elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)`. The completion button uses `Icons.Outlined.CheckCircle` (the outlined variant) tinted with `MaterialTheme.colorScheme.outlineVariant`.

**Rationale**: The Stitch design uses a flat, bordered card — not an elevated one. Using tonal elevation (the Material3 default for `Card`) would add a colour tint inconsistent with the off-white surface. An explicit `0.dp` defaultElevation combined with a `BorderStroke` achieves the exact visual.

**Alternative considered**: `Surface` with a `border` modifier. `Card` is preferred because it handles click semantics and accessibility roles correctly if tap-to-expand is added later.

## Risks / Trade-offs

- **[Dynamic color removal]** Users on Android 12+ who expect system-wide color theming will not see it applied here. → Acceptable: this is an intentional brand decision, not a regression.
- **[Inter font not available offline]** On first launch without network, the Inter font will not be downloaded yet and Roboto/system sans-serif will be used until the next launch. → Mitigated by declaring `SansSerif` as the fallback; the layout is not broken, only slightly off-brand.
- **[Edge-to-edge bottom bar]** If a future screen does not use `Scaffold`, insets must be handled manually. → Acceptable within current single-screen scope; document as a convention when a second screen is added.

## Migration Plan

1. **`Color.kt`**: Replace the six placeholder color vals with the full "Focused Intent" M3 color role set.
2. **`Theme.kt`**: Delete the `darkColorScheme`, `dynamicColor` branch, and `isSystemInDarkTheme()` logic. `TODOAppTheme` applies `LightColorScheme` unconditionally.
3. **`Type.kt`**: Configure Inter via `GoogleFont`; define `bodyLarge`, `titleLarge`, `labelSmall`, and `bodyMedium` roles.
4. **`MainActivity.kt`**: Rewrite `TodoApp` composable — `Scaffold` with `topBar` (title only, no actions) and `bottomBar` (input bar). Rewrite `TodoItemCard` to the bordered-surface style.
5. No rollback risk — this is a pure UI change. The data layer, ViewModel, and notification system are untouched.
