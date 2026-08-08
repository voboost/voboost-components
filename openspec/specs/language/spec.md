## Purpose
The shared `Language` enum, the `ILocalizable` interface, and the `I18nUtils` helper that
every localizable component uses. This spec captures the component-level facts (enum
values, parsing, interface shape, utility behavior); the full propagation contract and the
per-call `Map` localization model are specified in `localization` and are not repeated here.

## Requirements
### Requirement: Language enum fixed to EN and RU

The library SHALL expose a single `Language` enum (`i18n/Language.java`) with exactly two
values: `EN("en")` and `RU("ru")`. The string code SHALL round-trip via `getCode()`.

#### Scenario: Language enum value count

- **WHEN** `Language.values()` is examined
- **THEN** it contains exactly two entries: EN, RU
- **AND** their `getCode()` strings are `"en"` and `"ru"`

# Gate: ./gradlew testUnit --tests "*LanguageTest*"

### Requirement: Case-insensitive fromCode with EN fallback

`Language.fromCode(String)` SHALL parse case-insensitively (matching via
`equalsIgnoreCase`, so `"en"`, `"EN"`, `"En"` all resolve) and return `EN` for any null,
empty, or unknown value.

#### Scenario: Unknown code falls back

- **WHEN** `Language.fromCode("fr")` or `Language.fromCode(null)` is called
- **THEN** it returns `Language.EN`

# Gate: ./gradlew testUnit --tests "*LanguageTest*"

### Requirement: ILocalizable interface shape

Localizable components SHALL implement `ILocalizable` (`i18n/ILocalizable.java`) with three
methods: `setLanguage(Language)` (store and apply), `getCurrentLanguage()` (returns the set
language, or null if unset), and `propagateLanguage(Language)`. The propagation behavior —
containers call each immediate child's setter once and let that setter own depth, while leaf
components no-op or forward to a primitive; `setLanguage(null)`
throws (except where overridden) — is specified in the `localization` contract and is not
repeated here.

#### Scenario: Interface declares exactly three methods

- **WHEN** `ILocalizable.class` is inspected
- **THEN** it declares `void setLanguage(Language)`, `Language getCurrentLanguage()`, and
  `void propagateLanguage(Language)` and nothing else

#### Scenario: getCurrentLanguage is null before setLanguage

- **WHEN** `getCurrentLanguage()` is called on a freshly-constructed component
- **THEN** it returns null (the backing field defaults to null)

# Gate: ./gradlew testUnit --tests "*ILocalizableTest*"

### Requirement: I18nUtils resolves a localized string with a default

`I18nUtils.getLocalizedString(Map<String,String>, Language, String defaultValue)` SHALL
return the exact non-null language value, otherwise the first non-null value in stable iteration
order, otherwise `defaultValue`. An exact empty string SHALL remain exact. Null/empty map or null
language SHALL return `defaultValue`. The full per-call Map model is specified in `localization`.

#### Scenario: Missing code uses stable fallback

- **WHEN** `I18nUtils.getLocalizedString(map, Language.RU, "fallback")` is called and the
  map has no `"ru"` entry
- **THEN** it returns the first non-null map value in iteration order
- **WHEN** the map or language is null
- **THEN** it returns the default value without throwing

# Gate: ./gradlew testUnit --tests "*I18nUtilsTest*"

### Requirement: I18nUtils is a non-instantiable utility

`I18nUtils` SHALL be a `final` class with a private constructor that throws
`AssertionError`; it SHALL expose only static helpers and hold no state.

#### Scenario: Attempt to instantiate I18nUtils

- **WHEN** reflection or a subclass tries to instantiate `I18nUtils`
- **THEN** the private constructor throws `AssertionError`

# Gate: ./gradlew testUnit --tests "*I18nUtilsTest*"
