## Purpose
Top-of-screen notification `View` rendered on a `Canvas`, with a slide+fade entrance, an
auto-dismiss timer, and an optional close button. Follows `component-contract` (Java core +
Kotlin Compose wrapper, self-contained, pixels), implements `IThemable` as a leaf that owns
its canvas, and is hosted by `Screen` (or used standalone).
## Requirements

### Requirement: Public Java API

`Toast` (`toast/Toast.java`) SHALL expose `setTheme(Theme)`/`getCurrentTheme()`,
`setContent(String)`/`getContent()`, `setDuration(long)`/`getDuration()`,
`setShowCloseButton(boolean)`/`isShowCloseButton()`, `isShowing()`, `show()`/`dismiss()`,
and `setOnDismissListener(OnDismissListener)`. It implements the `theming` leaf contract
(owns its canvas; `propagateTheme` is a no-op). `show()`/`dismiss()` SHALL be guarded
against concurrent calls (the `dismissInProgress` flag prevents re-entrant dismiss) and
SHALL be main-thread only.

Every constructor SHALL initialize `Theme.FREE_DARK` and its paint colors, making a native
Toast safe to draw before explicit theme configuration.

#### Scenario: Close button touch dismisses

- **WHEN** the close button is enabled and a touch lands within its `50px x 50px` area
- **THEN** the toast dismisses; touches outside that area are ignored

# Unverified: toast-public-java-api


### Requirement: Host attachment and Compose event lifecycle

A standalone native Toast SHALL be attached to a caller-owned `ViewGroup` before `show()`;
`show()` controls an already-hosted View and does not create a window. The Compose `Toast`
SHALL attach the native View through `AndroidView`, make it visible, and show once per
`eventKey`. Ordinary recomposition SHALL update the same View and latest dismiss callback;
changing `eventKey` SHALL replace the session. Disposal SHALL cancel callbacks/animations,
remove lifecycle observation, detach the View, and clear callback references without
delivering a dismiss event.

#### Scenario: Compose keyed replacement

- **WHEN** an attached Compose Toast recomposes with a different `eventKey`
- **THEN** the old View is hidden, detached, and callback-free, and a new attached View is
  visible for the new event

# Unverified: toast-host-attachment-and-compose-event-lifecycle


### Requirement: Owner observation and teardown

Toast SHALL resolve an Activity through nested `ContextWrapper` values with cycle
protection. When it implements `LifecycleOwner`, one observer SHALL be stored for the shown
session. Owner destruction SHALL dismiss the Toast. Direct dismissal, animated completion,
detach, and Compose disposal SHALL remove that observer from the stored owner, cancel the
active animator and delayed callbacks, and prevent obsolete completions from mutating a
detached View or a later show session. Exit completion SHALL clear its animator and delayed
callback references only when it still owns the active animator. Detach/disposal SHALL clear
the dismiss listener without delivering it.

#### Scenario: Wrapped owner is destroyed

- **WHEN** a hosted Toast created from a wrapped lifecycle Activity is showing and the owner
  is destroyed
- **THEN** Toast becomes hidden, its observer is removed, and no delayed callback remains

# Unverified: toast-owner-observation-and-teardown


### Requirement: Duration semantics

`setDuration` SHALL accept `0` (auto-dismiss disabled), `ToastTheme.DURATION_SHORT` (3000ms),
`ToastTheme.DURATION_LONG` (5000ms), or any positive millis. A negative value SHALL throw
`IllegalArgumentException`; only `0` or a positive value is accepted. Changing duration on
a visible Toast that is not already dismissing SHALL cancel its prior delayed callback and
schedule the new duration from the update; changing it to zero SHALL leave no pending
auto-dismiss callback. A duration change during in-flight dismissal SHALL update the stored
duration without scheduling work for the ending session.

#### Scenario: Negative duration rejected

- **WHEN** `setDuration(-1)` is called
- **THEN** `Toast` throws `IllegalArgumentException`

#### Scenario: Visible duration is replaced

- **WHEN** a visible Toast changes duration from 1000ms to 2000ms
- **THEN** it remains visible after the old 1000ms deadline and dismisses at the replacement
  2000ms deadline

#### Scenario: Duration changes during exit

- **WHEN** duration changes while the exit animator is in flight
- **THEN** no auto-dismiss callback is scheduled, exit completion clears all session work,
  and a stale completion cannot hide a later show session

# Unverified: toast-duration-semantics


### Requirement: Slide + fade animation

Enter and exit SHALL animate via `DecelerateInterpolator` (factor 3): enter slides the toast
from `-HEIGHT` to `0` while fading alpha `0` to `1`; exit reverses it. The slide SHALL take
`400ms` and the fade `100ms`. Toast SHALL use `LAYER_TYPE_HARDWARE` for smooth animation, per
`rendering`.

#### Scenario: Entrance slides down and fades in

- **WHEN** `show()` is called
- **THEN** the toast translates from `-HEIGHT` to `0` over 400ms and fades in over 100ms
  with a `DecelerateInterpolator`

# Unverified: toast-slide-fade-animation


### Requirement: Canvas rendering and text handling

`onDraw` SHALL paint three elements: a rounded-rect background in the theme color, the
centered text (truncated with ellipsis when too long, accounting for the close-button
width), and the optional close cross icon. Text SHALL be rendered with `Font.getBold(...)`
for correct ASCII/Unicode font selection.

#### Scenario: Long text truncates with ellipsis

- **WHEN** the content is longer than the available text width
- **THEN** it is truncated with an ellipsis, reserving room for the close button when shown

# Unverified: toast-canvas-rendering-and-text-handling


### Requirement: Dimensions and Screen integration

All sizes SHALL be pixel constants in `ToastTheme`: `WIDTH = 1260`, `HEIGHT = 100`,
`CORNER_RADIUS = 20`, `TEXT_SIZE = 36`, `CLOSE_BUTTON_SIZE = 50`, `CLOSE_ICON_SIZE = 24`,
`TOP_OFFSET = 10`. `Screen.showToast(text, duration)` SHALL position the toast horizontally
centered at `TOP_OFFSET` from the top, ensure only one toast shows at a time, and
`Screen.dismissToast()` SHALL remove it.

#### Scenario: Screen hosts one toast at a time

- **WHEN** `screen.showToast(a, SHORT)` runs while another toast is showing
- **THEN** the prior toast is dismissed before the new one is shown

# Unverified: toast-dimensions-and-screen-integration


### Requirement: Java Builder API

`Toast` SHALL expose a static `create(@NonNull Context, @NonNull Theme, @NonNull String)`
returning a `Toast.Builder`, and a `public static final class Builder` with
`duration(long)`, `showCloseButton(boolean)`, `onDismiss(@Nullable OnDismissListener)`, and
`build()`. Each configurator SHALL return the Builder (`@NonNull`). Required context/theme/
text arguments SHALL reject null immediately. The default duration SHALL be
`ToastAnimation.DURATION_SHORT` and the close button SHALL default to false. A negative
duration SHALL be rejected when `duration(long)` is called (before storage).

#### Scenario: Required arguments reject null immediately

- **WHEN** `Toast.create(null, theme, text)`, `Toast.create(context, null, text)`, or
  `Toast.create(context, theme, null)` is called
- **THEN** it throws before returning a Builder

#### Scenario: Negative duration rejected at configuration time

- **WHEN** `builder.duration(-1)` is called
- **THEN** the Builder throws and the previously configured duration is unchanged

#### Scenario: Defaults match native Toast

- **WHEN** `Toast.create(context, theme, text).build()` is built with no configurators
- **THEN** the Toast duration equals `ToastAnimation.DURATION_SHORT` and
  `isShowCloseButton()` is false

# Unverified: toast-java-builder-api


### Requirement: Builder builds hidden, unattached Toasts and may repeat

`build()` SHALL create a new `Toast` for each call that is hidden
(`View.GONE`/alpha `0`), NOT attached to any parent, and NOT shown. The Builder MAY build
multiple independent Toasts and SHALL retain its configuration while it is retained. A built
Toast has separate consumer and internal-host dismissal listener slots: the Builder-installed
`OnDismissListener` is the consumer callback and is preserved by the Screen host.

#### Scenario: build does not show or attach

- **WHEN** `builder.build()` is called
- **THEN** the returned Toast `isShowing()` is false, its visibility is `GONE`, and
  `getParent()` is null

# Unverified: toast-builder-builds-hidden-unattached-toasts-and-may-repeat


## Unverified

### Unverified: toast-public-java-api

Affects Requirement `Public Java API` and `Close button touch dismisses`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: toast-host-attachment-and-compose-event-lifecycle

Affects Requirement `Host attachment and Compose event lifecycle` and `Compose keyed replacement`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: toast-owner-observation-and-teardown

Affects Requirement `Owner observation and teardown` and `Wrapped owner is destroyed`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: toast-duration-semantics

Affects Requirement `Duration semantics` and `Negative duration rejected`, `Visible duration is replaced`, `Duration changes during exit`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: toast-slide-fade-animation

Affects Requirement `Slide + fade animation` and `Entrance slides down and fades in`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: toast-canvas-rendering-and-text-handling

Affects Requirement `Canvas rendering and text handling` and `Long text truncates with ellipsis`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: toast-dimensions-and-screen-integration

Affects Requirement `Dimensions and Screen integration` and `Screen hosts one toast at a time`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: toast-java-builder-api

Affects Requirement `Java Builder API` and `Required arguments reject null immediately`, `Negative duration rejected at configuration time`, `Defaults match native Toast`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: toast-builder-builds-hidden-unattached-toasts-and-may-repeat

Affects Requirement `Builder builds hidden, unattached Toasts and may repeat` and `build does not show or attach`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.
