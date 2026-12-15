package ru.lqdfire.ecanimations.animation.world;

/** Direction in which the CS:GO reward reel travels across the hologram. */
public enum ScrollDirection {
    RIGHT_TO_LEFT,
    LEFT_TO_RIGHT;

    public static ScrollDirection parse(String raw, ScrollDirection fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        String value = raw.trim().toUpperCase(java.util.Locale.ROOT)
            .replace("-", "_")
            .replace(" ", "_");
        if (value.equals("RTL")) return RIGHT_TO_LEFT;
        if (value.equals("LTR")) return LEFT_TO_RIGHT;
        try {
            return valueOf(value);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
