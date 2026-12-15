package com.uxplima.minions.adapter.outbound.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import com.uxplima.minions.application.port.Containers;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.stock.StockItem;
import org.jspecify.annotations.Nullable;

public final class BukkitContainers implements Containers {

    private final Server server;

    public BukkitContainers(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public boolean isContainer(BlockPosition position) {
        Objects.requireNonNull(position, "position");
        return inventoryAt(position) != null;
    }

    @Override
    public boolean hasRoom(BlockPosition position, List<StockItem> items) {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(items, "items");
        Inventory inventory = inventoryAt(position);
        if (inventory == null) {
            return false;
        }
        Inventory trial = server.createInventory(null, inventory.getSize());
        trial.setContents(inventory.getContents().clone());
        return trial.addItem(stacksOf(items)).isEmpty();
    }

    @Override
    public boolean deposit(BlockPosition position, List<StockItem> items) {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(items, "items");
        Inventory inventory = inventoryAt(position);
        if (inventory == null) {
            return false;
        }
        ItemStack[] stacks = stacksOf(items);
        if (!hasRoom(position, items)) {
            return false;
        }
        Map<Integer, ItemStack> refused = inventory.addItem(stacks);
        if (refused.isEmpty()) {
            return true;
        }
        takeBack(inventory, stacksOf(items), refused);
        return false;
    }

    static void takeBack(Inventory inventory, ItemStack[] sent, Map<Integer, ItemStack> refused) {
        for (int index = 0; index < sent.length; index++) {
            ItemStack back = refused.get(index);
            int wentIn = sent[index].getAmount() - (back == null ? 0 : back.getAmount());
            if (wentIn <= 0) {
                continue;
            }
            ItemStack went = sent[index].clone();
            went.setAmount(wentIn);
            Map<Integer, ItemStack> stuck = inventory.removeItem(went);
            if (!stuck.isEmpty()) {
                System.getLogger(BukkitContainers.class.getName())
                        .log(System.Logger.Level.DEBUG, "A refused delivery could not be taken back in full");
            }
        }
    }

    private @Nullable Inventory inventoryAt(BlockPosition position) {
        World world = server.getWorld(position.world());
        if (world == null || !world.isChunkLoaded(position.chunkX(), position.chunkZ())) {
            return null;
        }
        Block block = world.getBlockAt(position.x(), position.y(), position.z());
        BlockState state = block.getState(false);
        return state instanceof Container container ? container.getInventory() : null;
    }

    private static ItemStack[] stacksOf(List<StockItem> items) {
        Map<Material, Integer> byMaterial = new HashMap<>();
        for (StockItem item : items) {
            Material material = Material.matchMaterial(item.material());
            if (material != null) {
                byMaterial.merge(material, item.amount(), Integer::sum);
            }
        }
        List<ItemStack> stacks = new ArrayList<>();
        byMaterial.forEach((material, amount) -> {
            int left = amount;
            int max = Math.max(1, material.getMaxStackSize());
            while (left > 0) {
                int size = Math.min(left, max);
                stacks.add(new ItemStack(material, size));
                left -= size;
            }
        });
        return stacks.toArray(new ItemStack[0]);
    }
}
