package com.uxplima.minions.adapter.outbound.tool;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import com.uxplima.minions.application.port.GivenTools;
import com.uxplima.uxmlib.item.ItemText;

public final class ToolItems {

    private ToolItems() {}

    private static final PersistentDataType<Integer, Integer> LEVEL = PersistentDataType.INTEGER;

    public static GivenTools.Given given(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        String written = ItemText.write(stack);
        return new GivenTools.Given(written, stack.getType().name(), enchantmentsOf(stack));
    }

    public static Optional<ItemStack> item(String written) {
        Objects.requireNonNull(written, "written");
        return ItemText.read(written);
    }

    public static GivenTools.Given read(String written) {
        Objects.requireNonNull(written, "written");
        return ItemText.read(written).map(ToolItems::given).orElseGet(GivenTools.Given::none);
    }

    public static Map<String, Integer> enchantmentsOf(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        Map<String, Integer> levels = new HashMap<>();
        if (!stack.hasItemMeta()) {
            return Map.copyOf(levels);
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return Map.copyOf(levels);
        }
        for (Map.Entry<Enchantment, Integer> held : meta.getEnchants().entrySet()) {
            put(levels, held.getKey(), held.getValue());
        }
        if (meta instanceof EnchantmentStorageMeta book) {
            for (Map.Entry<Enchantment, Integer> held : book.getStoredEnchants().entrySet()) {
                put(levels, held.getKey(), held.getValue());
            }
        }
        readCustom(meta, levels);
        return Map.copyOf(levels);
    }

    private static void put(Map<String, Integer> levels, Enchantment enchantment, int level) {
        String key = enchantment.getKey().toString();
        levels.merge(key, level, Math::max);
        levels.merge(enchantment.getKey().getKey(), level, Math::max);
    }

    private static void readCustom(ItemMeta meta, Map<String, Integer> levels) {
        meta.getPersistentDataContainer().getKeys().forEach(key -> {
            Integer level = meta.getPersistentDataContainer().get(key, LEVEL);
            if (level != null && level > 0) {
                levels.merge(key.toString(), level, Math::max);
                levels.merge(key.getKey(), level, Math::max);
            }
        });
    }
}
