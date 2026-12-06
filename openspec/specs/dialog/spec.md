## Purpose
Modal confirmation dialog built on top of the `Popup` overlay container and the `Button`
component for its actions. `Dialog` constructs the content layout (title, message, confirm
and cancel buttons) and hands it to `Popup`. Follows `component-contract` (Java core +
Kotlin Compose wrapper, self-contained, pixels) and integrates with `theming` via
`setTheme`.
## Requirements

### Requirement: Public Java API

`Dialog` (`dialog/Dialog.java`) SHALL expose `setTheme(Theme)`/`getCurrentTheme()` (throwing
on null), `setTitle(String)`/`getTitle()`, `setMessage(String)`/`getMessage()`,
`setConfirmButton(String, Runnable)`/`setConfirmButtonStyle(ButtonStyle)`,
`setCancelButton(String, Runnable)`/`setCancelButtonStyle(ButtonStyle)`,
`clearConfirmButton()`/`clearCancelButton()`,
`setOnDismissListener(Runnable)`, `show()`/`dismiss()`/`isShowing()`, and `rebuildContent()`.
All methods SHALL be called on the UI thread.

#### Scenario: Null theme rejected; null title/message tolerated

- **WHEN** `setTheme(null)` is called
- **THEN** `Dialog` throws `IllegalArgumentException`
- **WHEN** `setTitle(null)` or `setMessage(null)` is called
- **THEN** it is treated as empty (no title/message shown)

# Unverified: dialog-public-java-api


### Requirement: Button text validation

`setConfirmButton` and `setCancelButton` SHALL throw `IllegalArgumentException` when their
text argument is null, empty, or whitespace-only. Confirm SHALL default to `ButtonStyle.PRIMARY`
and cancel SHALL default to `ButtonStyle.SECONDARY`, overridable via the `setConfirmButtonStyle`
/`setCancelButtonStyle` setters.

#### Scenario: Whitespace button text rejected

- **WHEN** `setConfirmButton("   ", () -> {})` is called
- **THEN** `Dialog` throws `IllegalArgumentException`

# Unverified: dialog-button-text-validation


### Requirement: Setters update open content and invalidate closed content

Each content setter (title, message, theme, button styles, labels, and callbacks) SHALL
update an open Dialog immediately without dismissing or recreating its Popup. For a closed
Dialog it SHALL invalidate cached content so the next `show()` rebuilds automatically.
`clearConfirmButton()` and `clearCancelButton()` SHALL remove the view and release its
listener. Replaced button views SHALL be inert. `rebuildContent()` remains available for an
explicit rebuild.

#### Scenario: Updated title appears while open

- **WHEN** `setTitle("Step 2")` runs while the Dialog is visible
- **THEN** that same visible Popup shows "Step 2" immediately

# Unverified: dialog-setters-update-open-content-and-invalidate-closed-content


### Requirement: Uses Popup as the overlay container

`Dialog` SHALL NOT implement its own overlay/scrim/animation; it SHALL aggregate `Popup` as
its container and inject its content via `Popup.setPopupContentView(...)`. Enter/exit
animations therefore follow Popup's 300ms enter / 150ms exit timing. Tapping outside and
dismiss behavior follow the `popup` contract.

#### Scenario: Dialog delegates overlay to Popup

- **WHEN** a Dialog is shown
- **THEN** the scrim, rounded panel, and scale+fade enter animation come from the underlying
  `Popup` instance, not from Dialog

# Unverified: dialog-uses-popup-as-the-overlay-container


### Requirement: Compose wrapper manages lifecycle

The Kotlin `@Composable` `Dialog(...)` SHALL show one native Dialog when composed, update
that same open instance from current props, and tear it down immediately when leaving
composition. Stable native listeners SHALL read the latest `onConfirm`, `onCancel`, and
`onDismiss` via `rememberUpdatedState`. Recomposition from a non-null button label to null
SHALL remove that button and its listener. Disposal SHALL release callback references.
Localization is caller-owned: recomposition with translated title, message, or button
strings SHALL update those visible strings in place. `onDialogCreated:
((Dialog) -> Unit)? = null` SHALL be a creation-lifecycle callback that runs at most once per
newly created native Dialog, after its initial properties and listener adapters are installed
and before the library-owned first `show()`. It SHALL NOT replay on recomposition; replacing
the callback after creation SHALL NOT be retroactive. It is intended for tests and exceptional
imperative interop; Compose properties remain authoritative on later updates.

#### Scenario: Compose enter/exit drives show/dismiss

- **WHEN** the `Dialog` composable enters composition
- **THEN** `show()` is invoked on the underlying `Dialog`
- **WHEN** callbacks and labels change while it remains composed
- **THEN** only the current callbacks and labels are used without dismiss/recreate flicker
- **WHEN** the composable leaves composition
- **THEN** the native Dialog is dismissed immediately and callbacks are released

#### Scenario: onDialogCreated fires once before the library-owned show

- **WHEN** `onDialogCreated` is supplied and a new native Dialog is created
- **THEN** it is invoked exactly once, before the library-owned first `show()` (the dialog is
  not yet showing at callback time)
- **AND** it is not replayed on recomposition
- **AND** swapping the callback after creation is not retroactive
- **AND** disposal dismisses immediately and releases callback references

# Unverified: dialog-compose-wrapper-manages-lifecycle


### Requirement: Java Builder API

`Dialog` SHALL expose a static `create(@NonNull Context, @NonNull Theme)` returning a
`Dialog.Builder`, and a `public static final class Builder` with `title(@Nullable String)`,
`message(@Nullable String)`, `confirmButton(@NonNull String, @Nullable Runnable)`,
`cancelButton(@NonNull String, @Nullable Runnable)`,
`confirmButtonStyle(@NonNull ButtonStyle)`, `cancelButtonStyle(@NonNull ButtonStyle)`,
`onDismiss(@Nullable Runnable)`, and `build()`. Each configurator SHALL return the Builder
(`@NonNull`). Required context/theme and non-null button text/style arguments SHALL reject
null immediately.

#### Scenario: Required arguments reject null immediately

- **WHEN** `Dialog.create(null, theme)`, `Dialog.create(context, null)`,
  `builder.confirmButton(null, run)`, or `builder.confirmButtonStyle(null)` is called
- **THEN** it throws before returning a Builder / before continuing configuration

# Unverified: dialog-java-builder-api


### Requirement: Builder defaults preserve native behavior and buttons are absent until set

The Builder confirm button SHALL default to `ButtonStyle.PRIMARY` and cancel SHALL default to
`ButtonStyle.SECONDARY`, matching the existing setter defaults. A confirm or cancel button
SHALL be absent from the built Dialog until its `confirmButton`/`cancelButton` method is
called; setting only a style SHALL NOT create a button. `title` and `message` SHALL be
absent until set.

#### Scenario: Buttons absent until configured

- **WHEN** `Dialog.create(context, theme).build()` is built with no button calls
- **THEN** the Dialog has no confirm or cancel button text set

#### Scenario: Native style defaults

- **WHEN** a button is configured without an explicit style
- **THEN** confirm resolves to `PRIMARY` and cancel resolves to `SECONDARY`

# Unverified: dialog-builder-defaults-preserve-native-behavior-and-buttons-are-absent-until-set


### Requirement: Builder builds distinct Dialogs without showing

`build()` SHALL create a new configured `Dialog` for each call and SHALL NOT call `show()`.
The Builder MAY build multiple independent Dialogs and SHALL retain its configured callbacks
while it is retained. Each built Dialog owns its listener references and clears them through
its disposal/dismissal lifecycle. Existing setters and behavior for an already-open native
Dialog remain compatible with Builder-configured Dialogs.

#### Scenario: build does not show

- **WHEN** `builder.build()` is called
- **THEN** the returned `Dialog.isShowing()` is false

#### Scenario: Multiple independent builds

- **WHEN** `build()` is called twice on the same Builder
- **THEN** two distinct Dialog instances are returned and neither shares mutable button state
  with the other

# Unverified: dialog-builder-builds-distinct-dialogs-without-showing


## Unverified

### Unverified: dialog-public-java-api

Affects Requirement `Public Java API` and `Null theme rejected; null title/message tolerated`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: dialog-button-text-validation

Affects Requirement `Button text validation` and `Whitespace button text rejected`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: dialog-setters-update-open-content-and-invalidate-closed-content

Affects Requirement `Setters update open content and invalidate closed content` and `Updated title appears while open`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: dialog-uses-popup-as-the-overlay-container

Affects Requirement `Uses Popup as the overlay container` and `Dialog delegates overlay to Popup`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: dialog-compose-wrapper-manages-lifecycle

Affects Requirement `Compose wrapper manages lifecycle` and `Compose enter/exit drives show/dismiss`, `onDialogCreated fires once before the library-owned show`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: dialog-java-builder-api

Affects Requirement `Java Builder API` and `Required arguments reject null immediately`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: dialog-builder-defaults-preserve-native-behavior-and-buttons-are-absent-until-set

Affects Requirement `Builder defaults preserve native behavior and buttons are absent until set` and `Buttons absent until configured`, `Native style defaults`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: dialog-builder-builds-distinct-dialogs-without-showing

Affects Requirement `Builder builds distinct Dialogs without showing` and `build does not show`, `Multiple independent builds`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.
