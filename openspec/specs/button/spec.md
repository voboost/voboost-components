## Purpose
Pill-shaped action button. The public `Button` (a `LinearLayout`) owns layout and state and
delegates Canvas rendering and touch to the package-private `ButtonPrimitive`. Follows
`component-contract` (Java core + Kotlin Compose wrapper, self-contained, pixels) and
implements `IThemable`/`ILocalizable` as a leaf that forwards to its primitive.

## Requirements

### Requirement: Native input ownership

The public Button SHALL own its click listener and deliver the public Button as
the callback view through standard View listener and clickable semantics. Only its primitive child is a tap target; title and
description areas SHALL not synthesize clicks. Cancelled and disabled gestures
SHALL not invoke the listener.

#### Scenario: Primitive tap invokes the public listener

- **WHEN** the primitive child receives a completed enabled tap
- **THEN** the listener is invoked once with the public Button

# Unverified: button-native-input-ownership


### Requirement: Public Java API

`Button` (`button/Button.java`) SHALL expose `setText(String)`/`getText()`,
`setBoldText(boolean)`, `setStyle(ButtonStyle)`/`getStyle()`,
`setTheme(Theme)`/`getCurrentTheme()` and `setLanguage(Language)`/`getCurrentLanguage()`
(both throwing on null), optional localized labels `setTitle(Map)`/`setDescriptionAbove(Map)`/
`setDescription(Map)`, layout `padding(int,int,int,int)`, `resetPadding()` (clears the per-side
overrides so each side falls back to its default), `setMargin(int,int,int,int)` with
the four getters and `isMarginSet()`, `setEnabled(boolean)`/`isEnabled()`,
`resetLanguage()` (clears the active language so localized text falls back to the default "en"
code), and `setOnClickListener(android.view.View.OnClickListener)` (it reuses the platform
listener, no custom interface). It implements the `theming`/`localization` leaf-delegates-to-primitive
pattern. `resetPadding()` and `resetLanguage()` SHALL be idempotent, main-thread, and backward
compatible.

#### Scenario: Null theme/language rejected

- **WHEN** `setTheme(null)` or `setLanguage(null)` is called
- **THEN** `Button` throws `IllegalArgumentException`

#### Scenario: resetLanguage clears the active language

- **WHEN** `setLanguage(Language.RU)` then `resetLanguage()` is called
- **THEN** `getCurrentLanguage()` is null and localized text resolves to the "en" code

#### Scenario: resetPadding restores the default fallback

- **WHEN** `padding(...)` then `resetPadding()` is called
- **THEN** each per-side override is cleared so the default horizontal padding is used

# Unverified: button-public-java-api


### Requirement: ButtonStyle and theme colors

`ButtonStyle` SHALL expose exactly `PRIMARY` (accent-colored blue/brown with white text)
and `SECONDARY` (neutral background with theme-dependent text). The per-theme background
colors SHALL live in `ButtonTheme` (e.g. Free primary `#4099f3`, Dreamer primary `#9c8069`).
States SHALL be Normal, Pressed (instant color change on touch), and Disabled (25% alpha
background).

#### Scenario: Style switches the color scheme

- **WHEN** `setStyle(ButtonStyle.PRIMARY)` vs `setStyle(ButtonStyle.SECONDARY)` is applied
- **THEN** the primitive paints the accent-colored primary background vs the neutral
  secondary background for the active theme

# Unverified: button-buttonstyle-and-theme-colors


### Requirement: ButtonPrimitive rendering and hardware layer

`ButtonPrimitive` SHALL render the pill in `onDraw` (rounded rect + centered text) and per
`rendering` SHALL call `setLayerType(LAYER_TYPE_HARDWARE, null)` in its init. Width SHALL be
computed in `onMeasure` from text + horizontal padding; there SHALL be no minimum width.

#### Scenario: Width follows text length

- **WHEN** two Buttons with different text lengths are measured
- **THEN** their measured widths differ by the text-width delta; neither is clamped to a
  minimum

# Unverified: button-buttonprimitive-rendering-and-hardware-layer


### Requirement: Dimensions

All sizes SHALL be pixel constants in `ButtonDimensions`: height `70px`, corner radius
`35px` (pill), text size `28px`, default horizontal padding `38px`. The default horizontal
padding SHALL be overridable via `padding(int,int,int,int)` and the Builder `.padding(...)`.

#### Scenario: Default horizontal padding is 38px

- **WHEN** a Button is created without an explicit padding override
- **THEN** its horizontal padding is `38px` on each side

# Unverified: button-dimensions


### Requirement: Builder API

`Button` SHALL provide a fluent builder entered via
`static Button.Builder create(Context, Theme, Language, String text, ButtonStyle style)`
whose chainable methods cover optional labels (`title`, `descriptionAbove`, `description`),
margins (`margin(...)` and the per-side variants), `padding(int,int,int,int)`, `boldText(boolean)`,
and `onClick(View.OnClickListener)`; `build()` SHALL return a configured `Button`.

#### Scenario: Builder assembles a configured Button

- **WHEN** `Button.create(ctx, theme, lang, "OK", PRIMARY).boldText(true).onClick(l).build()` runs
- **THEN** the returned `Button` has bold text, the click listener wired, and reports the supplied
theme/language

# Unverified: button-builder-api


### Requirement: Compose wrapper null-clears controlled props

The `Button` Compose wrapper SHALL treat nullable props (`title`, `descriptionAbove`, `description`,
`language`, and the four per-side padding overrides) as controlled values per `component-contract`.
`title`, `descriptionAbove`, and `description` SHALL always drive their respective setters including
`null` (which hides each text view). `language` SHALL drive `setLanguage` when non-null and
`resetLanguage()` when null (localized text falls back to the default "en" code). When every padding
override is null the wrapper SHALL call `resetPadding()` so each side falls back to its default
(`PADDING_HORIZONTAL_PX` horizontal, 0 vertical); when any override is non-null all four SHALL be
written, defaulting the unset sides to 0 (matching the Builder). `boldText` (boolean, default
`false`) SHALL be applied unconditionally via `setBoldText`. `onViewCreated` SHALL be an
at-most-once creation hook, never replayed on recomposition.

#### Scenario: description clears on null

- **WHEN** the wrapper recomposes `description = A -> null`
- **THEN** the description text view is hidden on the same `Button` instance

#### Scenario: language resets on null

- **WHEN** the wrapper recomposes `language = Language.RU -> null`
- **THEN** `getCurrentLanguage()` is null and localized text resolves to the "en" code

#### Scenario: all-null padding restores the default

- **WHEN** the wrapper recomposes from a non-null padding override to all four null
- **THEN** the primitive padding overrides are cleared so the default horizontal padding is
restored, not zero

# Unverified: button-compose-wrapper-null-clears-controlled-props


## Unverified

### Unverified: button-native-input-ownership

Affects Requirement `Native input ownership` and `Primitive tap invokes the public listener`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: button-public-java-api

Affects Requirement `Public Java API` and `Null theme/language rejected`, `resetLanguage clears the active language`, `resetPadding restores the default fallback`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: button-buttonstyle-and-theme-colors

Affects Requirement `ButtonStyle and theme colors` and `Style switches the color scheme`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: button-buttonprimitive-rendering-and-hardware-layer

Affects Requirement `ButtonPrimitive rendering and hardware layer` and `Width follows text length`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: button-dimensions

Affects Requirement `Dimensions` and `Default horizontal padding is 38px`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: button-builder-api

Affects Requirement `Builder API` and `Builder assembles a configured Button`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: button-compose-wrapper-null-clears-controlled-props

Affects Requirement `Compose wrapper null-clears controlled props` and `description clears on null`, `language resets on null`, `all-null padding restores the default`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.
