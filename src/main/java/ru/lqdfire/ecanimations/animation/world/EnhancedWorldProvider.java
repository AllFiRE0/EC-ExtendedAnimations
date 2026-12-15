package ru.lqdfire.ecanimations.animation.world;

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

public final class EnhancedWorldProvider implements AnimationProvider<UniversalProfile> {

    private static final Identifier ID = new Identifier("enhanced_world");

    @Override
    @NotNull
    public UniversalProfile readProfile(@NotNull AdaptedKey key, @NotNull FileConfig config) {
        ConfigurationSection section = config.getConfigurationSection("settings");
        if (section == null) section = config.createSection("settings");
        var defaults = ExtendedAnimationsPlugin.get().addonConfig().getDefaults();
        WorldSettings settings = WorldSettings.read(section, defaults.hologram);
        if (settings.getSpinSound() == SoundSpec.EMPTY) settings.setSpinSound(defaults.spinSound);
        if (settings.getFinishSound() == SoundSpec.EMPTY) settings.setFinishSound(defaults.winSound);
        return new UniversalProfile(key, settings.getName(),
            (context, onComplete) -> new WorldAnimationInstance(context, onComplete, settings));
    }

    @Override
    public void writeDefaultProfile(@NotNull AdaptedKey key, @NotNull FileConfig config) {
        ConfigurationSection section = config.getConfigurationSection("settings");
        if (section == null) section = config.createSection("settings");
        PresetRegistry.world(key.value()).write(section);
    }

    @Override
    @NotNull
    public Identifier getId() { return ID; }
}
