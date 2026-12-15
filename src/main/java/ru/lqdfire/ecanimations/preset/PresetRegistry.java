package ru.lqdfire.ecanimations.preset;

import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.animation.menu.MenuSettings;
import ru.lqdfire.ecanimations.animation.world.WorldSettings;

import java.util.Map;

public final class PresetRegistry {

    private PresetRegistry() {}

    @NotNull
    public static MenuSettings menu(@NotNull String name) {
        Map<String, MenuSettings> presets = Presets.menus();
        MenuSettings settings = presets.get(name);
        return settings != null ? settings : presets.values().iterator().next();
    }

    @NotNull
    public static WorldSettings world(@NotNull String name) {
        Map<String, WorldSettings> presets = Presets.worlds();
        WorldSettings settings = presets.get(name);
        return settings != null ? settings : presets.values().iterator().next();
    }

    @NotNull
    public static Map<String, MenuSettings> menus() { return Presets.menus(); }

    @NotNull
    public static Map<String, WorldSettings> worlds() { return Presets.worlds(); }
}
