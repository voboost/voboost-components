## Why

The keyed Compose `Screen` overload always passes a non-null wrapper lambda into its reconciler,
even when the public `onScreenLift` argument is null. Callback behavior appears inert because the
wrapper checks a latest-state holder, but the native listener slot remains installed, contradicting
the documented physical-clear lifecycle contract and unnecessarily retaining the composition
bridge.

## What Changes

- Pass null into the reconciler whenever keyed `Screen.onScreenLift` is null.
- Make the reconciler's stable Screen-level listener adapters read explicit latest-callback holders.
- Add keyed-Compose regression coverage for latest callback dispatch and physical null clearing.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `screen`: Make the keyed Compose overload's nullable lift-listener lifecycle explicit.

## Impact

Only the keyed Compose `Screen` bridge/reconciler and its unit tests change. Native Screen public
signatures, rendering, layout, and the compatibility array-based Compose overload are unchanged.
