# Architecture

Optium is made of two modules.

## `optium-paper` (this repository)

The Paper platform adapter. It owns everything that talks to the Bukkit/Paper API:

| Class | Responsibility |
|---|---|
| `OptiumPlugin` | Plugin entry point. Loads the config, wires the adapters together, schedules the cleanup task, registers the command and restores everything on disable. |
| `PerformanceMonitor` | Runs the sampling task: reads average tick time and TPS, keeps a short TPS history, feeds ticks into the engine and forwards the resulting `TuningPlan`. |
| `WorldTuner` | Captures the original settings of every loaded world and applies a `TuningPlan` to view distance, simulation distance, gamerules, spawn limits and spawn pacing. Restores the captured settings on disable. |
| `PlayerViewAdapter` | Listener that clamps each online player's view and simulation distances to the current plan and restores them on leave/disable. |
| `DropCleaner` | Removes dropped items and experience orbs older than the configured age while the policy is throttled. |
| `OptiumCommand` | `/optium status`, `/optium report`, `/optium reload`, `/optium help` and tab completion. |

## `optium-core`

A separate library (`io.github.passingthekey:optium-core`, published to Maven Central). It owns the platform-independent parts:

| Class | Responsibility |
|---|---|
| `OptiumConfig` | Configuration schema: defaults, JSON load/save, validation and accessors for every tuning option. |
| `OptimizationEngine` | Smooths raw tick-time samples and produces a `TuningPlan` from them. |
| `AdaptivePolicy` | The adaptive state machine: retreat/recovery thresholds, sample counters and distance bounds. |
| `TickWindow` | Rolling average used to smooth samples. |
| `TuningPlan` | Immutable result of one sample: target distances, reduction steps, pacing multiplier, plus the `reduce` / `scaleTicks` helpers the adapter uses. |
| `OptiumCore` | Public entry point: `newEngine(OptiumConfig)` and `newAdaptivePolicy(AdaptivePolicy.Settings)`. |

## Dependency wiring

`optium-core` is declared in `plugin.yml`:

```yaml
libraries:
  - io.github.passingthekey:optium-core:1.2.2
```

Paper's plugin loader downloads the artifact (and its POM-declared dependencies) from Maven Central into the server's `libraries/` folder and adds it to the plugin's classpath before `onEnable`. In this project it is a `compileOnly` dependency: it is not shaded or relocated into the plugin jar, so the published plugin stays small and the core library can be updated or reused independently.

Why the split exists:

- Other Optium platform adapters can reuse the same configuration model and policy engine.
- The numeric tuning rules and config validation live in one place instead of being copied into every adapter.
- The plugin's own code stays focused on Paper API calls (worlds, gamerules, players and entities).
