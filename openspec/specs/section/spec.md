## Purpose
Titled `ViewGroup` container with a Canvas-drawn gradient header (top-only rounded corners)
that groups related controls (Radio, Checkbox, Button, Select, Buttons). Supports an
optional collapsible title-checkbox and an optional info `(i)` icon that opens a popup.
Follows `component-contract` and implements `IThemable`/`ILocalizable` as a container.

## Requirements

### Requirement: Public Java API

`Section` (`section/Section.java`) SHALL expose title `setTitle(Map)`/`getTitle()`/
`getTitleText()`, theme/language setters and getters (both throwing on null),
`propagateTheme`/`propagateLanguage`, inherited generic `addView`/`removeView`/
`removeAllViews` operations,
typed child-add methods `addCheckbox(Checkbox)`/
`addRadio(Radio)`/`addButton(Button)`/`addSelect(Select)`/`addButtons(Buttons)` plus
`getChildren()`, padding overrides `setPaddingTop(Integer)`/`getSectionPaddingTop()`/
`setPaddingBottom(Integer)`/`getSectionPaddingBottom()`, layout `setIncludeBottomMargin`/
`isIncludeBottomMargin`/`setCompactWidth`/`isCompactWidth`, and a test hook
`getPopupOverlayView()`. It implements the `theming` and `localization` contracts by snapshotting
immediate interface children and invoking each setter once. Plain wrappers stop traversal; late
content and the title-checkbox inherit current non-null state once without value callbacks.

#### Scenario: Typed add methods apply default spacing

- **WHEN** `addRadio(radio)` (or the other typed adders) is called
- **THEN** the child is appended with Section's default spacing. Generic ViewGroup child
  operations remain supported; `getChildren()` derives the ordered content children from
  direct children and excludes the title-checkbox service view.

# Unverified: section-public-java-api


### Requirement: Title checkbox collapses the section

`setTitleCheckbox(boolean)` and `setTitleCheckbox(boolean, OnTitleCheckedChangeListener)`
SHALL install a `Checkbox` whose label is the section title; `clearTitleCheckbox()`,
`hasTitleCheckbox()`, `isTitleChecked()`, `isCollapsed()`, and
`setOnTitleCheckedChangeListener(...)` SHALL manage its state. When the title checkbox is
unchecked, the section SHALL collapse to the title bar only (children hidden).
User toggles SHALL animate for 200 ms; the latest requested state SHALL supersede an
unfinished transition and finish at the exact corresponding measured height. A managed
child that was intentionally `GONE` SHALL remain `GONE` throughout both directions and
SHALL NOT contribute to expanded height. Detachment SHALL cancel the active animator and
invalidate its completion. Removing the service checkbox through `clearTitleCheckbox()`,
generic `removeView`, or `removeAllViews` SHALL clear its listener and internal state.
Programmatic same-state setters SHALL be idempotent and SHALL NOT restart or truncate a
matching user transition. A changed programmatic state SHALL cancel that transition and
atomically own the final visibility and height.

#### Scenario: Unchecking collapses the body

- **WHEN** a title-checkbox is installed and toggled to unchecked
- **THEN** `isCollapsed()` returns true and the child body is hidden, leaving only the
  header; the listener fires with the new checked state

#### Scenario: Rapid reversal and lifecycle cleanup preserve the latest state

- **WHEN** collapse or expand is reversed before completion, or the Section is detached
- **THEN** stale animator callbacks do not change visibility or height after the newer
  state or detach cleanup has taken ownership

#### Scenario: Intentional GONE content stays absent

- **WHEN** a managed child is `GONE` before collapse
- **THEN** it remains `GONE` during collapse and expand and contributes no expanded height

#### Scenario: Compose callback follows lifecycle

- **WHEN** `onTitleCheckedChange` changes across recomposition, becomes null, or the native
  Section is released
- **THEN** only the latest non-null callback fires and no released callback is retained

# Unverified: section-title-checkbox-collapses-the-section


### Requirement: Info popup with single or multiple blocks

`setPopupText(Map<String,String>)` (single block) and `setPopupText(List<PopupBlock>)`
(multiple titled blocks) SHALL install an `(i)` icon after the title; tapping it SHALL open
`SectionPopup` via `showPopup()`. `getPopupBlocks()`, `hasPopupText()`, `clearPopupText()`
SHALL manage the content. The static `PopupBlock` SHALL carry an `@Nullable` title map and
a non-null text map; null list elements and null block text SHALL be rejected before current popup
state changes. Section SHALL defensively snapshot title, popup maps, and block lists. Section and
SectionPopup SHALL resolve exact language, first non-null captured value, then `""`; an unset
Section language also uses the first non-null title. While a popup is visible, public Section theme,
language, title, and popup-content setters SHALL update that live popup. Clearing content SHALL
remove old visible block text and dismiss it.

#### Scenario: Compose info priority

- **WHEN** Compose `Section` receives both `infoText` and `infoBlocks`
- **THEN** it SHALL use the single `infoText` block in both factory and update paths

#### Scenario: Compose info source follows nullable updates

- **WHEN** a non-null `infoText` becomes null while `infoBlocks` remains non-null, and then
  both sources become null
- **THEN** the same native Section reveals the blocks and then clears popup content;
  `content` remains a factory callback with signature `(Section) -> Unit`

#### Scenario: Multiple info blocks render with titles

- **WHEN** `setPopupText(List.of(new PopupBlock(titleA, textA), new PopupBlock(titleB, textB)))`
  is set and the icon tapped
- **THEN** the popup shows two blocks, each with its title above its text

#### Scenario: Visible popup follows public Section setters

- **WHEN** language, title, or popup blocks change through Section while its popup is visible
- **THEN** visible content immediately uses the latest snapshots and language
- **WHEN** popup content is cleared
- **THEN** no old block text remains visible and the popup is dismissed

#### Scenario: Invalid popup blocks are rejected atomically

- **WHEN** a popup-block list contains null or a PopupBlock is constructed with null text
- **THEN** `IllegalArgumentException` is thrown and existing popup content is unchanged

# Unverified: section-info-popup-with-single-or-multiple-blocks


### Requirement: Canvas header rendering and expand animation

The header SHALL be drawn in `onDraw` as a gradient bar with top-only rounded corners and a
background fill; `BORDER_WIDTH = 0` so no border is drawn. Collapsing/expanding SHALL
animate via `ValueAnimator` over the Section's documented duration (200ms), per
`rendering`. No state SHALL persist across configuration changes.

#### Scenario: Header has top-only rounded corners

- **WHEN** the Section header is rendered
- **THEN** the gradient fill is clipped to rounded top corners and square bottom corners,
  with no border stroke

# Unverified: section-canvas-header-rendering-and-expand-animation


### Requirement: Builder API

`Section` SHALL provide a fluent builder entered via
`static Section.Builder create(Context, Theme, Language, Map<String,String> title)` whose
chainable methods cover padding (`paddingTop`/`paddingBottom`/`paddingLeft`/`paddingRight`),
title-checkbox (`titleCheckbox(boolean)` and the listener overload), and info content
(`infoText(Map)`, `infoText(List<PopupBlock>)`, `infoBlock(title, text)`); `build()` SHALL
return a configured `Section`.

#### Scenario: Builder composes a collapsible section with info

- **WHEN** `Section.create(ctx, theme, lang, title).titleCheckbox(true, listener).infoText(m).build()`
  runs
- **THEN** the returned Section has the title checkbox installed and the info popup text set

#### Scenario: Last builder info-source call wins

- **WHEN** `infoText(Map)` is followed by `infoBlock(title, text)`, or the reverse order
- **THEN** the later source replaces the earlier source; consecutive `infoBlock` calls append

# Unverified: section-builder-api


## Unverified

### Unverified: section-public-java-api

Affects Requirement `Public Java API` and `Typed add methods apply default spacing`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: section-title-checkbox-collapses-the-section

Affects Requirement `Title checkbox collapses the section` and `Unchecking collapses the body`, `Rapid reversal and lifecycle cleanup preserve the latest state`, `Intentional GONE content stays absent`, `Compose callback follows lifecycle`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: section-info-popup-with-single-or-multiple-blocks

Affects Requirement `Info popup with single or multiple blocks` and `Compose info priority`, `Compose info source follows nullable updates`, `Multiple info blocks render with titles`, `Visible popup follows public Section setters`, `Invalid popup blocks are rejected atomically`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: section-canvas-header-rendering-and-expand-animation

Affects Requirement `Canvas header rendering and expand animation` and `Header has top-only rounded corners`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: section-builder-api

Affects Requirement `Builder API` and `Builder composes a collapsible section with info`, `Last builder info-source call wins`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.
