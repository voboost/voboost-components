## Purpose
Specify the architectural contract every UI component in voboost-components follows:
the Java core + Kotlin factory + Compose wrapper three-layer architecture, self-containment,
pixel-only sizing, and the automotive-specific exclusions (no state persistence, no
accessibility).

## Requirements

### Requirement: Java core + Kotlin factory + Compose wrapper three-layer architecture

Every interactive component SHALL be exposed through a three-layer architecture over a
single Java core. **Layer 1** is a Java core (a `View` or `ViewGroup` subclass that owns
all rendering, touch, state, and animation) plus its Java Builder, which is the public
construction API for Java consumers. **Layer 2** is a Kotlin factory in
`ComponentFactory.kt`: a top-level `fun component(...)` that wraps the Java Builder so
Kotlin (non-Compose) consumers SHALL construct a component without invoking
`.create()` or `.build()` directly (the Builder is used internally by the factory).
**Layer 3** is an optional Kotlin `@Composable` wrapper in `Component.compose.kt` that
bridges the Java core to Jetpack Compose via `AndroidView`. The Kotlin layers (Layer 2
and Layer 3) SHALL NOT contain rendering, layout, or animation logic; they only wire
parameters and callbacks into the Java core's setters/Builder. Components that have no
Compose integration story (Popup, Hint) MAY omit the Compose wrapper. A package-private
Primitive (e.g. `ButtonPrimitive`, `RadioPrimitive`) is an internal implementation
detail of the Java core (the public `View` delegates drawing/touch to it), NOT a
separate architectural layer or public API. The Layer 2 factory and the Layer 3
Compose wrapper live in split files: the factory in `ComponentFactory.kt`, the Compose
wrapper in `Component.compose.kt`.

#### Scenario: Component rendered in a Compose project

- **WHEN** a component is used from Jetpack Compose
- **THEN** the `@Composable` wrapper (Layer 3) creates the Java core in the `AndroidView`
  factory, applies theme/language/value via the core's setters, and forwards
  callbacks out as Compose lambdas

#### Scenario: Component used from Java

- **WHEN** a component is used from Java
- **THEN** the Java core is constructed and configured directly via its Java Builder
  (Layer 1), e.g. `Button.create(context, theme, language, text, style).margin(...).build()`;
  the Compose wrapper and the Kotlin factory are not involved

#### Scenario: Component used from Kotlin (non-Compose)

- **WHEN** a component is used from Kotlin View code (no Compose)
- **THEN** the component SHALL be constructable via the Kotlin factory (Layer 2) without the
  caller invoking `.build()` or `.create()` directly, e.g.
  `section.addButton(theme, language, text, style) { onClick { ... } }`; the factory function
  invokes the Java Builder internally and returns the added component

# Unverified: component-contract-java-core-kotlin-factory-compose-wrapper-three-layer-architecture


### Requirement: Compose callbacks follow recomposition

An `AndroidView`-based Kotlin wrapper SHALL invoke the current callback supplied
by the most recent successful recomposition. It SHALL keep the native Java View
and its listener instance stable when only a callback lambda identity changes by
allocating exactly one remembered native listener per callback slot and reading
the latest lambda through `rememberUpdatedState`. The wrapper SHALL preserve the
Java core's enabled/disabled and event-delivery behavior. For a nullable
callback, a recomposition that supplies `null` SHALL remove outward callback
delivery by physically clearing the native listener slot (or its equivalent)
without recreating the native View; the same remembered listener SHALL be
reinstalled when the callback becomes non-null again, so an
`A -> B -> null -> A` transition never leaves a stale delivery path.

#### Scenario: Callback replacement retains the native View

- **WHEN** a Compose wrapper recomposes with a replacement callback and the
  Java core emits one event
- **THEN** only the replacement callback receives that event
- **AND** the Java View is the one created by the original `AndroidView`
  factory call

#### Scenario: Nullable callback is removed

- **WHEN** a wrapper with a nullable callback recomposes with `null`
- **AND** the Java core emits an event
- **THEN** no outward callback is invoked, the native listener slot is cleared,
  and the Java View is not recreated

#### Scenario: Optional callback restored after null

- **WHEN** a nullable callback transitions `A -> B -> null -> A`
- **THEN** the same remembered native listener is reinstalled on the same View
  and the latest (`A`) callback receives the next event

#### Scenario: Overlay wrapper leaves composition

- **WHEN** a Compose wrapper owns a native overlay or timed View and leaves composition
- **THEN** it dismisses or hides the native object, cancels delayed work and animations,
  removes lifecycle observers, and releases outward callback references

# Unverified: component-contract-compose-callbacks-follow-recomposition


### Requirement: Compose nullable props are controlled values

A nullable Compose prop that maps to a native setter SHALL be a controlled value:
a non-null value SHALL apply it to the existing native View, and a later
recomposition that supplies `null` SHALL clear or reset the corresponding native
state on that same View (it SHALL NOT skip the setter and leave the previous
native value visible). The factory and update blocks SHALL apply the same
property coverage and ordering so a factory-created View and a recomposed View
reach the same final state for the same props. Clearing `null` SHALL be
idempotent and SHALL NOT emit user value-change events. Native clear/reset
methods added for this contract SHALL be explicit, idempotent, main-thread, and
backward compatible; a `null` language SHALL reset localized text to the default
language code, and an all-null padding SHALL restore the default dimension
fallback rather than writing zeros.

#### Scenario: Non-null followed by null clears native state

- **WHEN** a nullable text/label/selection prop recomposes `A -> B -> null`
- **THEN** the corresponding native text view is hidden, the native data cleared,
  or the stored selection cleared on the same View

#### Scenario: Creation lifecycle callbacks are not replayed

- **WHEN** a `onViewCreated`/`onDialogCreated`/`onScreenReady`/Section `content`
  callback has fired for a newly created native identity
- **THEN** it SHALL NOT be replayed on recomposition; these are at-most-once
  creation hooks, not clearable state

#### Scenario: Factory and recomposition reach the same final state

- **WHEN** a View created by the `AndroidView` factory and a View that reached
  its state through recomposition are inspected with the same props
- **THEN** their observable native state is equal

# Unverified: component-contract-compose-nullable-props-are-controlled-values


### Requirement: Self-contained components

Each component SHALL be self-contained: it SHALL NOT depend on a shared
`ComponentFactory.kt`, a shared i18n bundle, a shared theme singleton, or shared utils.
Localization data is passed in per-call as `Map<String,String>` (lang code ->
text) or `Map<Language,String>`; the active theme is passed as the `Theme` enum.
The only shared types are the `Theme` enum, the `Language` enum, the `IThemable`
and `ILocalizable` interfaces, the `Font` utility, and the `I18nUtils` helper.

#### Scenario: Component rendered without a global theme registry

- **WHEN** a component is constructed and configured
- **THEN** its appearance is fully determined by the `Theme` value passed to
  `setTheme`, with no lookup against any global theme store

#### Scenario: Component rendered without a global string table

- **WHEN** a component renders localized text
- **THEN** the text comes from the `Map` the caller passed to its setter, not from
  a shared resource bundle or properties file

# Unverified: component-contract-self-contained-components


### Requirement: Pixels, not dp

All sizes (dimensions, paddings, font sizes, offsets, animation distances) SHALL be
expressed in physical pixels, never in density-independent pixels (dp). This is a
fixed automotive-display requirement (1920x720); no dp conversion happens in
production code. Hex colors SHALL be lowercase.

#### Scenario: A dimension constant is inspected

- **WHEN** any `*Dimensions` / `*Theme` constant (height, padding, text size, gap,
  offset) is inspected
- **THEN** its value is a pixel quantity consumed directly by `Canvas` /
  `LayoutParams` / `Paint.setTextSize`, with no `TypedValue.applyDimension` or
  density multiplier in the path

#### Scenario: A hex color literal is inspected

- **WHEN** a `#rrggbb` / `#aarrggbb` literal appears in a `*Theme` scheme or doc
- **THEN** the letters are lowercase (e.g. `#4099f3`, not `#4099F3`)

# Unverified: component-contract-pixels-not-dp


### Requirement: No state persistence across configuration changes

Components SHALL NOT implement `onSaveInstanceState` / `onRestoreInstanceState`.
The target is a fixed-screen automotive system with no rotation; the caller (the
host app, or Compose state) is responsible for restoring selection/checked state.

#### Scenario: Component source is inspected for state persistence

- **WHEN** any component `.java` source is inspected
- **THEN** it does not override `onSaveInstanceState` or `onRestoreInstanceState`

# Unverified: component-contract-no-state-persistence-across-configuration-changes


### Requirement: No accessibility APIs

Components SHALL NOT implement accessibility APIs (`contentDescription`,
`announceForAccessibility`, `AccessibilityNodeInfo` population). The target vehicle
has no screen reader.

#### Scenario: Component source is inspected for accessibility calls

- **WHEN** any component `.java` source is inspected
- **THEN** it does not call `setContentDescription`, `announceForAccessibility`,
  or `onInitializeAccessibilityNodeInfo`

# Unverified: component-contract-no-accessibility-apis


## Unverified

### Unverified: component-contract-java-core-kotlin-factory-compose-wrapper-three-layer-architecture

Affects Requirement `Java core + Kotlin factory + Compose wrapper three-layer architecture` and `Component rendered in a Compose project`, `Component used from Java`, `Component used from Kotlin (non-Compose)`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: component-contract-compose-callbacks-follow-recomposition

Affects Requirement `Compose callbacks follow recomposition` and `Callback replacement retains the native View`, `Nullable callback is removed`, `Optional callback restored after null`, `Overlay wrapper leaves composition`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: component-contract-compose-nullable-props-are-controlled-values

Affects Requirement `Compose nullable props are controlled values` and `Non-null followed by null clears native state`, `Creation lifecycle callbacks are not replayed`, `Factory and recomposition reach the same final state`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: component-contract-self-contained-components

Affects Requirement `Self-contained components` and `Component rendered without a global theme registry`, `Component rendered without a global string table`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: component-contract-pixels-not-dp

Affects Requirement `Pixels, not dp` and `A dimension constant is inspected`, `A hex color literal is inspected`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: component-contract-no-state-persistence-across-configuration-changes

Affects Requirement `No state persistence across configuration changes` and `Component source is inspected for state persistence`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: component-contract-no-accessibility-apis

Affects Requirement `No accessibility APIs` and `Component source is inspected for accessibility calls`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.
