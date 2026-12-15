package ru.lqdfire.ecanimations.animation.menu;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.util.ItemSpec;

import java.util.ArrayList;
import java.util.List;

/** Static GUI item with the slots it occupies. */
public final class ContentSpec {

    private List<Integer> slots = new ArrayList<>();
    private ItemStack item;
    private int priority = 0;
    private String type = "STATIC";

    @NotNull
    public static ContentSpec read(@NotNull ConfigurationSection section) {
        ContentSpec s = new ContentSpec();
        s.slots.addAll(section.getIntegerList("slots"));
        s.item = ItemSpec.parse(section.getConfigurationSection("item"));
        s.priority = section.getInt("priority", 0);
        s.type = section.getString("type", "STATIC");
        return s;
    }

    public void write(@NotNull ConfigurationSection section) {
        section.set("slots", this.slots);
        section.set("priority", this.priority);
        section.set("type", this.type);
        ConfigurationSection item = section.createSection("item");
        ItemSpec.write(item, this.item);
    }

    public void setItemStack(@NotNull ItemStack item) { this.item = item.clone(); }

    @NotNull public List<Integer> getSlots() { return slots; }
    @NotNull public ItemStack getItem() { return item == null ? new org.bukkit.inventory.ItemStack(org.bukkit.Material.AIR) : item.clone(); }
    public int getPriority() { return priority; }
    @NotNull public String getType() { return type; }
}
