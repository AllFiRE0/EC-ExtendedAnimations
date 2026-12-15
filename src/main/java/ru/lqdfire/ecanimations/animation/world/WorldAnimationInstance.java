package ru.lqdfire.ecanimations.animation.world;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import ru.lqdfire.ecanimations.ExtendedAnimationsPlugin;
import ru.lqdfire.ecanimations.animation.core.AbstractAnimationInstance;
import ru.lqdfire.ecanimations.animation.core.HologramController;
import ru.lqdfire.ecanimations.config.HologramSettings;
import ru.lqdfire.ecanimations.hologram.BlockHologramManager;
import ru.lqdfire.ecanimations.util.FireworkUtil;
import ru.lqdfire.ecanimations.util.GravityUtil;
import ru.lqdfire.ecanimations.util.ParticleSpec;
import ru.lqdfire.ecanimations.util.TextUtil;
import su.nightexpress.excellentcrates.api.animation.AnimationContext;
import su.nightexpress.excellentcrates.api.crate.Crate;
import su.nightexpress.excellentcrates.api.reward.Reward;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** One instance supporting every world animation type from config. */
public final class WorldAnimationInstance extends AbstractAnimationInstance {

    private final WorldSettings settings;
    private final HologramController hologram;

    private Location displayLocation;
    private final List<TextDisplay> textLines = new ArrayList<>();
    private final List<ItemDisplay> itemDisplays = new ArrayList<>();
    private final Map<Integer, Node> nodes = new HashMap<>();
    /** Fixed reel contents: created once so an item never changes identity mid-scroll. */
    private final List<Reward> reel = new ArrayList<>();
    private Item rewardDisplay;

    private long localTick;
    private int lastSpinFocus = Integer.MIN_VALUE;
    /** 0 is a safe sentinel: localTick starts at 1, so the first cue is never blocked by overflow. */
    private long lastSpinCueTick = 0L;
    private int rollsLeft;
    private int finishTicks;
    private boolean finished;
    private boolean finishParticlePending;
    private long finishParticleTick;

    /** BROKEN_CRATE state: scattered items, falling sign and the winner grab. */
    private enum BrokenPhase {
        SCATTER, HOLD, PICKUP, RISE, FLY,
        HAND_HOLD, GATHER, HAND_LIFT, HAND_WINNER_HOLD, HAND_FLY, DONE
    }
    private BrokenPhase brokenPhase;
    private long brokenPhaseStart;
    private long brokenNextPickupTick;
    private long brokenNextRemoveTick;
    private boolean brokenBlock;
    private boolean brokenSignImpactPlayed;
    private Vector brokenSignBack;
    private Location brokenSignTarget;
    private float brokenSignYaw;
    private Vector brokenWinnerStart;
    private int brokenWinnerIndex;
    private final List<BrokenItem> brokenItems = new ArrayList<>();
    private final List<Integer> brokenPickupQueue = new ArrayList<>();

    /** Ring state shared by CIRCLE and VERTICAL_WHEEL. */
    private double totalAvailableWeight = 1D;
    private boolean equalChances = false;
    private double circleFrontAngle = 0D;

    /** Basis of the viewer-facing billboard at spawn. Display translations are LOCAL to this basis. */
    private Vector billboardRight = new Vector(1D, 0D, 0D);
    private Vector billboardUp = new Vector(0D, 1D, 0D);
    private Vector billboardForward = new Vector(0D, 0D, 1D);

    /** Last reel startup, printed by /eadiag to confirm which build/config the server actually loaded. */
    private static volatile String lastReelInfo = "none";
    /** Number of spin cues actually played in the last reel; zero proves the sound path is broken. */
    private static volatile long spinCueCount = 0L;
    /** Last broken-crate startup, printed by /eadiag. */
    private static volatile String lastBrokenInfo = "none";

    public static String getLastReelInfo() {
        return lastReelInfo;
    }

    public static long getSpinCueCount() {
        return spinCueCount;
    }

    public static String getLastBrokenInfo() {
        return lastBrokenInfo;
    }

    private enum RingMode { CIRCLE, VERTICAL_WHEEL }
    private record NodePlacement(Transformation item, Transformation text, Transformation chance) {}

    private static final class BrokenItem {
        private final ItemDisplay display;
        private final TextDisplay label;
        private final TextDisplay chanceLabel;
        private final Vector origin;
        private final Vector velocity;
        private final Vector labelOffset;
        private final Vector chanceOffset;
        private final float yaw;
        private final boolean winner;
        private Vector current;
        private boolean landed;
        private boolean gone;

        private BrokenItem(ItemDisplay display, TextDisplay label, TextDisplay chanceLabel,
                           Vector origin, Vector velocity, Vector labelOffset, Vector chanceOffset,
                           float yaw, boolean winner) {
            this.display = display;
            this.label = label;
            this.chanceLabel = chanceLabel;
            this.origin = origin;
            this.velocity = velocity;
            this.labelOffset = labelOffset;
            this.chanceOffset = chanceOffset;
            this.yaw = yaw;
            this.winner = winner;
            this.current = origin.clone();
        }

        private void remove() {
            if (this.gone) return;
            this.gone = true;
            if (this.display != null) this.display.remove();
            if (this.label != null) this.label.remove();
            if (this.chanceLabel != null) this.chanceLabel.remove();
        }
    }

    public WorldAnimationInstance(@NotNull AnimationContext context, @NotNull Runnable onComplete, @NotNull WorldSettings settings) {
        super(context, onComplete);
        this.settings = settings;
        this.hologram = new HologramController(settings.getHologram());
    }

    @Override
    protected void onStart() {
        this.lastSpinFocus = Integer.MIN_VALUE;
        this.lastSpinCueTick = 0L;
        spinCueCount = 0L;
        this.setBlockHologramHidden(true);
        this.displayLocation = resolveDisplayLocation();
        WorldAnimationType type = this.settings.getType();
        // BROKEN_CRATE uses its hologram only as the falling sign on physical crate blocks.
        if (type != WorldAnimationType.BROKEN_CRATE || isBlockOpened()) {
            this.hologram.spawn(this.displayLocation, placeholders());
        }
        if (type == WorldAnimationType.CIRCLE || type == WorldAnimationType.VERTICAL_WHEEL
            || type == WorldAnimationType.BROKEN_CRATE) {
            prepareRing();
        }

        switch (type) {
            case CSGO -> {
                this.localTick = 0;
                buildReel();
            }
            case CIRCLE, VERTICAL_WHEEL -> {
                this.localTick = 0;
                int visible = type == WorldAnimationType.CIRCLE
                    ? this.settings.getCircleItemCount()
                    : this.settings.getVerticalItemCount();
                buildReel(this.settings.getTotalRolls(), Math.max(visible, this.settings.getVisibleRadius()) + 2);
            }
            case BROKEN_CRATE -> {
                this.localTick = 0;
                startBroken();
            }
            case SIMPLE_ROLL -> {
                this.rollsLeft = this.settings.getRollAmount();
                this.finishTicks = this.settings.getSimpleFinishDelay();
                createRewardDisplay();
            }
            case HOLOGRAM -> {
                createHologramLines();
            }
            case INSTANT, FIREWORK -> {
                this.finishTicks = this.settings.getInstantDelay();
            }
        }

        if (type == WorldAnimationType.CSGO || type == WorldAnimationType.CIRCLE
            || type == WorldAnimationType.VERTICAL_WHEEL) {
            String ring = "";
            if (type == WorldAnimationType.CIRCLE) {
                ring = String.format(Locale.ROOT, " radius=%.3f billboard=%s",
                    this.settings.getCircleRadius(), this.settings.getCircleBillboard());
            } else if (type == WorldAnimationType.VERTICAL_WHEEL) {
                ring = String.format(Locale.ROOT,
                    " radius=%.3f billboard=%s itemScale=%.2f textScale=%.2f chanceScale=%.2f winnerScale=%.2f",
                    this.settings.getVerticalRadius(), this.settings.getVerticalBillboard(),
                    this.settings.getVerticalItemScale(), this.settings.getVerticalTextScale(),
                    this.settings.getVerticalChanceScale(), this.settings.getVerticalWinnerScale());
            }
            lastReelInfo = String.format(Locale.ROOT,
                "build=%s type=%s spin=%s interval_cfg=%d interval_effective=%d duration=%d rolls=%d easing=%s transform=%s holoY=%.3f%s",
                ExtendedAnimationsPlugin.BUILD_TAG,
                type,
                this.settings.getSpinSound().serialize(),
                this.settings.getSpinIntervalTicks(),
                effectiveSpinInterval(),
                type == WorldAnimationType.CSGO ? this.settings.getDurationTicks() : this.settings.getCircleDurationTicks(),
                this.settings.getTotalRolls(),
                this.settings.getEasing(),
                this.settings.getItemTransform(),
                this.settings.getHologram().getYOffset(),
                ring);
        }
    }

    @Override
    protected boolean onTick() {
        this.localTick++;
        // The broken-crate sign owns its text entities directly; bob/spin would fight the fall pose.
        if (this.settings.getType() != WorldAnimationType.BROKEN_CRATE) this.hologram.tick(this.localTick);
        tickPendingFinishParticle();

        return switch (this.settings.getType()) {
            case CSGO -> tickCsgo();
            case CIRCLE -> tickRing(RingMode.CIRCLE);
            case VERTICAL_WHEEL -> tickRing(RingMode.VERTICAL_WHEEL);
            case BROKEN_CRATE -> tickBroken();
            case SIMPLE_ROLL -> tickSimpleRoll();
            case HOLOGRAM -> tickHologram();
            case INSTANT -> tickInstant();
            case FIREWORK -> tickFirework();
        };
    }

    @Override
    protected void onStop() {
        for (Node node : this.nodes.values()) node.remove();
        this.nodes.clear();
        for (TextDisplay line : this.textLines) line.remove();
        this.textLines.clear();
        for (ItemDisplay display : this.itemDisplays) display.remove();
        this.itemDisplays.clear();
        if (this.rewardDisplay != null) this.rewardDisplay.remove();
        this.rewardDisplay = null;
        for (BrokenItem item : this.brokenItems) item.remove();
        this.brokenItems.clear();
        this.brokenPickupQueue.clear();
        this.hologram.remove();
        this.setBlockHologramHidden(false);
    }

    /** Hide/restore the persistent hologram above the physical crate block during this animation. */
    private void setBlockHologramHidden(boolean hidden) {
        ExtendedAnimationsPlugin plugin;
        try {
            plugin = ExtendedAnimationsPlugin.get();
        } catch (IllegalStateException ignored) {
            // Plugin already disabled; temporary display entities disappear with the world.
            return;
        }
        BlockHologramManager manager = plugin.getBlockHologramManager();
        if (manager == null) return;
        Crate crate = this.context.crate();
        var id = crate == null ? null : crate.getId();
        Location location = this.context.location();
        if (id == null || location == null) return;
        if (hidden) manager.suppress(id.value(), location);
        else manager.restore(id.value(), location);
    }

    /** Resolves where the hologram is spawned, with separate settings for hand and block openings. */
    private Location resolveDisplayLocation() {
        var player = this.context.player();
        String mode = this.settings.getLocationMode().trim().toUpperCase(java.util.Locale.ROOT);
        if ("SMART".equals(mode)) {
            mode = isBlockOpened() ? this.settings.getBlockLocationMode() : "PLAYER_VIEW";
        }

        Location base;
        if ("PLAYER_VIEW".equals(mode)) {
            Location eye = player.getEyeLocation().clone();
            Vector direction = eye.getDirection().clone();
            if (this.settings.isFlattenLook()) {
                direction.setY(0D);
                if (direction.lengthSquared() < 1.0E-6D) direction = player.getLocation().getDirection().clone().setY(0D);
                direction.normalize();
            }
            base = eye.add(direction.multiply(Math.max(0, this.settings.getInFrontDistance())));
            base.add(0D, this.settings.getEyeHeightOffset(), 0D);
        } else if ("PLAYER_FEET".equals(mode)) {
            base = player.getLocation().clone();
        } else if ("BLOCK".equals(mode)) {
            Location contextLocation = this.context.location();
            base = contextLocation != null ? contextLocation.clone() : player.getLocation().clone();
            // ExcellentCrates reports the exact click point, which has fractional X/Z. Anchor to the
            // integer block cell first so the configured 0.5 offset really lands in the block centre.
            double anchorX = base.getBlockX();
            double anchorZ = base.getBlockZ();
            if (this.settings.isBlockUseCenter()) {
                anchorX += 0.5D;
                anchorZ += 0.5D;
            }
            base.setX(anchorX + this.settings.getBlockXOffset());
            base.setZ(anchorZ + this.settings.getBlockZOffset());
            base.add(0D, this.settings.getBlockYOffset(), 0D);
        } else {
            base = this.context.location() != null ? this.context.location().clone() : player.getLocation().clone();
        }

        double extra = this.settings.getYOffset();
        WorldAnimationType type = this.settings.getType();
        if (type == WorldAnimationType.CSGO || type == WorldAnimationType.CIRCLE
            || type == WorldAnimationType.VERTICAL_WHEEL) {
            extra += this.settings.getCsgoYOffset();
        }
        base.add(0D, extra, 0D);
        // Ring positions are computed in world-aligned X/Y/Z, so keep the marker yaw at 0.
        // Billboard CENTER still makes every item and label face the player.
        if (type == WorldAnimationType.CIRCLE || type == WorldAnimationType.VERTICAL_WHEEL) {
            base.setYaw(0F);
            base.setPitch(0F);
        }
        return base;
    }

    /**
     * ExcellentCrates passes the crate block location when opened by right-clicking a block.
     * For hand openings it synthesises a point at exactly the player's eye height one block away.
     */
    private boolean isBlockOpened() {
        String detection = this.settings.getBlockDetection();
        if ("BLOCK".equals(detection)) return true;
        if ("HAND".equals(detection) || "PLAYER".equals(detection)) return false;
        Location location = this.context.location();
        if (location == null) return false;
        // ExcellentCrates registers physical crates in CratePositionRegistry. That is far more
        // reliable than guessing from Y: hand openings also report a point one block away.
        try {
            BlockHologramManager manager = ExtendedAnimationsPlugin.get().getBlockHologramManager();
            if (manager != null) return manager.isCrateBlock(location);
        } catch (Throwable ignored) {
            // Fall through to the legacy eye-height heuristic.
        }
        double eyeY = this.context.player().getEyeLocation().getY();
        return Math.abs(location.getY() - eyeY) > 0.02D;
    }

    // ---------------------------------------------------------------- CS:GO
    private boolean tickCsgo() {
        long duration = Math.max(1, this.settings.getDurationTicks());
        int target = this.settings.getTotalRolls();

        if (this.localTick < duration) {
            double t = (double) this.localTick / duration;
            double progress = this.settings.getEasing().apply(t) * target;
            render(progress);
            playSpinCue((int) Math.floor(progress + 0.5D));
            return true;
        }
        if (this.localTick == duration) {
            render(target);
            highlightWinner(target);
            this.settings.getFinishSound().play(this.displayLocation);
            scheduleFinishParticle();
            return true;
        }
        if (this.finishParticlePending) return true;
        if (this.localTick <= duration + Math.max(0, this.settings.getFinishDelayTicks())) return true;
        finish();
        return false;
    }

    /** Reels always get one cue per slot change, even if an old profile still says interval 10. */
    private int effectiveSpinInterval() {
        WorldAnimationType type = this.settings.getType();
        if (type == WorldAnimationType.CSGO || type == WorldAnimationType.CIRCLE
            || type == WorldAnimationType.VERTICAL_WHEEL) {
            return 1;
        }
        return Math.max(1, this.settings.getSpinIntervalTicks());
    }

    /**
     * Plays one spin cue only when the visible reel/prize actually advances. For reels that means
     * every changed slot; the configured interval is only a cooldown for the older roll modes.
     */
    private void playSpinCue(int focusId) {
        if (focusId == this.lastSpinFocus) return;
        this.lastSpinFocus = focusId;
        if (this.localTick - this.lastSpinCueTick < effectiveSpinInterval()) return;
        this.lastSpinCueTick = this.localTick;
        spinCueCount++;
        this.settings.getSpinSound().play(this.displayLocation);
        if (this.settings.isParticlesEnabled()) this.settings.getSpinParticle().play(this.displayLocation);
    }

    private void tickPendingFinishParticle() {
        if (!this.finishParticlePending || this.localTick < this.finishParticleTick) return;
        playFinishParticle();
        this.finishParticlePending = false;
    }

    private boolean hasPendingFinishParticle() {
        return this.finishParticlePending;
    }

    private void scheduleFinishParticle() {
        if (!this.settings.isParticlesEnabled()) return;
        ParticleSpec particle = this.settings.getFinishParticle();
        if (!particle.enabled() || particle.particle() == null || particle.count() <= 0) return;
        if (particle.delayTicks() <= 0) {
            particle.play(this.displayLocation);
            return;
        }
        this.finishParticleTick = this.localTick + particle.delayTicks();
        this.finishParticlePending = true;
    }

    private void playFinishParticle() {
        if (this.settings.isParticlesEnabled()) this.settings.getFinishParticle().play(this.displayLocation);
    }

    private void render(double progress) {
        int radius = this.settings.getVisibleRadius();
        int min = (int) Math.floor(progress - radius);
        int max = (int) Math.ceil(progress + radius);

        this.nodes.entrySet().removeIf(entry -> {
            if (entry.getKey() < min || entry.getKey() > max) {
                entry.getValue().remove();
                return true;
            }
            return false;
        });

        for (int i = min; i <= max; i++) {
            NodePlacement placement = reelPlacement(i, progress);
            Node node = this.nodes.computeIfAbsent(i, key -> createNode(key, placement));
            applyPlacement(node, placement);
        }
    }

    /** Computes the exact final pose BEFORE spawning, so the entity never exists at scale 1 in the centre. */
    private NodePlacement reelPlacement(int index, double progress) {
        float radius = this.settings.getVisibleRadius();
        float offset = (float) (index - progress);

        if (this.settings.isLockWinnerInCenter() && index == this.settings.getTotalRolls()) {
            double lockRadius = Math.max(0.5D, this.settings.getCenterLockRadius());
            double remaining = this.settings.getTotalRolls() - progress;
            if (remaining <= lockRadius) {
                offset *= (float) Math.max(0D, remaining / lockRadius);
            }
        }

        float normalized = Math.abs(offset) / radius;
        float factor = (float) Math.pow(Math.max(0F, 1F - normalized), this.settings.getScaleExponent());
        float scale = (float) (this.settings.getMinScale()
            + (this.settings.getMaxScale() - this.settings.getMinScale()) * factor);

        Reward reward = rewardFor(index);
        String rewardId = reward == null ? null : String.valueOf(reward.getId());
        scale *= (float) this.settings.getItemScale(rewardId, index);

        float visual = Math.signum(offset) * (float) Math.pow(Math.abs(offset), 0.75D);
        float direction = this.settings.getDirection() == ScrollDirection.RIGHT_TO_LEFT ? 1F : -1F;
        float x = visual * (float) this.settings.getItemSpacing() * direction
            + (float) this.settings.getRowOffsetX();
        float y = (float) this.settings.getRowOffsetY();
        float z = (float) this.settings.getRowOffsetZ();

        Transformation item = new Transformation(
            new Vector3f(x, y, z), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f());
        Transformation text = null;
        if (this.settings.isShowText()) {
            float textScale = scale * (float) this.settings.getTextScale();
            text = new Transformation(
                new Vector3f(x, y + (float) this.settings.getTextOffsetY() * scale, z),
                new AxisAngle4f(), new Vector3f(textScale, textScale, textScale), new AxisAngle4f());
        }
        return new NodePlacement(item, text, null);
    }

    private Node createNode(int index, NodePlacement placement) {
        Reward reward = rewardFor(index);
        ItemStack stack = this.context.rewardPreview().createPreviewItem(reward);
        Map<String, Object> placeholders = rewardPlaceholders(reward, stack);
        String template = this.settings.getType() == WorldAnimationType.VERTICAL_WHEEL
            ? this.settings.getVerticalNameTemplate()
            : this.settings.getTextTemplate();
        String name = TextUtil.replace(template, placeholders);

        ItemDisplay item = this.displayLocation.getWorld().spawn(this.displayLocation, ItemDisplay.class, entity -> {
            entity.setItemStack(stack);
            entity.setItemDisplayTransform(reelTransform());
            applyBillboard(entity);
            if (this.settings.isReelItemGlow()) {
                entity.setGlowing(true);
                Color glow = HologramSettings.parseColor(this.settings.getReelItemGlowColor());
                if (glow != null) entity.setGlowColorOverride(glow);
            }
            // Born directly in its final slot and size. There is no centre/scale-1 frame at all.
            entity.setInterpolationDelay(0);
            entity.setInterpolationDuration(0);
            entity.setTransformation(placement.item());
        });

        TextDisplay text = null;
        if (this.settings.isShowText() && placement.text() != null) {
            text = this.displayLocation.getWorld().spawn(this.displayLocation, TextDisplay.class, entity -> {
                entity.text(TextUtil.component(name, this.settings.getTextColorMode()));
                entity.setAlignment(TextDisplay.TextAlignment.CENTER);
                entity.setBillboard(labelBillboard());
                entity.setSeeThrough(false);
                if (this.settings.isReelTextGlow()) {
                    entity.setGlowing(true);
                    Color glow = HologramSettings.parseColor(this.settings.getReelTextGlowColor());
                    if (glow != null) entity.setGlowColorOverride(glow);
                }
                entity.setInterpolationDelay(0);
                entity.setInterpolationDuration(0);
                entity.setTransformation(placement.text());
            });
        }

        TextDisplay chance = null;
        if (this.settings.getType() == WorldAnimationType.VERTICAL_WHEEL
            && this.settings.isVerticalShowChance() && placement.chance() != null) {
            String chanceText = TextUtil.replace(this.settings.getVerticalChanceTemplate(), placeholders);
            chance = this.displayLocation.getWorld().spawn(this.displayLocation, TextDisplay.class, entity -> {
                entity.text(TextUtil.component(chanceText, this.settings.getTextColorMode()));
                entity.setAlignment(TextDisplay.TextAlignment.CENTER);
                entity.setBillboard(labelBillboard());
                entity.setSeeThrough(false);
                if (this.settings.isReelTextGlow()) {
                    entity.setGlowing(true);
                    Color glow = HologramSettings.parseColor(this.settings.getReelTextGlowColor());
                    if (glow != null) entity.setGlowColorOverride(glow);
                }
                entity.setInterpolationDelay(0);
                entity.setInterpolationDuration(0);
                entity.setTransformation(placement.chance());
            });
        }

        Node node = new Node(item, text, chance, stack, reward);
        this.itemDisplays.add(item);
        if (text != null) this.textLines.add(text);
        if (chance != null) this.textLines.add(chance);
        return node;
    }

    private void applyPlacement(Node node, NodePlacement placement) {
        int interpolation = node.transformReady
            ? Math.max(0, this.settings.getInterpolationDuration())
            : 0;
        node.item.setInterpolationDelay(0);
        node.item.setInterpolationDuration(interpolation);
        node.item.setTransformation(placement.item());

        if (node.text != null && placement.text() != null) {
            node.text.setInterpolationDelay(0);
            node.text.setInterpolationDuration(interpolation);
            node.text.setTransformation(placement.text());
        }
        if (node.chance != null && placement.chance() != null) {
            node.chance.setInterpolationDelay(0);
            node.chance.setInterpolationDuration(interpolation);
            node.chance.setTransformation(placement.chance());
        }
        node.transformReady = true;
    }

    private void highlightWinner(int index) {
        Node node = this.nodes.get(index);
        if (node == null || !this.settings.isGlowWinner()) return;
        Reward reward = this.context.reward().getGranted();
        try {
            if (this.settings.isGlowColorFromRarity() && reward != null) {
                Color color = this.context.rewardPreview().getColor(reward);
                if (color != null) node.item.setGlowColorOverride(color);
            }
            node.item.setGlowing(true);
        } catch (Throwable ignored) {
            node.item.setGlowing(true);
        }
    }

    // ------------------------------------------------------ CIRCLE / WHEEL
    private void prepareRing() {
        double total = 0D;
        List<Reward> rewards = this.context.availableRewards();
        if (rewards != null) {
            for (Reward reward : rewards) {
                if (reward != null) total += Math.max(0D, reward.getWeight());
            }
        }
        this.equalChances = total <= 0D;
        this.totalAvailableWeight = this.equalChances
            ? Math.max(1D, rewards == null ? 1D : rewards.size())
            : total;

        var player = this.context.player();
        var eye = player.getEyeLocation();
        double dx = eye.getX() - this.displayLocation.getX();
        double dy = eye.getY() - this.displayLocation.getY();
        double dz = eye.getZ() - this.displayLocation.getZ();

        Vector forward = new Vector(dx, dy, dz);
        if (forward.lengthSquared() < 1.0E-8D) forward.setZ(1D);
        forward.normalize();

        // atan2(x, z): angle 0 points along +Z; this is the point of the ring closest to the player.
        this.circleFrontAngle = Math.atan2(dx, dz);

        // A CENTER-billboard Display rotates its transformation translation into the viewer's
        // frame. These three vectors are that frame at spawn; ringPlacement uses them to convert
        // world offsets back into local ones, so the winner lands exactly at the ring pointer.
        Vector right = new Vector(forward.getZ(), 0D, -forward.getX());
        if (right.lengthSquared() < 1.0E-8D) right.setX(1D);
        right.normalize();
        this.billboardForward = forward;
        this.billboardRight = right;
        this.billboardUp = forward.clone().crossProduct(right).normalize();
    }

    private boolean tickRing(RingMode mode) {
        int duration = mode == RingMode.CIRCLE
            ? Math.max(1, this.settings.getCircleDurationTicks())
            : Math.max(1, this.settings.getVerticalDurationTicks());
        int finishDelay = mode == RingMode.CIRCLE
            ? Math.max(0, this.settings.getCircleFinishDelayTicks())
            : Math.max(0, this.settings.getVerticalFinishDelayTicks());
        int target = Math.max(1, this.settings.getTotalRolls());

        if (this.localTick < duration) {
            double t = (double) this.localTick / duration;
            double progress = this.settings.getEasing().apply(t) * target;
            renderRing(progress, mode);
            playSpinCue((int) Math.floor(progress + 0.5D));
            return true;
        }
        if (this.localTick == duration) {
            renderRing(target, mode);
            highlightWinner(target);
            this.settings.getFinishSound().play(this.displayLocation);
            scheduleFinishParticle();
            return true;
        }
        if (this.finishParticlePending) return true;
        if (this.localTick <= duration + finishDelay) return true;
        finish();
        return false;
    }

    private void renderRing(double progress, RingMode mode) {
        int count = Math.max(2, mode == RingMode.CIRCLE
            ? this.settings.getCircleItemCount()
            : this.settings.getVerticalItemCount());
        int min = (int) Math.floor(progress - (count - 1) / 2.0D);
        int max = min + count - 1;

        this.nodes.entrySet().removeIf(entry -> {
            if (entry.getKey() < min || entry.getKey() > max) {
                entry.getValue().remove();
                return true;
            }
            return false;
        });

        for (int i = min; i <= max; i++) {
            NodePlacement placement = ringPlacement(i, progress, count, mode);
            Node node = this.nodes.computeIfAbsent(i, key -> createNode(key, placement));
            applyPlacement(node, placement);
        }
    }

    /** Same idea as reelPlacement: the first packet sent for a ring node already has the final pose. */
    private NodePlacement ringPlacement(int index, double progress, int count, RingMode mode) {
        double step = Math.PI * 2D / count;
        // CIRCLE stops at the point nearest the player; the vertical wheel stops at the TOP,
        // where the won reward is displayed enlarged instead of being hidden among other items.
        double targetAngle = mode == RingMode.CIRCLE ? this.circleFrontAngle : Math.PI / 2D;
        double theta = targetAngle + (progress - index) * step * directionSign(mode);

        double radius = mode == RingMode.CIRCLE ? this.settings.getCircleRadius() : this.settings.getVerticalRadius();
        float worldX;
        float worldY;
        float worldZ;
        if (mode == RingMode.CIRCLE) {
            worldX = (float) (Math.sin(theta) * radius + this.settings.getRowOffsetX());
            worldY = (float) this.settings.getRowOffsetY();
            worldZ = (float) (Math.cos(theta) * radius + this.settings.getRowOffsetZ());
        } else {
            worldX = (float) (Math.cos(theta) * radius + this.settings.getRowOffsetX());
            worldY = (float) (Math.sin(theta) * radius + this.settings.getRowOffsetY());
            worldZ = (float) this.settings.getRowOffsetZ();
        }

        double diff = Math.atan2(Math.sin(theta - targetAngle), Math.cos(theta - targetAngle));
        float normalized = (float) (Math.abs(diff) / Math.PI);
        float factor = (float) Math.pow(Math.max(0F, 1F - normalized), this.settings.getScaleExponent());
        float scale = (float) (this.settings.getMinScale()
            + (this.settings.getMaxScale() - this.settings.getMinScale()) * factor);

        Reward reward = rewardFor(index);
        String rewardId = reward == null ? null : String.valueOf(reward.getId());
        scale *= (float) this.settings.getItemScale(rewardId, index);
        if (mode == RingMode.VERTICAL_WHEEL) {
            scale *= (float) this.settings.getVerticalItemScale();
            // The final slot is the won reward. Keep it the biggest item on the wheel,
            // exactly like the centre item of the CS:GO reel.
            if (index == this.settings.getTotalRolls()) scale *= (float) this.settings.getVerticalWinnerScale();
        }

        Vector itemOffset = toRingLocal(worldX, worldY, worldZ, mode);
        // FIXED billboard never follows the camera, so rotate the item once towards the player
        // who opened the crate. All wheel items then lie evenly instead of looking skewed.
        AxisAngle4f ringRotation = mode == RingMode.VERTICAL_WHEEL
            ? new AxisAngle4f((float) this.circleFrontAngle, 0F, 1F, 0F)
            : new AxisAngle4f();
        Transformation item = new Transformation(
            new Vector3f((float) itemOffset.getX(), (float) itemOffset.getY(), (float) itemOffset.getZ()),
            ringRotation, new Vector3f(scale, scale, scale), new AxisAngle4f());

        Transformation text = null;
        if (this.settings.isShowText()) {
            float nameOffset = mode == RingMode.VERTICAL_WHEEL
                ? (float) this.settings.getVerticalNameOffsetY()
                : (float) this.settings.getTextOffsetY();
            float textScale = mode == RingMode.VERTICAL_WHEEL
                ? (float) this.settings.getVerticalTextScale()
                : (float) this.settings.getTextScale();
            float nameScale = scale * textScale;
            Vector textWorld = new Vector(worldX, worldY + nameOffset * scale, worldZ);
            if (mode == RingMode.VERTICAL_WHEEL) {
                textWorld.add(billboardForward.clone().multiply(this.settings.getVerticalTextDepth()));
            }
            Vector textOffset = toRingLocal(textWorld.getX(), textWorld.getY(), textWorld.getZ(), mode);
            text = new Transformation(
                new Vector3f((float) textOffset.getX(), (float) textOffset.getY(), (float) textOffset.getZ()),
                ringRotation, new Vector3f(nameScale, nameScale, nameScale), new AxisAngle4f());
        }

        Transformation chance = null;
        if (mode == RingMode.VERTICAL_WHEEL && this.settings.isVerticalShowChance()) {
            float chanceScale = scale * (float) this.settings.getVerticalChanceScale();
            Vector chanceWorld = new Vector(
                worldX, worldY - (float) this.settings.getVerticalChanceOffsetY() * scale, worldZ);
            chanceWorld.add(billboardForward.clone().multiply(this.settings.getVerticalTextDepth()));
            Vector chanceOffset = toRingLocal(chanceWorld.getX(), chanceWorld.getY(), chanceWorld.getZ(), mode);
            chance = new Transformation(
                new Vector3f((float) chanceOffset.getX(), (float) chanceOffset.getY(), (float) chanceOffset.getZ()),
                ringRotation, new Vector3f(chanceScale, chanceScale, chanceScale), new AxisAngle4f());
        }
        return new NodePlacement(item, text, chance);
    }

    /**
     * Display translations live in the entity's local frame. A CENTER-billboard entity is rotated
     * towards the viewer, so a world-space ring offset must be projected back into that frame.
     * FIXED billboards keep world axes and need no conversion.
     */
    private Vector toRingLocal(double x, double y, double z, RingMode mode) {
        if (viewerBillboard(mode)) {
            return new Vector(
                x * this.billboardRight.getX() + y * this.billboardRight.getY() + z * this.billboardRight.getZ(),
                x * this.billboardUp.getX() + y * this.billboardUp.getY() + z * this.billboardUp.getZ(),
                x * this.billboardForward.getX() + y * this.billboardForward.getY() + z * this.billboardForward.getZ());
        }
        return new Vector(x, y, z);
    }

    private boolean viewerBillboard(RingMode mode) {
        String raw = mode == RingMode.CIRCLE
            ? this.settings.getCircleBillboard()
            : this.settings.getVerticalBillboard();
        return !"FIXED".equals(raw) && !raw.startsWith("FIXED_");
    }

    private double directionSign(RingMode mode) {
        String raw = mode == RingMode.CIRCLE
            ? this.settings.getCircleDirection()
            : this.settings.getVerticalDirection();
        return "CLOCKWISE".equals(raw) || "RIGHT_TO_LEFT".equals(raw) ? -1D : 1D;
    }

    /** Builds the whole reel once. The won reward is placed on the final slot so it stops at the centre. */
    private void buildReel() {
        buildReel(this.settings.getTotalRolls(), this.settings.getVisibleRadius() + 2);
    }

    private void buildReel(int reelLength, int tailLength) {
        this.reel.clear();
        List<Reward> available = this.context.availableRewards();
        Reward granted = this.context.reward().getGranted();
        int length = Math.max(1, reelLength);
        // Fill the whole visible window too, otherwise the edge clamps to
        // the winner and looks like the item "jumped" forward.
        int tail = Math.max(2, tailLength);
        for (int i = 0; i <= length + tail; i++) {
            Reward reward = null;
            if (i == length) {
                reward = granted;
            }
            if (reward == null && available != null && !available.isEmpty()) {
                reward = available.get(ThreadLocalRandom.current().nextInt(available.size()));
            }
            if (reward == null) reward = granted;
            if (reward != null) this.reel.add(reward);
        }
    }

    private Reward rewardFor(int index) {
        if (this.reel.isEmpty()) buildReel();
        if (this.reel.isEmpty()) return this.context.reward().getGranted();
        int safe = Math.max(0, Math.min(this.reel.size() - 1, index));
        return this.reel.get(safe);
    }

    @NotNull
    private Map<String, Object> rewardPlaceholders(@NotNull Reward reward, @org.jetbrains.annotations.Nullable ItemStack stack) {
        Map<String, Object> map = placeholders();
        map.put("reward_id", String.valueOf(reward.getId()));

        String name = "";
        try {
            var info = this.context.rewardPreview().getDisplayInfo(reward);
            if (info != null && info.name() != null) name = info.name();
        } catch (Throwable ignored) {
        }

        // <lang:...> is kept: MiniMessage turns it into a translated component on the client.
        if (name == null || name.isBlank()) {
            name = "";
            if (stack != null && stack.hasItemMeta() && stack.getItemMeta().displayName() != null) {
                name = TextUtil.serialize(stack.getItemMeta().displayName());
            }
        }
        if (name.isBlank() && stack != null) name = prettyMaterial(stack.getType().name());
        if (name.isBlank()) name = String.valueOf(reward.getId());

        map.put("reward_name", name);

        double percent;
        if (this.equalChances) {
            percent = 100D / this.totalAvailableWeight;
        } else {
            double weight = 0D;
            try {
                weight = Math.max(0D, reward.getWeight());
            } catch (Throwable ignored) {
            }
            percent = this.totalAvailableWeight > 0D ? weight / this.totalAvailableWeight * 100D : 0D;
        }
        map.put("chance", String.format(Locale.ROOT, "%.1f%%", percent));
        map.put("chance_value", String.format(Locale.ROOT, "%.1f", percent));
        return map;
    }

    @NotNull
    private static String prettyMaterial(@NotNull String material) {
        String[] parts = material.toLowerCase(java.util.Locale.ROOT).split("_");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }

    // ---------------------------------------------------------- BROKEN CRATE
    private void startBroken() {
        this.brokenBlock = isBlockOpened();
        this.brokenPhase = BrokenPhase.SCATTER;
        this.brokenPhaseStart = this.localTick;
        this.brokenSignImpactPlayed = false;
        this.brokenItems.clear();
        this.brokenPickupQueue.clear();

        // The sign is knocked to the crate's back side (away from the player). Gravity + a block
        // ray-trace decide the final height, so it lands on the real surface behind the crate.
        Location awayLocation = this.displayLocation.clone();
        awayLocation.subtract(this.context.player().getLocation());
        Vector away = awayLocation.toVector().setY(0D);
        if (away.lengthSquared() < 1.0E-6D) {
            away = this.context.player().getLocation().getDirection().setY(0D).normalize().multiply(-1D);
        }
        this.brokenSignBack = away.normalize().multiply(this.settings.getBrokenSignBackOffset());
        Location signTarget = this.displayLocation.clone().add(this.brokenSignBack);
        this.brokenSignTarget = signTarget.clone();
        this.brokenSignYaw = (float) Math.toDegrees(Math.atan2(
            this.context.player().getLocation().getX() - signTarget.getX(),
            this.context.player().getLocation().getZ() - signTarget.getZ()));

        if (this.brokenBlock && this.settings.isBrokenSignEnabled() && this.hologram.isSpawned()) {
            long ticks = Math.max(1L, this.settings.getBrokenSignFallTicks());
            double startHeight = this.settings.getBrokenSignDropHeight();
            Location signStart = this.displayLocation.clone().add(
                0, this.settings.getHologram().getYOffset() + startHeight, 0);
            double surface = GravityUtil.groundY(signStart.getWorld(), signTarget.getX(),
                signStart.getY() + 0.5D, signTarget.getZ()) + 0.04D;
            double drop = Math.max(0.1D, signStart.getY() - surface);
            double gravity = 2D * drop / (ticks * ticks);
            Vector horizontal = this.brokenSignBack.clone().multiply(1D / ticks);
            this.hologram.beginFall(horizontal, gravity, startHeight, ticks, this.brokenSignYaw,
                this.settings.getBrokenSignTiltAxis(), this.settings.getBrokenSignTiltDegrees(),
                this.settings.getBrokenSignGroundOffset());
        }

        // One fixed prize and N-1 random decoys. Nothing changes identity after the first packet.
        this.reel.clear();
        List<Reward> available = this.context.availableRewards();
        Reward granted = this.context.reward().getGranted();
        int count = Math.max(2, this.settings.getBrokenItemCount());
        this.brokenWinnerIndex = ThreadLocalRandom.current().nextInt(count);
        for (int i = 0; i < count; i++) {
            Reward reward = i == this.brokenWinnerIndex ? granted : randomFrom(available, granted);
            this.reel.add(reward == null ? granted : reward);
        }

        for (int i = 0; i < this.reel.size(); i++) {
            Reward reward = this.reel.get(i);
            ItemStack stack = this.context.rewardPreview().createPreviewItem(reward);
            Map<String, Object> placeholders = rewardPlaceholders(reward, stack);
            Location origin = this.brokenBlock ? this.displayLocation.clone() : handAnchor();
            Vector velocity = this.brokenBlock
                ? blockVelocity(i, this.reel.size())
                : handVelocity(i, this.reel.size());
            float yaw = (float) Math.toDegrees(Math.atan2(velocity.getX(), velocity.getZ()));
            double ox = this.settings.getBrokenDebrisOffsetX();
            double oz = this.settings.getBrokenDebrisOffsetZ();
            double cos = Math.cos(Math.toRadians(yaw));
            double sin = Math.sin(Math.toRadians(yaw));
            Vector labelOffset = new Vector(
                ox * cos - oz * sin,
                this.settings.getBrokenDebrisOffsetY(),
                ox * sin + oz * cos);
            // Chance sits next to the name horizontally, not in a vertical row below it.
            // A low text_ground_offset would otherwise push the lower line into the floor.
            Vector chanceDirection = new Vector(labelOffset.getX(), 0D, labelOffset.getZ());
            if (chanceDirection.lengthSquared() < 1.0E-6D) {
                chanceDirection.setX(1D);
                chanceDirection.setY(0D);
                chanceDirection.setZ(0D);
            }
            Vector chanceOffset = chanceDirection.normalize()
                .multiply(this.settings.getBrokenDebrisChanceOffset());
            chanceOffset.setY(labelOffset.getY());

            ItemDisplay display = origin.getWorld().spawn(origin, ItemDisplay.class, entity -> {
                entity.setItemStack(stack);
                entity.setItemDisplayTransform(parseItemTransform(this.settings.getBrokenItemTransform()));
                entity.setBillboard(org.bukkit.entity.Display.Billboard.FIXED);
                entity.setInterpolationDelay(0);
                entity.setInterpolationDuration(0);
                entity.setTransformation(scaleTransform(0.01F));
            });

            TextDisplay label = null;
            TextDisplay chance = null;
            if (this.settings.isBrokenDebrisEnabled()) {
                String name = TextUtil.replace(this.settings.getBrokenDebrisTemplate(), placeholders);
                label = spawnDebris(origin.clone().add(labelOffset), name);
                if (this.settings.isBrokenDebrisShowChance()) {
                    String chanceText = TextUtil.replace(this.settings.getBrokenDebrisChanceTemplate(), placeholders);
                    chance = spawnDebris(origin.clone().add(chanceOffset), chanceText);
                }
            }
            BrokenItem item = new BrokenItem(display, label, chance, origin.toVector(), velocity,
                labelOffset, chanceOffset, yaw, i == this.brokenWinnerIndex);
            this.brokenItems.add(item);
            applyBroken(item, item.origin, (float) this.settings.getBrokenItemScale() * 0.4F, 0.001F);
        }

        this.settings.getBrokenSpillSound().play(this.displayLocation);
        lastBrokenInfo = String.format(Locale.ROOT,
            "build=%s items=%d mode=%s pickup=%dt itemScale=%.2f winnerScale=%.2f sign=%s debris=%s signFall=%dt"
                + " gravity=%.4f groundOffset=%.2f textOffset=%.2f signOffset=%.2f chanceOffset=%.2f signBack=%.2f signAxis=%s"
                + " handHold=%dt handGather=%dt handLift=%dt handWinnerHold=%dt handFly=%dt",
            ExtendedAnimationsPlugin.BUILD_TAG,
            this.reel.size(),
            this.brokenBlock ? "BLOCK" : "HAND",
            this.settings.getBrokenPickupIntervalTicks(),
            this.settings.getBrokenItemScale(),
            this.settings.getBrokenWinnerScale(),
            this.settings.isBrokenSignEnabled(),
            this.settings.isBrokenDebrisEnabled(),
            this.settings.getBrokenSignFallTicks(),
            this.settings.getBrokenGravity(),
            this.settings.getBrokenGroundOffset(),
            this.settings.getBrokenTextGroundOffset(),
            this.settings.getBrokenSignGroundOffset(),
            this.settings.getBrokenDebrisChanceOffset(),
            this.settings.getBrokenSignBackOffset(),
            this.settings.getBrokenSignTiltAxis(),
            this.settings.getBrokenHandHoldTicks(),
            this.settings.getBrokenHandGatherTicks(),
            this.settings.getBrokenHandLiftTicks(),
            this.settings.getBrokenHandWinnerHoldTicks(),
            this.settings.getBrokenHandFlyTicks());
    }

    private boolean tickBroken() {
        if (this.brokenPhase == null || this.brokenPhase == BrokenPhase.DONE) return false;
        long elapsed = this.localTick - this.brokenPhaseStart;

        if (this.brokenBlock && this.settings.isBrokenSignEnabled() && this.hologram.isSpawned()) {
            boolean signLanded = this.hologram.tickFall(elapsed);
            if (signLanded && !this.brokenSignImpactPlayed) {
                Location impact = this.brokenSignTarget != null
                    ? this.brokenSignTarget.clone()
                    : this.displayLocation.clone().add(this.brokenSignBack);
                impact.setY(GravityUtil.groundY(impact) + 0.05D);
                this.settings.getBrokenSignImpactSound().play(impact);
                this.brokenSignImpactPlayed = true;
            }
        }

        switch (this.brokenPhase) {
            case SCATTER -> {
                float itemScale = (float) this.settings.getBrokenItemScale();
                float debrisScale = (float) this.settings.getBrokenDebrisScale();
                for (BrokenItem item : this.brokenItems) {
                    stepBrokenGravity(item, itemScale, debrisScale);
                }
                if (allBrokenLanded()) {
                    this.brokenPhaseStart = this.localTick;
                    if (this.brokenBlock) {
                        this.brokenPhase = BrokenPhase.HOLD;
                        this.brokenNextPickupTick = this.localTick
                            + Math.max(1, this.settings.getBrokenPickupIntervalTicks());
                    } else {
                        // Hand opening: keep the broken contents visible for several seconds.
                        this.brokenPhase = BrokenPhase.HAND_HOLD;
                    }
                }
            }
            case HOLD -> {
                if (this.localTick >= this.brokenNextPickupTick) {
                    prepareBrokenPickupQueue();
                    this.brokenPhase = BrokenPhase.PICKUP;
                    this.brokenPhaseStart = this.localTick;
                    pickupBrokenNext();
                    this.brokenNextPickupTick = this.localTick
                        + Math.max(1, this.settings.getBrokenPickupIntervalTicks());
                }
            }
            case PICKUP -> {
                if (this.localTick >= this.brokenNextPickupTick && !this.brokenPickupQueue.isEmpty()) {
                    pickupBrokenNext();
                    this.brokenNextPickupTick = this.localTick
                        + Math.max(1, this.settings.getBrokenPickupIntervalTicks());
                }
                if (this.brokenPickupQueue.isEmpty()) {
                    BrokenItem winner = this.brokenItems.get(this.brokenWinnerIndex);
                    this.brokenWinnerStart = winner.current.clone();
                    this.brokenPhase = BrokenPhase.RISE;
                    this.brokenPhaseStart = this.localTick;
                    this.settings.getBrokenWinSound().play(locationFrom(this.brokenWinnerStart));
                }
            }
            case RISE -> {
                BrokenItem winner = this.brokenItems.get(this.brokenWinnerIndex);
                float p = (float) Math.min(1D, (double) elapsed / this.settings.getBrokenWinRiseTicks());
                float eased = (float) easeOut(p);
                Vector pos = this.brokenWinnerStart.clone()
                    .add(new Vector(0D, this.settings.getBrokenWinRiseHeight() * eased, 0D));
                float base = (float) this.settings.getBrokenItemScale();
                float scale = base * (1F + (float) (this.settings.getBrokenWinnerScale() - 1D) * eased);
                applyBroken(winner, pos, scale, 0F);
                if (p >= 1F) {
                    this.brokenPhase = BrokenPhase.FLY;
                    this.brokenPhaseStart = this.localTick;
                }
            }
            case FLY -> {
                BrokenItem winner = this.brokenItems.get(this.brokenWinnerIndex);
                float p = (float) Math.min(1D, (double) elapsed / this.settings.getBrokenWinFlyTicks());
                float eased = (float) easeInOut(p);
                Vector start = this.brokenWinnerStart.clone()
                    .add(new Vector(0D, this.settings.getBrokenWinRiseHeight(), 0D));
                Vector target = this.context.player().getLocation().toVector()
                    .add(new Vector(0D, 1D, 0D));
                Vector pos = lerp(start, target, eased);
                float scale = (float) (this.settings.getBrokenItemScale() * this.settings.getBrokenWinnerScale())
                    * (1F - 0.45F * eased);
                applyBroken(winner, pos, scale, 0F);
                if (p >= 1F) {
                    winner.remove();
                    this.brokenPhase = BrokenPhase.DONE;
                    finish();
                    return false;
                }
            }
            case HAND_HOLD -> {
                if (elapsed >= this.settings.getBrokenHandHoldTicks()) {
                    this.brokenPhase = BrokenPhase.GATHER;
                    this.brokenPhaseStart = this.localTick;
                }
            }
            case GATHER -> {
                Vector gather = handGatherPoint();
                float p = (float) Math.min(1D, (double) elapsed / this.settings.getBrokenHandGatherTicks());
                float eased = (float) easeInOut(p);
                float itemScale = (float) this.settings.getBrokenItemScale();
                float debrisScale = (float) this.settings.getBrokenDebrisScale();
                for (BrokenItem item : this.brokenItems) {
                    applyBroken(item, lerp(item.current, gather, eased),
                        itemScale * (1F - 0.2F * eased), debrisScale * (1F - eased));
                }
                if (p >= 1F) {
                    this.brokenPhase = BrokenPhase.HAND_LIFT;
                    this.brokenPhaseStart = this.localTick;
                    this.brokenNextRemoveTick = this.localTick
                        + Math.max(1, this.settings.getBrokenHandRemoveIntervalTicks());
                }
            }
            case HAND_LIFT -> {
                Vector gather = handGatherPoint();
                Vector top = handLiftTop();
                float p = (float) Math.min(1D, (double) elapsed / this.settings.getBrokenHandLiftTicks());
                float eased = (float) easeInOut(p);
                float itemScale = (float) this.settings.getBrokenItemScale();
                double winnerScale = this.settings.getBrokenHandWinnerScale();
                for (BrokenItem item : this.brokenItems) {
                    if (item.gone) continue;
                    float scale = item.winner
                        ? (float) (itemScale * (1D + (winnerScale - 1D) * eased))
                        : itemScale * (1F - 0.25F * eased);
                    applyBroken(item, lerp(gather, top, eased), scale, 0F);
                }
                if (this.localTick >= this.brokenNextRemoveTick && p < 1F) {
                    removeNextHandDecoy();
                    this.brokenNextRemoveTick = this.localTick
                        + Math.max(1, this.settings.getBrokenHandRemoveIntervalTicks());
                }
                if (p >= 1F) {
                    // Any decoy left because the interval was long disappears with the last lift tick.
                    for (BrokenItem item : this.brokenItems) {
                        if (!item.winner) item.remove();
                    }
                    this.brokenPhase = BrokenPhase.HAND_WINNER_HOLD;
                    this.brokenPhaseStart = this.localTick;
                }
            }
            case HAND_WINNER_HOLD -> {
                BrokenItem winner = this.brokenItems.get(this.brokenWinnerIndex);
                float scale = (float) (this.settings.getBrokenItemScale() * this.settings.getBrokenHandWinnerScale());
                applyBroken(winner, handLiftTop(), scale, 0F);
                if (elapsed >= this.settings.getBrokenHandWinnerHoldTicks()) {
                    Location popAt = locationFrom(handLiftTop());
                    this.settings.getBrokenPopParticle().play(popAt);
                    this.settings.getBrokenPopSound().play(popAt);
                    this.brokenPhase = BrokenPhase.HAND_FLY;
                    this.brokenPhaseStart = this.localTick;
                }
            }
            case HAND_FLY -> {
                BrokenItem winner = this.brokenItems.get(this.brokenWinnerIndex);
                float p = (float) Math.min(1D, (double) elapsed / this.settings.getBrokenHandFlyTicks());
                float eased = (float) easeInOut(p);
                Vector target = this.context.player().getLocation().toVector()
                    .add(new Vector(0D, 1D, 0D));
                Vector pos = lerp(handLiftTop(), target, eased);
                float scale = (float) (this.settings.getBrokenItemScale() * this.settings.getBrokenHandWinnerScale())
                    * (1F - 0.45F * eased);
                applyBroken(winner, pos, scale, 0F);
                if (p >= 1F) {
                    winner.remove();
                    this.brokenPhase = BrokenPhase.DONE;
                    finish();
                    return false;
                }
            }
            case DONE -> {
                return false;
            }
        }
        return true;
    }

    /** Never let the prize vanish in the pickup wave: the queue holds decoys only. */
    private void prepareBrokenPickupQueue() {
        this.brokenPickupQueue.clear();
        for (int i = 0; i < this.brokenItems.size(); i++) {
            if (!this.brokenItems.get(i).winner) this.brokenPickupQueue.add(i);
        }
        String order = this.settings.getBrokenPickupOrder();
        if ("INWARD".equals(order) || "OUTWARD".equals(order)) {
            Vector centre = this.displayLocation.toVector();
            this.brokenPickupQueue.sort((a, b) -> Double.compare(
                this.brokenItems.get(a).current.distanceSquared(centre),
                this.brokenItems.get(b).current.distanceSquared(centre)));
            if ("OUTWARD".equals(order)) Collections.reverse(this.brokenPickupQueue);
        } else {
            Collections.shuffle(this.brokenPickupQueue);
        }
    }

    private void pickupBrokenNext() {
        if (this.brokenPickupQueue.isEmpty()) return;
        BrokenItem item = this.brokenItems.get(this.brokenPickupQueue.remove(0));
        this.settings.getBrokenPickupSound().play(locationFrom(item.current));
        item.remove();
    }

    /** Removes one decoy at a time while the gathered pile slowly rises. */
    private void removeNextHandDecoy() {
        for (BrokenItem item : this.brokenItems) {
            if (item.winner || item.gone) continue;
            this.settings.getBrokenPickupSound().play(locationFrom(item.current));
            item.remove();
            return;
        }
    }

    private Vector blockVelocity(int index, int count) {
        double angle = index * Math.PI * 2D / count
            + ThreadLocalRandom.current().nextDouble(-0.22D, 0.22D);
        double radius = this.settings.getBrokenSpillRadius()
            * (0.82D + ThreadLocalRandom.current().nextDouble(0.36D));
        double speed = radius / Math.max(1D, this.settings.getBrokenSpillTicks());
        double jitter = Math.abs(this.settings.getBrokenSpillHeight()) * 0.1D;
        double y = this.settings.getBrokenLaunchY()
            + ThreadLocalRandom.current().nextDouble(-jitter, jitter);
        return new Vector(Math.sin(angle) * speed, y, Math.cos(angle) * speed);
    }

    private Vector handVelocity(int index, int count) {
        double angle = index * Math.PI * 2D / count
            + ThreadLocalRandom.current().nextDouble(-0.22D, 0.22D);
        double radius = this.settings.getBrokenHandRadius()
            * (0.82D + ThreadLocalRandom.current().nextDouble(0.36D));
        double speed = radius / Math.max(1D, this.settings.getBrokenHandScatterTicks());
        double jitter = Math.abs(this.settings.getBrokenHandScatterY()) * 0.2D;
        double y = this.settings.getBrokenLaunchY()
            + ThreadLocalRandom.current().nextDouble(-jitter, jitter);
        return new Vector(Math.sin(angle) * speed, y, Math.cos(angle) * speed);
    }

    /** Integrates gravity until the ray-traced block surface is reached, then lies flat. */
    private void stepBrokenGravity(BrokenItem item, float itemScale, float debrisScale) {
        if (item.landed || item.gone) return;
        item.velocity.setY(item.velocity.getY() - this.settings.getBrokenGravity());
        item.current.add(item.velocity);
        World world = this.displayLocation.getWorld();
        double surface = GravityUtil.groundY(world, item.current.getX(),
            item.current.getY() + 0.5D, item.current.getZ()) + this.settings.getBrokenGroundOffset();
        if (item.current.getY() <= surface) {
            item.current.setY(surface);
            item.velocity.zero();
            item.landed = true;
        }
        applyBroken(item, item.current, itemScale, debrisScale);
    }

    private boolean allBrokenLanded() {
        for (BrokenItem item : this.brokenItems) {
            if (!item.gone && !item.landed) return false;
        }
        return true;
    }

    /** The exact point where the crate was opened from the hand (ExcellentCrates context). */
    private Location handAnchor() {
        Location location = this.context.location();
        return location != null ? location.clone() : this.context.player().getLocation().clone();
    }

    /** Gather at the real ground below the clicked coordinate, not at a hard-coded air height. */
    private Vector handGatherPoint() {
        Location anchor = handAnchor();
        double y = GravityUtil.groundY(anchor)
            + this.settings.getBrokenGroundOffset()
            + this.settings.getBrokenHandGatherY();
        return new Vector(anchor.getX(), y, anchor.getZ());
    }

    private Vector handLiftTop() {
        return handGatherPoint().add(new Vector(0D, this.settings.getBrokenHandLiftHeight(), 0D));
    }

    private TextDisplay spawnDebris(Location location, String text) {
        return location.getWorld().spawn(location, TextDisplay.class, entity -> {
            entity.text(TextUtil.component(text, this.settings.getTextColorMode()));
            entity.setAlignment(TextDisplay.TextAlignment.CENTER);
            entity.setBillboard(org.bukkit.entity.Display.Billboard.FIXED);
            entity.setSeeThrough(false);
            entity.setInterpolationDelay(0);
            entity.setInterpolationDuration(0);
            entity.setTransformation(scaleTransform(0.001F));
        });
    }

    private void applyBroken(BrokenItem item, Vector pos, float itemScale, float debrisScale) {
        item.current = pos.clone();
        Location itemLocation = locationFrom(pos);
        itemLocation.setYaw(item.yaw);
        itemLocation.setPitch(0F);
        item.display.teleport(itemLocation);
        item.display.setTransformation(scaleTransform(itemScale));

        // Keep the original lying angle so the text stays readable from the player's eye.
        float debrisPitch = (float) -this.settings.getBrokenDebrisTiltDegrees();
        // A flat TextDisplay is centred on its origin; lift it fully above the block surface.
        double textLift = item.landed ? this.settings.getBrokenTextGroundOffset() : 0D;
        if (item.label != null) {
            Location labelLocation = locationFrom(pos.clone().add(item.labelOffset).add(new Vector(0D, textLift, 0D)));
            labelLocation.setYaw(item.yaw);
            labelLocation.setPitch(debrisPitch);
            item.label.teleport(labelLocation);
            item.label.setTransformation(scaleTransform(debrisScale));
        }
        if (item.chanceLabel != null) {
            Vector chanceOffset = item.chanceOffset.clone().add(new Vector(0D, textLift, 0D));
            Location chanceLocation = locationFrom(pos.clone().add(chanceOffset));
            chanceLocation.setYaw(item.yaw);
            chanceLocation.setPitch(debrisPitch);
            item.chanceLabel.teleport(chanceLocation);
            item.chanceLabel.setTransformation(scaleTransform(debrisScale * 0.85F));
        }
    }

    private Location locationFrom(Vector vector) {
        Location location = this.displayLocation.clone();
        location.setX(vector.getX());
        location.setY(vector.getY());
        location.setZ(vector.getZ());
        return location;
    }

    private static Vector lerp(Vector from, Vector to, double t) {
        return new Vector(
            from.getX() + (to.getX() - from.getX()) * t,
            from.getY() + (to.getY() - from.getY()) * t,
            from.getZ() + (to.getZ() - from.getZ()) * t);
    }

    private static double easeOut(double t) {
        return 1D - Math.pow(1D - Math.max(0D, Math.min(1D, t)), 3D);
    }

    private static double easeInOut(double t) {
        double v = Math.max(0D, Math.min(1D, t));
        return v * v * (3D - 2D * v);
    }

    private static Transformation scaleTransform(float scale) {
        return new Transformation(
            new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f());
    }

    private static ItemDisplay.ItemDisplayTransform parseItemTransform(String raw) {
        try {
            return ItemDisplay.ItemDisplayTransform.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return ItemDisplay.ItemDisplayTransform.GROUND;
        }
    }

    private static Reward randomFrom(List<Reward> rewards, Reward fallback) {
        if (rewards == null || rewards.isEmpty()) return fallback;
        return rewards.get(ThreadLocalRandom.current().nextInt(rewards.size()));
    }

    // ----------------------------------------------------------- SIMPLE ROLL
    private void createRewardDisplay() {
        this.rewardDisplay = this.displayLocation.getWorld().spawn(this.displayLocation, Item.class, entity -> {
            entity.setVelocity(new org.bukkit.util.Vector());
            entity.setGravity(this.settings.isGravity());
            entity.setCustomNameVisible(this.settings.isCustomNameVisible());
            entity.setPickupDelay(Integer.MAX_VALUE);
            entity.setUnlimitedLifetime(true);
            entity.setInvulnerable(true);
        });
    }

    private boolean tickSimpleRoll() {
        if (this.rollsLeft > 0) {
            if (this.localTick % Math.max(1, this.settings.getRollInterval()) == 0) {
                this.rollsLeft--;
                displayRolledItem(this.rollsLeft <= 0);
                playSpinCue(this.rollsLeft);
            }
            return true;
        }
        if (this.finishTicks > 0) {
            this.finishTicks--;
            return true;
        }
        if (hasPendingFinishParticle()) return true;
        finish();
        return false;
    }

    private void displayRolledItem(boolean last) {
        if (this.rewardDisplay == null) return;
        Reward reward = last ? this.context.reward().getGranted() : randomReward();
        if (reward == null) return;
        ItemStack stack = this.context.rewardPreview().createPreviewItem(reward);
        if (stack != null) this.rewardDisplay.setItemStack(stack);
        String name = ru.lqdfire.ecanimations.util.TextUtil.replace(
            this.settings.getNameTemplate(), placeholders());
        this.rewardDisplay.customName(TextUtil.component(name, this.settings.getTextColorMode()));

        if (last) {
            this.settings.getFinishSound().play(this.displayLocation);
            scheduleFinishParticle();
        }
    }

    // -------------------------------------------------------------- HOLOGRAM
    private void createHologramLines() {
        List<Reward> rewards = this.context.availableRewards();
        int count = Math.min(this.settings.getHologramLineCount(), Math.max(1, rewards == null ? 0 : rewards.size()));
        for (int i = 0; i < count; i++) {
            TextDisplay display = this.displayLocation.getWorld().spawn(
                this.displayLocation.clone().add(0, -i * this.settings.getHologram().getLineGap(), 0),
                TextDisplay.class,
                entity -> {
                    entity.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
                    entity.setAlignment(TextDisplay.TextAlignment.CENTER);
                }
            );
            this.textLines.add(display);
        }
    }

    private boolean tickHologram() {
        if (this.localTick % Math.max(1, this.settings.getHologramCycleTicks()) == 0) {
            List<Reward> rewards = this.context.availableRewards();
            for (int i = 0; i < this.textLines.size(); i++) {
                if (rewards == null || rewards.isEmpty()) break;
                Reward reward = rewards.get((i + (int) (this.localTick / this.settings.getHologramCycleTicks())) % rewards.size());
                ItemStack stack = this.context.rewardPreview().createPreviewItem(reward);
                var info = this.context.rewardPreview().getDisplayInfo(reward);
                String name = info == null || info.name() == null || info.name().isBlank()
                    ? String.valueOf(reward.getId())
                    : info.name();
                Component text = TextUtil.component("&e" + name, this.settings.getTextColorMode());
                this.textLines.get(i).text(text);
                if (stack != null && this.textLines.get(i) != null) {
                    // optional icon lines are handled by the shared hologram controller
                }
            }
            playSpinCue((int) (this.localTick / Math.max(1, this.settings.getHologramCycleTicks())));
        }
        if (this.localTick > this.settings.getHologramCycleTicks() * Math.max(4, this.textLines.size() * 3)) {
            finish();
            return false;
        }
        return true;
    }

    // --------------------------------------------------------------- INSTANT
    private boolean tickInstant() {
        if (this.finishTicks > 0) {
            this.finishTicks--;
            return true;
        }
        if (!this.finished) {
            this.settings.getFinishSound().play(this.displayLocation);
            scheduleFinishParticle();
            finish();
        }
        return hasPendingFinishParticle();
    }

    private boolean tickFirework() {
        if (this.localTick <= this.settings.getFireworkCount()) {
            if (this.settings.getFireworkDelay() <= 0 || this.localTick % this.settings.getFireworkDelay() == 0) {
                FireworkUtil.random(this.displayLocation, 1);
                this.settings.getFinishSound().play(this.displayLocation);
            }
            return true;
        }
        finish();
        return false;
    }

    private void finish() {
        if (this.finished) return;
        this.finished = true;
        if (this.settings.isFireworksOnFinish()) {
            FireworkUtil.random(this.displayLocation, this.settings.getFireworkCount());
        }
    }

    private Reward randomReward() {
        List<Reward> rewards = this.context.availableRewards();
        if (rewards == null || rewards.isEmpty()) return this.context.reward().getGranted();
        return rewards.get(ThreadLocalRandom.current().nextInt(rewards.size()));
    }

    /**
     * Hand transforms attach the item to the camera/right hand: with a moving reel that looks
     * like the centre item suddenly becomes huge and jumps to the front-right. They are forced
     * back to GUI for every world reel; GUI/FIXED/HEAD remain configurable.
     */
    @NotNull
    private ItemDisplay.ItemDisplayTransform reelTransform() {
        String raw = this.settings.getItemTransform().trim().toUpperCase(Locale.ROOT);
        if (raw.startsWith("FIRSTPERSON_") || raw.startsWith("THIRDPERSON_")) {
            return ItemDisplay.ItemDisplayTransform.GUI;
        }
        try {
            return ItemDisplay.ItemDisplayTransform.valueOf(raw);
        } catch (IllegalArgumentException ignored) {
            return ItemDisplay.ItemDisplayTransform.GUI;
        }
    }

    private void applyBillboard(ItemDisplay display) {
        WorldAnimationType type = this.settings.getType();
        if (type == WorldAnimationType.CIRCLE) {
            display.setBillboard(billboardForRing(RingMode.CIRCLE));
            return;
        }
        if (type == WorldAnimationType.VERTICAL_WHEEL) {
            display.setBillboard(billboardForRing(RingMode.VERTICAL_WHEEL));
            return;
        }
        display.setBillboard(parseBillboard(this.settings.getBillboard(),
            org.bukkit.entity.Display.Billboard.CENTER));
    }

    /** Labels follow the same orientation as their ring items. */
    private org.bukkit.entity.Display.Billboard labelBillboard() {
        WorldAnimationType type = this.settings.getType();
        if (type == WorldAnimationType.CIRCLE) return billboardForRing(RingMode.CIRCLE);
        if (type == WorldAnimationType.VERTICAL_WHEEL) return billboardForRing(RingMode.VERTICAL_WHEEL);
        return parseBillboard(this.settings.getBillboard(), org.bukkit.entity.Display.Billboard.CENTER);
    }

    private org.bukkit.entity.Display.Billboard billboardForRing(RingMode mode) {
        String raw = mode == RingMode.CIRCLE
            ? this.settings.getCircleBillboard()
            : this.settings.getVerticalBillboard();
        org.bukkit.entity.Display.Billboard fallback = mode == RingMode.CIRCLE
            ? org.bukkit.entity.Display.Billboard.CENTER
            : org.bukkit.entity.Display.Billboard.FIXED;
        return parseBillboard(raw, fallback);
    }

    private org.bukkit.entity.Display.Billboard parseBillboard(String raw,
                                                                org.bukkit.entity.Display.Billboard fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            return org.bukkit.entity.Display.Billboard.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private static final class Node {
        private final ItemDisplay item;
        private final TextDisplay text;
        private final TextDisplay chance;
        private final ItemStack original;
        private final Reward reward;
        private String rewardId;
        private ItemStack current;
        private boolean transformReady;
        private Node(ItemDisplay item, TextDisplay text, TextDisplay chance, ItemStack original, Reward reward) {
            this.item = item;
            this.text = text;
            this.chance = chance;
            this.reward = reward;
            this.rewardId = reward == null ? "unknown" : String.valueOf(reward.getId());
            this.original = original == null ? new ItemStack(org.bukkit.Material.AIR) : original.clone();
            this.current = this.original.clone();
        }
        private void remove() {
            if (item != null) item.remove();
            if (text != null) text.remove();
            if (chance != null) chance.remove();
        }
    }
}
