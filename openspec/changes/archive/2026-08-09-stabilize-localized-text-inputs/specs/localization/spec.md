## MODIFIED Requirements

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
