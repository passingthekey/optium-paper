package dev.optium.paper;

import dev.optium.core.OptiumConfig;
import dev.optium.core.TuningPlan;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Paper supports per-player view and simulation distances. While the engine is
 * throttled this adapter clamps each player's distances to the current plan so
 * chunk sending and simulation load drop immediately per client, without
 * waiting for a world-wide change to propagate. Original values are restored
 * when the player leaves or the plugin disables.
 */
final class PlayerViewAdapter implements Listener {
    private static final class PlayerDefaults {
        int viewDistance;
        int simulationDistance;
    }

    private final OptiumPlugin plugin;
    private final Map<UUID, PlayerDefaults> defaults = new HashMap<>();

    PlayerViewAdapter(OptiumPlugin plugin) {
        this.plugin = plugin;
    }

    void applyAll(OptiumConfig config, TuningPlan plan) {
        if (config == null || plan == null) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            apply(player, config, plan);
        }
    }

    void apply(Player player, OptiumConfig config, TuningPlan plan) {
        if (player == null || config == null || plan == null) {
            return;
        }
        PlayerDefaults original = defaults.computeIfAbsent(player.getUniqueId(), key -> {
            PlayerDefaults captured = new PlayerDefaults();
            captured.viewDistance = Math.max(player.getViewDistance(), config.viewDistance());
            captured.simulationDistance = Math.max(player.getSimulationDistance(), config.simulationDistance());
            return captured;
        });
        if (config.adaptivePlayerViewDistance()) {
            int targetView = Math.min(original.viewDistance, plan.viewDistance());
            if (player.getViewDistance() != targetView) {
                player.setViewDistance(targetView);
            }
        }
        if (config.adaptivePlayerSimulationDistance()) {
            int targetSimulation = Math.min(original.simulationDistance, plan.simulationDistance());
            if (player.getSimulationDistance() != targetSimulation) {
                player.setSimulationDistance(targetSimulation);
            }
        }
    }

    void restoreAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerDefaults original = defaults.get(player.getUniqueId());
            if (original == null) {
                continue;
            }
            if (player.getViewDistance() != original.viewDistance) {
                player.setViewDistance(original.viewDistance);
            }
            if (player.getSimulationDistance() != original.simulationDistance) {
                player.setSimulationDistance(original.simulationDistance);
            }
        }
        defaults.clear();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (plugin.isReady()) {
            apply(event.getPlayer(), plugin.activeConfig(), plugin.currentPlan());
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        defaults.remove(event.getPlayer().getUniqueId());
    }
}
