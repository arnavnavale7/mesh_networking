# Issue 005: Hilt Dependency Injection Framework Alignment

## Objective
Implement clean Hilt Dependency Injection bindings across all modules, and remove the temporary static `MeshServiceBridge` in favor of Hilt injection.

## Context
Dependency Injection must be standardized to allow clean unit testing. Background components like `MeshService` should use constructor or field injection instead of temporary static bridges.

## Scope
- Integrate Hilt in `:transport`, `:mesh`, and `:core` modules.
- Refine Hilt module definitions in `di` subpackage of `:app`.
- Update `MeshService` to use `@AndroidEntryPoint` and field inject `MeshRouter` and `Transport` list.

## Requirements
1. Bind BLE and Wi-Fi Direct transports dynamically inside Hilt's `TransportModule`.
2. Configure `MeshService` to retrieve instances via `@AndroidEntryPoint`.
3. Eliminate `MeshServiceBridge` object.

## Dependencies
- #004: Module and Package Structure Alignment

## Parallel Work
- Can be worked on in parallel with #006.

## Acceptance Criteria
- App compiles and runs with Hilt successfully.
- MeshService initializes and starts up using injected components.

## Testing
- Verify app launches and foreground service starts successfully without ClassCastException or Injection errors.

## Definition of Done
- [ ] Static bridges removed.
- [ ] MeshService Hilt entry point configured.
- [ ] Modules inject dependency graphs cleanly.

## Out of Scope
- Implementing UI changes or adding new databases.

## Suggested commit message
`refactor: integrate Hilt injection into MeshService and remove bridge`
