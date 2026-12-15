package ru.lqdfire.ecanimations.util;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Fully configurable sound descriptor.
 *
 * Formats supported in YAML:
 *   sound: "minecraft:block.note_block.banjo;0.8;1.0"
 *   sound: "BLOCK_NOTE_BLOCK_BANJO"
 *   sound:
 *     name: "minecraft:block.note_block.banjo"
 *     volume: 0.8
 *     pitch: 1.0
 *     category: "MASTER"
 */
public record SoundSpec(@Nullable Sound sound, float volume, float pitch, @Nullable SoundCategory category) {

    public static final SoundSpec EMPTY = new SoundSpec(null, 1F, 1F, null);

    @NotNull
    public static SoundSpec from(@Nullable ConfigurationSection section) {
        if (section == null) return EMPTY;
        String raw = section.getString("name", section.getString("sound", ""));
        float volume = (float) section.getDouble("volume", 1D);
        float pitch = (float) section.getDouble("pitch", 1D);
        SoundCategory category = parseCategory(section.getString("category", "MASTER"));
        return parse(raw, volume, pitch, category);
    }

    @NotNull
    public static SoundSpec from(@Nullable Object raw) {
        if (raw == null) return EMPTY;
        if (raw instanceof ConfigurationSection section) return from(section);
        return parse(String.valueOf(raw), 1F, 1F, SoundCategory.MASTER);
    }

    @NotNull
    public static SoundSpec parse(@Nullable String raw, float volume, float pitch, @Nullable SoundCategory category) {
        if (raw == null || raw.isBlank() || raw.equalsIgnoreCase("none")) return EMPTY;
        String[] parts = raw.split(";");
        String name = parts[0].trim();
        if (parts.length > 1) volume = parseFloat(parts[1], volume);
        if (parts.length > 2) pitch = parseFloat(parts[2], pitch);
        if (parts.length > 3) category = parseCategory(parts[3]);

        Sound sound = resolveSound(name);
        if (sound == null && !name.contains(".") && !name.contains(":")) {
            // try legacy name with BLOCK_ prefix etc. as-is already handled above
        }
        return new SoundSpec(sound, volume, pitch, category);
    }

    @NotNull
    public String serialize() {
        if (this.sound == null) return "none";
        String name = this.sound.getKey() != null ? this.sound.getKey().toString() : this.sound.name();
        return name + ";" + this.volume + ";" + this.pitch;
    }

    public void play(@NotNull Location location) {
        if (this.sound == null) return;
        if (this.category == null) {
            location.getWorld().playSound(location, this.sound, this.volume, this.pitch);
        } else {
            location.getWorld().playSound(location, this.sound, this.category, this.volume, this.pitch);
        }
    }

    public void play(@NotNull Player player) {
        if (this.sound == null) return;
        if (this.category == null) {
            player.playSound(player.getLocation(), this.sound, this.volume, this.pitch);
        } else {
            player.playSound(player.getLocation(), this.sound, this.category, this.volume, this.pitch);
        }
    }

    @Nullable
    private static Sound resolveSound(@NotNull String name) {
        String clean = name.trim();
        if (clean.contains(":")) clean = clean.substring(clean.indexOf(':') + 1);
        String upper = clean.replace('.', '_').toUpperCase(java.util.Locale.ROOT);
        try {
            return Sound.valueOf(upper);
        } catch (IllegalArgumentException ignored) {
            try {
                return org.bukkit.Registry.SOUNDS.get(org.bukkit.NamespacedKey.fromString(name.toLowerCase(java.util.Locale.ROOT)));
            } catch (Throwable ignored2) {
                return null;
            }
        }
    }

    @Nullable
    private static SoundCategory parseCategory(@Nullable String raw) {
        if (raw == null || raw.isBlank()) return SoundCategory.MASTER;
        try {
            return SoundCategory.valueOf(raw.replace('.', '_').toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return SoundCategory.MASTER;
        }
    }

    private static float parseFloat(@NotNull String raw, float fallback) {
        try {
            return Float.parseFloat(raw.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
