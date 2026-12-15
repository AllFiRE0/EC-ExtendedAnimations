package ru.lqdfire.ecanimations.util;

import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

/** Shared ground lookup for temporary display entities that must settle on real blocks. */
public final class GravityUtil {

    private static final Vector DOWN = new Vector(0D, -1D, 0D);

    private GravityUtil() {
    }

    /**
     * Y of the highest solid block surface below the point. Ray-tracing (instead of a fixed
     * config offset) means the same profile works on flat ground, on top of the crate or on stairs.
     */
    public static double groundY(@NotNull World world, double x, double y, double z) {
        Location start = new Location(world, x, y + 0.25D, z);
        RayTraceResult hit = world.rayTraceBlocks(start, DOWN, 16D, FluidCollisionMode.NEVER, true);
        if (hit != null && hit.getHitPosition() != null) return hit.getHitPosition().getY();
        // Never fall back to the void: the ray can miss when a display starts inside a block.
        return world.getHighestBlockYAt((int) Math.floor(x), (int) Math.floor(z)) + 1D;
    }

    public static double groundY(@NotNull Location location) {
        return groundY(location.getWorld(), location.getX(), location.getY(), location.getZ());
    }
}
