## Purpose
Dropdown picker. The public `Select` (a `LinearLayout`) holds optional title/description
text plus the trigger; the package-private `SelectPrimitive` renders the pill trigger and
owns the package-private `SelectPopup`, which wraps a `SelectWheel` (3D cylindrical
`WheelView`). Follows `component-contract` (Java core + Kotlin Compose wrapper,
self-contained, pixels) and implements `IThemable`/`ILocalizable` as a leaf that forwards to
its primitive.

## Requirements

### Requirement: Public Java API

`Select` (`select/Select.java`) SHALL expose `setOptions(List<SelectOption>)` (null treated
as empty), `setSelectedValue(String)` (empty strings ignored)/`getSelectedValue()`/
`setOnValueChangeListener(OnValueChangeListener)`, optional localized text
`setTitle(Map)`/`setDescriptionAbove(Map)`/`setDescription(Map)`, wheel mode
`setMode(Mode)`/popup button text `setConfirmText(Map)`/`setCancelText(Map)` (null resets to
default), and outer `setMargin(int,int,int,int)`. It implements the
`theming`/`localization` leaf-delegates-to-primitive pattern.

#### Scenario: Empty selectedValue ignored

- **WHEN** `setSelectedValue("")` is called
- **THEN** the current selection is left unchanged

# Unverified: select-public-java-api


### Requirement: Popup session state is immutable

An open popup SHALL use one snapshot of option labels and values for its entire
session. Changing options, language, theme, mode, or popup button text while a
popup is open SHALL dismiss that popup before the new configuration is used.
Confirm SHALL commit from the session snapshot, never from a later option list.
It SHALL consume the session listener and values before outward callback delivery,
so one popup session cannot confirm more than once even under reentrant delivery.
Changing the language SHALL request a new trigger measurement because localized
labels can change its width.

Equal normalized options, theme, language, mode, button text, and selected value
SHALL be idempotent. Any actual change SHALL dismiss the popup. Dismissal from
any path, including outside dismissal and detach, SHALL clear the session values
and selection listener before a late Confirm can commit or call back.

#### Scenario: Options reorder while a popup is open

- **WHEN** options are replaced, reordered, or shortened while a popup is open
- **THEN** the open popup is dismissed and it cannot commit a stale position

# Unverified: select-popup-session-state-is-immutable


### Requirement: Wheel confirmation and gestures settle deterministically

Confirm SHALL synchronously stop and snap a settling wheel before reading its
position. Each DOWN SHALL reset click classification; UP and CANCEL SHALL both
release the velocity tracker, and a tap SHALL not leave tracker state behind.
Only ACTION_UP SHALL invoke click handling; drags and CANCEL SHALL settle and
snap rather than click. Wheel detach SHALL clear its gesture state and release
parent-interception suppression.

#### Scenario: Confirm during a fling

- **WHEN** Confirm is tapped while the wheel is settling
- **THEN** the nearest valid position is committed exactly once

# Unverified: select-wheel-confirmation-and-gestures-settle-deterministically


### Requirement: SelectOption data model

`SelectOption` SHALL carry a value plus a localized label map; its localized text SHALL
resolve for the active language with a fallback to the first available label when the active
language is absent (it does not fall back to the value/key).

#### Scenario: Label fallback

- **WHEN** the active language has no entry in a `SelectOption`'s label map
- **THEN** the first value in iteration order is rendered, never the raw value

# Unverified: select-selectoption-data-model


### Requirement: Mode FLAT vs CURVED (default CURVED)

`Select.Mode` SHALL expose `FLAT` (no curve, no fade) and `CURVED` (default; 3D curve plus
atmospheric fade — the selected item is large and bright, side items recede). CURVED uses
Camera + Matrix (rotateX + translate Z) and alpha-fade by distance from center; FLAT matches
the production flat wheel.

#### Scenario: Default mode is CURVED

- **WHEN** a `Select` is constructed without calling `setMode`
- **THEN** its wheel renders in CURVED mode (3D rotation + atmospheric fade)

# Unverified: select-mode-flat-vs-curved-default-curved


### Requirement: Popup wheel disables cyclic, indicator, and curtain

The popup SHALL have explicit Confirm/Cancel buttons: scrolling only moves the wheel and
Confirm commits the value. `SelectPopup.applyMode()` SHALL disable three `SelectWheel`
capabilities in production — cyclic scrolling (the wheel is non-cyclic: first to last with
no wrap-around), indicator lines, and the curtain highlight. Selection is shown by size +
color (larger font, bold, distinct color) only.

#### Scenario: Confirm commits, scroll does not

- **WHEN** the user scrolls the wheel and then taps Confirm
- **THEN** `setSelectedValue` is committed only on Confirm (plus the value-change listener);
  scrolling alone does not commit
- **AND** the wheel does not wrap past the first or last option

# Unverified: select-popup-wheel-disables-cyclic-indicator-and-curtain


### Requirement: Builder API

`Select` SHALL provide a fluent builder entered via
`static Select.Builder create(Context, Theme, Language, List<SelectOption> options, String selectedValue)`
whose chainable methods cover optional text (`title`, `descriptionAbove`, `description`),
margins (`margin(...)` and the per-side variants), `onValueChange(OnValueChangeListener)`,
`mode(Mode)`, `confirmText(Map)`, and `cancelText(Map)`; `build()` SHALL return a configured
`Select`.

#### Scenario: Builder assembles a configured Select

- **WHEN** `Select.create(ctx, theme, lang, options, "v1").title(t).mode(Mode.FLAT).confirmText(m).onValueChange(l).build()` runs
- **THEN** the returned `Select` reports the supplied options, `getSelectedValue()` returns `"v1"`,
  the mode is FLAT, and the value-change listener is wired

# Unverified: select-builder-api


### Requirement: Trigger rendering and hardware layer

`SelectPrimitive` SHALL render the pill trigger (background + text + per-theme arrow asset
from `Select_arrow_*.png`) in `onDraw` and per `rendering` SHALL call
`setLayerType(LAYER_TYPE_HARDWARE, null)` in its init. Tapping the trigger SHALL open
`SelectPopup`.

#### Scenario: Trigger renders with hardware layer and opens popup

- **WHEN** a `SelectPrimitive` is initialized
- **THEN** it sets `setLayerType(LAYER_TYPE_HARDWARE, null)` and draws the pill background, text,
  and the per-theme `Select_arrow_*.png` in `onDraw`
- **WHEN** the trigger is tapped
- **THEN** `SelectPopup` opens

# Unverified: select-trigger-rendering-and-hardware-layer


### Requirement: Compose wrapper uses a stable native listener

The `Select` Compose wrapper SHALL allocate exactly one remembered native value-change listener
(installed in the `AndroidView` factory) and reach the latest `onValueChange` lambda through
`rememberUpdatedState` per `component-contract`. The update block SHALL NOT allocate a new native
listener per recomposition. `onViewCreated` SHALL be an at-most-once creation hook, never replayed
on recomposition.

#### Scenario: latest callback reached without recreating the listener

- **WHEN** the wrapper recomposes with a replacement `onValueChange`
- **THEN** the native View and its native listener instance are unchanged and the latest callback
receives the next event

#### Scenario: listener identity is stable across recompositions

- **WHEN** the wrapper recomposes multiple times
- **THEN** the same native listener instance remains installed on the same `Select` View

# Unverified: select-compose-wrapper-uses-a-stable-native-listener


### Requirement: Compose wrapper exposes full Java API parity

The `Select` Compose wrapper SHALL expose every configurable capability of the Java `Select`
component. The nullable localized props `title`, `descriptionAbove`, `description`, `confirmText`,
and `cancelText` SHALL be controlled values per `component-contract`, always driving their
respective native setters including `null` (which hides the text or resets to the default for the
popup strings). `mode` (`Select.Mode.FLAT` or `Select.Mode.CURVED`, default `CURVED`) SHALL be
applied unconditionally via `setMode`, mirroring the Java Builder.

#### Scenario: mode switches the wheel rendering style

- **WHEN** the wrapper recomposes `mode = Select.Mode.CURVED -> Select.Mode.FLAT`
- **THEN** the popup wheel renders flat on the same `Select` View

#### Scenario: localized text clears on null

- **WHEN** the wrapper recomposes `title/descriptionAbove/description = A -> null`
- **THEN** the corresponding text views are hidden on the same `Select` instance

# Unverified: select-compose-wrapper-exposes-full-java-api-parity


## Unverified

### Unverified: select-public-java-api

Affects Requirement `Public Java API` and `Empty selectedValue ignored`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: select-popup-session-state-is-immutable

Affects Requirement `Popup session state is immutable` and `Options reorder while a popup is open`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: select-wheel-confirmation-and-gestures-settle-deterministically

Affects Requirement `Wheel confirmation and gestures settle deterministically` and `Confirm during a fling`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: select-selectoption-data-model

Affects Requirement `SelectOption data model` and `Label fallback`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: select-mode-flat-vs-curved-default-curved

Affects Requirement `Mode FLAT vs CURVED (default CURVED)` and `Default mode is CURVED`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: select-popup-wheel-disables-cyclic-indicator-and-curtain

Affects Requirement `Popup wheel disables cyclic, indicator, and curtain` and `Confirm commits, scroll does not`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: select-builder-api

Affects Requirement `Builder API` and `Builder assembles a configured Select`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: select-trigger-rendering-and-hardware-layer

Affects Requirement `Trigger rendering and hardware layer` and `Trigger renders with hardware layer and opens popup`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: select-compose-wrapper-uses-a-stable-native-listener

Affects Requirement `Compose wrapper uses a stable native listener` and `latest callback reached without recreating the listener`, `listener identity is stable across recompositions`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: select-compose-wrapper-exposes-full-java-api-parity

Affects Requirement `Compose wrapper exposes full Java API parity` and `mode switches the wheel rendering style`, `localized text clears on null`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.
