package ru.lqdfire.ecanimations.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.ExtendedAnimationsPlugin;
import ru.lqdfire.ecanimations.animation.AnimationRegistrar;
import su.nightexpress.excellentcrates.api.CoreServices;
import su.nightexpress.excellentcrates.api.animation.AnimationAPI;
import su.nightexpress.excellentcrates.api.engine.event.ExcellentCratesModulesRegisteredEvent;

public final class BootstrapListener implements Listener {

    private final ExtendedAnimationsPlugin plugin;
    private final AnimationRegistrar registrar;

    public BootstrapListener(@NotNull ExtendedAnimationsPlugin plugin, @NotNull AnimationRegistrar registrar) {
        this.plugin = plugin;
        this.registrar = registrar;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onModulesRegistered(@NotNull ExcellentCratesModulesRegisteredEvent event) {
        if (!this.plugin.addonConfig().isEnabled()) return;

        AnimationAPI api = event.getServices().get(CoreServices.ANIMATION);
        if (api == null) {
            this.plugin.getLogger().warning("ExcellentCrates AnimationAPI is not available. Addon animations will not load.");
            return;
        }

        this.registrar.register(api);
        this.plugin.initBlockHolograms(event.getServices());
    }
}
