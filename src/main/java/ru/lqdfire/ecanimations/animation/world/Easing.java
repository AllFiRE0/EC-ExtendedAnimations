package ru.lqdfire.ecanimations.animation.world;

public enum Easing {
    LINEAR,
    EASE_OUT_CUBIC,
    EASE_IN_OUT_QUAD,
    EASE_OUT_QUART;

    public double apply(double t) {
        return switch (this) {
            case LINEAR -> t;
            case EASE_OUT_CUBIC -> 1D - Math.pow(1D - t, 3D);
            case EASE_IN_OUT_QUAD -> t < 0.5D ? 2D * t * t : 1D - Math.pow(-2D * t + 2D, 2D) / 2D;
            case EASE_OUT_QUART -> 1D - Math.pow(1D - t, 4D);
        };
    }

    public static Easing parse(String raw, Easing fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return valueOf(raw.replace("-", "_").toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
