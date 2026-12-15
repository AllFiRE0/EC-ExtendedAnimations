package ru.lqdfire.ecanimations.animation.menu;

public enum SpinnerType {
    REWARD,
    ANIMATION;

    public static SpinnerType parse(String raw, SpinnerType fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return valueOf(raw.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
