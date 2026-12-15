package ru.lqdfire.ecanimations.animation.core;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import ru.lqdfire.ecanimations.config.HologramSettings;
import ru.lqdfire.ecanimations.util.GravityUtil;
import ru.lqdfire.ecanimations.util.TextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Creates and animates a fully configurable text hologram during an animation. */
public final class HologramController {

    private final HologramSettings settings;
    private final List<TextDisplay> lines = new ArrayList<>();
    private TextDisplay panel;
    private ItemDisplay icon;
    private Location base;
    private boolean spawned;

    /** Gravity-driven fall state for the broken-crate sign. */
    private final List<FallBody> fallBodies = new ArrayList<>();
    private boolean falling;
    private double fallGravity;
    private long fallTicks;
    private float fallYaw;
    private String fallTiltAxis = "X";
    private float fallTiltDegrees;
    private double fallRestOffset = 0.25D;

    private static final class FallBody {
        private final Display entity;
        private final Vector velocity;
        private final float scale;
        private boolean landed;

        private FallBody(Display entity, Vector velocity, float scale) {
            this.entity = entity;
            this.velocity = velocity;
            this.scale = scale;
        }
    }

    public HologramController(@NotNull HologramSettings settings) {
        this.settings = settings;
    }

    public void spawn(@NotNull Location location, @NotNull Map<String, Object> placeholders) {
        if (!this.settings.isEnabled() || this.spawned) return;
        this.spawned = true;
        this.base = location.clone().add(0, this.settings.getYOffset(), 0);

        if (this.settings.isPanelEnabled()) {
            this.panel = location.getWorld().spawn(this.base.clone(), TextDisplay.class, entity -> {
                entity.text(Component.text(" "));
                entity.setBillboard(billboard());
                entity.setSeeThrough(this.settings.isSeeThrough());
                entity.setShadowed(false);
                entity.setTextOpacity((byte) 0);
                Color color = this.settings.panelBackgroundColor();
                if (color != null) entity.setBackgroundColor(color);
                entity.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(),
                    new Vector3f((float) this.settings.getPanelWidth(), (float) this.settings.getPanelHeight(), 1F),
                    new AxisAngle4f()
                ));
            });
        }

        List<String> rawLines = TextUtil.replace(this.settings.getLines(), placeholders);
        for (int i = 0; i < rawLines.size(); i++) {
            Component text = TextUtil.component(rawLines.get(i), this.settings.getColorMode());
            TextDisplay display = location.getWorld().spawn(
                this.base.clone().add(0, -i * this.settings.getLineGap(), 0),
                TextDisplay.class,
                entity -> {
                    entity.text(text);
                    entity.setBillboard(billboard());
                    entity.setSeeThrough(this.settings.isSeeThrough());
                    entity.setShadowed(this.settings.isShadow());
                    Color color = this.settings.backgroundColor();
                    if (color != null) entity.setBackgroundColor(color);
                    entity.setTextOpacity((byte) this.settings.getOpacity());
                    if (this.settings.isGlow()) {
                        entity.setGlowing(true);
                        Color glow = this.settings.glowColor();
                        if (glow != null) entity.setGlowColorOverride(glow);
                    }
                    float scale = (float) this.settings.getScale();
                    entity.setTransformation(new Transformation(
                        new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
                }
            );
            this.lines.add(display);
        }

        if (this.settings.getIcon() != null) {
            this.icon = location.getWorld().spawn(
                this.base.clone().add(0, this.settings.getIconOffsetY(), 0),
                ItemDisplay.class,
                entity -> {
                    entity.setItemStack(this.settings.getIcon());
                    entity.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
                    if (this.settings.isIconGlow()) {
                        entity.setGlowing(true);
                        Color glow = this.settings.iconGlowColor();
                        if (glow != null) entity.setGlowColorOverride(glow);
                    }
                    float scale = (float) this.settings.getIconScale();
                    entity.setTransformation(new Transformation(
                        new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
                }
            );
        }
    }

    public void update(@NotNull Map<String, Object> placeholders) {
        if (!this.spawned) return;
        List<String> rawLines = TextUtil.replace(this.settings.getLines(), placeholders);
        for (int i = 0; i < Math.min(this.lines.size(), rawLines.size()); i++) {
            this.lines.get(i).text(TextUtil.component(rawLines.get(i), this.settings.getColorMode()));
        }
    }

    public void tick(long tick) {
        if (!this.spawned || this.base == null) return;

        if (this.settings.isBobEnabled()) {
            double offset = Math.sin(tick * this.settings.getBobSpeed()) * this.settings.getBobAmplitude();
            for (int i = 0; i < this.lines.size(); i++) {
                Location loc = this.base.clone().add(0, -i * this.settings.getLineGap() + offset, 0);
                this.lines.get(i).teleport(loc);
            }
        }
        if (this.settings.isSpinEnabled()) {
            float yaw = (float) ((tick * this.settings.getSpinSpeed()) % 360D);
            for (TextDisplay line : this.lines) {
                float scale = (float) this.settings.getScale();
                Transformation t = new Transformation(
                    new Vector3f(), new AxisAngle4f((float) Math.toRadians(yaw), 0, 1, 0),
                    new Vector3f(scale, scale, scale), new AxisAngle4f()
                );
                line.setTransformation(t);
            }
        }
    }

    /**
     * Starts a real gravity fall for the broken-crate sign. The sign is knocked backwards
     * (horizontalVelocity points away from the player) and lands via a block ray-trace, so no
     * manual height calibration is needed and it never passes through the crate.
     */
    public void beginFall(@NotNull Vector horizontalVelocity, double gravityPerTick, double startHeight,
                          long fallTicks, float yaw, @NotNull String tiltAxis, double tiltDegrees,
                          double restOffsetY) {
        if (!this.spawned || this.base == null) return;
        this.fallBodies.clear();
        this.falling = true;
        this.fallGravity = Math.max(0D, gravityPerTick);
        this.fallTicks = Math.max(1L, fallTicks);
        this.fallYaw = yaw;
        this.fallTiltAxis = tiltAxis;
        this.fallTiltDegrees = (float) tiltDegrees;
        this.fallRestOffset = Math.max(0D, restOffsetY);

        for (int i = 0; i < this.lines.size(); i++) {
            TextDisplay line = this.lines.get(i);
            Location start = this.base.clone().add(0, startHeight - i * this.settings.getLineGap(), 0);
            start.setYaw(yaw);
            start.setPitch(0F);
            line.teleport(start);
            this.fallBodies.add(new FallBody(line, horizontalVelocity.clone(), (float) this.settings.getScale()));
        }
        if (this.icon != null) {
            Location start = this.base.clone().add(0, startHeight + this.settings.getIconOffsetY(), 0);
            start.setYaw(yaw);
            start.setPitch(0F);
            this.icon.teleport(start);
            this.fallBodies.add(new FallBody(this.icon, horizontalVelocity.clone(), (float) this.settings.getIconScale()));
        }
    }

    /** Returns true once every sign line has landed and is lying flat. */
    public boolean tickFall(long elapsed) {
        if (!this.falling) return true;
        double progress = Math.max(0D, Math.min(1D, (double) elapsed / this.fallTicks));
        // The sign tips backwards: local +Z faces the player, so X tilt must be negative.
        float tilt = "Z".equalsIgnoreCase(this.fallTiltAxis)
            ? this.fallTiltDegrees * (float) progress
            : -this.fallTiltDegrees * (float) progress;
        AxisAngle4f rotation = "Z".equalsIgnoreCase(this.fallTiltAxis)
            ? new AxisAngle4f((float) Math.toRadians(tilt), 0F, 0F, 1F)
            : new AxisAngle4f((float) Math.toRadians(tilt), 1F, 0F, 0F);
        boolean allLanded = true;
        for (FallBody body : this.fallBodies) {
            Location current = body.entity.getLocation();
            Vector position = current.toVector();
            if (!body.landed) {
                body.velocity.setY(body.velocity.getY() - this.fallGravity);
                position.add(body.velocity);

                double surface = GravityUtil.groundY(current.getWorld(), position.getX(),
                    position.getY() + 0.5D, position.getZ()) + this.fallRestOffset;
                if (position.getY() <= surface) {
                    position.setY(surface);
                    body.velocity.zero();
                    body.landed = true;
                }
            }
            if (!body.landed) allLanded = false;

            Location target = new Location(current.getWorld(), position.getX(), position.getY(), position.getZ());
            target.setYaw(this.fallYaw);
            // Keep the sign tipped backwards on the surface. A full 90-degree pitch makes the
            // text invisible from the player's eye and looks like it fell through the floor.
            target.setPitch(0F);
            body.entity.teleport(target);
            body.entity.setTransformation(new Transformation(
                new Vector3f(), rotation, new Vector3f(body.scale, body.scale, body.scale), new AxisAngle4f()));
        }
        if (allLanded) this.falling = false;
        return allLanded;
    }

    public boolean isSpawned() { return this.spawned; }

    public void remove() {
        for (TextDisplay line : this.lines) if (line != null) line.remove();
        this.lines.clear();
        if (this.panel != null) this.panel.remove();
        this.panel = null;
        if (this.icon != null) this.icon.remove();
        this.icon = null;
        this.fallBodies.clear();
        this.falling = false;
        this.spawned = false;
    }

    @Nullable
    public Location getBase() { return this.base; }

    private org.bukkit.entity.Display.Billboard billboard() {
        try {
            return org.bukkit.entity.Display.Billboard.valueOf(this.settings.getBillboard().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return org.bukkit.entity.Display.Billboard.CENTER;
        }
    }
}
