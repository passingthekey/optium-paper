# Changelog

All notable changes to Optium are documented here.

## [1.2.1]

### Added
- Smoothed tick sampling with a configurable `sampleWindowSize` window.
- Adaptive `spawn_radius` gamerule (`adaptiveSpawnRadius`, `minimumSpawnRadius`).
- Adaptive `max_entity_cramming` gamerule (`adaptiveEntityCramming`, `entityCrammingStep`, `minimumMaxEntityCramming`).
- Spawn pacing now applies to every `SpawnCategory`, not only monsters and animals.
- Cleanup of lagging experience orbs alongside dropped items (`cleanupLaggingExperienceOrbs`).
- Per-player view distance and simulation distance clamping (`adaptivePlayerViewDistance`, `adaptivePlayerSimulationDistance`).
- `/optium report` diagnostics: sampling statistics, TPS history, current plan and active features.
- Tab completion for `/optium`.

### Changed
- Configuration model, adaptive policy, sampling window and tuning maths moved into the shared `optium-core` library. The plugin is now split into focused classes (`PerformanceMonitor`, `WorldTuner`, `PlayerViewAdapter`, `DropCleaner`, `OptiumCommand`).
- All world, gamerule and player settings are captured and restored when the plugin disables.

## [1.2.0]

### Added
- Initial public release: adaptive view distance, simulation distance, random tick speed, spawn limits, spawn pacing and lagging drop cleanup.
- Shared core library dependency resolved through Paper's `libraries:` mechanism.
