package ru.lqdfire.ecanimations.util;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;

/** Configurable particle burst/line emitter. */
public record ParticleSpec(
    Particle particle,
    int count,
    double offsetX,
    double offsetY,
    double offsetZ,
    double speed,
    boolean enabled,
    int delayTicks
) {

    public static final ParticleSpec EMPTY = new ParticleSpec(null, 0, 0, 0, 0, 0, false, 0);

    public ParticleSpec(Particle particle, int count, double offsetX, double offsetY, double offsetZ, double speed) {
        this(particle, count, offsetX, offsetY, offsetZ, speed, particle != null && count > 0, 0);
    }

    @NotNull
    public static ParticleSpec from(@NotNull ConfigurationSection section) {
        boolean enabled = section.getBoolean("enabled", true);
        if (!enabled) return EMPTY;
        String name = section.getString("name", section.getString("particle", ""));
        if (name.isBlank() || name.equalsIgnoreCase("none")) return EMPTY;
        Particle particle;
        try {
            particle = Particle.valueOf(name.replace('.', '_').toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return EMPTY;
        }
        return new ParticleSpec(
            particle,
            Math.max(0, section.getInt("count", 8)),
            section.getDouble("offset_x", section.getDouble("offset", 0.3D)),
            section.getDouble("offset_y", section.getDouble("offset", 0.3D)),
            section.getDouble("offset_z", section.getDouble("offset", 0.3D)),
            section.getDouble("speed", 0D),
            true,
            Math.max(0, section.getInt("delay_ticks", section.getInt("delay", 0)))
        );
    }

    public static void write(@NotNull ConfigurationSection section, @NotNull ParticleSpec spec) {
        section.set("enabled", spec.enabled());
        section.set("delay_ticks", spec.delayTicks());
        if (spec.particle() == null) {
            section.set("name", "none");
            return;
        }
        section.set("name", spec.particle().name());
        section.set("count", spec.count());
        section.set("offset_x", spec.offsetX());
        section.set("offset_y", spec.offsetY());
        section.set("offset_z", spec.offsetZ());
        section.set("speed", spec.speed());
    }

    public void play(@NotNull Location location) {
        if (!this.enabled || this.particle == null || this.count <= 0) return;
        location.getWorld().spawnParticle(
            this.particle, location, this.count,
            this.offsetX, this.offsetY, this.offsetZ, this.speed
        );
    }
}
