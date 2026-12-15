package ru.lqdfire.ecanimations.preset;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.animation.menu.MenuSettings;
import ru.lqdfire.ecanimations.animation.world.WorldSettings;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.BiConsumer;

/** Writes all default profiles on first boot; never overwrites user edits. */
public final class PresetWriter {

    private static final String HEADER = """
        ExtendedAnimations profile.
        Change any value, then run /ecrates reload.
        Full key reference: see the addon README.
        """;

    private PresetWriter() {}

    public static void writeAll(@NotNull Path animationsDir) {
        try {
            write(animationsDir.resolve("legacy_menu"), Presets.menus(), MenuSettings::write, "GUI animations");
            write(animationsDir.resolve("enhanced_world"), Presets.worlds(), WorldSettings::write, "World animations");
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private static <T> void write(@NotNull Path dir, @NotNull Map<String, T> presets,
                                  @NotNull BiConsumer<T, ConfigurationSection> writer,
                                  @NotNull String label) throws IOException {
        Files.createDirectories(dir);
        for (Map.Entry<String, T> entry : presets.entrySet()) {
            Path file = dir.resolve(entry.getKey() + ".yml");
            if (Files.exists(file)) continue;

            YamlConfiguration yaml = new YamlConfiguration();
            yaml.options().header(HEADER + label + " / " + entry.getKey());
            ConfigurationSection section = yaml.createSection("settings");
            writer.accept(entry.getValue(), section);
            yaml.save(file.toFile());
        }
    }
}
