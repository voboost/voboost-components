## Purpose
Transparent vertical container that groups one or more `Section` components and is
designed to slide inside `Screen` via `Screen.setActivePanel`. Follows `component-contract`
(Java core + Kotlin Compose wrapper, self-contained, pixels) and implements `IThemable`
and `ILocalizable` as a container. Panel does NOT scroll — vertical scrolling is the job of
the surrounding `ScreenView` in `Screen`.
## Requirements

### Requirement: Public Java API

`Panel` (`panel/Panel.java`) SHALL extend `LinearLayout` (orientation `VERTICAL`) and
expose `setTheme(Theme)`/`getCurrentTheme()`, `setLanguage(Language)`/`getCurrentLanguage()`
(both throwing on null), `propagateTheme(Theme)`/`propagateLanguage(Language)`, background
image accessors `getImage()`/`setImage(Bitmap)`/`getImageWidth()`/`getImageMarginRight()`,
and compact mode `isCompact()`/`setCompact(boolean)`. It implements the `theming` and
`localization` container propagation contracts: setters snapshot immediate interface children and
call their setters once without traversing plain wrappers or separately invoking child propagation.

#### Scenario: Null theme/language rejected

- **WHEN** `setTheme(null)` or `setLanguage(null)` is called
- **THEN** `Panel` throws `IllegalArgumentException`

# Unverified: panel-public-java-api


### Requirement: Layout is a non-scrolling LinearLayout

`Panel` SHALL NOT extend `ScrollView` and SHALL NOT wrap its children in a scrollable
container; vertical scrolling of the panel content is provided by the surrounding
`ScreenView` in `Screen`. Children SHALL be added directly to the Panel.

#### Scenario: Panel is a LinearLayout, not a ScrollView

- **WHEN** `Panel`'s superclass is inspected
- **THEN** it is `android.widget.LinearLayout` (vertical), and no `ScrollView` participates
  in panel scrolling

# Unverified: panel-layout-is-a-non-scrolling-linearlayout


### Requirement: Overridden addView keeps child margins consistent

`addView`, `removeView`, and `removeViewAt` SHALL be overridden to call
`updateChildMargins()` after the super call; `removeAllViews` SHALL be overridden without
it. `updateChildMargins()` SHALL set the `includeBottomMargin` flag on `Section` children
so only the last `Section` omits its bottom margin.

#### Scenario: Last section drops its bottom margin

- **WHEN** multiple `Section` children are added to a Panel
- **THEN** every Section except the last has `isIncludeBottomMargin() == true`, and the
  last has it set to `false`

# Unverified: panel-overridden-addview-keeps-child-margins-consistent


### Requirement: Visual styling is intentionally blank

Panel SHALL define zero corner radius, padding, elevation, and border width, with all
background and border colors `TRANSPARENT`; all visual presentation SHALL come from child
`Section` components. The only nonzero layout constants SHALL be those used by compact mode
and the background image.

#### Scenario: Panel draws nothing of its own

- **WHEN** `PanelTheme` constants are inspected
- **THEN** `CORNER_RADIUS`, `PADDING`, `ELEVATION`, `BORDER_WIDTH` are all `0` and the
  background/border colors are `TRANSPARENT`

# Unverified: panel-visual-styling-is-intentionally-blank


### Requirement: Dimensions and Kotlin addSection extensions

All sizes SHALL be pixel constants in `PanelTheme`: image width `800px`, image right margin
`-30px` (extends beyond edge), compact top margin `50px` (applied as top padding in compact
mode), bottom padding `25px`. The Kotlin file `Panel.kt` (no Compose) SHALL expose the
`Panel.addSection(...)` DSL extensions (one building a new `Section` from a `content`
lambda, one adding a pre-configured `Section`) in addition to the `@Composable Panel(...)`
wrapper.

#### Scenario: addSection DSL appends a configured Section

- **WHEN** `panel.addSection(title, theme, language) { ... }` is called from Kotlin
- **THEN** a new `Section` is created, themed, added to the Panel, and returned

# Unverified: panel-dimensions-and-kotlin-addsection-extensions


### Requirement: Panel transitions delegate to Screen

Panel SHALL NOT animate itself; animated panel transitions are driven by `Screen` via
`Screen.setActivePanel()` using `translationY` over `ScreenTheme.PANEL_TRANSITION_DURATION`
(300ms). Panel only provides the transparent container that slides.

#### Scenario: Panel does not own transition animation

- **WHEN** a panel transition runs
- **THEN** the animation is driven by `Screen.setActivePanel()` animating `translationY` over
  `ScreenTheme.PANEL_TRANSITION_DURATION` (300ms); Panel only provides the transparent container
  that slides

# Unverified: panel-panel-transitions-delegate-to-screen


### Requirement: Java Builder API

`Panel` SHALL expose a static `create(@NonNull Context, @NonNull Theme, @NonNull Language)`
returning a `Panel.Builder`, and a `public static final class Builder` with
`compact(boolean)`, `image(@Nullable Bitmap)`, `addSection(@NonNull Section)`,
`sections(@NonNull List<Section>)`, and `build()`. Each configurator SHALL return the Builder
(`@NonNull`). The Builder coexists with the existing public constructors and setters; it does
not replace them.

#### Scenario: Required arguments reject null immediately

- **WHEN** `Panel.create(null, theme, language)`, `Panel.create(context, null, language)`, or
  `Panel.create(context, theme, null)` is called
- **THEN** it throws `NullPointerException` (or `IllegalArgumentException`) before returning
  a Builder

# Unverified: panel-java-builder-api


### Requirement: Builder sections snapshot, preserve order, and reject null elements

`sections(@NonNull List<Section>)` SHALL snapshot the supplied list into Builder-owned
storage, preserving iteration order, and SHALL throw when the list itself or any element is
null. The supplied source list SHALL never be mutated by the Builder. `addSection` SHALL
append in call order. A later `sections` call SHALL replace the Builder-owned snapshot.

#### Scenario: sections snapshots and preserves order

- **WHEN** `builder.sections(list)` is called and the source list is then mutated
- **THEN** the eventual `build()` result still attaches Sections in the original snapshot order
- **AND** the source list is unchanged by the Builder

#### Scenario: Null section element rejected

- **WHEN** `builder.addSection(null)` or `builder.sections(listWithNull)` is called
- **THEN** the Builder throws before storing anything

# Unverified: panel-builder-sections-snapshot-preserve-order-and-reject-null-elements


### Requirement: Builder is single-use and validates before mutation

`build()` SHALL validate every Section (non-null, identity-unique, and without a foreign
parent) BEFORE attaching any Section to the Panel. The Builder SHALL be single-use: a second
`build()` on the same instance — including an empty Builder — SHALL throw
`IllegalStateException` before any mutation. A failed `build()` SHALL never leave a partially
attached prefix; previously attached Sections from an earlier successful build on a different
instance are unaffected.

#### Scenario: Second build throws

- **WHEN** `build()` is called twice on the same Builder
- **THEN** the second call throws `IllegalStateException`

#### Scenario: Duplicate identity rejected before attach

- **WHEN** the same `Section` instance is supplied twice
- **THEN** `build()` throws `IllegalArgumentException` and the Panel has zero children

#### Scenario: Foreign-parent Section rejected before attach

- **WHEN** a Section already attached to another `ViewGroup` is supplied
- **THEN** `build()` throws `IllegalArgumentException` and no Section is attached

# Unverified: panel-builder-is-single-use-and-validates-before-mutation


### Requirement: Builder takes ownership and propagates inherited state

On a successful `build()`, the Builder SHALL take ownership of the supplied Section Views:
attach them to the Panel and apply the inherited theme, language, and bottom-margin
propagation (theme/language first, then compact/image configuration, then child attachment).
`build()` SHALL return a Panel that is NOT attached to any external parent and SHALL NOT
show or externally attach itself.

#### Scenario: Built Panel is unattached and configured

- **WHEN** `build()` returns
- **THEN** the returned Panel has its configured compact/image state, its Sections attached
  and themed according to the inherited theme/language, and `Panel.getParent()` is null

# Unverified: panel-builder-takes-ownership-and-propagates-inherited-state


## Unverified

### Unverified: panel-public-java-api

Affects Requirement `Public Java API` and `Null theme/language rejected`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: panel-layout-is-a-non-scrolling-linearlayout

Affects Requirement `Layout is a non-scrolling LinearLayout` and `Panel is a LinearLayout, not a ScrollView`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: panel-overridden-addview-keeps-child-margins-consistent

Affects Requirement `Overridden addView keeps child margins consistent` and `Last section drops its bottom margin`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: panel-visual-styling-is-intentionally-blank

Affects Requirement `Visual styling is intentionally blank` and `Panel draws nothing of its own`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: panel-dimensions-and-kotlin-addsection-extensions

Affects Requirement `Dimensions and Kotlin addSection extensions` and `addSection DSL appends a configured Section`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: panel-panel-transitions-delegate-to-screen

Affects Requirement `Panel transitions delegate to Screen` and `Panel does not own transition animation`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: panel-java-builder-api

Affects Requirement `Java Builder API` and `Required arguments reject null immediately`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: panel-builder-sections-snapshot-preserve-order-and-reject-null-elements

Affects Requirement `Builder sections snapshot, preserve order, and reject null elements` and `sections snapshots and preserves order`, `Null section element rejected`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: panel-builder-is-single-use-and-validates-before-mutation

Affects Requirement `Builder is single-use and validates before mutation` and `Second build throws`, `Duplicate identity rejected before attach`, `Foreign-parent Section rejected before attach`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: panel-builder-takes-ownership-and-propagates-inherited-state

Affects Requirement `Builder takes ownership and propagates inherited state` and `Built Panel is unattached and configured`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.
