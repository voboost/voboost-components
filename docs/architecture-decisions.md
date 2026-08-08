# Architecture Decision Records

This document captures the rationale behind key architectural choices in
voboost-components. Each record explains WHY a decision was made so future
contributors (human or agent) do not relitigate settled questions or, worse,
"fix" intentional trade-offs.

Decisions are documented when the reasoning is non-obvious, spans multiple
files, or corrects a plausible-but-wrong hypothesis. Routine style and naming
choices are not recorded here.

---

## ADR-001: Self-contained components (no shared base class, no theme singleton)

**Status:** ACCEPTED — codified in
`openspec/specs/component-contract/spec.md:111-114` (self-contained requirement)
and `openspec/specs/component-contract/spec.md:124` (no global theme store);
mirrored in `openspec/specs/theming/spec.md`.

### Context

Each component stores its own `currentTheme` / `currentLanguage`. A parent
cascades state by calling `propagateTheme` / `propagateLanguage` on a snapshot
of its immediate children. The only shared types are the `Theme` enum, the
`Language` enum, the `IThemable` and `ILocalizable` interfaces, the `Font`
utility, and the `I18nUtils` helper.

### Decision

KEEP components self-contained. Do NOT introduce a common `BaseComponent`
parent class. Do NOT introduce a global theme singleton.

### Reasoning

1. **A common parent CLASS is impossible in Java.** Components already extend
   different bases — `Panel extends LinearLayout`, `Section extends ViewGroup`,
   `Screen extends ViewGroup`, `Button extends LinearLayout`, `Tabs extends View`.
   Java single inheritance means a `BaseView extends View` cannot be inserted
   without abandoning these bases.
   Evidence: `Panel.java:22`, `Section.java:71`, `Screen.java:50`,
   `Button.java:39`, `Tabs.java:62`.

2. **A common parent would BE the forbidden shared `Component.kt`.**
   `component-contract/spec.md:113-114` states a component "SHALL NOT depend on
   a shared `Component.kt`". A base class that owns propagation logic is exactly
   that shared dependency.

3. **Interface default methods (Java 11) cannot extract the propagation logic.**
   `IThemable` has zero `android.view.*` imports today. A default method that
   iterates children would need a `getChildrenSnapshot()` helper, which pollutes
   the interface with a `View` dependency that is meaningless for leaf
   components (Button, Text, Tabs). The `child.getParent() == this` guard also
   breaks because `this` inside an interface is not typed as `View`. Worse,
   `Screen.propagateTheme` (`Screen.java:1073-1099`) iterates typed fields
   (`tabs`, `panels[]`, `currentToast`) with generation guards — NOT raw View
   children — so a default method would cover only `Section` and `Panel`.

4. **A theme singleton is explicitly forbidden.** The spec says appearance is
   "fully determined by the `Theme` value passed to `setTheme`, with no lookup
   against any global theme store" (`component-contract/spec.md:124`). Global
   state also makes testing harder (reset between tests), prevents concurrent
   themes, adds observer/lifecycle complexity, and risks an Application context
   leak.

5. **The real duplication is small.** `propagateTheme` /
   `propagateLanguage` / `getChildrenSnapshot` / `applyCurrentState` total
   roughly 40 lines duplicated in `Section.java:755-806` and `Panel.java:156-206`.
   `Screen` is structurally different (see point 3). An abstraction shared by
   only two classes is not worth its cost.

### Consequences

- Small code duplication in two containers (`Section`, `Panel`).
- Trade-off is rewarded with testability (no global state to reset) and
  self-containment (each component is extractable and independently testable).
- **Revisit if** a 4th and 5th `ViewGroup`-container with the identical
  propagate pattern appear — at that point a small utility class may pay off.

---

## ADR-002: No generic BaseBuilder for margin / null-check duplication

**Status:** ACCEPTED.

### Context

Four Builder classes carry identical margin fields and setters:
`Button.java:363-438`, `Radio.java:357-429`, `Checkbox.java:393-455`, and
`Select.java:315-388`. Each declares `marginLeft` / `marginTop` / `marginRight`
/ `marginBottom` / `marginSet` fields plus five setter methods
(`marginLeft(int)`, `marginTop(int)`, `marginRight(int)`, `marginBottom(int)`,
`margin(int,int,int,int)`) — roughly 20 lines per Builder, ~80 lines total.

### Decision

KEEP the duplicated Builders. Do NOT introduce a generic `BaseBuilder`.

### Reasoning

1. **Java return-type chaining forces CRTP.** A shared `BaseBuilder<B extends
   BaseBuilder<B>>` with an unchecked `(B) this` cast is the only way to keep
   fluent `Builder.marginLeft(...).title(...)` chaining. That cast is
   runtime-unsafe and non-trivial. It violates the codestyle rule: "No
   abstractions, configurability, or error handling for unrequested scenarios".

2. **Composition does not remove the setters.** A `MarginConfig` data holder
   removes the field duplication but each Builder still needs delegate methods
   to preserve its fluent API — net negative.

3. **Copy-paste here GUARANTEES API consistency.** The margin API is identical
   across Button, Radio, Checkbox, Select precisely because the code is
   identical. A shared base introduces divergence risk.

4. **The Builder API is documented per-component** in `.md` / `.ru.md` and in
   OpenSpec. CRTP would force explaining recursive generics in every
   component's docs.

5. **Only four Builders have the pattern.** `Buttons` uses a `ButtonConfig`
   data class; `Tabs`, `Section`, and `Screen` Builders have no margin setters
   at all. An abstraction for four classes is over-engineering.

### Consequences

- ~80 lines duplicated across four Builders.
- Trade-off is trivial readability and guaranteed API consistency.
- **Revisit if** 7-8 Builders share the pattern.

---

## ADR-003: Kotlin file split — `Component.kt` + `Component.compose.kt`

**Status:** ACCEPTED — migration plan in
`plans/2026-08-06/22-00-kt-file-split-design.md`.

### Context

`.kt` files mixed two concerns: `@Composable` wrappers (which require the
Compose runtime) and extension / DSL functions (which are pure Java-View and
need no Compose). Only `Section.kt` and `Panel.kt` mixed the two; the other 10
were pure-Compose.

### Decision

Split `Section.kt` and `Panel.kt` into:

- `Component.kt` — extensions and DSL functions, no Compose import.
- `Component.compose.kt` — `@Composable` functions, Compose-only helpers, and
  Compose-facing types such as `SectionPopupBlock`.

Rename the 10 pure-Compose files to `Component.compose.kt` for uniform naming.

### Reasoning

1. **Aligns with AGENTS.md Architecture.** "Kotlin wrapper = AndroidView
   integration only" — the `.compose.kt` file contains ONLY AndroidView
   integration; the plain `.kt` file contains pure View extensions.

2. **Safe by Kotlin's resolution rules.** Kotlin resolves top-level functions
   by package + name, NOT by filename. Verified: `demo-compose/DemoPanels.kt`
   imports `ru.voboost.components.section.addRadio` (package.name) at
   `DemoPanels.kt:15`, and the voboost app calls `section.addRadio()` with no
   import (same package). No consumer breaks.

3. **ktlint permits the multi-dot name.** `.editorconfig:34` disables
   `ktlint_standard_filename`, so `Component.compose.kt` is allowed.

4. **`updatePopupContent` lives in the right file.** `updatePopupContent`
   is a private Compose-bridge that converts `SectionPopupBlock` into
   `Section.PopupBlock`. It is Compose-only and correctly lives in the
   `Section.compose.kt` file (after the split).

5. **Uniform naming aids discoverability.** A `.compose.kt` filename alone
   signals Compose-gating across all 12 Compose-bearing files.

### Consequences

- 14 file operations (2 splits + 10 renames).
- 0 API changes, 0 consumer breakage.
- `git mv` preserves history.

---

## ADR-004: Three-layer consumer architecture (Java core + Kotlin DSL + Compose wrappers)

**Status:** ACCEPTED — supersedes the earlier "two-layer / no separate
non-Compose Kotlin layer" framing. Layer 2 is now a deliberately built
idiomatic Kotlin DSL, not thin syntactic sugar.

### Context

The earlier working hypothesis was "Java impl for Java apps, Kotlin wrapper for
Kotlin apps, Compose layer for reactive apps." A first round of research
collapsed this to "no separate non-Compose Kotlin layer" because the only
Kotlin-over-Java helpers were a handful of extension functions (e.g.
`Section.addRadio`) that looked like incidental syntactic sugar. That conclusion
was revised: Kotlin apps that want a real DSL should not have to call
`Component.create(...).build()` by hand. A deliberate Layer 2 is being built —
receiver-lambda factory/extension functions in `Component.kt` that wrap the Java
Builder so Kotlin callers never see `.create()` or `.build()`.

### Decision

Document and build the architecture as THREE access layers over ONE Java core.
Each layer targets a distinct consumer; layers stack, they do not fork the core.

- **Layer 1 — Java core (`View`/`ViewGroup`) + Builder.** The single
  implementation, used by all consumers. The public API for Java apps is the
  Builder:
  ```java
  Button.create(context, theme, language, text, style)
        .margin(0, 16, 0, 16)
        .build();
  ```
  Verified Builder entry point: `Button.create(...)` at
  `Button.java:341`; Java demo builds components via `X.create(...).build()`
  (e.g. `Checkbox.create(...).build()` at
  `demo-java/.../MainActivity.java:368-370`) and instantiates Views directly
  (`new Screen(this)` at `MainActivity.java:111`). `demo-pixel` and
  `demo-java-cunba` use the same Layer 1 API.

- **Layer 2 — Kotlin DSL (receiver-lambda factory/extension functions over the
  Builder).** The public API for Kotlin (non-Compose) apps. Idiomatic Kotlin
  top-level extension functions in `Component.kt` that construct a Java Builder
  internally, apply the requested properties, call `.build()`, and add the
  result — so the caller writes neither `.create()` nor `.build()`:
  ```kotlin
  section.addButton(theme, language, text, style) {
      onClick { /* ... */ }
  }
  ```
  Existing instances: `Section.addRadio` (`Section.kt:10`), `Section.addButton`
  (`Section.kt:53`), `Section.addCheckbox` (`Section.kt:90`),
  `Section.addSelect` (`Section.kt:127`), `Section.addButtons`
  (`Section.kt:170`), and `Panel.addSection { ... }` (`Panel.kt:28`). Each one
  calls `X.create(...)` internally and returns `addX(builder.build())`
  (e.g. `Section.kt:47`, `Section.kt:84`). Consumed by `demo-kotlin`
  (`MainActivity.kt:196`, `267`, `293`), `demo-kotlin-cunba`, and the voboost
  app — all without Compose.

- **Layer 3 — Compose wrappers (`@Composable` + `AndroidView`).** The public
  API for reactive Compose apps, built on top of the Kotlin/Java core:
  ```kotlin
  Button(text = "...", theme = Theme.FREE_LIGHT, language = Language.EN, ...)
  ```
  Implemented as `@Composable fun Button(...)` that bridges to the Java core via
  `AndroidView` (`Button.compose.kt:38-62`). Consumed by `demo-compose`
  (`setContent { VoboostDemoApp() }` at `MainActivity.kt:35-36`).

### Key decisions

1. **Layer 2 is NOT "Kotlin calling Java directly".** It is a deliberately
   built, idiomatic Kotlin DSL (receiver-lambda factory/extension functions)
   whose job is to hide the Builder. The earlier claim "there is no separate
   non-Compose Kotlin layer" is SUPERSEDED — there is one, deliberately built.

2. **The Builder stays under the hood in Layer 2.** Kotlin DSL functions call
   `X.create(...)` and `.build()` internally (e.g. `Section.kt:24-31,47`); the
   Kotlin caller SHALL NOT need to. Layer 1 callers (Java apps) use the Builder
   directly; Layer 3 callers (Compose apps) use `@Composable` functions.

3. **Recommended layer per consumer.** Java apps SHOULD use Layer 1 (Builder
   directly). Kotlin (non-Compose) apps SHOULD use Layer 2 (Kotlin DSL — no
   `.create()`, no `.build()`). Compose apps SHOULD use Layer 3.

4. **Cross-reference ADR-003 (the `Component.compose.kt` split).** Layer 2 lives
   in the Compose-free `Component.kt` file (`Section.kt`, `Panel.kt`); Layer 3
   lives in `Component.compose.kt` (`Button.compose.kt`, `Section.compose.kt`,
   ...). The split keeps the Kotlin DSL usable without pulling in the Compose
   runtime.

The voboost app consumes Layers 1 + 2 only: its `build.gradle.kts:255` declares
`implementation(project(":voboost-components"))` with NO Compose plugin and NO
`compose = true` in `buildFeatures`, and it uses `setContentView`.

### Consequences

- Kotlin (non-Compose) apps get an idiomatic construction path with no
  `.create()`/`.build()` boilerplate; the Java Builder remains the single
  source of truth for construction.
- Three public API surfaces must stay in sync: the Java Builder (Layer 1), the
  Kotlin DSL in `Component.kt` (Layer 2), and the `@Composable` wrappers in
  `Component.compose.kt` (Layer 3).
- The AAR compiles the Compose wrappers (`build.gradle.kts:103` sets
  `compose = true`) but all Compose dependencies are `compileOnly`
  (`build.gradle.kts:217-234`). Apps opt into Compose by including those deps
  themselves; Layer 1 and Layer 2 apps are not forced onto the Compose runtime.
