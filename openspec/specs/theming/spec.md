## Purpose
Specify the shared `Theme` enum, the `IThemable` propagation contract, and the
container-vs-leaf propagation pattern used by every theme-aware component.

## Requirements

### Requirement: Theme enum fixed to four vehicle variants

The library SHALL expose a single `Theme` enum (`theme/Theme.java`) with exactly
four values: `FREE_LIGHT("free-light")`, `FREE_DARK("free-dark")`,
`DREAMER_LIGHT("dreamer-light")`, `DREAMER_DARK("dreamer-dark")`. The string value
SHALL round-trip via `getValue()`. No other theme value SHALL exist; components
key their color schemes off this enum.

#### Scenario: Theme enum value count

- **WHEN** `Theme.values()` is examined
- **THEN** it contains exactly four entries: FREE_LIGHT, FREE_DARK, DREAMER_LIGHT,
  DREAMER_DARK
- **AND** their `getValue()` strings are the lowercase dashed forms above

#### Scenario: Case-insensitive parse with FREE_DARK fallback

- **WHEN** `Theme.fromValue(s)` is called with a string
- **THEN** matching is case-insensitive, and any null/empty/unknown value returns
  `FREE_DARK`

#### Scenario: Strict validation is case-sensitive

- **WHEN** `Theme.isValidThemeValue(s)` is called
- **THEN** it returns true only for an exact (case-sensitive) match against one of
  the four canonical string values

# Unverified: theming-theme-enum-fixed-to-four-vehicle-variants


### Requirement: IThemable propagation contract

Theme-aware components SHALL implement `IThemable` (`theme/IThemable.java`) with
three methods: `setTheme(Theme)` (store the theme and apply it to self),
`getCurrentTheme()` (return the currently set theme, or null if none has been
set), and `propagateTheme(Theme)` (push the theme to children).
`setTheme(null)` SHALL throw `IllegalArgumentException` for all components except
`Hint` (which tolerates null and resolves it to the light/default color).
Consumers apply a theme by calling `setTheme`; the component is responsible for
cascading it. A container snapshots its immediately owned themable children and
calls each child's setter exactly once. Ownership is component-defined: Panel and
Section use immediate physical children, while Screen uses logical Tabs, Panels,
and its live Toast. The child setter owns deeper propagation; parents do not also
call `propagateTheme`, and plain wrappers stop Panel/Section traversal.

Late-attach respects explicit child state: when a parent that already has a theme
gains a new child (Panel/Section override `onViewAdded`), it applies its own
current theme to that child ONLY when the child reports `getCurrentTheme() == null`
— i.e. the child has no explicit theme yet. A child that was already configured
with an explicit theme (e.g. one built via a typed adder or a builder) keeps that
theme and is not overwritten. By contrast, an explicit `setTheme(theme)` on the
parent propagates unconditionally to all currently owned children via
`propagateTheme`, regardless of whether each child already had a theme.

#### Scenario: Container propagates to all IThemable children

- **WHEN** a container component (Screen, Panel, Section, Tabs) receives
  `setTheme(theme)`
- **THEN** it stores the theme and calls `setTheme(theme)` exactly once on every
  immediately owned `IThemable` child according to that container's ownership
  model, overwriting any prior child theme

#### Scenario: Late-attached child inherits state only when it has none

- **WHEN** a themed Panel or Section gains a new `IThemable` child after its own
  `setTheme` has run
- **THEN** the parent applies its current theme to that child only if
  `child.getCurrentTheme()` is null; a child with an explicit theme keeps it

#### Scenario: Leaf renders itself

- **WHEN** a leaf component that owns its own canvas (Text, Toast) receives
  `setTheme(theme)`
- **THEN** it applies the colors to its own paint and its `propagateTheme` is a
  no-op (no children)

#### Scenario: Leaf delegates to a child primitive

- **WHEN** a leaf component that wraps a package-private primitive (Button ->
  ButtonPrimitive, Checkbox -> CheckboxPrimitive, Radio -> RadioPrimitive, Select
  -> SelectPrimitive) receives `setTheme(theme)`
- **THEN** it applies container-level colors to its own text views and its
  `propagateTheme` forwards `primitive.setTheme(theme)` to the primitive, which
  owns the canvas colors

#### Scenario: Hint tolerates a null theme

- **WHEN** `Hint.setTheme(null)` is called
- **THEN** it does not throw; `HintTheme.getTextColor(null)` resolves to the
  light/default muted color (`#801a1e28`)

# Unverified: theming-ithemable-propagation-contract


## Unverified

### Unverified: theming-theme-enum-fixed-to-four-vehicle-variants

Affects Requirement `Theme enum fixed to four vehicle variants` and `Theme enum value count`, `Case-insensitive parse with FREE_DARK fallback`, `Strict validation is case-sensitive`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: theming-ithemable-propagation-contract

Affects Requirement `IThemable propagation contract` and `Container propagates to all IThemable children`, `Late-attached child inherits state only when it has none`, `Leaf renders itself`, `Leaf delegates to a child primitive`, `Hint tolerates a null theme`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.
