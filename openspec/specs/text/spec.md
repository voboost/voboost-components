## Purpose
A themed text label that extends the platform `TextView` (it does NOT do custom Canvas
drawing) and applies size/weight/color from a `TextRole` x `Theme` matrix. Follows
`component-contract` (Java core + Kotlin Compose wrapper with a `TextData` model,
self-contained, pixels) and implements `IThemable` and `ILocalizable` as a leaf.

## Requirements

### Requirement: Public Java API

`Text` (`text/Text.java`) SHALL extend `android.widget.TextView` and expose its OWN
`setText(Map<Language,String>)` localized setter (in addition to the inherited
`setText(String)`), `getText()`, `setTheme(Theme)`/`getTheme()` (throwing on null),
`setRole(TextRole)`/`getRole()` (throwing on null), and the localization setters
`setLanguage(Language)`/`getLanguage()`/`getCurrentLanguage()` (throwing on null).
`propagateTheme`/`propagateLanguage` SHALL be leaf no-ops (Text has no children).

#### Scenario: Null theme or role rejected

- **WHEN** `setTheme(null)` or `setRole(null)` is called
- **THEN** `Text` throws `IllegalArgumentException`

# Unverified: text-public-java-api


### Requirement: TextRole determines size, weight, and color

`TextRole` SHALL expose exactly `CONTROL` (24px, weight 500 medium, for UI controls) and
`TITLE` (32px, weight 600 semi-bold, for section headers). Weight >= 600 SHALL select a bold
typeface via `Font.getBold(context, text)`; otherwise `Font.getRegular(context)`. Role SHALL
determine both appearance (size + weight) and color, with colors per role x theme defined in
`TextTheme`.

#### Scenario: TITLE is larger and bolder than CONTROL

- **WHEN** a Text is set to `TextRole.TITLE` vs `TextRole.CONTROL`
- **THEN** TITLE uses the 32px size and a bold typeface, CONTROL uses 24px and a regular
  typeface

# Unverified: text-textrole-determines-size-weight-and-color


### Requirement: TextData validates its arguments

The Kotlin `TextData(value, label)` SHALL validate in an `init` block and throw
`IllegalArgumentException` if `value` is blank/empty or if `label` is empty. It SHALL retain an
immutable iteration-ordered snapshot. `getText(language)` SHALL resolve exact language, then the first
non-null captured value, then `""`; it SHALL NOT render `value` as fallback.

#### Scenario: Blank value rejected

- **WHEN** `TextData("", mapOf(...))` or `TextData("   ", mapOf(...))` is constructed
- **THEN** construction throws `IllegalArgumentException`

#### Scenario: Java null label value rejected

- **WHEN** a Java caller constructs TextData with a label map containing a null value
- **THEN** construction throws `IllegalArgumentException` instead of exposing null as Kotlin text

# Unverified: text-textdata-validates-its-arguments


### Requirement: Localized and plain modes are explicit and non-stale

`setText(Map<Language,String>)` SHALL snapshot its input and always assign exact language, first
non-null stable fallback, or `""`. Null/empty input SHALL clear rendered text. Inherited plain
`setText(CharSequence)` SHALL exit localized mode; later language changes SHALL leave that plain
text unchanged until the localized setter is called again. An exact empty string SHALL remain exact.

#### Scenario: Missing language and null input never retain stale text

- **WHEN** a fresh Text requests EN from a RU-only map, or an exact EN result is followed by a map
  without EN
- **THEN** the current first non-null captured value is assigned
- **WHEN** null or an empty localized map follows any prior content
- **THEN** rendered text becomes `""`

# Unverified: text-localized-and-plain-modes-are-explicit-and-non-stale


### Requirement: Native rendering, no custom Canvas

`Text` SHALL rely on the platform `TextView` for measuring and drawing; it SHALL NOT
override `onDraw` or otherwise use a custom `Canvas`. This avoids the custom-Canvas text
clipping bugs and is the documented exception in `rendering` (pure-text components MAY
extend `TextView`).

#### Scenario: No custom Canvas drawing

- **WHEN** `Text.java` source is inspected
- **THEN** it does not override `onDraw` or allocate a `Canvas`/`Paint` for text rendering

# Unverified: text-native-rendering-no-custom-canvas


### Requirement: Compose wrapper

The Kotlin file `Text.compose.kt` SHALL expose two `@Composable` overloads: one taking a plain
`String` and one taking a `TextData`, both with required `theme` and an optional
`role` (defaulting to `TextRole.CONTROL`), wiring their parameters into the Java core's
setters inside an `AndroidView`. The wrapper SHALL NOT contain rendering logic.

#### Scenario: Two Compose overloads wire into the Java core

- **WHEN** `Text(text = "...", theme = theme)` is composed
- **THEN** the `String` overload wires the value, theme, and default role (`CONTROL`) into the
  Java `Text` inside an `AndroidView`
- **WHEN** `Text(text = textData, language = language, theme = theme, role = TITLE)` is composed
- **THEN** the `TextData` overload resolves the localized text and applies the `TITLE` role, and
  neither overload performs rendering itself

# Unverified: text-compose-wrapper


## Unverified

### Unverified: text-public-java-api

Affects Requirement `Public Java API` and `Null theme or role rejected`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: text-textrole-determines-size-weight-and-color

Affects Requirement `TextRole determines size, weight, and color` and `TITLE is larger and bolder than CONTROL`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: text-textdata-validates-its-arguments

Affects Requirement `TextData validates its arguments` and `Blank value rejected`, `Java null label value rejected`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: text-localized-and-plain-modes-are-explicit-and-non-stale

Affects Requirement `Localized and plain modes are explicit and non-stale` and `Missing language and null input never retain stale text`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: text-native-rendering-no-custom-canvas

Affects Requirement `Native rendering, no custom Canvas` and `No custom Canvas drawing`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: text-compose-wrapper

Affects Requirement `Compose wrapper` and `Two Compose overloads wire into the Java core`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.
