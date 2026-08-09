## Why

Several localized component setters retain caller-owned mutable maps, while `RadioButton` and
`SelectOption` copy labels into `HashMap`. A caller mutation can therefore change later rendering
without another setter call, and missing-language fallback can lose the caller's iteration order or
stop at a null entry. This contradicts the shared localization contract already followed by
`Text`, `Hint`, `Section`, `SectionPopup`, and `TabItem`.

## What Changes

- Snapshot localized maps at every affected public setter and model-constructor boundary.
- Preserve caller iteration order and expose defensive label copies from option models.
- Resolve exact language, then the first non-null stable fallback, then the component's existing
  explicit empty/default value.
- Add regression tests covering caller mutation, null-first fallback, and stable option order.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `localization`: Clarify that the shared snapshot and fallback rule applies to all localized
  component setters and option models.

## Impact

Affected implementation is limited to `Button`, `Buttons`, `Checkbox`, `Radio`, `RadioButton`,
`Select`, `SelectOption`, and `SelectPrimitive`, plus their unit tests. Public signatures and
fixed-pixel rendering geometry do not change.
