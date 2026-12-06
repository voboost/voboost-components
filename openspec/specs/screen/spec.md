## Purpose
Root full-screen `ViewGroup` that lays out the `Tabs` sidebar and a stack of `Panel`
content areas, drives animated panel transitions, owns the screen-lift state, and hosts
`Toast` notifications. Follows `component-contract` (Java core + Kotlin Compose wrapper,
self-contained, pixels) and implements both `IThemable` and `ILocalizable` as a container.
## Requirements

### Requirement: Public Java API

`Screen` (`screen/Screen.java`, a `ViewGroup`) SHALL expose theme/language setters
(`setTheme(Theme)`/`getCurrentTheme()`, `setLanguage(Language)`/`getCurrentLanguage()`,
both throwing on null), layout setters `setOffsetX`/`setOffsetY`/`setGapX` with matching
getters and `getAvailableHeight()` (fixed `ScreenTheme.AVAILABLE_HEIGHT = 720`), component
wiring `setTabs(Tabs)`/`getTabs()`/`getTabsScrollView()`, `setPanels(Panel[])`/`getPanels()`/
`setActivePanel(int)`/`getActivePanel()`/`getPanelWrapper(int)`, an animation toggle
`setAnimationsEnabled(boolean)`/`isAnimationsEnabled()`, screen-lift handling
`onScreenLift(int)`/`getScreenLiftState()`/`setOnScreenLiftListener(...)`, and toast
hosting `showToast(String, long)`/`dismissToast()`/`getCurrentToast()`. Theme and language
SHALL propagate once to the current logical Tabs and Panel identities (and theme to live Toast)
via `propagateTheme`/`propagateLanguage`, without traversing physical wrappers. Newly introduced
identities inherit current non-null state once; retained reorder identities do not. It follows the
`theming` and `localization` propagation contracts. All mutable UI APIs and ordinary getters
SHALL be called on the Android main thread.

#### Scenario: Required props throw on null

- **WHEN** `setTheme(null)` or `setLanguage(null)` is called
- **THEN** `Screen` throws `IllegalArgumentException`

#### Scenario: setActivePanel animates the panel swap

- **WHEN** `setActivePanel(i)` is called with a valid index and animations enabled
- **THEN** the panel transition runs via `ObjectAnimator` on `translationY` for
  `ScreenTheme.PANEL_TRANSITION_DURATION` (300ms), cancelling any in-flight transition

# Unverified: screen-public-java-api


### Requirement: Deterministic panel ownership and selection

`setPanels` SHALL defensively copy its input and own one reusable `ScreenView` wrapper per Panel
identity. A null array SHALL clear the panels. Every array entry SHALL be non-null and identity-unique;
a null or duplicate identity SHALL throw `IllegalArgumentException` before current state is mutated.
Before any mutation, `setPanels` SHALL reject a Panel attached to a foreign parent while allowing a
Panel whose parent is its existing wrapper owned by this Screen. A rejected call SHALL preserve the
current identity order, active selection, wrapper identities, and hierarchy.
Repeating the same identity order SHALL be idempotent. Reordering SHALL preserve the active Panel and
wrapper by identity; removing the active Panel SHALL clear selection. `getPanels()` SHALL return a
defensive copy. A valid active index SHALL attach exactly one current wrapper before publishing that
index. An invalid index SHALL clear both logical selection and all visible panel wrappers.

#### Scenario: Invalid panel arrays are atomic

- **WHEN** `setPanels` receives a null element or the same Panel instance at two indexes
- **THEN** it throws `IllegalArgumentException`
- **AND** the current panel order, active selection, and attached wrapper remain unchanged

#### Scenario: Foreign-parent panel preflight is atomic

- **WHEN** an incoming panel array contains both a Panel already wrapped by this Screen and a Panel
  attached to a foreign parent
- **THEN** `setPanels` throws `IllegalArgumentException` before any mutation
- **AND** the old panel order, selection, wrapper identities, and hierarchy remain unchanged

#### Scenario: Reorder, shrink, and invalid selection stay aligned

- **WHEN** the current Panel remains in a reordered array
- **THEN** it remains active through the same wrapper at its new index
- **WHEN** the active Panel is removed, or `setActivePanel` receives an invalid index
- **THEN** `getActivePanel()` is null and no panel wrapper remains attached to Screen

# Unverified: screen-deterministic-panel-ownership-and-selection


### Requirement: Compose wrapper bridges but owns no logic

The Kotlin `@Composable` `Screen(...)` (`Screen.compose.kt`) SHALL create the Java core inside an
`AndroidView`, wire `theme`, `language`, `tabs`, `panels`, `selectedTab`, offsets, and
`screenLiftState` into the core's setters, and forward `onTabSelected`/`onScreenLift` out
as lambdas. `tabs`, `panels`, `selectedTab`, `onTabSelected`, `theme`, `language` SHALL be
required (no defaults). `onScreenReady` SHALL expose the underlying `Screen` for imperative
interop (e.g. `showToast`). The factory SHALL attach one stable empty Tabs identity; the first
update SHALL apply Screen state, install panels, configure Tabs items/listener, and then activate
selection, with every initial property applied once. Later updates SHALL apply changed panel and
tab lists on recomposition, avoid reinstalling equal content, and synchronize native selection
after either list changes. Stable native listeners SHALL dispatch through the latest callbacks;
when nullable `onScreenLift` becomes null its native listener SHALL be cleared. Releasing the
AndroidView SHALL detach callbacks, tabs, and panels. The wrapper SHALL NOT contain rendering or
animation logic. A preferred keyed `Screen(...)` overload (see "Keyed Compose content API")
SHALL coexist with this array-based overload during the compatibility period; both overloads
SHALL remain behaviorally unchanged until their documented removal window.

#### Scenario: offsetX default differs by API

- **WHEN** `offsetX` is omitted in Compose
- **THEN** the Compose wrapper defaults to `175`
- **AND** the raw Java `Screen` instance defaults to `ScreenTheme.DEFAULT_OFFSET_X = 145`

# Unverified: screen-compose-wrapper-bridges-but-owns-no-logic


### Requirement: Keyed Compose content API

The preferred `@Composable` `Screen(...)` overload (`Screen.compose.kt`) SHALL take
`selectedPanelKey`, `onSelectedPanelChange`, `theme`, `language`, `modifier`, offsets,
`screenLiftState`, nullable `onScreenLift`, nullable `onViewCreated`, and a trailing
`ScreenContentScope.() -> Unit`. The non-composable scope lambda SHALL execute on every
recomposition to build a fresh immutable description tree (`ScreenContentScope` →
`PanelContentScope` → `SectionContentScope`/`RowContentScope`), and panel identity SHALL be
derived solely from each `TabItem.value` (stable and non-empty) with no separate panel key.
The typed section leaves SHALL be `button`, `radio`, `checkbox`, `select`, `buttons`, the
narrow weighted `horizontalRow`, and the application-View `nativeView` escape hatch (only for
application-owned Android Views, not for constructing Voboost components and not a general
Compose slot). `horizontalRow` SHALL exist only to express the real two-weighted-button demo
row and is not a general Compose layout system. Mutable maps/lists supplied to the scope SHALL
be defensively copied at the boundary so a later caller mutation cannot corrupt a description
already handed to the reconciler.

#### Scenario: keyed overload declares the whole tree

- **WHEN** a caller composes `Screen(...)` with a `content` lambda declaring panels, sections,
  and typed leaves
- **THEN** the native Screen receives one Panel per declared `TabItem.value`, one Section per
  declared section key, and one native leaf per declared child key, all keyed for reuse

#### Scenario: panel identity is the TabItem value

- **WHEN** two panels declare `TabItem`s with equal `value`
- **THEN** validation throws before any native mutation, reporting the duplicate panel key

# Unverified: screen-keyed-compose-content-api


### Requirement: Keyed reconciliation, identity, lifecycle, and events

The implementation SHALL execute the non-composable scope DSL on every recomposition, validate
the complete tree before any native mutation, maintain a keyed handle registry per parent, and
reconcile the validated tree against the native Screen on the Android main thread. Stable key
plus stable node type SHALL reuse the same native instance across recomposition and reorder;
stable key with a changed node type SHALL release the old handle before the new type is created
(so a mid-mutation throw never leaves a half-released registry). Reorder SHALL move retained
Views without recreating them. Every property update SHALL apply, including nullable
`A -> null -> B` resets. The root Screen SHALL own theme/language authority and propagate to
descendants. One stable native listener adapter per handle SHALL read the latest callback through
a mutable latest-callback holder created once with the handle (not recreated per recomposition);
a non-composable node DSL cannot call `rememberUpdatedState` per arbitrary node. The keyed root
Screen's stable selected-panel and lift listener adapters SHALL likewise read reconciler-owned
latest-callback holders, and a null lift callback SHALL physically clear the native Screen's
listener slot. Consumer and internal listeners SHALL be cleared before a removed node is
detached. `nativeView.onRelease` SHALL run exactly once when its node leaves the tree or the
registry releases. The entire registry SHALL release from `AndroidView.onRelease`. Registry and
row-handle state SHALL live on the reconciler instance (no module-level static state) so an
errored or disposed composition can never leak into another. Validation failures (unknown
`selectedPanelKey`, duplicate/empty keys) SHALL throw `IllegalArgumentException` reporting the
parent path and offending key before any native View is created or mutated.

#### Scenario: stable identity survives reorder

- **WHEN** the content lambda reorders two children that keep the same key and node type
- **THEN** the same native instances are retained and only their order changes

#### Scenario: type change releases then creates after validation

- **WHEN** a child keeps its key but its node type changes
- **THEN** the old native instance is released and the new type is created, leaving exactly one
  child of the new type

#### Scenario: latest callback is reached without recreating the listener

- **WHEN** a leaf callback is swapped on recomposition
- **THEN** the single retained native listener adapter dispatches the latest lambda

#### Scenario: controlled value is authoritative on reconciliation

- **WHEN** a native touch updates a control optimistically without changing caller state and a
  later recomposition runs
- **THEN** reconciliation restores the caller-supplied controlled value

#### Scenario: nativeView lifecycle is factory-once, update-every, onRelease-once

- **WHEN** a `nativeView` node is created, recomposed, and then removed
- **THEN** its `factory` runs once, `update` runs on every reconciliation, and `onRelease` runs
  exactly once

#### Scenario: validation rejects bad input before mutation

- **WHEN** the content lambda declares an unknown `selectedPanelKey` or a duplicate key
- **THEN** `IllegalArgumentException` is thrown with the parent path and key before any native
  View is created or mutated

#### Scenario: Keyed lift callback becomes null

- **WHEN** keyed Compose Screen recomposes from a non-null `onScreenLift` callback to null
- **THEN** the underlying native Screen's lift-listener slot is set to null
- **AND** later native lift-state changes cannot invoke the removed callback

#### Scenario: Keyed Screen-level callback is replaced

- **WHEN** keyed Compose Screen recomposes with a new selected-panel or lift callback
- **THEN** the retained native listener adapter dispatches only through the latest callback

# Unverified: screen-keyed-reconciliation-identity-lifecycle-and-events


### Requirement: Screen onViewCreated creation callback

The keyed `Screen(...)` overload SHALL expose `onViewCreated: ((Screen) -> Unit)?`. It SHALL fire
exactly once per newly created native Screen after the first update has installed its initial
properties, listeners, and tree, and SHALL NOT replay on ordinary recomposition. Replacing the
callback after creation SHALL NOT be retroactive. It is intended for tests and exceptional
imperative interop; Compose properties remain authoritative on later updates.

#### Scenario: onViewCreated fires once and not on recomposition

- **WHEN** a keyed `Screen` is composed and then recomposed by a state change
- **THEN** `onViewCreated` is invoked exactly once for the newly created native Screen

# Unverified: screen-screen-onviewcreated-creation-callback


### Requirement: Screen-lift state and toast integration

`onScreenLift(int)` SHALL accept only `SCREEN_LOWERED = 1` and `SCREEN_RAISED = 2` and
store the value returned by `getScreenLiftState()`. `showToast(text, duration)` SHALL add
a `Toast` to the Screen hierarchy at the top center, dismiss any prior toast, and honor
`ToastTheme.DURATION_SHORT`/`DURATION_LONG`; `dismissToast()` SHALL remove it.
Each dismiss callback SHALL capture and remove only its own Toast instance and SHALL clear
`currentToast` only if that exact instance is still current.
Detaching Screen SHALL terminally release and remove the current Toast child and clear
`currentToast`. Reattaching and showing a new Toast SHALL leave no stale old Toast child, including
one left `GONE` in the Screen hierarchy.

#### Scenario: Screen lift state stored and reported

- **WHEN** `onScreenLift(2)` is called
- **THEN** `getScreenLiftState()` returns `2` and the registered `OnScreenLiftListener`
  fires with `SCREEN_RAISED`

#### Scenario: Detach terminates the current Toast session

- **WHEN** Screen detaches while a Toast is current and then reattaches before showing another Toast
- **THEN** the old Toast is released and absent from the hierarchy, `getCurrentToast()` is null after
  detach, and exactly the new Toast is attached after the next `showToast`

# Unverified: screen-screen-lift-state-and-toast-integration


### Requirement: Tabs consumer listener ownership

Screen SHALL observe tab index changes through the Tabs multicast observer API. It SHALL NOT
replace, clear, or duplicate the consumer listener configured by `Tabs.setOnTabChangeListener`.
Before removing the current Tabs, `setTabs` SHALL reject incoming Tabs attached to a foreign parent
with `IllegalArgumentException`. Such rejection SHALL preserve the current Tabs identity, wrapper,
and hierarchy. Reusing the current Tabs already hosted by this Screen SHALL remain valid.
Replacing or clearing that consumer listener SHALL leave Screen panel switching operational.
Screen SHALL resolve the current Tabs selection rather than apply a stale reentrant event index.
Detach SHALL remove the internal observer; reattach SHALL restore it and synchronize selection.

#### Scenario: Consumer and Screen each observe once

- **WHEN** one tab selection changes while Tabs has a consumer listener and belongs to Screen
- **THEN** the consumer listener fires once and Screen switches to the matching panel once

#### Scenario: Foreign-parent Tabs preflight is atomic

- **WHEN** `setTabs` receives Tabs attached to a foreign parent
- **THEN** it throws `IllegalArgumentException` before removing the current Tabs
- **AND** the current Tabs and its wrapper remain attached and unchanged

#### Scenario: Reentrant and detached selection stay aligned

- **WHEN** a consumer makes a newer selection during dispatch
- **THEN** Screen displays the panel for that current selection
- **WHEN** Tabs changes while Screen is detached and Screen later reattaches
- **THEN** Screen synchronizes to the current Tabs selection without retaining a detached observer

# Unverified: screen-tabs-consumer-listener-ownership


### Requirement: ScreenView cancellation cleanup

After DOWN/MOVE has stretched its inner view, ScreenView SHALL handle ACTION_CANCEL through the
same rebound geometry cleanup as ACTION_UP, reset gesture tracking, and release parent interception.
The next gesture SHALL start independently from stable geometry.

#### Scenario: Cancelled rubber-band gesture rebounds

- **WHEN** DOWN/MOVE stretches the inner child and ACTION_CANCEL follows
- **THEN** the child layout is restored, parent interception is released, and a following gesture
  computes displacement from its own DOWN event

# Unverified: screen-screenview-cancellation-cleanup


### Requirement: Builder API

`Screen` SHALL provide a fluent builder entered via `static Screen.Builder create(Context,
Theme)` whose chainable methods (`backgroundColor(int)`, `backgroundColorHex(String)`,
`tabs(Tabs)`, `panels(Panel[])`, `onScreenLift(OnScreenLiftListener)`, `build()`) all
return `Builder`. It SHALL additionally provide a preferred `create(Context, Theme, Language)`
overload that applies theme and language on `build()` and rejects null context/theme/language
immediately; `create(Context, Theme)` SHALL remain compatible. The Builder SHALL expose
`offsets(int offsetX, int offsetY, int gapX)` (all three must be non-negative; a negative
value throws before any of the three is applied) and `animationsEnabled(boolean)`. `build()`
SHALL apply offsets and the animation toggle before panels and tabs, set panels before tabs so
`setActivePanel()` can find them, and return a fully-configured `Screen`.

#### Scenario: Builder assembles a configured Screen

- **WHEN** `Screen.create(ctx, theme).tabs(t).panels(ps).build()` runs
- **THEN** the returned `Screen` reports the supplied tabs via `getTabs()` and panels via
  `getPanels()`

#### Scenario: Builder applies offsets, animations, and language

- **WHEN** `Screen.create(ctx, theme, lang).offsets(x, y, gap).animationsEnabled(false).build()`
  runs
- **THEN** the returned `Screen` reports the supplied offsets via `getOffsetX()`/`getOffsetY()`/
  `getGapX()`, reports animations disabled via `isAnimationsEnabled()`, and reports the
  supplied language via `getCurrentLanguage()`

#### Scenario: offsets reject a negative value before any is applied

- **WHEN** `offsets(-1, 0, 0)` is called
- **THEN** the Builder throws `IllegalArgumentException` and a following valid `offsets()`
  call still applies cleanly with no partially-applied offset state

# Unverified: screen-builder-api


### Requirement: Kotlin Screen factory

The library SHALL provide a public top-level Kotlin function
`screen(context, theme, language, panels, tabItems, selectedTabValue, onTabChange?, config?: Screen.Builder.() -> Unit): Screen`
in `screen/ScreenFactory.kt`. The factory wraps the Java `Screen.Builder` so Kotlin consumers
SHALL construct a Screen without invoking `.create()` or `.build()` directly. The factory
creates the Tabs via the `tabs()` factory and passes it with the Panels to the Screen.Builder.
`Screen.Builder.build()` SHALL validate that panel count equals tab count when both are
supplied; on failure it SHALL throw before constructing any Screen View. The returned
`Screen` SHALL be unattached. Layer 2 selection is initial, uncontrolled native state;
subsequent external synchronization uses explicit runtime APIs (e.g. `screen.setTheme()`).

#### Scenario: Valid factory builds an unattached, configured Screen

- **WHEN** `screen(ctx, theme, lang, panels, tabItems, selectedTabValue) { offsets(...); animationsEnabled(false) }`
  runs with one Panel per tab and a matching selectedTabValue
- **THEN** the returned `Screen` is unattached, reports the supplied offsets/animation state,
  has the supplied Panels in order, and its Tabs reports the selectedTabValue

#### Scenario: Validation throws before mutation

- **WHEN** panel count != tab count
- **THEN** `Screen.Builder.build()` throws `IllegalArgumentException` before constructing any
  Screen View

# Unverified: screen-kotlin-screen-factory


### Requirement: Panel transition rendering model

Panel transitions SHALL slide the outgoing and incoming panels on `translationY`
simultaneously using `ObjectAnimator` for `ScreenTheme.PANEL_TRANSITION_DURATION` (300ms).
Transitions SHALL be no-ops (or measured-deferred) until the Screen has valid dimensions
(width > 0, height > 0); `setAnimationsEnabled(false)` SHALL make `setActivePanel` jump
with no animation (used by pixel tests). Cancelling, superseding, or detaching during a
transition SHALL leave the latest active wrapper attached with zero translation; a stale
completion SHALL NOT mutate a newer transition or hierarchy.

#### Scenario: Transition slides both panels and defers until measured

- **WHEN** `setActivePanel(i)` runs with the Screen measured (width > 0, height > 0)
- **THEN** outgoing and incoming panels slide on `translationY` simultaneously via
  `ObjectAnimator` over `ScreenTheme.PANEL_TRANSITION_DURATION` (300ms)
- **WHEN** `setAnimationsEnabled(false)` is set before `setActivePanel`
- **THEN** the swap jumps instantly with no animation
- **WHEN** the Screen has not yet been measured
- **THEN** the transition is a no-op (or measured-deferred) until valid dimensions exist

# Unverified: screen-panel-transition-rendering-model


### Requirement: Built Toast host ownership

`Screen` SHALL expose `showToast(@NonNull Toast toast)` in addition to the existing
`showToast(String, long)`. `showToast(Toast)` SHALL validate that the supplied Toast has no
foreign parent before any mutation, deterministically dismiss and replace any current toast,
install only Screen's internal dismissal observer (preserving the consumer
`OnDismissListener` already set on the Toast), attach and show the Toast through Screen,
remove the View after dismissal, and clear Screen ownership of the dismissed Toast.
`showToast(String, long)` SHALL delegate through the same ownership path by building an
equivalent Toast. Screen theme propagation SHALL continue to apply to a hosted built Toast.
A built Toast is not hosted by calling its internal lifecycle methods directly from demo
code.

#### Scenario: Foreign-parent built Toast rejected before mutation

- **WHEN** `showToast(toast)` is called with a Toast already attached to another ViewGroup
- **THEN** Screen throws before mutating the current toast or attaching the new one

#### Scenario: Built Toast replaces the current toast and preserves the consumer callback

- **WHEN** `showToast(toast)` is called while another toast is showing and the new toast has
  a consumer `OnDismissListener`
- **THEN** the prior toast is dismissed, the new toast is shown, the consumer callback is
  preserved through Screen's internal observer, and on dismissal the new Toast View is
  removed and Screen clears its ownership of it

#### Scenario: showToast(String, long) shares the ownership path

- **WHEN** `showToast(text, duration)` is called
- **THEN** it routes through the same host lifecycle as `showToast(Toast)`, including
  replacement of the current toast, attach/show through Screen, and removal after dismissal

# Unverified: screen-built-toast-host-ownership


## Unverified

### Unverified: screen-public-java-api

Affects Requirement `Public Java API` and `Required props throw on null`, `setActivePanel animates the panel swap`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: screen-deterministic-panel-ownership-and-selection

Affects Requirement `Deterministic panel ownership and selection` and `Invalid panel arrays are atomic`, `Foreign-parent panel preflight is atomic`, `Reorder, shrink, and invalid selection stay aligned`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: screen-compose-wrapper-bridges-but-owns-no-logic

Affects Requirement `Compose wrapper bridges but owns no logic` and `offsetX default differs by API`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: screen-keyed-compose-content-api

Affects Requirement `Keyed Compose content API` and `keyed overload declares the whole tree`, `panel identity is the TabItem value`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: screen-keyed-reconciliation-identity-lifecycle-and-events

Affects Requirement `Keyed reconciliation, identity, lifecycle, and events` and `stable identity survives reorder`, `type change releases then creates after validation`, `latest callback is reached without recreating the listener`, `controlled value is authoritative on reconciliation`, `nativeView lifecycle is factory-once, update-every, onRelease-once`, `validation rejects bad input before mutation`, `Keyed lift callback becomes null`, `Keyed Screen-level callback is replaced`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: screen-screen-onviewcreated-creation-callback

Affects Requirement `Screen onViewCreated creation callback` and `onViewCreated fires once and not on recomposition`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: screen-screen-lift-state-and-toast-integration

Affects Requirement `Screen-lift state and toast integration` and `Screen lift state stored and reported`, `Detach terminates the current Toast session`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: screen-tabs-consumer-listener-ownership

Affects Requirement `Tabs consumer listener ownership` and `Consumer and Screen each observe once`, `Foreign-parent Tabs preflight is atomic`, `Reentrant and detached selection stay aligned`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: screen-screenview-cancellation-cleanup

Affects Requirement `ScreenView cancellation cleanup` and `Cancelled rubber-band gesture rebounds`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: screen-builder-api

Affects Requirement `Builder API` and `Builder assembles a configured Screen`, `Builder applies offsets, animations, and language`, `offsets reject a negative value before any is applied`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: screen-kotlin-screen-factory

Affects Requirement `Kotlin Screen factory` and `Valid factory builds an unattached, configured Screen`, `Validation throws before mutation`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: screen-panel-transition-rendering-model

Affects Requirement `Panel transition rendering model` and `Transition slides both panels and defers until measured`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: screen-built-toast-host-ownership

Affects Requirement `Built Toast host ownership` and `Foreign-parent built Toast rejected before mutation`, `Built Toast replaces the current toast and preserves the consumer callback`, `showToast(String, long) shares the ownership path`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.
