package ru.lqdfire.ecanimations.animation.menu;

import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.ExtendedAnimationsPlugin;
import ru.lqdfire.ecanimations.animation.UniversalProfile;
import ru.lqdfire.ecanimations.preset.PresetRegistry;
import ru.lqdfire.ecanimations.util.SoundSpec;
import su.nightexpress.engine.id.Identifier;
import su.nightexpress.excellentcrates.api.animation.AnimationProvider;
import su.nightexpress.nightcore.bridge.key.AdaptedKey;
import su.nightexpress.nightcore.config.FileConfig;

public final class LegacyMenuProvider implements AnimationProvider<UniversalProfile> {

    private static final Identifier ID = new Identifier("legacy_menu");

    @Override
    @NotNull
    public UniversalProfile readProfile(@NotNull AdaptedKey key, @NotNull FileConfig config) {
        ConfigurationSection section = config.getConfigurationSection("settings");
        if (section == null) section = config.createSection("settings");
        var defaults = ExtendedAnimationsPlugin.get().addonConfig().getDefaults();
        MenuSettings settings = MenuSettings.read(section, defaults.menu, defaults.hologram);
        if (settings.getOpenSound() == SoundSpec.EMPTY) settings.setOpenSound(defaults.openSound);
        if (settings.getCloseSound() == SoundSpec.EMPTY) settings.setCloseSound(defaults.closeSound);
        if (settings.getWinSound() == SoundSpec.EMPTY) settings.setWinSound(defaults.winSound);
        return new UniversalProfile(key, settings.getName(),
            (context, onComplete) -> new MenuAnimationInstance(context, onComplete, settings));
    }

    @Override
    public void writeDefaultProfile(@NotNull AdaptedKey key, @NotNull FileConfig config) {
        ConfigurationSection section = config.getConfigurationSection("settings");
        if (section == null) section = config.createSection("settings");
        PresetRegistry.menu(key.value()).write(section);
    }

    @Override
    @NotNull
    public Identifier getId() { return ID; }
}
