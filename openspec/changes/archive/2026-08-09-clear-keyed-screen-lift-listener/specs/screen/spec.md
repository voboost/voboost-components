## MODIFIED Requirements

### Requirement: Keyed reconciliation, identity, lifecycle, and events

The implementation SHALL execute the non-composable scope DSL on every recomposition, validate
the complete tree before any native mutation, maintain a keyed handle registry per parent, and
reconcile the validated tree against the native Screen on the Android main thread. Stable key
plus stable node type SHALL reuse the same native instance across recomposition and reorder;
stable key with a changed node type SHALL release the old handle before the new type is created
(so a mid-mutation throw never leaves a half-released registry). Reorder SHALL move retained
Views without recreating them. Every property update SHALL apply, including nullable
`A -> null -> B` resets. The root Screen SHALL own theme/language authority and propagate to
descendants. One stable native listener adapter per handle SHALL read the latest callback through
a mutable latest-callback holder created once with the handle (not recreated per recomposition);
a non-composable node DSL cannot call `rememberUpdatedState` per arbitrary node. The keyed root
Screen's stable selected-panel and lift listener adapters SHALL likewise read reconciler-owned
latest-callback holders, and a null lift callback SHALL physically clear the native Screen's
listener slot. Consumer and internal listeners SHALL be cleared before a removed node is
detached. `nativeView.onRelease` SHALL run exactly once when its node leaves the tree or the
registry releases. The entire registry SHALL release from `AndroidView.onRelease`. Registry and
row-handle state SHALL live on the reconciler instance (no module-level static state) so an
errored or disposed composition can never leak into another. Validation failures (unknown
`selectedPanelKey`, duplicate/empty keys) SHALL throw `IllegalArgumentException` reporting the
parent path and offending key before any native View is created or mutated.

#### Scenario: stable identity survives reorder

- **WHEN** the content lambda reorders two children that keep the same key and node type
- **THEN** the same native instances are retained and only their order changes

#### Scenario: type change releases then creates after validation

- **WHEN** a child keeps its key but its node type changes
- **THEN** the old native instance is released and the new type is created, leaving exactly one
  child of the new type

#### Scenario: latest callback is reached without recreating the listener

- **WHEN** a leaf callback is swapped on recomposition
- **THEN** the single retained native listener adapter dispatches the latest lambda

#### Scenario: controlled value is authoritative on reconciliation

- **WHEN** a native touch updates a control optimistically without changing caller state and a
  later recomposition runs
- **THEN** reconciliation restores the caller-supplied controlled value

#### Scenario: nativeView lifecycle is factory-once, update-every, onRelease-once

- **WHEN** a `nativeView` node is created, recomposed, and then removed
- **THEN** its `factory` runs once, `update` runs on every reconciliation, and `onRelease` runs
  exactly once

#### Scenario: validation rejects bad input before mutation

- **WHEN** the content lambda declares an unknown `selectedPanelKey` or a duplicate key
- **THEN** `IllegalArgumentException` is thrown with the parent path and key before any native
  View is created or mutated

#### Scenario: Keyed lift callback becomes null

- **WHEN** keyed Compose Screen recomposes from a non-null `onScreenLift` callback to null
- **THEN** the underlying native Screen's lift-listener slot is set to null
- **AND** later native lift-state changes cannot invoke the removed callback

#### Scenario: Keyed Screen-level callback is replaced

- **WHEN** keyed Compose Screen recomposes with a new selected-panel or lift callback
- **THEN** the retained native listener adapter dispatches only through the latest callback
