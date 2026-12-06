## Purpose
Horizontal group of independent action buttons laid out by a `LinearLayout`, with optional
title/description/right-text labels. `Buttons` does no `Canvas` drawing of its own — it
delegates all rendering to its child `Button` views. Follows `component-contract` (Java
core + Kotlin Compose wrapper, self-contained, pixels) and implements
`IThemable`/`ILocalizable` as a container over its child Buttons.

## Requirements

### Requirement: Public Java API

`Buttons` (`buttons/Buttons.java`) SHALL expose `setButtons(List<ButtonConfig>)`,
`setSelectedValue(String)` (which accepts null and clears the stored selection)/`getSelectedValue()`,
optional localized text `setTitle(Map)`/`setDescriptionAbove(Map)`/`setRightText(Map)`/
`setDescription(Map)`, `setTheme(Theme)`/`getCurrentTheme()` and `setLanguage(Language)`/
`getCurrentLanguage()` (both throwing on null), `resetLanguage()` (clears the active language so
localized text falls back to the default "en" code; idempotent, main-thread, backward compatible),
layout `setMargin(int,int,int,int)` with the four getters and `isMarginSet()`, and
`setOnValueChangeListener(OnValueChangeListener)` (nullable; null clears the listener). It
implements the `theming`/`localization` container propagation contracts over its child Buttons.

#### Scenario: Null theme/language rejected

- **WHEN** `setTheme(null)` or `setLanguage(null)` is called
- **THEN** `Buttons` throws `IllegalArgumentException`

#### Scenario: resetLanguage clears the active language

- **WHEN** `setLanguage(Language.RU)` then `resetLanguage()` is called
- **THEN** `getCurrentLanguage()` is null and localized text resolves to the "en" code

# Unverified: buttons-public-java-api


### Requirement: All buttons render SECONDARY; selectedValue is data only

Every child Button SHALL render as `ButtonStyle.SECONDARY` regardless of its
`ButtonConfig.style` or the current `selectedValue`; buttons are independent secondary
actions with no selected/primary visual state. `selectedValue` SHALL still be stored and
reported via `getSelectedValue()` and the `OnValueChangeListener` callback, but it SHALL NOT
change any button's visual style. Programmatic `setSelectedValue(String)` SHALL NOT fire
`OnValueChangeListener` — only a user tap on a child Button fires the callback exactly once
with that button's value.

#### Scenario: Selection does not promote a button to PRIMARY

- **WHEN** `setSelectedValue("v1")` is called on a group whose configs include a
  `ButtonStyle.PRIMARY` entry
- **THEN** every button still renders as SECONDARY and `getSelectedValue()` returns `"v1"`
- **AND** the listener is NOT fired (programmatic selection never fires the callback)

# Unverified: buttons-all-buttons-render-secondary-selectedvalue-is-data-only


### Requirement: User tap fires OnValueChangeListener exactly once

A user tap (touch DOWN then UP) on an enabled child Button SHALL update `selectedValue` to
that button's value and fire `OnValueChangeListener` exactly once with that value. A tap on a
disabled Buttons group SHALL NOT fire the callback and SHALL NOT change `selectedValue`.

#### Scenario: Tapping each button fires the listener with its value

- **WHEN** a touch DOWN/UP is dispatched on each child Button in turn
- **THEN** `getSelectedValue()` matches the tapped button's value after each tap
- **AND** `onValueChange` fires exactly once per tap with that button's value

#### Scenario: A disabled group does not fire the callback

- **WHEN** `Buttons` is disabled and a touch DOWN/UP is dispatched on a child Button
- **THEN** `onValueChange` does not fire and `getSelectedValue()` is unchanged

# Unverified: buttons-user-tap-fires-onvaluechangelistener-exactly-once


### Requirement: ButtonConfig data model

`ButtonConfig` SHALL expose `(String value, String text, ButtonStyle style)` and a
`(String value, String text)` convenience constructor that defaults the style to
`SECONDARY`. All fields SHALL be `@NonNull`. The `style` field is informational only:
`Buttons` always renders every child as `ButtonStyle.SECONDARY` and SHALL NOT promote any
button to `PRIMARY`; the field is retained for API stability and is not consulted by
`updateButtonStyles()`.

#### Scenario: Two-arg config defaults to SECONDARY

- **WHEN** `new ButtonConfig("v1", "Label")` is constructed
- **THEN** its style is `ButtonStyle.SECONDARY`

# Unverified: buttons-buttonconfig-data-model


### Requirement: No onDraw; child Buttons render everything

`Buttons` SHALL NOT override `onDraw`; all rendering is delegated to the child `Button`
views it creates and lays out. `rebuildButtons()` SHALL reuse existing Button instances
when the count is unchanged, create only the additional views when the count increases, and
remove the excess when the count decreases.

#### Scenario: Rebuilding with the same count reuses views

- **WHEN** `setButtons` is called with the same number of configs as before
- **THEN** the existing child Button views are reused (no new Button instances created)

# Unverified: buttons-no-ondraw-child-buttons-render-everything


### Requirement: Dimensions

All sizes SHALL be pixel constants. Button geometry lives in `ButtonTheme`:
button height `70px` (`HEIGHT_PX`), button corner radius `35px` (`CORNER_RADIUS_PX`, pill),
button text size `28px` (`TEXT_SIZE_PX`), button horizontal padding `38px`
(`PADDING_HORIZONTAL_PX`). Container gaps and label sizes live in `ButtonsDimensions`:
button gap `10px` (`BUTTON_GAP_PX`), buttons-to-text gap `20px` (`BUTTONS_TO_TEXT_GAP_PX`),
buttons-to-description gap `14px` (`BUTTONS_TO_DESCRIPTION_GAP_PX`), and description/right-text
size `24px` (`TEXT_SIZE_PX`). The title text size is `32px`, applied directly in `Buttons.init`
(`titleView.setTextSize(0, 32f)`) — larger than the 24px description/right-text.

#### Scenario: Each button child carries a 10px left margin

- **WHEN** child Button views are created in `rebuildButtons()`
- **THEN** each child's `LayoutParams.leftMargin` is `BUTTON_GAP_PX` (`10px`), so adjacent
  buttons are separated by `10px` and the first child also carries a `10px` leading margin

# Unverified: buttons-dimensions


### Requirement: Builder API

`Buttons` SHALL provide a fluent builder entered via
`static Buttons.Builder create(Context, Theme, Language, List<ButtonConfig> buttons, String selectedValue)`
whose chainable methods cover optional text (`title`, `descriptionAbove`, `rightText`,
`description`), margins (`margin(...)` and the per-side variants), and
`onValueChange(OnValueChangeListener)`; `build()` SHALL return a configured `Buttons`.

#### Scenario: Builder assembles a configured Buttons

- **WHEN** `Buttons.create(ctx, theme, lang, configs, "v1").title(t).rightText(r).onValueChange(l).build()` runs
- **THEN** the returned `Buttons` reports the supplied buttons, `getSelectedValue()` returns `"v1"`,
  and the value-change listener is wired

# Unverified: buttons-builder-api


### Requirement: Compose wrapper null-clears controlled props and callback

The `Buttons` Compose wrapper SHALL treat nullable props (`title`, `descriptionAbove`,
`selectedValue`, `rightText`, `description`, `language`) as controlled values per
`component-contract`, always driving the native setters including null. `title`/`descriptionAbove`/
`rightText`/`description = null` SHALL hide those text views; `selectedValue = null` SHALL clear the
stored selection; `language = null` SHALL call `resetLanguage()`. The optional `onValueChange`
callback SHALL physically clear the native value-change listener when null and reinstall the same
remembered listener when non-null again. `onViewCreated` SHALL be an at-most-once creation hook,
never replayed on recomposition.

#### Scenario: selection and text clear on null

- **WHEN** the wrapper recomposes `selectedValue/rightText/description/language = A -> null`
- **THEN** the stored selection is null, the text views are hidden, and `getCurrentLanguage()` is
null on the same `Buttons` instance

#### Scenario: programmatic clearing emits no callback

- **WHEN** the wrapper recomposes `selectedValue` from a value to null
- **THEN** no `onValueChange` callback is invoked

#### Scenario: optional callback is physically cleared and reinstalled

- **WHEN** the wrapper recomposes `onValueChange = A -> null -> A`
- **THEN** the native listener is cleared on null, reinstalled on the same View for the latest
callback, and only the latest callback receives the next event

# Unverified: buttons-compose-wrapper-null-clears-controlled-props-and-callback


## Unverified

### Unverified: buttons-public-java-api

Affects Requirement `Public Java API` and `Null theme/language rejected`, `resetLanguage clears the active language`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: buttons-all-buttons-render-secondary-selectedvalue-is-data-only

Affects Requirement `All buttons render SECONDARY; selectedValue is data only` and `Selection does not promote a button to PRIMARY`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: buttons-user-tap-fires-onvaluechangelistener-exactly-once

Affects Requirement `User tap fires OnValueChangeListener exactly once` and `Tapping each button fires the listener with its value`, `A disabled group does not fire the callback`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: buttons-buttonconfig-data-model

Affects Requirement `ButtonConfig data model` and `Two-arg config defaults to SECONDARY`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: buttons-no-ondraw-child-buttons-render-everything

Affects Requirement `No onDraw; child Buttons render everything` and `Rebuilding with the same count reuses views`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: buttons-dimensions

Affects Requirement `Dimensions` and `Each button child carries a 10px left margin`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: buttons-builder-api

Affects Requirement `Builder API` and `Builder assembles a configured Buttons`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: buttons-compose-wrapper-null-clears-controlled-props-and-callback

Affects Requirement `Compose wrapper null-clears controlled props and callback` and `selection and text clear on null`, `programmatic clearing emits no callback`, `optional callback is physically cleared and reinstalled`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.
