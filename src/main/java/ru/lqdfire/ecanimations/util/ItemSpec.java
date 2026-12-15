package ru.lqdfire.ecanimations.util;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Fully configurable item parser used for menu content, spinner cosmetic items and hologram icons. */
public final class ItemSpec {

    private ItemSpec() {}

    @NotNull
    public static ItemStack parse(@Nullable ConfigurationSection section) {
        if (section == null) return new ItemStack(Material.AIR);

        String materialRaw = section.getString("material", section.getString("item", "STONE"));
        Material material = resolveMaterial(materialRaw);
        int amount = Math.max(1, section.getInt("amount", section.getInt("count", 1)));
        ItemStack stack = new ItemStack(material, amount);
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;

        String name = section.getString("name", section.getString("display_name", null));
        if (name != null && !name.isBlank()) meta.displayName(TextUtil.component(name));

        List<String> loreRaw = section.getStringList("lore");
        if (!loreRaw.isEmpty()) {
            meta.lore(loreRaw.stream().map(TextUtil::component).toList());
        }

        ConfigurationSection enchants = section.getConfigurationSection("enchantments");
        if (enchants != null) {
            for (String key : enchants.getKeys(false)) {
                Enchantment enchantment = resolveEnchantment(key);
                if (enchantment == null) continue;
                meta.addEnchant(enchantment, Math.max(1, enchants.getInt(key, 1)), true);
            }
        }

        if (section.getBoolean("glow", false)) {
            Enchantment glow = resolveEnchantment("unbreaking");
            if (glow != null) meta.addEnchant(glow, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }

        if (section.contains("custom-model-data")) {
            meta.setCustomModelData(section.getInt("custom-model-data"));
        }

        for (String flag : section.getStringList("flags")) {
            try {
                meta.addItemFlags(ItemFlag.valueOf(flag.replace('.', '_').toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
            }
        }

        stack.setItemMeta(meta);
        return stack;
    }

    /** Writes every supported item field back into YAML so generated profiles are fully editable. */
    public static void write(@NotNull ConfigurationSection section, @Nullable ItemStack stack) {
        if (stack == null || stack.getType() == Material.AIR) {
            section.set("material", "AIR");
            return;
        }
        section.set("material", stack.getType().getKey() == null ? stack.getType().name() : stack.getType().getKey().toString());
        section.set("amount", stack.getAmount());

        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return;

        if (meta.displayName() != null) section.set("name", TextUtil.serialize(meta.displayName()));
        if (meta.lore() != null && !meta.lore().isEmpty()) {
            section.set("lore", meta.lore().stream().map(TextUtil::serialize).toList());
        }
        Map<String, Object> enchants = new LinkedHashMap<>();
        meta.getEnchants().forEach((enchantment, level) -> enchants.put(
            enchantment.getKey() == null ? String.valueOf(enchantment) : enchantment.getKey().toString(), level));
        if (!enchants.isEmpty()) section.set("enchantments", enchants);
        if (meta.hasCustomModelData()) section.set("custom-model-data", meta.getCustomModelData());
        List<String> flags = meta.getItemFlags().stream().map(Enum::name).toList();
        if (!flags.isEmpty()) section.set("flags", flags);
    }

    @NotNull
    public static Map<String, Object> placeholderMap(@NotNull String key, @NotNull ItemStack item, double chance) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", key);
        map.put("item", item);
        map.put("chance", chance);
        return map;
    }

    @Nullable
    private static Material resolveMaterial(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return Material.STONE;
        String clean = raw.trim();
        if (clean.contains(":")) clean = clean.substring(clean.indexOf(':') + 1);
        Material material = Material.matchMaterial(clean.toUpperCase(Locale.ROOT));
        if (material != null) return material;
        try {
            return org.bukkit.Registry.MATERIAL.get(org.bukkit.NamespacedKey.fromString(raw.toLowerCase(Locale.ROOT)));
        } catch (Throwable ignored) {
            return Material.STONE;
        }
    }

    @Nullable
    private static Enchantment resolveEnchantment(@NotNull String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        String clean = lower.contains(":") ? lower.substring(lower.indexOf(':') + 1) : lower;
        try {
            Enchantment enchantment = org.bukkit.Registry.ENCHANTMENT.get(org.bukkit.NamespacedKey.fromString(lower));
            if (enchantment != null) return enchantment;
        } catch (Throwable ignored) {
        }
        try {
            return org.bukkit.Registry.ENCHANTMENT.get(org.bukkit.NamespacedKey.minecraft(clean));
        } catch (Throwable ignored) {
            return null;
        }
    }
}
