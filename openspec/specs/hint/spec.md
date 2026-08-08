## Purpose
A muted-text block that extends `View` and renders wrapped, word-broken text itself in
`onDraw` using `Canvas`/`Paint` (no XML layout, no separate primitive). Used inside `Section`
for inline hints. Implements `IThemable` and `ILocalizable` as a leaf and uniquely tolerates
a null theme. There is no Compose wrapper (`Hint.kt`).

## Requirements
### Requirement: Public Java API

`Hint` (`hint/Hint.java`) SHALL extend `View` and expose the constructors `(Context)`,
`(Context, AttributeSet)`, `(Context, AttributeSet, int)`, the localized setter
`setText(Map<String,String>)` (keys are language code strings like `"en"`, `"ru"` — NOT
`Map<Language,String>`), `setTheme(Theme)`/`propagateTheme(Theme)` (the latter delegates to
`setTheme`), and `setLanguage(Language)`/`getCurrentLanguage()`/`propagateLanguage(Language)`
(the latter delegates to `setLanguage`; null language throws `IllegalArgumentException`).
`HintTheme` SHALL be a package-private
(`final class HintTheme`) constants holder that only `Hint` accesses directly.

#### Scenario: setText takes string keys

- **WHEN** `hint.setText(Map.of("en", "...", "ru", "..."))` is called
- **THEN** the keys are matched against `Language.getCode()` (e.g. `"en"`), not against
  `Language` enum values

# Gate: ./gradlew testUnit --tests "*HintTest*"

### Requirement: Null theme tolerated (Hint is the exception)

`Hint.setTheme(null)` SHALL NOT throw; it SHALL resolve to the light/default muted color via
`HintTheme.getTextColor(null)`. This is the documented exception to the `theming` contract
(other components throw on null).

#### Scenario: Null theme resolves to light default

- **WHEN** `Hint.setTheme(null)` is called
- **THEN** no exception is thrown and the text color resolves to `#801a1e28`

# Gate: ./gradlew testUnit --tests "*HintTest*"

### Requirement: Text color by brightness only

The text color SHALL be muted (50% alpha of primary text) and depend only on whether the
theme is dark or light: dark themes (`FREE_DARK`, `DREAMER_DARK`) use `#80ffffff`; light
themes (`FREE_LIGHT`, `DREAMER_LIGHT`) and null use `#801a1e28`.

#### Scenario: Color picks by dark/light, not by family

- **WHEN** `setTheme` is called with any of the four themes
- **THEN** the text color depends only on the `-dark`/`-light` suffix, not on the Free vs
  Dreamer family

# Gate: ./gradlew testUnit --tests "*HintTest*"

### Requirement: Word-aware line wrapping in onDraw/onMeasure

`onMeasure` SHALL build one word-aware cached line list with `Paint.breakText`, preserving explicit
newline boundaries, empty lines, and the trailing final line. Empty text yields height `0`;
otherwise height SHALL equal `PADDING_TOP_PX + wrappedLines.size * lineHeight +
PADDING_BOTTOM_PX`, with `lineHeight = TEXT_SIZE_PX * 1.3f`. `onDraw` SHALL consume that exact
cached list. Its first baseline SHALL be `PADDING_TOP_PX + TEXT_SIZE_PX`, matching measurement's
fixed vertical padding.

#### Scenario: Empty map collapses the hint

- **WHEN** `setText` is called with an empty or null map
- **THEN** `displayText` becomes `""` and the measured height is `0`

# Gate: ./gradlew testUnit --tests "*HintTest*"

### Requirement: Dimensions and no Compose wrapper

All sizes SHALL be pixel constants in `HintTheme`: `TEXT_SIZE_PX = 24`, `PADDING_TOP_PX = 8`,
`PADDING_BOTTOM_PX = 8`, line height `31.2` (`TEXT_SIZE_PX * 1.3f`). Per `component-contract`,
`Hint` SHALL NOT provide a Kotlin `@Composable` wrapper; it is used directly from Compose via
`AndroidView` if needed.

#### Scenario: Text size matches sibling descriptions

- **WHEN** `HintTheme.TEXT_SIZE_PX` is inspected
- **THEN** it is `24px`, matching the description style used by Checkbox and Radio

# Gate: ./gradlew testUnit --tests "*HintTest*"

### Requirement: Localization resolution with fallback

`resolveText` SHALL look up `currentLanguage.getCode()` in the map, fall back to the first
non-null value in captured iteration order when the key is missing or language is unset, and
resolve to `""` when the map is empty/null or all values are null. Exact empty string remains
exact. `setText` SHALL take a defensive snapshot and null SHALL clear map, text, lines, and height.
After resolving, `setText`/`setLanguage` SHALL load
`Font.getRegular(...)` as the typeface and call `invalidate()` + `requestLayout()`.

#### Scenario: Missing language key falls back to first entry

- **WHEN** `setLanguage` resolves a code that is absent from the text map
- **THEN** the first non-null captured entry is rendered, not English by default
- **WHEN** `setText` is called with an empty or null map
- **THEN** the resolved text is `""`, the typeface is reloaded, and `invalidate()`/`requestLayout()` run

# Gate: ./gradlew testUnit --tests "*HintTest*"
