## Why

`demoPixelVerify` rejects every report below 95%, while the canonical visual-regression contract
explicitly accepts stable values below 95% and fails only when a match drops below its recorded
hardware baseline. The task therefore disagrees with both `:demo-pixel:test` and the documented
meaning of known Robolectric-versus-hardware differences.

## What Changes

- Remove the fixed 95% threshold from `demoPixelVerify`.
- Keep `demoPixelSave`/pixel tests as the primary regression comparison.
- Make the post-check reject only reports that explicitly record `FAIL: Match got WORSE!`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `visual-regression`: Apply the baseline-relative rule consistently to the convenience verify task.

## Impact

Only `src/demo-pixel/build.gradle.kts`, the visual-regression spec, and build documentation are
affected. Hardware originals and recorded baselines remain unchanged.
