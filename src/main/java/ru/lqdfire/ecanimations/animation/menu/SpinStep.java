package ru.lqdfire.ecanimations.animation.menu;

import org.jetbrains.annotations.NotNull;

/** One slowdown step: "<amount of spins>:<ticks between spins>". */
public record SpinStep(int spins, int interval) {

    @NotNull
    public static SpinStep parse(@NotNull String raw) {
        String[] p = raw.split(":");
        int spins = 1;
        int interval = 1;
        try {
            spins = Math.max(1, Integer.parseInt(p[0].trim()));
        } catch (Exception ignored) {
        }
        if (p.length > 1) {
            try {
                interval = Math.max(1, Integer.parseInt(p[1].trim()));
            } catch (Exception ignored) {
            }
        }
        return new SpinStep(spins, interval);
    }

    public int totalTicks() {
        return this.spins * this.interval;
    }
}
