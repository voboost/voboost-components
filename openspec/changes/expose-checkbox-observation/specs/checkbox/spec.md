## ADDED Requirements

### Requirement: Observable checkbox state

The public Checkbox SHALL expose one accessibility toggle node with its current checkable, checked and enabled state and localized label. The private primitive SHALL be excluded from accessibility traversal. The public node click action SHALL use the existing full-row toggle and callback behavior.

#### Scenario: Current state is observable

- **WHEN** checked, animated checked, enabled or localized label values change
- **THEN** a fresh public accessibility node reports the current values without toggling the component

#### Scenario: One enabled action toggles once

- **WHEN** the enabled public accessibility node receives a click action
- **THEN** the component toggles once and its callback runs once
- **AND** the private primitive does not expose another accessibility toggle

#### Scenario: Disabled action does not toggle

- **WHEN** the disabled public accessibility node receives a click action
- **THEN** its checked value and callback count remain unchanged

# Gate: checkbox-current-accessibility-state

`./gradlew :testUnit --tests 'ru.voboost.components.checkbox.CheckboxAccessibilityTestUnit.currentStateAndLocalizedLabelAreObservableWithoutMutation' --offline`

Gate contract: Maps: Observable checkbox state / Current state is observable. Preconditions: SDK 28 and 33 host fixtures with localized labels. Observable result: fresh nodes report current checked, enabled and label values without callbacks. Evidence boundary: host Android semantics, not pixels or emulator acceptance.

# Gate: checkbox-single-accessibility-toggle

`./gradlew :testUnit --tests 'ru.voboost.components.checkbox.CheckboxAccessibilityTestUnit.oneAccessibleToggleUsesExistingClickAndCallbackOnce' --offline`

Gate contract: Maps: Observable checkbox state / One enabled action toggles once. Preconditions: enabled Checkbox on SDK 28 and 33. Observable result: public clicks toggle once each, callbacks run once, private primitive and duplicate label are excluded from traversal. Evidence boundary: host Android semantics; existing touch tests separately cover touch behavior.

# Gate: checkbox-disabled-accessibility-toggle

`./gradlew :testUnit --tests 'ru.voboost.components.checkbox.CheckboxAccessibilityTestUnit.disabledAccessibilityClickDoesNotToggleOrCallBack' --offline`

Gate contract: Maps: Observable checkbox state / Disabled action does not toggle. Preconditions: checked disabled Checkbox on SDK 28 and 33. Observable result: accessibility click retains checked state and emits no callback. Evidence boundary: host Android semantics, not emulator acceptance.
