# Issue 068: Battery Consumption and Memory Audit

## Objective
Profile and audit battery consumption patterns, local database queries, and memory footprints during active LLM inference and BLE scanning.

## Context
Off-grid survival apps must conserve battery. Continuous BLE scanning and CPU-bound LLM tasks can drain a device within hours. We must profile battery draw and optimize database reads.

## Scope
- Conduct memory audits using Android Studio Profiler.
- Profile battery usage (mAh draw) during low, medium, and high scan intervals.
- Profile Room database query execution latencies.

## Requirements
1. Analyze CPU usage and memory footprint when the model initializes and runs inference.
2. Measure battery drain over 1 hour of background BLE scanning, and refine duty cycle constants in `Constants.kt` if drain exceeds 3% per hour.
3. Optimize Database queries: add indexes to frequently queried columns (timestamp, fingerprint).

## Dependencies
- #011: Nearby Device BLE Discovery
- #015: Local Message History Persistence
- #046: Offline LLM Inference Engine

## Parallel Work
- Can be worked on in parallel with release preparation files.

## Acceptance Criteria
- Profile records added to documentation.
- Database query times remain under 50ms for tables containing 1000 items.
- Active background battery consumption is within target metrics.

## Testing
- Execute profile traces using Android Studio Profiler tools.

## Definition of Done
- [ ] Profiler trace logs recorded.
- [ ] Database query optimizations complete.
- [ ] Duty cycles validated.

## Out of Scope
- Code refactoring of non-performance items.

## Suggested commit message
`perf: profile BLE battery drain and optimize Room database query indexes`
