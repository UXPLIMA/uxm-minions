package com.uxplima.minions.adapter.outbound.job;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.inventory.ItemStack;

import com.uxplima.minions.application.port.JobRunner;
import com.uxplima.minions.application.port.WorkArea;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionLevel;
import com.uxplima.minions.domain.MinionType;
import com.uxplima.minions.domain.stock.StockItem;
import com.uxplima.uxmlib.content.ContentNames;
import org.jspecify.annotations.Nullable;

final class BlockJobs {

    private static final int TREE_CAP_MULTIPLIER = 8;

    private BlockJobs() {}

    static JobRunner.Yield mine(
            World world, Minion minion, MinionType type, MinionLevel level, WorkArea area, @Nullable ItemStack tool) {
        List<StockItem> taken = new ArrayList<>();
        BlockPosition front = minion.target();
        for (int step = 0; step < level.range(); step++) {
            BlockPosition where = front.offset(
                    minion.facing().stepX() * step, 0, minion.facing().stepZ() * step);
            if (!area.covers(where.x(), where.z())) {
                continue;
            }
            Block block = BukkitJobRunner.blockAt(world, where);
            if (block == null || block.getType().isAir()) {
                continue;
            }
            if (!type.targets(ContentNames.upperOf(block))) {
                continue;
            }
            taken.addAll(BukkitJobRunner.dropsOf(block, tool));
            block.setType(Material.AIR, false);
        }
        return taken.isEmpty() ? JobRunner.Yield.blocked(BukkitJobRunner.NOTHING_TO_DO) : JobRunner.Yield.of(taken);
    }

    static JobRunner.Yield chop(
            World world, Minion minion, MinionType type, MinionLevel level, WorkArea area, @Nullable ItemStack tool) {
        Block start = BukkitJobRunner.blockAt(world, minion.target());
        if (start == null || !area.covers(start.getX(), start.getZ()) || !type.targets(ContentNames.upperOf(start))) {
            boolean sapling = start != null && org.bukkit.Tag.SAPLINGS.isTagged(start.getType());
            return JobRunner.Yield.blocked(sapling ? BukkitJobRunner.TREE_GROWING : BukkitJobRunner.NOTHING_TO_DO);
        }
        Material sapling = saplingFor(start.getType());
        BlockPosition stump = minion.target();
        int cap = level.range() * TREE_CAP_MULTIPLIER;

        List<StockItem> taken = new ArrayList<>();
        Set<Block> seen = new LinkedHashSet<>();
        Deque<Block> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty() && taken.size() < cap) {
            Block block = queue.poll();
            if (!seen.add(block)
                    || !area.covers(block.getX(), block.getZ())
                    || !type.targets(ContentNames.upperOf(block))) {
                continue;
            }
            taken.addAll(BukkitJobRunner.dropsOf(block, tool));
            block.setType(Material.AIR, false);
            for (Block neighbour : neighboursOf(world, block)) {
                queue.add(neighbour);
            }
        }
        if (taken.isEmpty()) {
            return JobRunner.Yield.blocked(BukkitJobRunner.NOTHING_TO_DO);
        }
        Block base = BukkitJobRunner.blockAt(world, stump);
        if (sapling != null && base != null && base.getType().isAir()) {
            base.setType(sapling, false);
        }
        return JobRunner.Yield.of(taken);
    }

    static JobRunner.Yield harvest(
            World world, Minion minion, MinionType type, MinionLevel level, WorkArea area, @Nullable ItemStack tool) {
        List<StockItem> taken = new ArrayList<>();
        boolean growing = false;
        int range = level.range();
        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                BlockPosition where = minion.position().offset(dx, 0, dz);
                if (!area.covers(where.x(), where.z())) {
                    continue;
                }
                Block block = BukkitJobRunner.blockAt(world, where);
                if (block == null || !type.targets(ContentNames.upperOf(block))) {
                    continue;
                }
                if (!isRipe(block)) {
                    growing = true;
                    continue;
                }
                Material crop = block.getType();
                taken.addAll(BukkitJobRunner.dropsOf(block, tool));
                block.setType(Material.AIR, false);
                block.setType(crop, false);
                resetAge(block);
            }
        }
        if (taken.isEmpty()) {
            return JobRunner.Yield.blocked(growing ? BukkitJobRunner.GROWING : BukkitJobRunner.NOTHING_TO_DO);
        }
        return JobRunner.Yield.of(taken);
    }

    static JobRunner.Yield fish(World world, Minion minion, MinionType type, MinionLevel level, WorkArea area) {
        int range = level.range();
        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                BlockPosition where = minion.position().offset(dx, 0, dz);
                if (!area.covers(where.x(), where.z())) {
                    continue;
                }
                Block block = BukkitJobRunner.blockAt(world, where);
                if (block != null && block.getType() == Material.WATER) {
                    return LootTables.roll(type, level)
                            .map(caught -> JobRunner.Yield.of(List.of(caught)))
                            .orElseGet(() -> JobRunner.Yield.blocked(BukkitJobRunner.NOTHING_TO_DO));
                }
            }
        }
        return JobRunner.Yield.blocked("no-water");
    }

    private static List<Block> neighboursOf(World world, Block block) {
        List<Block> around = new ArrayList<>(6);
        int[][] steps = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int[] step : steps) {
            int x = block.getX() + step[0];
            int y = block.getY() + step[1];
            int z = block.getZ() + step[2];
            if (world.isChunkLoaded(Math.floorDiv(x, 16), Math.floorDiv(z, 16))) {
                around.add(world.getBlockAt(x, y, z));
            }
        }
        return around;
    }

    private static boolean isRipe(Block block) {
        return block.getBlockData() instanceof Ageable age && age.getAge() >= age.getMaximumAge();
    }

    private static void resetAge(Block block) {
        if (block.getBlockData() instanceof Ageable age) {
            age.setAge(0);
            block.setBlockData(age, false);
        }
    }

    private static @Nullable Material saplingFor(Material log) {
        String name = log.name().replace("_LOG", "_SAPLING").replace("_STEM", "_FUNGUS");
        return Material.matchMaterial(name);
    }
}
