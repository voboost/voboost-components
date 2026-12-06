## Purpose
Specify the shared rendering model: Canvas-based drawing for custom components,
the ValueAnimator + interpolator animation pattern, the per-component hardware
layer policy, and the 60fps automotive target.

## Requirements

### Requirement: Canvas rendering for custom-drawn components

Components that own their appearance (RadioPrimitive, ButtonPrimitive,
CheckboxPrimitive, SelectPrimitive, Tabs, Toast, Hint) SHALL render by overriding
`onDraw(Canvas)` and drawing with `Paint` / `RectF` / bitmaps directly. They SHALL
NOT rely on XML shapes or `VectorDrawable` for their core visuals. Components that
are pure text (Text) MAY extend the platform `TextView` and avoid custom Canvas
drawing.

#### Scenario: A custom component renders its layers

- **WHEN** a custom-drawn component (e.g. RadioPrimitive) is invalidated
- **THEN** its `onDraw` draws the documented layers (background, selection,
  text/knob) with the active theme's colors from the `*Theme` scheme

# Unverified: rendering-canvas-rendering-for-custom-drawn-components


### Requirement: ValueAnimator + interpolator animations

Selection animations SHALL use `ValueAnimator` with a deterministic duration and an
`OvershootInterpolator`. Section expand/collapse and Toast animations SHALL use a
`DecelerateInterpolator`.
The duration SHALL be a `*Dimensions`/`*Theme` constant, never a magic number.
Panel transitions in Screen SHALL use `ObjectAnimator` on `translationY`.
Section collapse/expand SHALL retain its last valid expanded measurement while collapsed;
each transition SHALL supersede earlier animator completions before they mutate visibility
or layout state. An intentionally `GONE` Section child SHALL remain absent from both the
animation and expanded-height measurement. Detachment SHALL cancel the active Section
animator and invalidate its callbacks.
Popup SHALL use its documented asymmetric timing: 300ms enter and 150ms exit by default.
Toast SHALL cancel active animators before replacement, dismissal teardown, or detach so an
obsolete completion cannot mutate a detached View.

#### Scenario: Selection animates over the documented duration

- **WHEN** a selection changes (Radio/Checkbox/Tabs) or a section expands
- **THEN** the animator runs for the component's documented duration constant
  (e.g. Radio/Checkbox/Tabs 400ms, Section expand 200ms) with the documented
  interpolator

# Unverified: rendering-valueanimator-interpolator-animations


### Requirement: Per-component hardware layer policy

Each custom-drawn component SHALL declare its hardware layer type explicitly via
`setLayerType(...)` in its init. The policy is per-component and documented:
`RadioPrimitive` SHALL use `LAYER_TYPE_NONE` (hardware layer disabled);
`ButtonPrimitive`, `SelectPrimitive`, `Select` (View), `SelectWheel`, `Tabs`,
`Section`, and `Toast` SHALL use `LAYER_TYPE_HARDWARE`.

#### Scenario: RadioPrimitive hardware layer

- **WHEN** `RadioPrimitive` is initialized
- **THEN** it calls `setLayerType(LAYER_TYPE_NONE, null)` (contrast:
  ButtonPrimitive/SelectPrimitive/Select/SelectWheel/Tabs/Section/Toast use
  `LAYER_TYPE_HARDWARE`)

# Unverified: rendering-per-component-hardware-layer-policy


### Requirement: 60fps target on automotive hardware

Components SHALL be optimized to render at 60fps on the target automotive
hardware (1920x720): bitmap assets loaded once and cached (`static volatile`,
lazy); gradients cached and invalidated only on theme/size change; bold typefaces
cached per text string; `Paint` objects reused rather than reallocated per frame.

#### Scenario: Repeated invalidation does not reload assets

- **WHEN** a component is invalidated repeatedly (e.g. during an animation)
- **THEN** bitmaps, gradients, and typefaces are served from their caches; no
  `BitmapFactory.decodeStream` / `new LinearGradient` / `Font.getBold` runs per
  frame

# Unverified: rendering-60fps-target-on-automotive-hardware


## Unverified

### Unverified: rendering-canvas-rendering-for-custom-drawn-components

Affects Requirement `Canvas rendering for custom-drawn components` and `A custom component renders its layers`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: rendering-valueanimator-interpolator-animations

Affects Requirement `ValueAnimator + interpolator animations` and `Selection animates over the documented duration`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: rendering-per-component-hardware-layer-policy

Affects Requirement `Per-component hardware layer policy` and `RadioPrimitive hardware layer`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: rendering-60fps-target-on-automotive-hardware

Affects Requirement `60fps target on automotive hardware` and `Repeated invalidation does not reload assets`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.
