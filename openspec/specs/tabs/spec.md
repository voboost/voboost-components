## Purpose
Vertical navigation sidebar `View` rendered on a `Canvas`, with a sliding selection
indicator and per-tab optional ">" more-indicator. Follows `component-contract`
(self-contained, pixels, Java core + Kotlin Compose wrapper), implements `IThemable` and
`ILocalizable`, and is owned by `Screen`.

## Requirements

### Requirement: Public Java API

`Tabs` (`tabs/Tabs.java`) SHALL expose `setItems(List<TabItem>)`, `setTheme(Theme)`,
`setLanguage(Language)`, value selection `setSelectedValue(String)` (plus a
`(String, boolean triggerCallback)` overload), `getSelectedValue()`, `getSelectedIndex()`
(-1 if no match), state getters `getCurrentTheme()`/`getCurrentLanguage()`, the static
`getSidebarWidth()`, dynamic `getPaddingBottom()`, `getTopPadding()`/`setTopPadding(int)`,
the animation toggle `setAnimationsEnabled(boolean)`/`isAnimationsEnabled()`, and the
listeners `setOnValueChangeListener(OnValueChangeListener)` and
`setOnTabChangeListener(OnTabChangeListener)`, plus multicast observer methods
`addOnTabChangeListener(OnTabChangeListener)` and `removeOnTabChangeListener(...)`.
`setOnTabChangeListener` SHALL remain the single consumer-owned listener; add/remove SHALL NOT
replace it, and adding the same observer instance twice SHALL be idempotent. A validated selection
SHALL be published before listeners run so a reentrant newer selection wins. Each dispatch SHALL
use a listener snapshot, so listener mutations affect later events. `setTheme(null)`,
`setLanguage(null)`, a
null element in `setItems`, and a `TabItem` with null value or label SHALL all throw
`IllegalArgumentException`. It implements the `theming` and `localization` contracts.

#### Scenario: Disabled tabs are ignored

- **WHEN** a tab with `enabled = false` is touched or named in `setSelectedValue`
- **THEN** it is not selected, its label renders gray, and `OnValueChangeListener` does
  not fire

#### Scenario: Consumer and additional observers are independent

- **WHEN** a selection changes with one consumer listener and one additional observer
- **THEN** each fires once
- **AND** replacing or clearing the consumer listener does not remove the additional observer

#### Scenario: Reentrant selection and listener mutation are deterministic

- **WHEN** a listener selects another tab or removes an observer during dispatch
- **THEN** the newer selection remains current
- **AND** the observer snapshot for the in-flight event is unchanged

# Unverified: tabs-public-java-api


### Requirement: Selection always references an existing item

`selectedValue` SHALL reference an existing item value or be empty. When
`setSelectedValue(value)` is given a value that `getIndexForValue` cannot resolve
(`getSelectedIndex()` would be `-1`) — i.e. an unknown value — the selection SHALL be
cleared to `""` and the indicator geometry (`animatedY`/`animatedYInitialized`) SHALL be
reset so no stale coordinate survives. When `setItems` is given a list that no longer
contains the current `selectedValue`, the same orphan-clear and geometry reset SHALL occur
before layout. With an empty item list the selection SHALL be `""` and no indicator SHALL
draw. An orphan clear SHALL NOT fire `OnValueChangeListener` (it is not a user selection).
With duplicate item values, selection SHALL resolve to the FIRST matching item, which owns
the indicator geometry. `drawSelectionIndicator` SHALL additionally guard on
`selectedIndex >= 0` as defense-in-depth, so no draw path can paint a ghost indicator from
stale coordinates even if `selectedValue` is somehow non-empty with an invalid index.

#### Scenario: Unknown value clears the selection

- **WHEN** `setSelectedValue("unknown")` is called and no item has that value
- **THEN** `getSelectedValue()` returns `""`, `getSelectedIndex()` returns `-1`, and
  `OnValueChangeListener` does not fire

#### Scenario: Removing the selected item clears the selection

- **WHEN** `setItems` replaces the list and the previously selected value is absent
- **THEN** `getSelectedValue()` returns `""` and `getSelectedIndex()` returns `-1`

#### Scenario: Empty item list has no selection

- **WHEN** `setItems(emptyList)` is followed by `setSelectedValue("anything")`
- **THEN** `getSelectedValue()` returns `""` and `getSelectedIndex()` returns `-1`

#### Scenario: Duplicate values resolve to the first match

- **WHEN** two items share the same value and that value is selected
- **THEN** the first item (lowest index) owns the indicator geometry

# Unverified: tabs-selection-always-references-an-existing-item


### Requirement: TabItem data model

`TabItem` SHALL offer constructors `(value, label)`, `(value, label, enabled)`,
`(value, label, enabled, marginTop)`, `(value, label, enabled, marginTop, more)` plus
getters `getValue`, `getLabel`, `getText(langCode)`, `isEnabled`, `getMarginTop`,
`hasMore`, `isSelected`, and a `Builder` via `TabItem.create(value, labels)`. A tab with
`more(true)` SHALL render a trailing ">" indicator from the per-brightness PNG pair, which
swaps to its `*_pressed` variant on touch. TabItem SHALL retain and expose an immutable stable-order
label snapshot. `getText` SHALL use exact code, first non-null label, then `""`; it SHALL never
render internal `value` as localization fallback, and exact empty string SHALL remain exact.

#### Scenario: Missing label is not replaced by internal value

- **WHEN** `getText("en")` is called on a TabItem whose captured labels contain only RU text
- **THEN** it returns that first RU label, not the TabItem value

#### Scenario: isSelected is real only via the Builder

- **WHEN** a `TabItem` is created with the plain `new TabItem(...)` constructors
- **THEN** `isSelected()` returns `false`; only a `TabItem` from `Builder.build()` carries
  a real `selected` flag, which `Tabs.Builder` reads to auto-select on `build()`

# Unverified: tabs-tabitem-data-model


### Requirement: Constants and dynamic padding

All dimensions SHALL live as `public static final` constants in `TabsTheme` (there is no
`TabsDimensions` class): `SIDEBAR_WIDTH = 340`, `TAB_ITEM_HEIGHT = 100`, `MORE_SIZE = 30`,
`ANIMATION_DURATION = 400`. `getSidebarWidth()` SHALL be a static accessor returning
`SIDEBAR_WIDTH`. `getPaddingBottom()` SHALL be dynamic: `25` if any tab has `more = true`,
else `5`.

#### Scenario: Padding auto-extends for more-indicators

- **WHEN** any tab in the current items has `hasMore() == true`
- **THEN** `getPaddingBottom()` returns `25` (room for the indicator)
- **AND** when no tab has more, it returns `5`

# Unverified: tabs-constants-and-dynamic-padding


### Requirement: Canvas rendering and selection animation

The sidebar background, selection rectangle, and tab labels SHALL all be drawn in
`onDraw(Canvas)` with `Paint`/`RectF` — no XML shapes. The selection indicator SHALL
animate via `ValueAnimator` over `TabsTheme.ANIMATION_DURATION` (400ms) with an
`OvershootInterpolator` (tension 1.0). Hardware layer policy follows `rendering`
(Tabs uses `LAYER_TYPE_HARDWARE`). No state SHALL persist across configuration changes.

#### Scenario: Selection slides to the new tab

- **WHEN** `setSelectedValue` changes the selection and animations are enabled
- **THEN** the indicator slides over 400ms with overshoot; with
  `setAnimationsEnabled(false)` it jumps instantly

# Unverified: tabs-canvas-rendering-and-selection-animation


### Requirement: Builder API

`Tabs` SHALL provide a fluent builder entered via `static Tabs.Builder create(Context, Theme,
Language, List<TabItem> items)` whose chainable methods (`onValueChange(...)`,
`onTabChange(...)`, `build()`) all return `Builder`. The Builder SHALL defensively copy the
supplied items list at the Builder boundary and reject null context/theme/language/items and
null item elements there. It SHALL additionally expose `selectedValue(String)` (validated
against items at `build()` before any Tabs View state is mutated), `topPadding(int)` (must be
non-negative), and `animationsEnabled(boolean)`. `build()` SHALL resolve the effective selected
value (an explicit `selectedValue`, else the first `TabItem` whose `isSelected()` is true)
before constructing or mutating any Tabs state; an explicit `selectedValue` that matches no
item SHALL throw `IllegalArgumentException` before any mutation.

#### Scenario: Builder auto-selects the pre-selected tab

- **WHEN** `Tabs.create(ctx, theme, lang, items).onValueChange(vc).onTabChange(tc).build()` runs
  with items where one `TabItem` from `Builder.build()` has `isSelected() == true`
- **THEN** the returned `Tabs` is configured with the value/tab-change listeners and auto-selects
  that item, so `getSelectedValue()` matches its value

#### Scenario: selectedValue overrides isSelected and is validated before mutation

- **WHEN** `selectedValue(value)` is supplied and matches an item value
- **THEN** the built Tabs selects that value regardless of any `isSelected()` flag
- **WHEN** `selectedValue("missing")` matches no item
- **THEN** `build()` throws `IllegalArgumentException` before constructing or mutating any Tabs
  state

#### Scenario: Builder defensively copies the items list

- **WHEN** the source items list is mutated after `create(...)` and before/after `build()`
- **THEN** the built Tabs is unaffected by that mutation

#### Scenario: topPadding and animationsEnabled apply on build

- **WHEN** `topPadding(px)` and `animationsEnabled(false)` are chained before `build()`
- **THEN** the built Tabs reports the supplied `getTopPadding()` and `isAnimationsEnabled()`

# Unverified: tabs-builder-api


### Requirement: Kotlin Tabs factory

The library SHALL provide a public top-level Kotlin function
`tabs(context, theme, language, items, selectedValue, onValueChange?, config?: Tabs.Builder.() -> Unit): Tabs`
in `tabs/TabsFactory.kt`. The factory wraps the Java `Tabs.Builder` so Kotlin consumers
SHALL construct a Tabs without invoking `.create()` or `.build()` directly. The
`Tabs.Builder.build()` SHALL validate non-empty items, unique item values, and a
`selectedValue` that exists among them; on failure it SHALL throw before any View is
attached or any listener installed. The returned `Tabs` SHALL be unattached.

#### Scenario: Valid factory builds an unattached, configured Tabs

- **WHEN** `tabs(ctx, theme, lang, items, selectedValue) { topPadding(px); animationsEnabled(false) }`
  runs with non-empty, unique item values and a matching selectedValue
- **THEN** the returned `Tabs` is unattached and reports the supplied selectedValue,
  topPadding, and animation state

#### Scenario: Invalid input throws before mutation

- **WHEN** items are empty, contain duplicate values, or `selectedValue` matches no item
- **THEN** `Tabs.Builder.build()` throws `IllegalArgumentException` before constructing any
  Tabs View

# Unverified: tabs-kotlin-tabs-factory


## Unverified

### Unverified: tabs-public-java-api

Affects Requirement `Public Java API` and `Disabled tabs are ignored`, `Consumer and additional observers are independent`, `Reentrant selection and listener mutation are deterministic`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: tabs-selection-always-references-an-existing-item

Affects Requirement `Selection always references an existing item` and `Unknown value clears the selection`, `Removing the selected item clears the selection`, `Empty item list has no selection`, `Duplicate values resolve to the first match`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: tabs-tabitem-data-model

Affects Requirement `TabItem data model` and `Missing label is not replaced by internal value`, `isSelected is real only via the Builder`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: tabs-constants-and-dynamic-padding

Affects Requirement `Constants and dynamic padding` and `Padding auto-extends for more-indicators`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: tabs-canvas-rendering-and-selection-animation

Affects Requirement `Canvas rendering and selection animation` and `Selection slides to the new tab`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: tabs-builder-api

Affects Requirement `Builder API` and `Builder auto-selects the pre-selected tab`, `selectedValue overrides isSelected and is validated before mutation`, `Builder defensively copies the items list`, `topPadding and animationsEnabled apply on build`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: tabs-kotlin-tabs-factory

Affects Requirement `Kotlin Tabs factory` and `Valid factory builds an unattached, configured Tabs`, `Invalid input throws before mutation`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.
