package ru.lqdfire.ecanimations;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.lqdfire.ecanimations.animation.AnimationRegistrar;
import ru.lqdfire.ecanimations.command.DiagnosticsCommand;
import ru.lqdfire.ecanimations.command.ReloadCommand;
import ru.lqdfire.ecanimations.config.AddonConfig;
import ru.lqdfire.ecanimations.hologram.BlockHologramManager;
import ru.lqdfire.ecanimations.listener.BootstrapListener;
import ru.lqdfire.ecanimations.listener.MenuListener;
import su.nightexpress.engine.service.ServiceRegistry;
import su.nightexpress.excellentcrates.api.CoreServices;
import su.nightexpress.excellentcrates.api.ExcellentCratesAPI;
import su.nightexpress.excellentcrates.api.animation.AnimationAPI;
import su.nightexpress.excellentcrates.api.crate.CratesAPI;
import su.nightexpress.excellentcrates.api.reward.RewardsAPI;

import java.util.ArrayList;
import java.util.List;

public final class ExtendedAnimationsPlugin extends JavaPlugin {

    private static ExtendedAnimationsPlugin instance;

    /** Printed by /eadiag so a stale JAR on the real server is immediately obvious. */
    public static final String BUILD_TAG = "2026-11-22-08:30";

    private AddonConfig addonConfig;
    private AnimationAPI animationAPI;
    private AnimationRegistrar registrar;
    private MenuListener menuListener;
    private BlockHologramManager blockHologramManager;
    private final List<BukkitTask> retryTasks = new ArrayList<>();

    @Override
    public void onLoad() {
        instance = this;
    }

    @Override
    public void onEnable() {
        this.addonConfig = new AddonConfig();
        this.addonConfig.load(this);

        Plugin ec = getServer().getPluginManager().getPlugin("ExcellentCrates");
        if (ec == null) {
            getLogger().severe("ExcellentCrates not found! Disabling ExtendedAnimations.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Paper only allows event registration while the plugin is enabled.
        this.registrar = new AnimationRegistrar(this);
        getServer().getPluginManager().registerEvents(new BootstrapListener(this, this.registrar), this);

        this.menuListener = new MenuListener(this);
        getServer().getPluginManager().registerEvents(this.menuListener, this);

        if (getCommand("eadiag") != null) getCommand("eadiag").setExecutor(new DiagnosticsCommand(this));
        if (getCommand("eareload") != null) getCommand("eareload").setExecutor(new ReloadCommand(this));

        if (ec.isEnabled()) {
            getLogger().warning("ExcellentCrates is already enabled; attempting late provider registration.");
            if (!this.registrar.lateRegister()) {
                getLogger().warning("Restart the server once to register custom animation providers.");
            }
            ServiceRegistry services = AnimationRegistrar.findServices(ec);
            if (services != null) {
                this.initBlockHolograms(services);
            } else {
                getLogger().warning("ExcellentCrates service registry is not reachable; block holograms will use its public API.");
                this.initBlockHolograms(null);
            }
        }

        this.scheduleHologramRetries();

        getLogger().info("ExtendedAnimations 1.0.0 loaded. Profiles are written into ExcellentCrates/objects/animations/ on first boot.");
    }

    @Override
    public void onDisable() {
        for (BukkitTask task : this.retryTasks) task.cancel();
        this.retryTasks.clear();
        if (this.blockHologramManager != null) this.blockHologramManager.stop();
        this.blockHologramManager = null;
        if (this.menuListener != null) this.menuListener.clear();
        this.animationAPI = null;
        this.registrar = null;
        instance = null;
    }

    @NotNull
    public static ExtendedAnimationsPlugin get() {
        if (instance == null) throw new IllegalStateException("ExtendedAnimations is not enabled");
        return instance;
    }

    @NotNull
    public AddonConfig addonConfig() {
        return this.addonConfig;
    }

    @Nullable
    public MenuListener getMenuListener() {
        return this.menuListener;
    }

    public void setAnimationAPI(@NotNull AnimationAPI api) {
        this.animationAPI = api;
    }

    @Nullable
    public AnimationAPI animationAPI() {
        return this.animationAPI;
    }

    @Nullable
    public BlockHologramManager getBlockHologramManager() {
        return this.blockHologramManager;
    }

    /** ExcellentCrates publishes this API to Bukkit's ServicesManager during its own boot. */
    @Nullable
    private ExcellentCratesAPI excellentCratesApi() {
        try {
            RegisteredServiceProvider<ExcellentCratesAPI> registration =
                Bukkit.getServicesManager().getRegistration(ExcellentCratesAPI.class);
            if (registration != null) return registration.getProvider();
        } catch (Throwable ignored) {
        }
        for (Class<?> service : Bukkit.getServicesManager().getKnownServices()) {
            for (RegisteredServiceProvider<?> registration : Bukkit.getServicesManager().getRegistrations(service)) {
                Object provider = registration.getProvider();
                if (provider == null) continue;
                for (Class<?> iface : provider.getClass().getInterfaces()) {
                    if (iface.getName().equals("su.nightexpress.excellentcrates.api.ExcellentCratesAPI")) {
                        try {
                            return (ExcellentCratesAPI) provider;
                        } catch (ClassCastException ignored) {
                        }
                    }
                }
            }
        }
        return null;
    }

    public boolean initBlockHolograms(@Nullable ServiceRegistry services) {
        CratesAPI crates = services == null ? null : services.get(CoreServices.CRATES);
        RewardsAPI rewards = services == null ? null : services.get(CoreServices.REWARDS);
        ExcellentCratesAPI publicApi = this.excellentCratesApi();
        if (publicApi != null) {
            if (crates == null) crates = publicApi.getCratesAPI();
            if (rewards == null) rewards = publicApi.getRewardAPI().orElse(null);
        }
        Plugin ec = Bukkit.getPluginManager().getPlugin("ExcellentCrates");
        if (crates == null && AnimationRegistrar.findObject(ec, value -> value instanceof CratesAPI)
            instanceof CratesAPI foundCrates) crates = foundCrates;
        if (rewards == null && AnimationRegistrar.findObject(ec, value -> value instanceof RewardsAPI)
            instanceof RewardsAPI foundRewards) rewards = foundRewards;
        if (crates == null || rewards == null) {
            getLogger().warning("Cannot access ExcellentCrates APIs yet; block holograms will be retried.");
            return false;
        }
        if (this.blockHologramManager != null) this.blockHologramManager.stop();
        this.blockHologramManager = new BlockHologramManager(this, this.addonConfig.blockHologram(), crates, rewards);
        this.blockHologramManager.start();
        return true;
    }

    /** Retries initialization in case block/reward services register slightly after our boot event. */
    private void scheduleHologramRetries() {
        for (long delay : new long[] {40L, 120L, 300L, 600L}) {
            BukkitTask task = Bukkit.getScheduler().runTaskLater(this, () -> {
                BlockHologramManager manager = this.blockHologramManager;
                if (manager != null && manager.hologramCount() > 0) return;
                this.initBlockHolograms(null);
            }, delay);
            this.retryTasks.add(task);
        }
    }

    public void debug(@NotNull String message) {
        if (this.addonConfig != null && this.addonConfig.isDebug()) {
            getLogger().info("[DEBUG] " + message);
        }
    }
}
