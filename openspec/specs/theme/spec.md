## Purpose
The shared `Theme` enum and the `IThemable` interface that every theme-aware component
implements. This spec captures the component-level facts (enum values, parsing, instance
helpers, interface shape); the full propagation contract is specified in `theming` and is
not repeated here.

## Requirements

### Requirement: Theme enum fixed to four vehicle variants

The library SHALL expose a single `Theme` enum (`theme/Theme.java`) with exactly four
values: `FREE_LIGHT("free-light")`, `FREE_DARK("free-dark")`,
`DREAMER_LIGHT("dreamer-light")`, `DREAMER_DARK("dreamer-dark")`. The string value SHALL
round-trip via `getValue()`. No other theme value SHALL exist; components key their color
schemes off this enum.

#### Scenario: Theme enum value count

- **WHEN** `Theme.values()` is examined
- **THEN** it contains exactly four entries: FREE_LIGHT, FREE_DARK, DREAMER_LIGHT,
  DREAMER_DARK
- **AND** their `getValue()` strings are the lowercase dashed forms above

# Unverified: theme-theme-enum-fixed-to-four-vehicle-variants


### Requirement: Case-insensitive parse with FREE_DARK fallback

`Theme.fromValue(String)` SHALL parse case-insensitively (`"free-light"`, `"FREE-LIGHT"`,
`"Free-Light"` all resolve to `FREE_LIGHT`) and return `FREE_DARK` for any null, empty, or
unknown value.

#### Scenario: Unknown value falls back

- **WHEN** `Theme.fromValue("nope")` or `Theme.fromValue(null)` is called
- **THEN** it returns `Theme.FREE_DARK`

# Unverified: theme-case-insensitive-parse-with-free-dark-fallback


### Requirement: Strict case-sensitive validation

`Theme.isValidThemeValue(String)` SHALL return true only for an exact, case-sensitive match
against one of the four canonical string values; it returns false for any other input
(including differently-cased forms).

#### Scenario: Strict validation rejects wrong case

- **WHEN** `Theme.isValidThemeValue("FREE-LIGHT")` is called
- **THEN** it returns false (only `"free-light"` matches)
- **WHEN** `Theme.isValidThemeValue("free-light")` is called
- **THEN** it returns true

# Unverified: theme-strict-case-sensitive-validation


### Requirement: Family and brightness helpers

`Theme` SHALL expose instance helpers `isLight()` (true for FREE_LIGHT, DREAMER_LIGHT),
`isDark()` (true for FREE_DARK, DREAMER_DARK), `isFree()` (true for FREE_LIGHT, FREE_DARK),
and `isDreamer()` (true for DREAMER_LIGHT, DREAMER_DARK). The enum is immutable and
thread-safe.

#### Scenario: Helpers classify a theme

- **WHEN** `Theme.DREAMER_DARK.isDark()` and `Theme.DREAMER_DARK.isDreamer()` are called
- **THEN** both return true, and `isLight()`/`isFree()` return false

# Unverified: theme-family-and-brightness-helpers


### Requirement: IThemable interface shape

Theme-aware components SHALL implement `IThemable` (`theme/IThemable.java`) with three methods:
`setTheme(Theme)` (store and apply), `getCurrentTheme()` (return the currently set theme, or
null if none has been set), and `propagateTheme(Theme)` (push to children). The propagation
behavior — containers recurse, late-attach respects an explicit child theme, leaf components
no-op or forward to a primitive, `setTheme(null)` throws except for `Hint` — is specified in
the `theming` contract and is not repeated here.

#### Scenario: Interface declares exactly the three propagation methods

- **WHEN** `IThemable.class` is inspected
- **THEN** it declares `void setTheme(Theme theme)`, `Theme getCurrentTheme()`, and
  `void propagateTheme(Theme theme)` and nothing else

# Unverified: theme-ithemable-interface-shape


## Unverified

### Unverified: theme-theme-enum-fixed-to-four-vehicle-variants

Affects Requirement `Theme enum fixed to four vehicle variants` and `Theme enum value count`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: theme-case-insensitive-parse-with-free-dark-fallback

Affects Requirement `Case-insensitive parse with FREE_DARK fallback` and `Unknown value falls back`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: theme-strict-case-sensitive-validation

Affects Requirement `Strict case-sensitive validation` and `Strict validation rejects wrong case`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: theme-family-and-brightness-helpers

Affects Requirement `Family and brightness helpers` and `Helpers classify a theme`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: theme-ithemable-interface-shape

Affects Requirement `IThemable interface shape` and `Interface declares exactly the three propagation methods`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.
