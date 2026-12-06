# Expose checkbox observation

## Why

The custom checkbox renders its checked state but its accessibility node does not report it. The official emulator UI observer therefore cannot independently read checkbox state when exercising the Settings controls.

## What Changes

- Expose one public Checkbox accessibility node with current checkable, checked and enabled semantics and localized label.
- Exclude the private primitive from accessibility traversal so it cannot expose a second toggle action.
- Preserve full-row touch, callbacks, layout and Canvas rendering.

## Impact

- Affected capability: checkbox.
- Verification: colocated CheckboxAccessibilityTestUnit host tests; the emulator acceptance route remains a separate gate.
