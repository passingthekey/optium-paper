package dev.optium.paper;

import dev.optium.core.OptiumConfig;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;

/**
 * Removes accumulated ground drops while the adaptive engine is backed off.
 * Dropped items and experience orbs have no owners and pile up quickly when
 * farms, grinders or mining sessions are running, so removing the oldest ones
 * is an inexpensive way to cut entity ticking cost during overload.
 */
final class DropCleaner {
    private long itemsRemoved;
    private long orbsRemoved;

    void run(OptiumConfig config) {
        if (config == null) {
            return;
        }
        int minimumAgeTicks = Math.max(200, config.itemCleanupMinimumAgeSeconds() * 20);
        for (World world : Bukkit.getWorlds()) {
            if (config.cleanupLaggingItems()) {
                for (Item item : world.getEntitiesByClass(Item.class)) {
                    if (item.getTicksLived() >= minimumAgeTicks) {
                        item.remove();
                        itemsRemoved++;
                    }
                }
            }
            if (config.cleanupLaggingExperienceOrbs()) {
                for (ExperienceOrb orb : world.getEntitiesByClass(ExperienceOrb.class)) {
                    if (orb.getTicksLived() >= minimumAgeTicks) {
                        orb.remove();
                        orbsRemoved++;
                    }
                }
            }
        }
    }

    long itemsRemoved() {
        return itemsRemoved;
    }

    long orbsRemoved() {
        return orbsRemoved;
    }
}
