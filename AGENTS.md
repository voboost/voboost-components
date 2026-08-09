# Voboost Components — Rules

Inherits ../voboost-codestyle/AGENTS.md
[Detailed README](README.md) | [Reference component](src/main/java/ru/voboost/components/radio/Radio.md)

## Critical Rules

- **Emulator launch command**: `~/Library/Android/sdk/emulator/emulator -avd free`

- **NEVER modify `_1original.png` screenshots** — These are reference images from real vehicle hardware. They must never be changed. Only update `_2actual.png` by re-running tests `./gradlew :demo-pixel:test`
- **ALWAYS run `./gradlew :demo-pixel:test` after ANY changes** — This runs ALL visual tests and ensures no regressions. Don't rely on running individual tests. To diagnose one class before the mandatory full run, use `./gradlew :demo-pixel:testReleaseUnitTest --rerun-tasks --tests "ru.voboost.components.demo.pixel.<TestClassName>"` (the debug variant is disabled).

## Project Context

This is an **automotive UI component library** for a specific vehicle system with **fixed screen dimensions**.

- **Target**: Single automotive infotainment system
- **Screen size**: 1920x720 pixels (fixed, not responsive)
- **Design goal**: Match native vehicle settings appearance exactly
- **No adaptation**: Components are NOT designed to adapt to different screen sizes
- **Pixel-perfect**: All sizes are exact pixels to match vehicle design specs

Components must replicate the vehicle's native settings UI to feel "at home" in the system.

## Build Versions
- Build JDK: **17** (Gradle/AGP runtime)
- Java source/bytecode target: **11**
- AGP: **8.2.2 only**
- minSdk/targetSdk: **28 only** (Android 9/11 vehicle fleet)
- compileSdk: **34** (compile-time AndroidX requirement, not a runtime target)

## Coding Standards
- ALL sizes in **pixels**, not dp
- ALL hex colors **lowercase**

## Architecture
- Each component is **self-contained** — no shared base implementation or global theme/language store. Shared contracts and stateless utilities (`IThemable`, `ILocalizable`, `Theme`, `Language`, `Font`, `I18nUtils`) are intentional.
- Strings via `Map<String, String>`, theme as parameter
- **Java Custom View** = core (logic, rendering, animations)
- **Kotlin wrapper** = AndroidView integration only

## Automotive-Specific Constraints

DO NOT implement:
- State persistence (onSaveInstanceState/onRestoreInstanceState) - fixed screen, no rotation
- Accessibility (contentDescription, announceForAccessibility) - no screen readers in vehicle

## BEM Tests
- Co-located in `src/main/java/ru/voboost/components/[component]/`
- `[Component].test/[Component]TestUnit.java`, `[Component]TestVisual.java`
- `[Component].screenshots/`
- No `src/test/java/` or `__tests__/`

## Visual Tests Validation

**IMPORTANT**: `./gradlew :demo-pixel:test` compares against the recorded baseline and **fails on regression**: if any report's match percentage drops below its baseline, the test rethrows an `AssertionError`. Always re-read every `.txt` report after the run regardless of the exit code.

To verify visual correctness:
1. Check the `.txt` files in `src/demo-pixel/java/ru/voboost/components/demo/pixel/MainActivity.screenshots/`
2. Look for `PixelComparison: XX.XX% match` at the top of each file
3. **PASS condition**: match percentage is **unchanged or improved** from the recorded baseline after your changes
4. **FAIL condition**: match percentage drops from the recorded baseline (indicates a visual regression introduced by your changes)

There is **no fixed percentage threshold**. The absolute match value (e.g. 94.52%) reflects known, intentional differences between Robolectric rendering and the hardware reference, so a value below 95% is acceptable as long as it is stable. The rule is regression-only: your changes must not make any report's match percentage go down.

Example from `button-01.txt`:
```
PixelComparison: 98.87% match (1175788/1189250 pixels, 13462 different)
```

Baseline comparison section shows if match improved, stayed same, or degraded:
```
=== BASELINE COMPARISON ===
Diff comparison for button-checkbox-radio:
  PASS: Match IMPROVED! Was 99.28%, now 99.45%
```

## OpenSpec

- Spec-driven; truth is `openspec/`. Every behavioral change goes through a change: propose -> `npx @fission-ai/openspec validate <change> --strict` -> `apply` -> `archive`. No code change without an applied change.
- Specs live in `openspec/specs/` — one per component (`screen`, `tabs`, `panel`, ... `theme`, `language`) plus cross-cutting ones (`component-contract`, `theming`, `localization`, `rendering`, `visual-regression`, `build-gates`).
- **Gates (mixed):** API-stability requirements (enum values, public signatures, Builder API) are gated by `./gradlew testUnit --tests "*<Component>Test*"`. Rendering/animation/visual requirements are gated by `./gradlew :demo-pixel:test`, which fails on regression (any report's match percentage dropping below its baseline rethrows an `AssertionError`). There is no absolute percentage threshold; always re-read the `.txt` `PixelComparison` reports. Anything truly unverified is recorded under `## Unverified` with a reason.
- **md <-> spec relationship:** a component's `<Component>.md` is the usage doc; `openspec/specs/<component>/spec.md` is the canonical contract. Keep both in sync — when code changes, update the spec first, then mirror into the `.md` (and `.ru.md`).
