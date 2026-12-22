# Optium

Adaptive performance control for Paper 1.21 servers — a single self-contained plugin jar.

Optium watches the server's average tick time, smooths it over a short window and adjusts the settings that cost the most when the server is busy, then restores them as the server recovers.

## Features

- **Smoothed tick sampling** — average tick time is averaged over a configurable window before the policy sees it, avoiding reactions to single-sample noise.
- **Adaptive view distance** — steps the world view distance down after consecutive overloaded samples and back up after a sustained healthy period.
- **Adaptive simulation distance** — follows the view distance down and up within its own bounds.
- **Adaptive random tick speed** — reduces the `random_tick_speed` game rule in proportion to how far the view distance has been reduced.
- **Adaptive spawn limits** — reduces monster, animal, ambient and water-animal spawn limits while the server is under pressure.
- **Adaptive spawn pacing** — stretches the ticks-per-spawn intervals for every spawn category while under pressure.
- **Adaptive spawn radius** — shrinks the `spawn_radius` game rule under pressure to cut spawn attempts.
- **Adaptive entity cramming** — lowers the `max_entity_cramming` game rule under pressure.
- **Per-player view and simulation distance cap** — clamps each online player's own view and simulation distances to the current plan (new joiners are capped immediately; originals are restored on leave/disable).
- **Lagging drops cleanup** — while the policy is backed off under load, periodically removes dropped items and experience orbs older than the configured age.
- **Diagnostics** — `/optium report` shows sampling statistics, TPS history, the current plan and which features are enabled.

All changes are captured per world and per player when the plugin enables and restored when it disables.

## Commands

| Command | Description |
|---|---|
| `/optium status` | Show current distances, gamerules, spawn limits, pacing, smoothed tick time and cleanup counters. |
| `/optium report` | Show sampling statistics, TPS history, the current plan and active features. |
| `/optium reload` | Reload `plugins/Optium/optium.json` and re-apply the settings. |
| `/optium help` | List the available subcommands. |

## Configuration

Settings live in `plugins/Optium/optium.json`. The default file is written on first start.

| Key | Default | Description |
|---|---|---|
| `viewDistance` | `10` | Maximum view distance. |
| `minimumViewDistance` | `6` | Lowest view distance the policy may step down to. |
| `simulationDistance` | `6` | Maximum simulation distance. |
| `minimumSimulationDistance` | `4` | Lowest simulation distance. |
| `adaptiveViewDistance` | `true` | Enable adaptive view/simulation distance. |
| `adaptiveSimulationDistance` | `true` | Move simulation distance together with view distance. |
| `highTickTimeMs` | `45.0` | Smoothed tick time at or above which a sample counts as overloaded. |
| `recoveryTickTimeMs` | `32.0` | Smoothed tick time at or below which a sample counts as healthy. |
| `overloadedSamplesToReduce` | `2` | Consecutive overloaded samples needed to step down. |
| `healthySamplesToIncrease` | `6` | Consecutive healthy samples needed to step up. |
| `sampleIntervalTicks` | `100` | How often the engine samples tick time. |
| `sampleWindowSize` | `5` | Number of samples averaged before the policy sees them. |
| `adaptiveRandomTickSpeed` | `true` | Scale the random tick speed game rule. |
| `minimumRandomTickSpeed` | `1` | Lowest random tick speed. |
| `adaptiveSpawnLimits` | `true` | Scale spawn limits while under pressure. |
| `spawnLimitStep` | `8` | Spawn-limit reduction per view-distance step. |
| `minimumMonsterSpawnLimit` | `20` | Lowest monster spawn limit. |
| `minimumAnimalSpawnLimit` | `5` | Lowest animal spawn limit. |
| `minimumAmbientSpawnLimit` | `1` | Lowest ambient spawn limit. |
| `minimumWaterAnimalSpawnLimit` | `2` | Lowest water-animal spawn limit. |
| `adaptiveSpawnPacing` | `true` | Stretch spawn intervals while under pressure (all spawn categories). |
| `maximumSpawnPacingMultiplier` | `8` | Maximum spawning-interval multiplier. |
| `adaptiveSpawnRadius` | `true` | Shrink the `spawn_radius` game rule while under pressure. |
| `minimumSpawnRadius` | `4` | Lowest spawn radius. |
| `adaptiveEntityCramming` | `true` | Lower the `max_entity_cramming` game rule while under pressure. |
| `entityCrammingStep` | `4` | Cramming reduction per view-distance step. |
| `minimumMaxEntityCramming` | `8` | Lowest `max_entity_cramming`. |
| `cleanupLaggingItems` | `true` | Remove old dropped items during load back-off. |
| `cleanupLaggingExperienceOrbs` | `true` | Remove old experience orbs during load back-off. |
| `itemCleanupIntervalSeconds` | `120` | Cleanup pass interval. |
| `itemCleanupMinimumAgeSeconds` | `180` | Minimum age of a drop before cleanup. |
| `adaptivePlayerViewDistance` | `true` | Clamp per-player view distance to the current plan. |
| `adaptivePlayerSimulationDistance` | `true` | Clamp per-player simulation distance to the current plan. |

## How it works

The plugin is self-contained — there are no external runtime dependencies.

| Class | Responsibility |
|---|---|
| `OptiumPlugin` | Entry point: loads the config, wires the adapters together, schedules tasks, restores everything on disable. |
| `PerformanceMonitor` | Sampling task: reads average tick time and TPS, keeps a short TPS history and forwards each sample to the engine. |
| `OptimizationEngine` / `AdaptivePolicy` / `TickWindow` | Smoothed sampling and the adaptive state machine; produces a `TuningPlan` per sample. |
| `TuningPlan` | Immutable sample result (distances, reduction steps, pacing multiplier) with the reduction/pacing helpers. |
| `OptiumConfig` | Configuration schema: defaults, JSON load/save and validation. |
| `WorldTuner` | Captures original world settings and applies a `TuningPlan` to view/simulation distance, gamerules, spawn limits and pacing. |
| `PlayerViewAdapter` | Clamps per-player view and simulation distances and restores them on leave/disable. |
| `DropCleaner` | Removes old dropped items and experience orbs while the plugin is throttled. |
| `OptiumCommand` | `/optium status`, `report`, `reload`, `help` and tab completion. |

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for details.

## Update checks

`plugin.yml` includes `github-repo: "passingthekey/optium-paper"`, the standard metadata understood by PluginUpdater, so servers running that updater can detect new Optium releases published on GitHub.

## Requirements

- Paper 1.21.x
- Java 21+

## Build

```bash
./gradlew build
```

The output jar is `build/libs/optium-paper-1.2.2.jar`. The Paper API is a `compileOnly` dependency and is not bundled.

## License

MIT — see [LICENSE](LICENSE).
