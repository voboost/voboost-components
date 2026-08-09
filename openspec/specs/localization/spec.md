## Purpose
Specify the shared `Language` enum, the `ILocalizable` propagation contract, the
per-call `Map`-based localization model, and the `I18nUtils` helper.

## Requirements
### Requirement: Language enum fixed to EN and RU

The library SHALL expose a single `Language` enum (`i18n/Language.java`) with
exactly two values: `EN("en")` and `RU("ru")`. The string code SHALL round-trip
via `getCode()`. `fromCode` SHALL parse case-insensitively and default to `EN`.

#### Scenario: Language enum value count

- **WHEN** `Language.values()` is examined
- **THEN** it contains exactly two entries: EN, RU
- **AND** their `getCode()` strings are `"en"` and `"ru"`

#### Scenario: Case-insensitive parse with EN fallback

- **WHEN** `Language.fromCode(s)` is called
- **THEN** matching is case-insensitive (`"EN"`, `"Ru"`, `"en"` all resolve), and
  any null/empty/unknown value returns `EN`

# Gate: ./gradlew testUnit --tests "*LanguageTest*"

### Requirement: ILocalizable propagation contract

Localizable components SHALL implement `ILocalizable` (`i18n/ILocalizable.java`)
with three methods: `setLanguage(Language)` (store and apply), `getCurrentLanguage()`
(returns the set language, or null if unset), and `propagateLanguage(Language)`.
`setLanguage(null)` SHALL throw `IllegalArgumentException` for all components
except where the interface's implementer overrides that behavior. Propagation
mirrors the theme pattern: a container snapshots immediately owned localizable children and calls
each setter exactly once. Ownership is component-defined: Panel and Section use immediate physical
children, while Screen uses logical Tabs and Panels. Child setters own deeper propagation; plain
wrappers stop Panel/Section traversal.

#### Scenario: Container propagates to all ILocalizable children

- **WHEN** a container component receives `setLanguage(language)`
- **THEN** it stores the language and calls `setLanguage(language)` exactly once on every
  immediately owned `ILocalizable` child according to that container's ownership model; a newly
  owned child receives current language once

#### Scenario: Null language is rejected by implementers

- **WHEN** `setLanguage(null)` is called on Section, Panel, Button, Text (and
  similar) 
- **THEN** the implementer throws `IllegalArgumentException` ("Language cannot be
  null")

#### Scenario: getCurrentLanguage returns null before setLanguage

- **WHEN** `getCurrentLanguage()` is called on a component before `setLanguage`
- **THEN** it returns null (the backing field defaults to null)

# Gate: ./gradlew testUnit --tests "*LanguageTest*" "*ILocalizableTest*"

### Requirement: Per-call Map localization, no shared bundle

Component text SHALL be localized from a `Map<String,String>` (language code -> text) or
`Map<Language,String>` passed by the caller. Every component setter and option/data-model
constructor that accepts a mutable localized map SHALL defensively copy it while preserving caller
iteration order; later source-map mutation SHALL NOT alter rendering or exposed model labels.
There SHALL be no shared string table, resource bundle, or `.properties` lookup. Resolution is
exact requested language, then first non-null value in stable iteration order, then explicit
empty/default. Exact empty string remains exact. Internal IDs/values SHALL NOT be displayed by
Text, Section, SectionPopup, Hint, TabItem, or SelectOption. Existing separately tested product
contracts outside this plan may retain their own identifier fallback.

#### Scenario: Setter snapshots its mutable input

- **WHEN** a mutable localized map is passed to a component setter and the caller later mutates it
- **THEN** the component continues to render the captured values until the setter is called again

#### Scenario: Option model preserves fallback order

- **WHEN** a RadioButton or SelectOption is constructed from an insertion-ordered label map
- **THEN** missing-language fallback follows that captured insertion order
- **AND** mutating the source map or a map returned from an accessor cannot alter the captured labels

#### Scenario: Null entries do not stop fallback

- **WHEN** the exact language is absent or null and the first captured fallback value is null
- **THEN** resolution continues to the first non-null value in stable iteration order
- **AND** uses the component's explicit empty/default value only when every captured value is null

#### Scenario: Label resolved for the active language

- **WHEN** a component renders text and the active language has an entry in the passed map
- **THEN** it renders that entry

#### Scenario: Fallback when the active language is absent

- **WHEN** a component renders text and the passed map has no entry for the active language
- **THEN** it renders the first non-null value in stable iteration order, never stale prior text

#### Scenario: I18nUtils.getLocalizedString resolves with a default

- **WHEN** `I18nUtils.getLocalizedString(map, language, defaultValue)` is called
- **THEN** it returns the exact value, first non-null stable fallback, or `defaultValue`
- **AND** null/empty map or null language returns `defaultValue`

# Gate: ./gradlew testUnit --tests "*LanguageTest*" "*I18nUtilsTest*"

### Requirement: I18nUtils is a non-instantiable utility

`I18nUtils` SHALL be a `final` class with a private constructor that throws
`AssertionError`, exposing only static helpers. It SHALL NOT hold any state.

#### Scenario: Attempt to instantiate I18nUtils

- **WHEN** reflection or a subclass tries to instantiate `I18nUtils`
- **THEN** the private constructor throws `AssertionError`

# Gate: ./gradlew testUnit --tests "*I18nUtilsTest*"
