## Purpose
Segmented single-select control. The public `Radio` (a `LinearLayout`) owns layout and
state and delegates Canvas rendering, animation, and touch to the package-private
`RadioPrimitive`. Follows `component-contract` (Java core + Kotlin Compose wrapper,
self-contained, pixels) and implements `IThemable`/`ILocalizable` as a leaf that forwards
to its primitive.

## Requirements

### Requirement: Native hit regions

Radio selection SHALL be dispatched to the primitive child with child-local
coordinates. Optional title and description regions, cancelled gestures, and
scroll gestures SHALL not select a value.

#### Scenario: Title tap does not select

- **WHEN** a tap occurs in an optional title or description region
- **THEN** the selected value remains unchanged

# Unverified: radio-native-hit-regions


### Requirement: Public Java API

`Radio` (`radio/Radio.java`) SHALL expose `setButtons(List<RadioButton>)`,
`setLanguage(Language)`, `setTheme(Theme)` (both throwing on null), optional localized text
`setTitle`/`setDescriptionAbove`/`setDescription`, value selection
`setSelectedValue(String)` and a `(String, boolean triggerCallback)` overload,
`getSelectedValue()`, layout `setWidth(int)`/`setMargin(...)`/margin getters/`isMarginSet()`,
state getters `getCurrentTheme()`/`getCurrentLanguage()`,
`setOnValueChangeListener(OnValueChangeListener)`, and
`setOptionHandler(String value, Consumer<Radio> handler)` for per-option UI callbacks. It
implements the `theming`/`localization` leaf-delegates-to-primitive pattern.

#### Scenario: Option handler fires for a specific value

- **WHEN** `setOptionHandler("custom", handler)` is set and the user selects "custom"
- **THEN** the per-option handler runs in addition to the value-change listener

# Unverified: radio-public-java-api


### Requirement: RadioButton data model

`RadioButton` SHALL expose `(String value, Map<String,String> label)` with `getText(lang)`
(localized with fallback), `getValue()`, `getLabel()`, and `copy(value, label)`. Fallback
SHALL be the first available label when the active language is absent.

#### Scenario: Label fallback

- **WHEN** `RadioButton.getText(lang)` is called and the map has no entry for `lang`
- **THEN** the first value in the map's iteration order is returned, never throwing

# Unverified: radio-radiobutton-data-model


### Requirement: RadioPrimitive rendering per theme family

`RadioPrimitive.onDraw` SHALL paint three layers — rounded background, selection, and
centered text — choosing the selection fill by theme family: Free themes SHALL use a
NinePatch slider (`RadioPrimitive.png`) with a parametric fallback if the bitmap is
unavailable; Dreamer themes SHALL use a parametric rounded rect filled with a
`LinearGradient`. Text color SHALL change with selection coverage. Per `rendering`,
`RadioPrimitive` SHALL call `setLayerType(LAYER_TYPE_NONE, null)` (hardware layer
disabled — contrast Button/Select which use `LAYER_TYPE_HARDWARE`).

#### Scenario: Dreamer theme uses a gradient selection

- **WHEN** a Dreamer theme is active
- **THEN** the selection background is a `LinearGradient`-filled rounded rect, not a
  NinePatch

# Unverified: radio-radioprimitive-rendering-per-theme-family


### Requirement: Animation and delayed value-change callback

Selection SHALL animate via `ValueAnimator` with an `OvershootInterpolator` over the
documented 400ms duration (constant in `RadioDimensions`). On touch selection,
`OnValueChangeListener.onValueChange` SHALL fire after a `RadioDimensions.VALUE_CHANGE_DELAY`
(300ms) delay — during the animation, not synchronously on touch.

#### Scenario: Value-change fires mid-animation

- **WHEN** the user touches a new option
- **THEN** the 400ms slide animation starts immediately and the value-change callback fires
  300ms later, while the animation is still running

# Unverified: radio-animation-and-delayed-value-change-callback


### Requirement: Selection normalization and callback validity

The selected value SHALL be normalized to the empty string when it is null, unknown, removed
from the option list, or the list is empty. Duplicate option values remain supported; the first
matching segment owns indicator geometry. Empty options SHALL clear measured item geometry and
indicator geometry. Programmatic selection and option-list changes SHALL cancel running selection
animations and invalidate delayed touch callbacks. A delayed callback SHALL deliver only its
captured value while the same selection generation remains current.

#### Scenario: Programmatic selection supersedes a touch callback

- **WHEN** the user taps B and code selects C before B's delayed callback runs
- **THEN** the selected value is C and no stale callback for B is delivered

# Unverified: radio-selection-normalization-and-callback-validity


### Requirement: Builder API

`Radio` SHALL provide a fluent builder entered via
`static Radio.Builder create(Context, Theme, Language, List<RadioButton> buttons, String selectedValue)`
whose chainable methods cover optional text (`title`, `descriptionAbove`, `description`),
margins (`margin(...)` and the per-side variants), `width(int)`,
`onValueChange(OnValueChangeListener)`, and `on(String value, Consumer<Radio> handler)` for
per-option handlers; `build()` SHALL return a configured `Radio`.

#### Scenario: Builder wires required and optional fields

- **WHEN** `Radio.create(ctx, theme, lang, buttons, "en").title(t).on("en", h).build()` runs
- **THEN** the returned Radio has the title set, "en" selected, and the per-option handler
  registered for "en"

# Unverified: radio-builder-api


### Requirement: Compose wrapper null-clears controlled props

The `Radio` Compose wrapper SHALL treat nullable props (`title`, `descriptionAbove`,
`descriptionBelow`, `width`) as controlled values per `component-contract`, always driving the
native setters including null so the corresponding text view is hidden on the same `Radio`
instance. `width` SHALL pin the radio items area pixel width when non-null and reset to `0`
(auto-sized by text) when null, mirroring the Java Builder's `width` (default `0`). The Java
Builder's per-option `on(value, Consumer<Radio>)` handlers are intentionally not exposed;
`onValueChange` covers selection. `onViewCreated` SHALL be an at-most-once creation hook, never
replayed on recomposition.

#### Scenario: title and descriptions clear on null

- **WHEN** the wrapper recomposes `title/descriptionAbove/descriptionBelow = A -> null`
- **THEN** the corresponding text views are hidden on the same `Radio` instance

# Unverified: radio-compose-wrapper-null-clears-controlled-props

### Requirement: Description above follows visible title spacing

The description above SHALL have the title gap only when a nonempty title is visible. Without a title, including an empty localized title, it SHALL start without a title gap. The gap below the description remains unchanged.

#### Scenario: Description above without title

- **WHEN** a description above is set without a visible title
- **THEN** its top margin is zero; restoring a title restores the default title gap

# Gate: radio-description-above-title-gap

Command: `./gradlew testUnit --tests "ru.voboost.components.radio.RadioTestUnit.descriptionAboveGapRequiresVisibleTitle"`

Gate contract: **Maps** Requirement `Description above follows visible title spacing` and Scenario `Description above without title`. **Preconditions** A description above is present and the localized title changes from absent to nonempty, empty and null. **Observable result** The hint top margin is zero without a visible title and the default title gap with a visible title; its lower gap remains the component default. **Evidence boundary** Host component geometry only; native OEM controls and physical device appearance are checked separately.

## Unverified

### Unverified: radio-native-hit-regions

Affects Requirement `Native hit regions` and `Title tap does not select`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: radio-public-java-api

Affects Requirement `Public Java API` and `Option handler fires for a specific value`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: radio-radiobutton-data-model

Affects Requirement `RadioButton data model` and `Label fallback`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: radio-radioprimitive-rendering-per-theme-family

Affects Requirement `RadioPrimitive rendering per theme family` and `Dreamer theme uses a gradient selection`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: radio-animation-and-delayed-value-change-callback

Affects Requirement `Animation and delayed value-change callback` and `Value-change fires mid-animation`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: radio-selection-normalization-and-callback-validity

Affects Requirement `Selection normalization and callback validity` and `Programmatic selection supersedes a touch callback`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: radio-builder-api

Affects Requirement `Builder API` and `Builder wires required and optional fields`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: radio-compose-wrapper-null-clears-controlled-props

Affects Requirement `Compose wrapper null-clears controlled props` and `title and descriptions clear on null`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.
