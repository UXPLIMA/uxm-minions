package com.uxplima.minions.adapter.inbound;

import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class HandsOver {

    private HandsOver() {}

    public static boolean roomFor(Player player) {
        Objects.requireNonNull(player, "player");
        for (ItemStack slot : player.getInventory().getStorageContents()) {
            if (slot == null || slot.getType() == Material.AIR) {
                return true;
            }
        }
        return false;
    }
}
