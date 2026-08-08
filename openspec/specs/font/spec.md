## Purpose
Final static utility (`Font.java`) that loads and caches the project typeface from three
co-located `.ttf` assets, selecting the bold variant by text content. Used by every
text-rendering component. No Compose wrapper (a utility, not a View).

## Requirements
### Requirement: Public Java API

`Font` (`font/Font.java`) SHALL be a `final` class exposing only static helpers
`getRegular(Context)` and `getBold(Context, String)`, plus `clearCache()`. The three `.ttf`
assets SHALL be co-located under the `font/` package: `Font.ttf` (regular),
`Font_bold_ascii.ttf`, `Font_bold_unicode.ttf`.

#### Scenario: Regular typeface loads

- **WHEN** `Font.getRegular(context)` is called
- **THEN** it returns the `Font.ttf` `Typeface`, never null

# Gate: ./gradlew testUnit --tests "*FontTest*"

### Requirement: Bold variant selected by content

`getBold(context, text)` SHALL return `Font_bold_ascii.ttf` for ASCII-only text (and for
null or empty `text`, treated the same as empty), and `Font_bold_unicode.ttf` when the text
contains any non-ASCII characters (e.g. Cyrillic).

#### Scenario: ASCII vs Unicode bold selection

- **WHEN** `Font.getBold(context, "Hello")` is called
- **THEN** the returned typeface is `Font_bold_ascii.ttf`
- **WHEN** `Font.getBold(context, "Привет")` is called
- **THEN** the returned typeface is `Font_bold_unicode.ttf`
- **WHEN** `Font.getBold(context, null)` is called
- **THEN** the returned typeface is `Font_bold_ascii.ttf`

# Gate: ./gradlew testUnit --tests "*FontTest*"

### Requirement: Narrowed bold-unicode glyph contract (Latin and Cyrillic only)

The bold-unicode typeface (`Font_bold_unicode.ttf`, Inter Medium) SHALL guarantee glyphs only
for Latin and Cyrillic scripts. Non-ASCII characters outside that range (e.g. CJK, Arabic,
emoji) are NOT guaranteed to render with the project font and may fall back to the system font
or render as missing-glyph boxes on-device. This is the documented, intentional coverage of the
shipped bold-unicode asset, not a fallback the library performs; `Font` never substitutes a
system typeface itself. The JavaDoc on `Font.getBold(Context, String)` SHALL state this
limitation.

#### Scenario: Glyph coverage is Latin + Cyrillic only

- **WHEN** a non-ASCII string containing characters outside Latin/Cyrillic (e.g. CJK, Arabic,
  or emoji) is rendered with the typeface returned by `Font.getBold`
- **THEN** those characters are NOT guaranteed to render with the project font; `Font.getBold`
  still returns `Font_bold_unicode.ttf` (it does not throw or substitute a system typeface), and
  the missing-glyph behavior is left to the platform renderer

# Gate: ./gradlew testUnit --tests "*FontTest*"

### Requirement: Caching

All of `getRegular`, `getBold` SHALL cache their `Typeface`
instances after first load and reuse them on subsequent calls; `clearCache()` SHALL reset
the cached regular, bold ASCII, and bold Unicode instances (used for testing).

#### Scenario: Repeated calls do not reload assets

- **WHEN** `Font.getRegular(context)` is called twice
- **THEN** the same cached `Typeface` instance is returned both times; the asset is decoded
  only on the first call

# Gate: ./gradlew testUnit --tests "*FontTest*"

### Requirement: No fallback; throws on missing font

`Font` SHALL NOT fall back to a system typeface or return null: if a font asset is missing
or cannot be decoded, `getRegular`/`getBold` SHALL throw `RuntimeException`.

#### Scenario: Missing asset throws

- **WHEN** a Font asset is absent and `Font.getRegular(context)` is invoked after
  `clearCache()`
- **THEN** it throws `RuntimeException` (it does not return null or a system fallback)

# Gate: ./gradlew testUnit --tests "*FontTest*"

### Requirement: Thread safety

All public methods of `Font` SHALL be `synchronized` (including `clearCache()`), so cache
access is safe under multi-threaded use even though automotive UI typically calls Font only
from the main thread.

#### Scenario: Concurrent access is safe

- **WHEN** `Font.getRegular`, `Font.getBold`, and `Font.clearCache` are invoked concurrently
- **THEN** no race corrupts the cache (every call returns a valid, fully-initialized
  `Typeface`)

# Gate: ./gradlew testUnit --tests "*FontTest*"
