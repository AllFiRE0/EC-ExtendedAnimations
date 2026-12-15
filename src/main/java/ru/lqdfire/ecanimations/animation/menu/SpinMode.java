package ru.lqdfire.ecanimations.animation.menu;

public enum SpinMode {
    INDEPENDENT,
    SEQUENTAL,
    SYNCRHONIZED,
    RANDOM;

    public static SpinMode parse(String raw, SpinMode fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        String v = raw.toUpperCase(java.util.Locale.ROOT)
            .replace("SEQUENTIAL", "SEQUENTAL")
            .replace("SYNCHRONIZED", "SYNCRHONIZED")
            .replace("SYNCRONIZED", "SYNCRHONIZED");
        try {
            return valueOf(v);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
