## 1. Listener lifecycle

- [x] 1.1 Track latest selected-panel and lift callbacks in reconciler-owned holders.
- [x] 1.2 Pass null for a null keyed Compose lift callback and clear the native listener slot.

## 2. Verification

- [x] 2.1 Add keyed Compose tests for callback replacement and physical listener clearing.
- [x] 2.2 Run strict OpenSpec validation and focused Screen tests.
- [x] 2.3 Run the complete repository gate matrix and archive the change.
