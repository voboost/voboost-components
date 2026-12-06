## Purpose
On/off toggle switch. The public `Checkbox` (a `LinearLayout`) owns layout and state and
delegates Canvas rendering, animation, and touch to the package-private
`CheckboxPrimitive`. Follows `component-contract` (Java core + Kotlin Compose wrapper,
self-contained, pixels) and implements `IThemable`/`ILocalizable` as a leaf that forwards
to its primitive.

## Requirements

### Requirement: Full-row native toggle

The public Checkbox SHALL toggle through `performClick()` for a full-row tap,
including its checked-change callback exactly once. Cancelled and disabled
gestures SHALL not toggle and a later gesture SHALL remain usable.

An UP outside the full row SHALL clear the tracked gesture without toggling. A
programmatic `performClick()` SHALL also clear a tracked row gesture.

#### Scenario: A full-row tap toggles once

- **WHEN** an enabled full-row tap completes
- **THEN** the checked state and callback change exactly once

# Unverified: checkbox-full-row-native-toggle


### Requirement: Public Java API

`Checkbox` (`checkbox/Checkbox.java`) SHALL expose `setTheme(Theme)`/`getCurrentTheme()`,
state setters `setChecked(boolean)` (instant, no animation) and `setCheckedAnimated(boolean)`
(with animation), `isChecked()`, `setEnabled(boolean)`/`isEnabled()`, optional localized
text `setLabel(Map)`/`setDescription(Map)`/`setLabelBold(boolean)`, `setLanguage(Language)`/
`getCurrentLanguage()` (throwing on null), `resetLanguage()` (clears the active language so
localized text falls back to the default "en" code; idempotent, main-thread, backward compatible),
layout `setMargin(int,int,int,int)` with the four getters and `isMarginSet()`, and
`setOnCheckedChangeListener(OnCheckedChangeListener)`. It implements the
`theming`/`localization` leaf-delegates-to-primitive pattern.

#### Scenario: Instant vs animated checked change

- **WHEN** `setChecked(true)` is called
- **THEN** the toggle jumps to ON with no animation
- **WHEN** `setCheckedAnimated(true)` is called
- **THEN** the knob and mask animate to ON over the 400ms duration

#### Scenario: resetLanguage clears the active language

- **WHEN** `setLanguage(Language.RU)` then `resetLanguage()` is called
- **THEN** `getCurrentLanguage()` is null and localized text resolves to the "en" code

# Unverified: checkbox-public-java-api


### Requirement: CheckboxPrimitive three-layer bitmap rendering

`CheckboxPrimitive.onDraw` SHALL paint three bitmap-based layers (not vector): (1) the
track background bitmap from `CheckboxPrimitiveBackground.getBackground(isDark)` centered
on the track, drawn with `disabledAlpha` when disabled; (2) a solid rounded-rect mask filled
with `trackOnEnd` whose alpha is modulated by animation progress (only drawn when progress
> 0); (3) the knob bitmap from `CheckboxPrimitiveKnob.getBitmap(isDark)` whose X
interpolates by progress via an `OvershootInterpolator` (tension 1.0). Per `rendering`,
selection animates with `ValueAnimator` over 400ms.

#### Scenario: Mask alpha tracks animation progress

- **WHEN** the toggle animates from OFF to ON
- **THEN** the on-mask alpha rises with `animationProgress` (clamped 0..1) and the knob X
  overshoots to its ON anchor

# Unverified: checkbox-checkboxprimitive-three-layer-bitmap-rendering


### Requirement: Dimensions and knob size

All sizes SHALL be pixel constants in `CheckboxTheme`/`CheckboxPrimitive`: width `83px`
(`TRACK_WIDTH_PX`), height `42px` (`TRACK_HEIGHT_PX`), corner radius `21px`, mask height
`40px` (`MASK_HEIGHT_PX`) inside a 1px inset, knob padding `5px`, animation duration
`400ms`. The knob bitmap size SHALL be theme-dependent: `34px` for light themes and `40px`
for dark themes.

#### Scenario: Knob bitmap differs by brightness

- **WHEN** `CheckboxPrimitiveKnob.getBitmap(isDark)` is called
- **THEN** it returns the `40px` dark knob for dark themes and the `34px` light knob for
  light themes

# Unverified: checkbox-dimensions-and-knob-size


### Requirement: Builder API

`Checkbox` SHALL provide a fluent builder entered via
`static Checkbox.Builder create(Context, Theme, Language, boolean checked)` whose chainable
methods cover optional text (`label`, `description`), margins (`margin(...)` and per-side
variants), and `onCheckedChange(OnCheckedChangeListener)`; `build()` SHALL return a
configured `Checkbox`.

#### Scenario: Builder wires label and listener

- **WHEN** `Checkbox.create(ctx, theme, lang, true).label(m).onCheckedChange(l).build()` runs
- **THEN** the returned Checkbox is checked, has the localized label, and the listener
  registered

# Unverified: checkbox-builder-api


### Requirement: Compose wrapper null-clears controlled props

The `Checkbox` Compose wrapper SHALL treat nullable props (`label`, `description`, `language`)
as controlled values per `component-contract`, always driving the native setters including null.
`label`/`description = null` SHALL hide those text views; `language = null` SHALL call
`resetLanguage()`. `labelBold` (boolean, default `false`) SHALL be applied unconditionally via
`setLabelBold`, mirroring the Java Builder. `onViewCreated` SHALL be an at-most-once creation hook,
never replayed on recomposition.

#### Scenario: label and description clear on null

- **WHEN** the wrapper recomposes `label/description = A -> null`
- **THEN** the label/description text views are hidden on the same `Checkbox` instance

#### Scenario: language resets on null

- **WHEN** the wrapper recomposes `language = Language.RU -> null`
- **THEN** `getCurrentLanguage()` is null and localized text resolves to the "en" code

# Unverified: checkbox-compose-wrapper-null-clears-controlled-props


### Requirement: Observable checkbox state

The public Checkbox SHALL expose one accessibility toggle node with its current checkable, checked and enabled state and localized label. The private primitive SHALL be excluded from accessibility traversal. The public node click action SHALL use the existing full-row toggle and callback behavior.

#### Scenario: Current state is observable

- **WHEN** checked, animated checked, enabled or localized label values change
- **THEN** a fresh public accessibility node reports the current values without toggling the component

#### Scenario: One enabled action toggles once

- **WHEN** the enabled public accessibility node receives a click action
- **THEN** the component toggles once and its callback runs once
- **AND** the private primitive does not expose another accessibility toggle

#### Scenario: Disabled action does not toggle

- **WHEN** the disabled public accessibility node receives a click action
- **THEN** its checked value and callback count remain unchanged

# Gate: checkbox-current-accessibility-state

`./gradlew :testUnit --tests 'ru.voboost.components.checkbox.CheckboxAccessibilityTestUnit.currentStateAndLocalizedLabelAreObservableWithoutMutation' --offline`

Gate contract: Maps: Observable checkbox state / Current state is observable. Preconditions: SDK 28 and 33 host fixtures with localized labels. Observable result: fresh nodes report current checked, enabled and label values without callbacks. Evidence boundary: host Android semantics, not pixels or emulator acceptance.

# Gate: checkbox-single-accessibility-toggle

`./gradlew :testUnit --tests 'ru.voboost.components.checkbox.CheckboxAccessibilityTestUnit.oneAccessibleToggleUsesExistingClickAndCallbackOnce' --offline`

Gate contract: Maps: Observable checkbox state / One enabled action toggles once. Preconditions: enabled Checkbox on SDK 28 and 33. Observable result: public clicks toggle once each, callbacks run once, private primitive and duplicate label are excluded from traversal. Evidence boundary: host Android semantics; existing touch tests separately cover touch behavior.

# Gate: checkbox-disabled-accessibility-toggle

`./gradlew :testUnit --tests 'ru.voboost.components.checkbox.CheckboxAccessibilityTestUnit.disabledAccessibilityClickDoesNotToggleOrCallBack' --offline`

Gate contract: Maps: Observable checkbox state / Disabled action does not toggle. Preconditions: checked disabled Checkbox on SDK 28 and 33. Observable result: accessibility click retains checked state and emits no callback. Evidence boundary: host Android semantics, not emulator acceptance.

## Unverified

### Unverified: checkbox-full-row-native-toggle

Affects Requirement `Full-row native toggle` and `A full-row tap toggles once`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: checkbox-public-java-api

Affects Requirement `Public Java API` and `Instant vs animated checked change`, `resetLanguage clears the active language`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: checkbox-checkboxprimitive-three-layer-bitmap-rendering

Affects Requirement `CheckboxPrimitive three-layer bitmap rendering` and `Mask alpha tracks animation progress`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: checkbox-dimensions-and-knob-size

Affects Requirement `Dimensions and knob size` and `Knob bitmap differs by brightness`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: checkbox-builder-api

Affects Requirement `Builder API` and `Builder wires label and listener`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: checkbox-compose-wrapper-null-clears-controlled-props

Affects Requirement `Compose wrapper null-clears controlled props` and `label and description clear on null`, `language resets on null`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

