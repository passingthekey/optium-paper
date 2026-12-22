# Changelog

All notable changes to Optium are documented here.

## [1.2.2]

### Added
- Smoothed tick sampling with a configurable `sampleWindowSize` window.
- Adaptive `spawn_radius` gamerule (`adaptiveSpawnRadius`, `minimumSpawnRadius`).
- Adaptive `max_entity_cramming` gamerule (`adaptiveEntityCramming`, `entityCrammingStep`, `minimumMaxEntityCramming`).
- Spawn pacing now applies to every `SpawnCategory`, not only monsters and animals.
- Cleanup of lagging experience orbs alongside dropped items (`cleanupLaggingExperienceOrbs`).
- Per-player view distance and simulation distance clamping (`adaptivePlayerViewDistance`, `adaptivePlayerSimulationDistance`).
- `/optium report` diagnostics: sampling statistics, TPS history, current plan and active features.
- Tab completion for `/optium`.
- `github-repo` metadata in `plugin.yml` for PluginUpdater release checks.

### Changed
- Configuration, adaptive policy, sampling window and tuning maths live in focused classes inside the plugin (`OptiumConfig`, `OptimizationEngine`, `AdaptivePolicy`, `TuningPlan`), so Optium ships as a single self-contained jar.
- All world, gamerule and player settings are captured and restored when the plugin disables.

## [1.2.0]

### Added
- Initial public release: adaptive view distance, simulation distance, random tick speed, spawn limits, spawn pacing and lagging drop cleanup.
