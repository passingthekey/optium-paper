# Architecture

Optium is a single self-contained Paper plugin. All classes live in `dev.optium.paper`; there are no external runtime dependencies and nothing is downloaded at runtime.

## Platform layer

| Class | Responsibility |
|---|---|
| `OptiumPlugin` | Plugin entry point. Loads the config, wires the adapters together, schedules the cleanup task, registers the command and restores everything on disable. |
| `PerformanceMonitor` | Runs the sampling task: reads average tick time and TPS, keeps a short TPS history, feeds ticks into the engine and forwards the resulting `TuningPlan`. |
| `WorldTuner` | Captures the original settings of every loaded world and applies a `TuningPlan` to view distance, simulation distance, gamerules, spawn limits and spawn pacing. Restores the captured settings on disable. |
| `PlayerViewAdapter` | Listener that clamps each online player's view and simulation distances to the current plan and restores them on leave/disable. |
| `DropCleaner` | Removes dropped items and experience orbs older than the configured age while the policy is throttled. |
| `OptiumCommand` | `/optium status`, `/optium report`, `/optium reload`, `/optium help` and tab completion. |

## Policy and configuration

| Class | Responsibility |
|---|---|
| `OptiumConfig` | Configuration schema: defaults, JSON load/save, validation and accessors for every tuning option. |
| `OptiumCore` | Small factory entry point (`newEngine(OptiumConfig)`, `newAdaptivePolicy(AdaptivePolicy.Settings)`). |
| `OptimizationEngine` | Smooths raw tick-time samples and produces a `TuningPlan` from them. |
| `AdaptivePolicy` | The adaptive state machine: retreat/recovery thresholds, sample counters and distance bounds. |
| `TickWindow` | Rolling average used to smooth samples. |
| `TuningPlan` | Immutable result of one sample: target distances, reduction steps, pacing multiplier, plus the `reduce` / `scaleTicks` helpers the adapter uses. |

## Data flow

1. `PerformanceMonitor` samples `Bukkit.getAverageTickTime()` every `sampleIntervalTicks` and records TPS for the report.
2. `OptimizationEngine.sample(...)` averages the sample into `TickWindow`, runs `AdaptivePolicy` and builds a `TuningPlan`.
3. `OptiumPlugin.onPlan(...)` hands the plan to `WorldTuner` (worlds, gamerules, spawn limits, pacing) and `PlayerViewAdapter` (per-player distances).
4. While the plan is throttled, the scheduled `DropCleaner` pass removes old ground drops and experience orbs.
5. On disable, `WorldTuner.restoreAll()` and `PlayerViewAdapter.restoreAll()` put every captured value back.

## Update metadata

`plugin.yml` contains `github-repo: "passingthekey/optium-paper"`, the standard metadata read by PluginUpdater so it can check GitHub Releases for new Optium versions.
