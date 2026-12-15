package ru.lqdfire.ecanimations.animation.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

public final class MenuHolder implements InventoryHolder {

    private final MenuAnimationInstance animation;
    private final MenuSettings settings;
    private Inventory inventory;

    public MenuHolder(@NotNull MenuAnimationInstance animation, @NotNull MenuSettings settings) {
        this.animation = animation;
        this.settings = settings;
    }

    public void setInventory(@NotNull Inventory inventory) { this.inventory = inventory; }

    @Override
    @NotNull
    public Inventory getInventory() { return this.inventory; }

    @NotNull public MenuAnimationInstance getAnimation() { return this.animation; }
    @NotNull public MenuSettings getSettings() { return this.settings; }
}
