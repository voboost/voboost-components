## Purpose
Reusable overlay container that subclasses `android.app.Dialog` to provide a semi-transparent
scrim, a rounded content panel, and a scale + fade enter/exit animation. `Popup` is
underlying infrastructure aggregated by `Dialog` and `Select`; it has no Compose wrapper.

## Requirements

### Requirement: Public Java API

`Popup` (`popup/Popup.java`) SHALL extend `android.app.Dialog` and expose
`setTheme(Theme)`/`getCurrentTheme()`, `setPopupContentView(View)` to inject content into
the rounded panel, `setDismissOnTouchOutside(boolean)`,
`setAnimationDuration(int)` (-1 restores the default; positive values override it),
`setOnDismissAction(Runnable)`,
`clearOnDismissAction()`, the compatibility `setOnDismissListener(Runnable)`, `show()`,
`dismissWithAnimation()`, and the test-only `getOverlayViewForTest()`.

#### Scenario: Animation duration default and override

- **WHEN** `setAnimationDuration(-1)` is called
- **THEN** the animation duration is restored to the default (300ms)
- **WHEN** `setAnimationDuration(300)` is called
- **THEN** enter runs for 300ms and exit runs for 150ms
- **WHEN** zero or a value less than -1 is supplied
- **THEN** `IllegalArgumentException` is thrown

# Unverified: popup-public-java-api


### Requirement: Asymmetric scale + fade animation

Enter and exit SHALL animate the content panel with a scale (0.8 to 1.0) and an alpha fade
over 300ms on enter and 150ms on exit. A positive custom duration applies to enter and half
of it applies to exit. Consumers SHOULD call
`dismissWithAnimation()` rather than `dismiss()` for a consistent animated exit.

#### Scenario: Enter animation scales up

- **WHEN** `show()` is called
- **THEN** the panel scales from 0.8 to 1.0 and fades in over 300ms

# Unverified: popup-asymmetric-scale-fade-animation


### Requirement: Dimensions

All sizes SHALL be pixel constants in `PopupDimensions`/`PopupTheme`: panel width `1300px`,
corner radius `20px`, padding `0px`, animation duration `300ms`, scale range `0.8 to 1.0`.

#### Scenario: Panel width is fixed

- **WHEN** a Popup is shown with arbitrary content
- **THEN** the content panel is `1300px` wide with `20px` rounded corners

# Unverified: popup-dimensions


### Requirement: Lifecycle auto-dismiss

`Popup` SHALL resolve an Activity through nested `ContextWrapper` values with cycle
protection. When that Activity implements `LifecycleOwner`, Popup SHALL keep at most one
observer for the current show session. Re-show SHALL remove the prior observer first; every
dismiss path SHALL remove the stored observer from the stored owner exactly once. Owner
destruction SHALL dismiss. A non-Activity context SHALL remain supported as an explicitly
unowned session without automatic lifecycle dismissal.

#### Scenario: Activity destruction dismisses the popup

- **WHEN** the owning Activity is destroyed while a Popup is showing
- **THEN** the Popup is dismissed automatically and its LifecycleObserver is removed

# Unverified: popup-lifecycle-auto-dismiss


### Requirement: Unambiguous one-shot dismiss action

`setOnDismissAction(Runnable)` SHALL install the action for future show sessions and
`clearOnDismissAction()` SHALL clear it without a Java overload ambiguity. The legacy
`setOnDismissListener(Runnable)` SHALL remain as a compatibility alias. Direct dismissal,
animated dismissal, outside dismissal, and owner destruction SHALL deliver the action at
most once for one shown session.

#### Scenario: Repeated dismissal is inert

- **WHEN** a shown Popup receives two dismissal requests
- **THEN** its dismiss action runs exactly once

# Unverified: popup-unambiguous-one-shot-dismiss-action


### Requirement: No Compose wrapper

`Popup` SHALL NOT provide a Kotlin `@Composable` wrapper; it is underlying infrastructure
consumed by `Dialog` and `Select`, which provide their own Compose stories. (Per
`component-contract`, components with no Compose integration story MAY omit the wrapper.)

#### Scenario: No @Composable Popup wrapper exists

- **WHEN** `Popup.kt` is inspected
- **THEN** there is no `@Composable` `Popup(...)` function; Compose consumers reach `Popup`
  only through the `Dialog` and `Select` wrappers

# Unverified: popup-no-compose-wrapper


## Unverified

### Unverified: popup-public-java-api

Affects Requirement `Public Java API` and `Animation duration default and override`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: popup-asymmetric-scale-fade-animation

Affects Requirement `Asymmetric scale + fade animation` and `Enter animation scales up`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: popup-dimensions

Affects Requirement `Dimensions` and `Panel width is fixed`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: popup-lifecycle-auto-dismiss

Affects Requirement `Lifecycle auto-dismiss` and `Activity destruction dismisses the popup`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: popup-unambiguous-one-shot-dismiss-action

Affects Requirement `Unambiguous one-shot dismiss action` and `Repeated dismissal is inert`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: popup-no-compose-wrapper

Affects Requirement `No Compose wrapper` and `No @Composable Popup wrapper exists`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.
