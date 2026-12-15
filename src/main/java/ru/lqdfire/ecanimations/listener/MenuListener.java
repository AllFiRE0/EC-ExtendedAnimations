package ru.lqdfire.ecanimations.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.ExtendedAnimationsPlugin;
import ru.lqdfire.ecanimations.animation.menu.MenuAnimationInstance;
import ru.lqdfire.ecanimations.animation.menu.MenuHolder;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class MenuListener implements Listener {

    private final ExtendedAnimationsPlugin plugin;
    private final Map<MenuHolder, MenuAnimationInstance> active = new ConcurrentHashMap<>();

    public MenuListener(@NotNull ExtendedAnimationsPlugin plugin) {
        this.plugin = plugin;
    }

    public void register(@NotNull MenuHolder holder, @NotNull MenuAnimationInstance animation) {
        this.active.put(holder, animation);
    }

    public void unregister(@NotNull MenuHolder holder) {
        this.active.remove(holder);
    }

    public void clear() {
        this.active.clear();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(@NotNull InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof MenuHolder menuHolder)) return;
        event.setCancelled(true);
        MenuAnimationInstance animation = this.active.get(menuHolder);
        if (animation != null && event.getRawSlot() >= 0 && event.getRawSlot() < event.getInventory().getSize()) {
            animation.handleClick(event.getRawSlot());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(@NotNull InventoryCloseEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof MenuHolder menuHolder)) return;
        MenuAnimationInstance animation = this.active.get(menuHolder);
        if (animation != null) {
            animation.onInventoryClosed();
            this.unregister(menuHolder);
        }
    }
}
