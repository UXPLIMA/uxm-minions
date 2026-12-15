package com.uxplima.minions.adapter.outbound.world;

import org.bukkit.Material;

import com.uxplima.minions.application.port.Durability;

public final class BukkitDurability implements Durability {

    @Override
    public int of(String material) {
        if (material == null || material.isBlank()) {
            return 0;
        }
        Material found = Material.matchMaterial(material);
        return found == null ? 0 : found.getMaxDurability();
    }
}
