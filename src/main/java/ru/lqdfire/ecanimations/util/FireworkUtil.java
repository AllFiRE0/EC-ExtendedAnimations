package ru.lqdfire.ecanimations.util;

import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.entity.Firework;
import org.bukkit.inventory.meta.FireworkMeta;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.ThreadLocalRandom;

public final class FireworkUtil {

    private FireworkUtil() {}

    public static void random(@NotNull Location location, int amount) {
        for (int i = 0; i < Math.max(1, amount); i++) {
            Color color = Color.fromRGB(
                ThreadLocalRandom.current().nextInt(256),
                ThreadLocalRandom.current().nextInt(256),
                ThreadLocalRandom.current().nextInt(256)
            );
            launch(location, color, FireworkEffect.Type.BALL);
        }
    }

    public static void launch(@NotNull Location location, @NotNull Color color, @NotNull FireworkEffect.Type type) {
        Firework firework = location.getWorld().spawn(location, Firework.class, entity -> entity.setInvulnerable(true));
        FireworkMeta meta = firework.getFireworkMeta();
        meta.addEffect(FireworkEffect.builder()
            .with(type)
            .withColor(color)
            .withFade(Color.WHITE)
            .trail(true)
            .flicker(true)
            .build());
        meta.setPower(1);
        firework.setFireworkMeta(meta);
        firework.detonate();
    }
}
