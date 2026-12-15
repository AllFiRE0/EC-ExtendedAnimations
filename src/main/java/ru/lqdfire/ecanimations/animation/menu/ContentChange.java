package ru.lqdfire.ecanimations.animation.menu;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.util.ItemSpec;

import java.util.ArrayList;
import java.util.List;

/** Timed content change: allows enclosing/storm/tnt style staged animations. */
public final class ContentChange {

    private int tick = 0;
    private String action = "SET";
    private String contentId = "";
    private List<Integer> slots = new ArrayList<>();
    private ItemStack item;

    @NotNull
    public static ContentChange read(@NotNull ConfigurationSection section) {
        ContentChange c = new ContentChange();
        c.tick = Math.max(0, section.getInt("tick", 0));
        c.action = section.getString("action", "SET").toUpperCase(java.util.Locale.ROOT);
        c.contentId = section.getString("content", section.getString("content_id", ""));
        c.slots.addAll(section.getIntegerList("slots"));
        c.item = ItemSpec.parse(section.getConfigurationSection("item"));
        return c;
    }

    public void write(@NotNull ConfigurationSection section) {
        section.set("tick", this.tick);
        section.set("action", this.action);
        section.set("content", this.contentId);
        section.set("slots", this.slots);
    }

    public int getTick() { return tick; }
    @NotNull public String getAction() { return action; }
    @NotNull public String getContentId() { return contentId; }
    @NotNull public List<Integer> getSlots() { return slots; }
    @NotNull public ItemStack getItem() { return item == null ? new org.bukkit.inventory.ItemStack(org.bukkit.Material.AIR) : item.clone(); }
}
