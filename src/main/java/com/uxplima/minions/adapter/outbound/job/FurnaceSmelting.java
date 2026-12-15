package com.uxplima.minions.adapter.outbound.job;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;

import com.uxplima.minions.application.port.Smelting;
import com.uxplima.minions.domain.stock.StockItem;

public final class FurnaceSmelting implements Smelting {

    public static final String NONE = "none";

    private final Map<String, StockItem> table;

    private FurnaceSmelting(Map<String, StockItem> table) {
        this.table = Map.copyOf(table);
    }

    public static FurnaceSmelting of(Server server, Map<String, String> overrides) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(overrides, "overrides");
        Map<String, StockItem> table = new HashMap<>();
        Iterator<Recipe> recipes = server.recipeIterator();
        while (recipes.hasNext()) {
            Recipe recipe = recipes.next();
            if (recipe instanceof FurnaceRecipe furnace) {
                record(table, furnace);
            }
        }
        applyOverrides(table, overrides);
        return new FurnaceSmelting(table);
    }

    @Override
    public List<StockItem> cook(List<StockItem> raw) {
        Objects.requireNonNull(raw, "raw");
        List<StockItem> cooked = new ArrayList<>(raw.size());
        for (StockItem item : raw) {
            StockItem result = table.get(item.material().toUpperCase(Locale.ROOT));
            if (result == null) {
                cooked.add(item);
                continue;
            }
            cooked.add(new StockItem(result.material(), item.amount() * result.amount()));
        }
        return List.copyOf(cooked);
    }

    private static void record(Map<String, StockItem> table, FurnaceRecipe furnace) {
        ItemStack result = furnace.getResult();
        if (result.getType() == Material.AIR) {
            return;
        }
        StockItem made = new StockItem(result.getType().name(), Math.max(1, result.getAmount()));
        for (Material input : inputsOf(furnace)) {
            table.put(input.name(), made);
        }
    }

    private static List<Material> inputsOf(FurnaceRecipe furnace) {
        RecipeChoice choice = furnace.getInputChoice();
        List<Material> inputs = new ArrayList<>();
        if (choice instanceof RecipeChoice.MaterialChoice materials) {
            inputs.addAll(materials.getChoices());
        } else if (choice instanceof RecipeChoice.ExactChoice exact) {
            for (ItemStack stack : exact.getChoices()) {
                inputs.add(stack.getType());
            }
        }
        return inputs;
    }

    private static void applyOverrides(Map<String, StockItem> table, Map<String, String> overrides) {
        overrides.forEach((from, to) -> {
            String input = from.trim().toUpperCase(Locale.ROOT);
            if (NONE.equalsIgnoreCase(to.trim())) {
                table.remove(input);
                return;
            }
            Material result = Material.matchMaterial(to.trim());
            if (result == null) {
                return;
            }
            table.put(input, new StockItem(result.name(), 1));
        });
    }
}
