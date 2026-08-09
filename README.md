# Voboost Components

UI component library for Voyah Free and Voyah Dreamer vehicles running
Android 9 and 11. Not compatible with Voyah Passion / Courage or HarmonyOS-based
vehicles. Pixel-perfect components matching the native vehicle settings
appearance, exposed through three layers: Java core + Kotlin factory +
Compose wrapper.

**English** | [Русский](README.ru.md)

## Why

The vehicle's native settings UI is fixed (1920x720, Android 9/11). This
library replicates it exactly so apps feel "at home" in the system. No
responsive design, no accessibility, no state persistence — the screen is
fixed and the fleet is known.

## Architecture

One Java core, three consumer-facing layers:

```
Layer 3 — Compose     Component.compose.kt   @Composable fun Component(...)
Layer 2 — Kotlin      ComponentFactory.kt     fun component(...) { ... }
Layer 1 — Java        Component.java          Component.create(...).build()
```

- **Layer 1 (Java core + Builder)**: rendering, touch, animation, theme,
  localization. The public API for Java apps.
- **Layer 2 (Kotlin factory)**: wraps the Builder so Kotlin apps never call
  `.create()` or `.build()`. Lives inside each component as
  `ComponentFactory.kt`.
- **Layer 3 (Compose wrapper)**: `@Composable` + `AndroidView` bridge for
  reactive Compose apps. Lives as `Component.compose.kt`.

All layers share one Java core; they do not fork it. Each component is
self-contained — there is no shared base implementation or global theme/language store. Thin
shared contracts and stateless utilities (`IThemable`, `ILocalizable`, `Theme`, `Language`,
`Font`, `I18nUtils`) keep cross-component behavior consistent.

See [docs/architecture-decisions.md](docs/architecture-decisions.md) for the
rationale behind key architectural choices.

## Components

| Component | Description | Docs |
|---|---|---|
| Screen | Root container with screen lift and panel reconciliation | [Screen.md](src/main/java/ru/voboost/components/screen/Screen.md) |
| Panel | Content container within the screen | [Panel.md](src/main/java/ru/voboost/components/panel/Panel.md) |
| Tabs | Tab navigation with selection indicator animation | [Tabs.md](src/main/java/ru/voboost/components/tabs/Tabs.md) |
| Section | Collapsible content section with title and popup | [Section.md](src/main/java/ru/voboost/components/section/Section.md) |
| Radio | Radio button group with horizontal selection | [Radio.md](src/main/java/ru/voboost/components/radio/Radio.md) |
| Button | Button with bold text, padding, description | [Button.md](src/main/java/ru/voboost/components/button/Button.md) |
| Buttons | Button group with title and per-button config | [Buttons.md](src/main/java/ru/voboost/components/buttons/Buttons.md) |
| Checkbox | Checkbox with label and animated knob | [Checkbox.md](src/main/java/ru/voboost/components/checkbox/Checkbox.md) |
| Select | Wheel-based select with popup | [Select.md](src/main/java/ru/voboost/components/select/Select.md) |
| Text | Text rendering with role-based weight and color | [Text.md](src/main/java/ru/voboost/components/text/Text.md) |
| Hint | Hint text block | [Hint.md](src/main/java/ru/voboost/components/hint/Hint.md) |
| Dialog | Modal dialog with title, message, buttons | [Dialog.md](src/main/java/ru/voboost/components/dialog/Dialog.md) |
| Popup | Info popup with title and body text | [Popup.md](src/main/java/ru/voboost/components/popup/Popup.md) |
| Toast | Toast notification with duration and close button | [Toast.md](src/main/java/ru/voboost/components/toast/Toast.md) |
| Font | Typeface loader (Regular, Bold ASCII, Bold Unicode) | [Font.md](src/main/java/ru/voboost/components/font/Font.md) |
| Theme | Theme enum (Free/Dreamer x Light/Dark) | [Theme.md](src/main/java/ru/voboost/components/theme/Theme.md) |
| Language | Language enum (EN/RU) and localization utils | [Language.md](src/main/java/ru/voboost/components/i18n/Language.md) |

## Quick Start

### Prerequisites

- Build JDK 17 (source/bytecode target is Java 11)
- Android SDK API 28+ (compile SDK 34)
- Gradle 8.2 (via `./gradlew` wrapper)

### Build

```bash
./gradlew build          # Assemble, lint, test (release-only)
./gradlew format         # Auto-fix style (ktlint + Spotless)
./gradlew validate       # Tests + ktlint + Spotless gate
```

### Use in your app

```kotlin
// build.gradle.kts
dependencies {
    implementation(project(":voboost-components"))
}
```

Layer 1 (Java):
```java
Button.create(context, theme, language, "OK", ButtonStyle.SECONDARY)
        .boldText(true)
        .build();
```

Layer 2 (Kotlin factory):
```kotlin
val panel = panel(context, Theme.FREE_DARK, Language.EN) {
    compact(true)
    addSection(section)
}
```

Layer 3 (Compose):
```kotlin
Button(text = "OK", theme = Theme.FREE_LIGHT, language = Language.EN, boldText = true)
```

## Demos

| Demo | Language | Why it exists |
|---|---|---|
| [demo-java](src/demo-java/) | Java | Shows Layer 1 Builder API for Java apps |
| [demo-kotlin](src/demo-kotlin/) | Kotlin | Shows Layer 1/2 from Kotlin (non-Compose) |
| [demo-compose](src/demo-compose/) | Kotlin | Shows Layer 3 Compose wrappers, keyed reconciler |
| [demo-pixel](src/demo-pixel/) | Java | Pixel-perfect regression tests against vehicle hardware screenshots |
| [demo-java-cunba](src/demo-java-cunba/) | Java | CunBA 3 activation flow (Java integration) |
| [demo-kotlin-cunba](src/demo-kotlin-cunba/) | Kotlin | CunBA 3 activation flow (Kotlin integration) |
| [demo-shared](src/demo-shared/) | Java | Shared content, state, helpers for all demos |

```bash
./gradlew demos           # Build all demos
./gradlew demosTest       # Test all demos
./gradlew demosInstall    # Install all demos to connected device
./gradlew demoJavaStart   # Start Java demo on device
```

## Testing

Co-located BEM tests: `Component.test/ComponentTestUnit.java` (logic) and
`ComponentTestVisual.java` (Roborazzi visual regression).

```bash
./gradlew testUnit                        # All BEM unit tests
./gradlew testVisual                       # All Roborazzi visual tests
./gradlew testUnit --tests "*RadioTest*"   # Single component
./gradlew :demo-pixel:test                 # Pixel regression vs hardware
```

Pixel tests compare against `_1original.png` reference images from real
vehicle hardware. They fail on regression — any drop in match percentage
from the recorded baseline. Never modify `_1original.png`.

## Contributing

1. Read [AGENTS.md](AGENTS.md) — project rules and constraints
2. Each component is self-contained: Java core + Kotlin factory + Compose
   wrapper + tests + docs, all in one `components/<name>/` directory
3. All sizes in pixels (not dp), all hex colors lowercase
4. Run `./gradlew :demo-pixel:test` after any visual change
5. Run `./gradlew format` before committing
6. See [docs/architecture-decisions.md](docs/architecture-decisions.md)
   for settled design decisions (do not relitigate)

## Build Versions

| Component | Version | Rationale |
|---|---|---|
| Build JDK | 17 | Required by Gradle/AGP runtime |
| Java target | 11 | Source and bytecode for Android 9/11 |
| AGP | 8.2.2 | Project-pinned Android build plugin |
| Gradle | 8.2 | Checked-in wrapper version |
| Kotlin | 2.0.21 | Compose compiler plugin matches |
| Compile SDK | 34 | AndroidX requirement |
| Min SDK | 28 | Android 9 automotive fleet |
| Target SDK | 28 | Android 9 baseline |

Release-only build scheme: `debug` variant is disabled. `./gradlew build`
produces a single release variant for the library and every demo.

## License

Apache License 2.0. See [LICENSE](LICENSE).
