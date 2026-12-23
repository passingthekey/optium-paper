# Architecture

Optium is split into four shared library modules and a Paper platform adapter (this repository).

## Modules

All modules are published on Maven Central under `io.github.passingthekey` and declared in `plugin.yml`:

```yaml
libraries:
  - io.github.passingthekey:optium-config:1.2.2
  - io.github.passingthekey:optium-policy:1.2.2
  - io.github.passingthekey:optium-metrics:1.2.2
  - io.github.passingthekey:optium-core:1.2.2
```

Paper's plugin loader downloads the coordinates (and their POM-declared dependencies) from Maven Central into the server's `libraries/` folder and adds them to the plugin's classpath before `onEnable`. They are `compileOnly` dependencies of this project and are never shaded into the plugin jar.

### `optium-config`

| Class | Responsibility |
|---|---|
| `OptiumConfig` | Configuration schema: defaults, JSON load/save, validation and accessors for every tuning option. |

### `optium-policy`

| Class | Responsibility |
|---|---|
| `AdaptivePolicy` | The adaptive state machine: retreat/recovery thresholds, sample counters and distance bounds. |
| `TickWindow` | Rolling average used to smooth samples. |
| `TuningPlan` | Immutable result of one sample: target distances, reduction steps, pacing multiplier, plus the `reduce` / `scaleTicks` helpers. |

### `optium-metrics`

| Class | Responsibility |
|---|---|
| `TpsWindow` | Bounded rolling TPS history with current, minimum and average accessors. |

### `optium-core`

| Class | Responsibility |
|---|---|
| `OptiumCore` | Public entry point: `init(Plugin)`, `newEngine(OptiumConfig)`, `newAdaptivePolicy(AdaptivePolicy.Settings)`. |
| `OptimizationEngine` | Smooths raw tick-time samples with `TickWindow`, runs `AdaptivePolicy` and produces a `TuningPlan`. |

## Platform adapter (`optium-paper`, this repository)

| Class | Responsibility |
|---|---|
| `OptiumPlugin` | Plugin entry point. Initializes `optium-core`, loads the config, wires the adapters together, schedules the cleanup task, registers the command and restores everything on disable. |
| `PerformanceMonitor` | Runs the sampling task: reads average tick time and TPS, keeps the `TpsWindow` history, feeds ticks into the engine and forwards the resulting `TuningPlan`. |
| `WorldTuner` | Captures the original settings of every loaded world and applies a `TuningPlan` to view distance, simulation distance, gamerules, spawn limits and spawn pacing. Restores the captured settings on disable. |
| `PlayerViewAdapter` | Listener that clamps each online player's view and simulation distances to the current plan and restores them on leave/disable. |
| `DropCleaner` | Removes dropped items and experience orbs older than the configured age while the policy is throttled. |
| `OptiumCommand` | `/optium status`, `/optium report`, `/optium reload`, `/optium help` and tab completion. |

## Data flow

1. `PerformanceMonitor` samples `Bukkit.getAverageTickTime()` every `sampleIntervalTicks` and records TPS in `TpsWindow`.
2. `OptimizationEngine.sample(...)` averages the sample into `TickWindow`, runs `AdaptivePolicy` and builds a `TuningPlan`.
3. `OptiumPlugin.onPlan(...)` hands the plan to `WorldTuner` (worlds, gamerules, spawn limits, pacing) and `PlayerViewAdapter` (per-player distances).
4. While the plan is throttled, the scheduled `DropCleaner` pass removes old ground drops and experience orbs.
5. On disable, `WorldTuner.restoreAll()` and `PlayerViewAdapter.restoreAll()` put every captured value back.

## Update metadata

`plugin.yml` contains `github-repo: "passingthekey/optium-paper"`, the standard metadata read by PluginUpdater so it can check GitHub Releases for new Optium versions.
