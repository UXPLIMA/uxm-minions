package com.uxplima.minions.adapter.inbound.gui;

import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

final class HeldItems {

    private HeldItems() {}

    static boolean takeOne(PlayerInventory inventory, Material material) {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(material, "material");
        ItemStack[] slots = inventory.getStorageContents();
        for (int slot = 0; slot < slots.length; slot++) {
            ItemStack stack = slots[slot];
            if (stack == null || stack.getType() != material) {
                continue;
            }
            if (stack.getAmount() > 1) {
                stack.setAmount(stack.getAmount() - 1);
                inventory.setItem(slot, stack);
            } else {
                inventory.setItem(slot, null);
            }
            return true;
        }
        return false;
    }
}
