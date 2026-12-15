package ru.lqdfire.ecanimations.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.util.SoundSpec;

import java.util.ArrayList;
import java.util.List;

/** Global addon config.yml wrapper. Every field can be overridden in an individual profile. */
public final class AddonConfig {

    private boolean enabled = true;
    private boolean debug = false;
    private String prefix = "&8[&6ExtendedAnimations&8] &7";
    private final Defaults defaults = new Defaults();
    private final Messages messages = new Messages();
    private BlockHologramSettings blockHologram = BlockHologramSettings.read(null);

    public static final class Defaults {
        public SoundSpec spinSound = SoundSpec.parse("minecraft:block.note_block.banjo;0.6;1.0", 1F, 1F, null);
        public SoundSpec winSound = SoundSpec.parse("minecraft:entity.firework_rocket.launch;0.8;1.0", 1F, 1F, null);
        public SoundSpec openSound = SoundSpec.parse("minecraft:block.chest.open;0.7;1.0", 1F, 1F, null);
        public SoundSpec closeSound = SoundSpec.parse("minecraft:block.chest.close;0.7;1.0", 1F, 1F, null);
        public ConfigurationSection hologram;
        public ConfigurationSection menu;
    }

    public static final class Messages {
        public String noCrateName = "&7Unknown crate";
        public String selectionHint = "&7Click rewards to select, then confirm.";
        public String selectionLimit = "&cYou already selected the maximum amount.";
        public String selectionConfirm = "&aSelection confirmed!";
    }

    public void load(@NotNull JavaPlugin plugin) {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();

        // Older installs have no block-hologram section at all; Bukkit never merges new defaults
        // into an existing config.yml, so inject an enabled one instead of silently disabling it.
        if (plugin.getConfig().getConfigurationSection("block-hologram") == null) {
            ConfigurationSection injected = plugin.getConfig().createSection("block-hologram");
            BlockHologramSettings.writeDefaults(injected);
            plugin.saveConfig();
            plugin.reloadConfig();
            plugin.getLogger().warning("Added missing block-hologram section to config.yml (enabled by default).");
        }

        ConfigurationSection root = plugin.getConfig();
        // Read independently: a missing settings section must not leave stale hologram settings.
        this.blockHologram = BlockHologramSettings.read(root.getConfigurationSection("block-hologram"));

        ConfigurationSection settings = root.getConfigurationSection("settings");
        if (settings == null) return;

        this.enabled = settings.getBoolean("enabled", true);
        this.debug = settings.getBoolean("debug", false);
        this.prefix = settings.getString("prefix", this.prefix);

        ConfigurationSection def = settings.getConfigurationSection("defaults");
        if (def != null) {
            this.defaults.spinSound = SoundSpec.parse(def.getString("spin-sound", "minecraft:block.note_block.banjo;0.6;1.0"), 1F, 1F, null);
            this.defaults.winSound = SoundSpec.parse(def.getString("win-sound", "minecraft:entity.firework_rocket.launch;0.8;1.0"), 1F, 1F, null);
            this.defaults.openSound = SoundSpec.parse(def.getString("open-sound", "minecraft:block.chest.open;0.7;1.0"), 1F, 1F, null);
            this.defaults.closeSound = SoundSpec.parse(def.getString("close-sound", "minecraft:block.chest.close;0.7;1.0"), 1F, 1F, null);
            this.defaults.hologram = def.getConfigurationSection("hologram");
            this.defaults.menu = def.getConfigurationSection("menu");
        }

        ConfigurationSection messages = root.getConfigurationSection("messages");
        if (messages != null) {
            this.messages.noCrateName = messages.getString("no-crate-name", this.messages.noCrateName);
            this.messages.selectionHint = messages.getString("selection-hint", this.messages.selectionHint);
            this.messages.selectionLimit = messages.getString("selection-limit", this.messages.selectionLimit);
            this.messages.selectionConfirm = messages.getString("selection-confirm", this.messages.selectionConfirm);
        }
    }

    public boolean isEnabled() { return enabled; }
    public boolean isDebug() { return debug; }
    @NotNull public String getPrefix() { return prefix; }
    @NotNull public Defaults getDefaults() { return defaults; }
    @NotNull public Messages getMessages() { return messages; }
    @NotNull public BlockHologramSettings blockHologram() { return blockHologram; }

    @NotNull
    public List<String> splitLines(@NotNull Object raw) {
        List<String> result = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object o : list) result.add(String.valueOf(o));
        } else {
            result.add(String.valueOf(raw));
        }
        return result;
    }
}
