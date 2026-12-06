## Tasks

- [x] Apply and strictly validate the checkbox observation contract before implementation.
- [x] Add colocated regressions and reproduce the missing semantics on current source.
- [x] Expose one public checkable node without a duplicate primitive toggle.
- [x] Run focused component behavior and style checks; retain host evidence.
- [x] Synchronize paired usage documentation after verification.

Host evidence: 6 new SDK28/33 semantic cases reproduced 4 failures before the fix, then all 6 passed; 17 existing touch/callback cases and spotlessJavaCheck passed. Android lint was attempted and blocked by missing offline artifacts. No rendering code changed and no full rendering gate was run. Emulator acceptance remains unrun.

Archived change records are not retained in this repository (owner decision of 2026-12-06); this completed change stays under `openspec/changes/`.
