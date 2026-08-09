## 1. Localized input ownership

- [x] 1.1 Snapshot localized maps in Button, Buttons, Checkbox, Radio, and Select setters.
- [x] 1.2 Preserve stable iteration order in RadioButton and SelectOption.
- [x] 1.3 Snapshot Select popup button maps and use the shared fallback rule.

## 2. Resolution and verification

- [x] 2.1 Replace ad-hoc `getOrDefault` resolution with exact/first-non-null/default resolution.
- [x] 2.2 Add focused unit regression tests for mutation isolation and stable null-skipping fallback.
- [x] 2.3 Run strict OpenSpec validation and the affected unit-test gates.
- [x] 2.4 Run the repository's complete verification matrix and archive the change.
