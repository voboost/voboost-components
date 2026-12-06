## Purpose
Specify the release-only build scheme, the locked toolchain versions, and the
Gradle gate tasks that every change must keep green.

## Requirements

### Requirement: Release-only build scheme

The project SHALL disable the `debug` variant entirely via
`androidComponents.beforeVariants`, so `./gradlew build` produces a single release
variant for the library and every demo. Debuggable release APKs are produced on
demand with `-Pdebuggable=true`.

#### Scenario: A normal build

- **WHEN** `./gradlew build` runs
- **THEN** it assembles, lints and tests the release variant only (no debug
  variant is created)

#### Scenario: A debuggable release APK

- **WHEN** `./gradlew :demo-java:installRelease -Pdebuggable=true` runs
- **THEN** the release APK has `isDebuggable = true`

# Unverified: build-gates-release-only-build-scheme


### Requirement: Locked toolchain versions

The build SHALL use JDK 17 at Gradle runtime and target Java 11 source and
bytecode. It SHALL pin AGP 8.2.2, Gradle 8.9, Kotlin and the Compose compiler
plugin 2.0.21, minSdk/targetSdk 28, and compileSdk 34. Changing any runtime,
plugin, SDK, or bytecode-target version SHALL require the full build, unit,
lint, visual, and vehicle-runtime compatibility matrix; compatibility SHALL
not be inferred from the vehicle Android API level alone.

#### Scenario: Toolchain pins are inspected

- **WHEN** `build.gradle.kts` / `gradle/libs.versions.toml` is inspected
- **THEN** the Gradle runtime is JDK 17, the Java source/bytecode target is 11,
  AGP is 8.2.2, Gradle is 8.9, Kotlin is 2.0.21, minSdk/targetSdk are 28, and
  compileSdk is 34

# Unverified: build-gates-locked-toolchain-versions


### Requirement: Gradle gate tasks

The project SHALL provide filterable `Test` gate tasks: `testUnit`, `testVisual`,
`testUnitJava`, `testVisualJava`, `testUnitKotlin`, `testVisualKotlin`,
`testJava`, and `testKotlin`. Unit gates select `*TestUnit` and
`*ExtensionsTest`; visual gates select `*TestVisual`; Java and Kotlin gates use
their corresponding AGP release unit-test class outputs. The tasks SHALL accept
Gradle `--tests` filters. Their test classes and runtime classpath SHALL be
copied after evaluation from AGP's `testReleaseUnitTest`; AGP remains the owner
of Android unit-test runtime configuration. `validate` SHALL run those gates with
`ktlintCheck` and `spotlessCheck`; `ci` SHALL add the full demo
validation. `build` remains the release-only assemble/lint/test lifecycle gate.
Every change SHALL keep `./gradlew build` green.

#### Scenario: A contributing change runs the build

- **WHEN** a change is prepared for commit
- **THEN** `./gradlew build` completes successfully (assembles the release
  variant, runs tests and lint)

#### Scenario: Targeted unit tests for a component

- **WHEN** `./gradlew testUnit --tests "*<Component>TestUnit"` runs
- **THEN** only that component's unit tests run (used as the per-requirement
  gate for API-stability specs)

#### Scenario: Visual and language gates are selected

- **WHEN** `testVisual`, `testJava`, or `testKotlin` runs
- **THEN** each gate executes only the documented test-class subset, rather
  than delegating every gate to `testReleaseUnitTest`

#### Scenario: Java formatting is checked

- **WHEN** `./gradlew spotlessCheck` runs
- **THEN** it checks Java sources under `src/main/java/**/*.java`,
  `src/demo-*/java/**/*.java`, and `src/demo-shared/src/**/*.java` for trailing
  whitespace and final newlines; no coverage gate is claimed. The `checkstyle`
  plugin is applied (with a guava dependency-conflict resolution block) but is
  not wired into any gate task and has no config file, so it does not gate the
  build.

# Unverified: build-gates-gradle-gate-tasks


### Requirement: TTF fonts excluded from Java resources / classes.jar

The build SHALL keep `.ttf` files out of `classes.jar` (the Java resources
classpath) via the `packaging.resources.excludes += "**/*.ttf"` rule in
`build.gradle.kts`. TTFs are loaded ONLY via `AssetManager`
(`Font.java` uses `Typeface.createFromAsset`) and are packaged as `assets/`
plus any `res/font/` resource fonts; no code path uses
`getResourceAsStream` for TTFs (only PNGs are classpath-loaded, by
Tabs/Popup/Section/Radio/Screen/Select). The exclude removes the
byte-identical duplicate copies that co-locating TTFs under `src/main/java`
would otherwise inject into `classes.jar`. The `getSemiBold(Context)` font is
synthetic (`Typeface.create(getRegular(...), Typeface.BOLD)`) and loads no TTF
asset of its own. This rule SHALL NOT be removed; its enforcement is gated by
the `checkPackaging` task below.

#### Scenario: classes.jar is inspected in the release AAR

- **WHEN** the release AAR is built and `classes.jar` is extracted
- **THEN** it contains zero `.ttf` entries (TTFs are reachable only as
  `assets/` and `res/font/` entries, loaded via `AssetManager`/resource font
  mechanism)

# Unverified: build-gates-ttf-fonts-excluded-from-java-resources-classes-jar


### Requirement: AAR content gate task

The project SHALL provide a standalone `./gradlew checkPackaging` task that
depends on `assembleRelease`, reads `build/outputs/aar/voboost-components-release.aar`,
extracts its `classes.jar` entry, and FAILS the build if any `.ttf` entry is
found inside `classes.jar`. It SHALL report the AAR size and the `res/font/`
entries (informational). It SHALL be deterministic and configuration-cache
compatible (only JDK `java.util.zip` APIs and task inputs are read inside the
action; no `Project`/script-object references).

#### Scenario: A clean release AAR passes the gate

- **WHEN** `./gradlew checkPackaging` runs after `assembleRelease`
- **THEN** it reports the AAR size, reports `classes.jar: 0 .ttf entries (OK)`,
  lists the `res/font/` entries, prints `checkPackaging: PASS`, and exits 0

#### Scenario: A TTF regression fails the gate

- **WHEN** the released `classes.jar` contains any `.ttf` entry
- **THEN** `checkPackaging` throws a `GradleException` naming the offending
  entries and the build fails (the regression the exclude rule prevents)

# Unverified: build-gates-aar-content-gate-task


### Requirement: No unreferenced resource fonts

The project SHALL NOT ship Android resource fonts (`res/font/*.ttf`,
`res/font/*.xml`) that are not referenced by any source, layout, theme, or
demo. Resource fonts loaded via `@font/...` / `android:fontFamily` are a
distinct loading mechanism from the asset-based `Font` utility and are NOT
interchangeable with it. The previously-present `res/font/semibold.ttf`
(byte-identical to `assets/Font_bold_ascii.ttf`, 1,644,272 bytes) and its
`semibold_font.xml` were removed because they were referenced only by
themselves (`@font/semibold` appeared solely inside `semibold_font.xml`); no
`R.font.semibold`, `@font/semibold_font`, layout, theme, or demo referenced
them. Reintroducing a `res/font/` font requires an active reference.

#### Scenario: A resource font is added

- **WHEN** a `.ttf`/`.xml` is placed under `src/main/res/font/`
- **THEN** it is referenced by at least one `@font/...` / `android:fontFamily`
  usage (or `R.font.*`) in a layout, theme, style, or demo; otherwise it is a
  dead asset that must be removed

# Unverified: build-gates-no-unreferenced-resource-fonts


## Unverified

### Unverified: build-gates-release-only-build-scheme

Affects Requirement `Release-only build scheme` and `A normal build`, `A debuggable release APK`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that drives every listed branch through the public API and asserts the complete observable result.

### Unverified: build-gates-locked-toolchain-versions

Affects Requirement `Locked toolchain versions` and `Toolchain pins are inspected`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: build-gates-gradle-gate-tasks

Affects Requirement `Gradle gate tasks` and `A contributing change runs the build`, `Targeted unit tests for a component`, `Visual and language gates are selected`, `Java formatting is checked`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: build-gates-ttf-fonts-excluded-from-java-resources-classes-jar

Affects Requirement `TTF fonts excluded from Java resources / classes.jar` and `classes.jar is inspected in the release AAR`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: build-gates-aar-content-gate-task

Affects Requirement `AAR content gate task` and `A clean release AAR passes the gate`, `A TTF regression fails the gate`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.

### Unverified: build-gates-no-unreferenced-resource-fonts

Affects Requirement `No unreferenced resource fonts` and `A resource font is added`. The complete scenario outcomes are not directly established by one audited, independently selectable named test. Existing broad Gradle filters, suite membership, source inspection, visual captures without the required comparison evidence, and similarly named tests do not establish this full mapping. Closing the gap requires a dedicated named executable test that asserts every listed branch and, where the contract crosses the rendering boundary, the corresponding reviewed hardware reference and generated comparison report.
