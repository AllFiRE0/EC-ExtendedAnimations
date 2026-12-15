package ru.lqdfire.ecanimations.animation.world;

public enum WorldAnimationType {
    CSGO,
    CIRCLE,
    VERTICAL_WHEEL,
    BROKEN_CRATE,
    SIMPLE_ROLL,
    HOLOGRAM,
    INSTANT,
    FIREWORK;

    public static WorldAnimationType parse(String raw, WorldAnimationType fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        String v = raw.replace("-", "_").replace(" ", "_").toUpperCase(java.util.Locale.ROOT);
        try {
            return valueOf(v);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
