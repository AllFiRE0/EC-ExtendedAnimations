package ru.lqdfire.ecanimations.animation.world;

import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.config.HologramSettings;
import ru.lqdfire.ecanimations.util.ParticleSpec;
import ru.lqdfire.ecanimations.util.SoundSpec;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Complete configuration for world-based animations (modern + legacy + holographic). */
public final class WorldSettings {

    private String name = "World Animation";
    private WorldAnimationType type = WorldAnimationType.CSGO;

    private double yOffset = 0.5D;
    private int inFrontDistance = 3;
    private boolean useBlockCenter = true;
    private boolean hideHologramDuring = true;
    private String locationMode = "SMART";
    private double eyeHeightOffset = 0D;
    private boolean flattenLook = true;

    // Separate placement for crates opened by right-clicking a physical block.
    private String blockDetection = "AUTO";
    private String blockLocationMode = "BLOCK";
    private boolean blockUseCenter = true;
    private double blockXOffset = 0D;
    private double blockYOffset = 2D;
    private double blockZOffset = 0D;

    // Non-empty defaults so an older profile without a sounds section still produces audio.
    private SoundSpec spinSound = SoundSpec.parse("minecraft:block.note_block.bell;0.7;1.0", 1F, 1F, null);
    private SoundSpec finishSound = SoundSpec.parse("minecraft:block.note_block.chime;0.8;1.0", 1F, 1F, null);
    /** Minimum ticks between spin cues; 1 means one cue per actual reel/item change. */
    private int spinIntervalTicks = 1;
    private ParticleSpec spinParticle = ParticleSpec.EMPTY;
    private ParticleSpec finishParticle = ParticleSpec.EMPTY;
    private boolean particlesEnabled = true;
    private boolean fireworksOnFinish = true;
    private int fireworkCount = 1;
    private int fireworkDelay = 0;
    private HologramSettings hologram = HologramSettings.defaults();

    // CS:GO roulette
    private int totalRolls = 16;
    private int durationTicks = 120;
    private int finishDelayTicks = 40;
    private int visibleRadius = 3;
    private double itemSpacing = 0.6D;
    private double minScale = 0.16D;
    private double maxScale = 0.6D;
    private double csgoYOffset = 0.5D;
    private double textOffsetY = 0.6D;
    private boolean showText = true;
    private boolean glowWinner = false;
    private boolean glowColorFromRarity = false;
    private boolean reelItemGlow = false;
    private String reelItemGlowColor = "#FFFF85";
    private boolean reelTextGlow = false;
    private String reelTextGlowColor = "#FFFF85";
    private Easing easing = Easing.EASE_OUT_CUBIC;
    private String itemTransform = "GUI";
    private String billboard = "CENTER";
    private int interpolationDuration = 1;
    private ScrollDirection direction = ScrollDirection.RIGHT_TO_LEFT;
    private double scaleExponent = 2.5D;
    private double rowOffsetX = 0D;
    private double rowOffsetY = 0D;
    private double rowOffsetZ = 0D;
    private String textTemplate = "%reward_name%";
    private double textScale = 1D;
    private boolean lockWinnerInCenter = false;
    private double centerLockRadius = 0.5D;
    private double globalScale = 1D;
    private String textColorMode = "AUTO";
    private final Map<String, Double> itemScales = new LinkedHashMap<>();
    private final Map<Integer, Double> indexScales = new LinkedHashMap<>();

    // Circular orbit: same deterministic reel, but items travel around a horizontal ring.
    private double circleRadius = 1.28D;
    private int circleItemCount = 12;
    private int circleDurationTicks = 120;
    private int circleFinishDelayTicks = 40;
    private String circleDirection = "COUNTERCLOCKWISE";
    private String circleBillboard = "CENTER";

    // Vertical wheel: counter-clockwise ring in the XY plane with chance under every item.
    private double verticalRadius = 1.12D;
    private String verticalBillboard = "FIXED";
    /** Extra size multiplier for wheel items only: 1.68 makes them 20% bigger than the 1.4 preset. */
    private double verticalItemScale = 1.68D;
    /** Text scale for wheel names, independent of the shared csgo.text_scale. */
    private double verticalTextScale = 0.84D;
    /** Small forward offset so wheel labels render in front of the item instead of inside it. */
    private double verticalTextDepth = 0.03D;
    /** Winner is pinned to the top of the wheel and gets this extra size, like the CS:GO reel. */
    private double verticalWinnerScale = 1.6D;
    private int verticalItemCount = 12;
    private int verticalDurationTicks = 120;
    private int verticalFinishDelayTicks = 40;
    private String verticalDirection = "COUNTERCLOCKWISE";
    private boolean verticalShowChance = true;
    private String verticalChanceTemplate = "&7Шанс: &e%chance%";
    private String verticalNameTemplate = "&e%reward_name%";
    private double verticalNameOffsetY = 0.62D;
    private double verticalChanceOffsetY = 0.62D;
    private double verticalChanceScale = 0.7D;

    // Broken crate: spilled loot, falling sign, debris labels and the winner grab.
    private int brokenItemCount = 8;
    private double brokenItemScale = 0.55D;
    private String brokenItemTransform = "GROUND";
    private double brokenSpillRadius = 1.25D;
    private double brokenSpillHeight = -0.9D;
    private int brokenSpillTicks = 12;
    private double brokenGravity = 0.014D;
    private double brokenLaunchY = 0.09D;
    private double brokenGroundOffset = 0.06D;
    private double brokenTextGroundOffset = 0.02D;
    private SoundSpec brokenSpillSound = SoundSpec.parse("minecraft:block.chest.open;0.6;0.9", 1F, 1F, null);
    private int brokenPickupIntervalTicks = 40;
    private String brokenPickupOrder = "RANDOM";
    private SoundSpec brokenPickupSound = SoundSpec.parse("minecraft:entity.item.pickup;0.55;1.0", 1F, 1F, null);
    private double brokenWinnerScale = 1.6D;
    private int brokenWinRiseTicks = 18;
    private double brokenWinRiseHeight = 1.1D;
    private int brokenWinFlyTicks = 20;
    private SoundSpec brokenWinSound = SoundSpec.parse("minecraft:entity.firework_rocket.launch;0.7;1.0", 1F, 1F, null);
    private double brokenHandRadius = 1.15D;
    private double brokenHandScatterY = 0.55D;
    private int brokenHandScatterTicks = 12;
    private int brokenHandHoldTicks = 70;
    private int brokenHandGatherTicks = 24;
    private double brokenHandGatherY = 0.4D;
    private int brokenHandRemoveIntervalTicks = 5;
    private int brokenHandLiftTicks = 30;
    private double brokenHandLiftHeight = 1.2D;
    private int brokenHandWinnerHoldTicks = 60;
    private int brokenHandFlyTicks = 16;
    private double brokenHandWinnerScale = 1.2D;
    private SoundSpec brokenPopSound = SoundSpec.parse("minecraft:entity.firework_rocket.blast;0.3;1.5", 1F, 1F, null);
    private ParticleSpec brokenPopParticle = new ParticleSpec(Particle.CLOUD, 10, 0.12D, 0.12D, 0.12D, 0.01D);
    private boolean brokenSignEnabled = true;
    private boolean brokenSignBlockOnly = true;
    private int brokenSignFallTicks = 18;
    private double brokenSignDropHeight = 1.5D;
    private double brokenSignTiltDegrees = 72D;
    private double brokenSignBounce = 0.16D;
    private double brokenSignBackOffset = 0.8D;
    private double brokenSignGroundOffset = 0.25D;
    private String brokenSignTiltAxis = "X";
    private SoundSpec brokenSignImpactSound = SoundSpec.parse("minecraft:block.wood.break;0.5;0.85", 1F, 1F, null);
    private boolean brokenDebrisEnabled = true;
    private String brokenDebrisTemplate = "&e%reward_name%";
    private String brokenDebrisChanceTemplate = "&7%chance%";
    private boolean brokenDebrisShowChance = true;
    private double brokenDebrisScale = 0.42D;
    private double brokenDebrisOffsetX = 0.28D;
    private double brokenDebrisOffsetY = 0.04D;
    private double brokenDebrisOffsetZ = 0.28D;
    private double brokenDebrisChanceOffset = 0.34D;
    private double brokenDebrisTiltDegrees = 78D;

    // Simple roll
    private int rollAmount = 12;
    private int rollInterval = 5;
    private int simpleFinishDelay = 40;
    private double simpleYOffset = 0.35D;
    private boolean gravity = false;
    private boolean customNameVisible = true;
    private String nameTemplate = "%reward_name%";

    // Hologram roll
    private int hologramLineCount = 7;
    private int hologramCycleTicks = 4;
    private double hologramSpinSpeed = 2D;

    // Instant
    private int instantDelay = 0;

    @NotNull
    public static WorldSettings read(@NotNull ConfigurationSection section) {
        return read(section, null);
    }

    /** Reads a profile and overlays addon-wide hologram defaults for keys the profile does not define. */
    @NotNull
    public static WorldSettings read(@NotNull ConfigurationSection section,
                                     @org.jetbrains.annotations.Nullable ConfigurationSection fallbackHologram) {
        org.bukkit.configuration.file.YamlConfiguration merged = new org.bukkit.configuration.file.YamlConfiguration();
        if (fallbackHologram != null) {
            fallbackHologram.getValues(true).forEach((key, value) -> merged.set("hologram." + key, value));
        }
        section.getValues(true).forEach(merged::set);

        WorldSettings s = new WorldSettings();
        s.name = merged.getString("name", s.name);
        s.type = WorldAnimationType.parse(merged.getString("type", s.type.name()), WorldAnimationType.CSGO);

        s.yOffset = merged.getDouble("location.y_offset", merged.getDouble("y_offset", s.yOffset));
        s.inFrontDistance = merged.getInt("location.in_front_distance", s.inFrontDistance);
        s.useBlockCenter = merged.getBoolean("location.use_block_center", s.useBlockCenter);
        s.hideHologramDuring = merged.getBoolean("location.hide_hologram_during", s.hideHologramDuring);
        s.locationMode = merged.getString("location.mode", s.locationMode);
        s.eyeHeightOffset = merged.getDouble("location.eye_height_offset", s.eyeHeightOffset);
        s.flattenLook = merged.getBoolean("location.flatten_look", s.flattenLook);
        s.blockDetection = merged.getString("location.detection", s.blockDetection)
            .trim().toUpperCase(java.util.Locale.ROOT);
        ConfigurationSection block = merged.getConfigurationSection("location.block");
        if (block != null) {
            s.blockLocationMode = block.getString("mode", s.blockLocationMode).trim().toUpperCase(Locale.ROOT);
            s.blockUseCenter = block.getBoolean("use_center", s.blockUseCenter);
            s.blockXOffset = block.getDouble("x_offset", s.blockXOffset);
            s.blockYOffset = block.getDouble("y_offset", s.blockYOffset);
            s.blockZOffset = block.getDouble("z_offset", s.blockZOffset);
        }

        s.spinSound = SoundSpec.from(merged.get("sounds.spin"));
        s.finishSound = SoundSpec.from(merged.get("sounds.finish"));
        s.spinIntervalTicks = Math.max(1, merged.getInt("sounds.spin_interval_ticks", s.spinIntervalTicks));
        s.particlesEnabled = merged.getBoolean("particles.enabled", s.particlesEnabled);
        s.spinParticle = readParticle(merged.getConfigurationSection("particles.spin"));
        s.finishParticle = readParticle(merged.getConfigurationSection("particles.finish"));
        s.fireworksOnFinish = merged.getBoolean("effects.fireworks", s.fireworksOnFinish);
        s.fireworkCount = merged.getInt("effects.firework_count", s.fireworkCount);
        s.fireworkDelay = merged.getInt("effects.firework_delay", s.fireworkDelay);
        s.hologram = HologramSettings.read(merged.getConfigurationSection("hologram"));

        ConfigurationSection csgo = merged.getConfigurationSection("csgo");
        if (csgo != null) {
            s.totalRolls = csgo.getInt("total_rolls", s.totalRolls);
            s.durationTicks = csgo.getInt("duration_ticks", s.durationTicks);
            s.finishDelayTicks = csgo.getInt("finish_tick_delay", s.finishDelayTicks);
            s.visibleRadius = Math.max(1, csgo.getInt("visible_radius", s.visibleRadius));
            s.itemSpacing = csgo.getDouble("item_spacing", s.itemSpacing);
            s.minScale = csgo.getDouble("min_scale", s.minScale);
            s.maxScale = csgo.getDouble("max_scale", s.maxScale);
            s.csgoYOffset = csgo.getDouble("y_offset", s.csgoYOffset);
            s.textOffsetY = csgo.getDouble("text_offset_y", s.textOffsetY);
            s.showText = csgo.getBoolean("show_text", s.showText);
            s.glowWinner = csgo.getBoolean("glow_winner", s.glowWinner);
            s.glowColorFromRarity = csgo.getBoolean("glow_color_from_rarity", s.glowColorFromRarity);
            s.reelItemGlow = csgo.getBoolean("item_glow", s.reelItemGlow);
            s.reelItemGlowColor = csgo.getString("item_glow_color", s.reelItemGlowColor);
            s.reelTextGlow = csgo.getBoolean("text_glow", s.reelTextGlow);
            s.reelTextGlowColor = csgo.getString("text_glow_color", s.reelTextGlowColor);
            s.easing = Easing.parse(csgo.getString("easing", s.easing.name()), s.easing);
            s.itemTransform = csgo.getString("item_transform", s.itemTransform);
            s.billboard = csgo.getString("billboard", s.billboard);
            s.interpolationDuration = Math.max(0, csgo.getInt("interpolation_duration", s.interpolationDuration));
            s.direction = ScrollDirection.parse(csgo.getString("direction", s.direction.name()), s.direction);
            s.scaleExponent = csgo.getDouble("scale_exponent", s.scaleExponent);
            s.rowOffsetX = csgo.getDouble("row_offset_x", s.rowOffsetX);
            s.rowOffsetY = csgo.getDouble("row_offset_y", s.rowOffsetY);
            s.rowOffsetZ = csgo.getDouble("row_offset_z", s.rowOffsetZ);
            s.textTemplate = csgo.getString("text_template", s.textTemplate);
            s.textScale = csgo.getDouble("text_scale", s.textScale);
            s.lockWinnerInCenter = csgo.getBoolean("lock_winner_in_center", s.lockWinnerInCenter);
            s.centerLockRadius = csgo.getDouble("center_lock_radius", s.centerLockRadius);
            s.globalScale = csgo.getDouble("global_scale", s.globalScale);
            s.textColorMode = csgo.getString("text_color_mode", s.textColorMode);

            ConfigurationSection scales = csgo.getConfigurationSection("item_scales");
            if (scales != null) {
                for (String key : scales.getKeys(false)) {
                    double value = scales.getDouble(key, 1D);
                    if (value <= 0D) continue;
                    String normalized = key.trim().toLowerCase(Locale.ROOT);
                    String digits = normalized.replace("slot_", "").replace("index_", "");
                    if (digits.matches("\\d+")) {
                        s.indexScales.put(Integer.parseInt(digits), value);
                    } else {
                        s.itemScales.put(normalized, value);
                    }
                }
            }
        }

        ConfigurationSection circle = merged.getConfigurationSection("circle");
        if (circle != null) {
            s.circleRadius = circle.getDouble("radius", s.circleRadius);
            s.circleItemCount = Math.max(2, circle.getInt("item_count", s.circleItemCount));
            s.circleDurationTicks = Math.max(1, circle.getInt("duration_ticks", s.circleDurationTicks));
            s.circleFinishDelayTicks = Math.max(0, circle.getInt("finish_tick_delay", s.circleFinishDelayTicks));
            s.circleDirection = circle.getString("direction", s.circleDirection).trim().toUpperCase(Locale.ROOT);
            s.circleBillboard = circle.getString("billboard", s.circleBillboard).trim().toUpperCase(Locale.ROOT);
        }

        ConfigurationSection wheel = merged.getConfigurationSection("vertical_wheel");
        if (wheel != null) {
            s.verticalRadius = wheel.getDouble("radius", s.verticalRadius);
            s.verticalBillboard = wheel.getString("billboard", s.verticalBillboard).trim().toUpperCase(Locale.ROOT);
            s.verticalItemScale = wheel.getDouble("item_scale", s.verticalItemScale);
            s.verticalTextScale = wheel.getDouble("text_scale", s.verticalTextScale);
            s.verticalTextDepth = wheel.getDouble("text_depth", s.verticalTextDepth);
            s.verticalWinnerScale = wheel.getDouble("winner_scale", s.verticalWinnerScale);
            s.verticalItemCount = Math.max(2, wheel.getInt("item_count", s.verticalItemCount));
            s.verticalDurationTicks = Math.max(1, wheel.getInt("duration_ticks", s.verticalDurationTicks));
            s.verticalFinishDelayTicks = Math.max(0, wheel.getInt("finish_tick_delay", s.verticalFinishDelayTicks));
            s.verticalDirection = wheel.getString("direction", s.verticalDirection).trim().toUpperCase(Locale.ROOT);
            s.verticalShowChance = wheel.getBoolean("show_chance", s.verticalShowChance);
            s.verticalChanceTemplate = wheel.getString("chance_template", s.verticalChanceTemplate);
            s.verticalNameTemplate = wheel.getString("name_template", s.verticalNameTemplate);
            s.verticalNameOffsetY = wheel.getDouble("name_offset_y", s.verticalNameOffsetY);
            s.verticalChanceOffsetY = wheel.getDouble("chance_offset_y", s.verticalChanceOffsetY);
            s.verticalChanceScale = wheel.getDouble("chance_scale", s.verticalChanceScale);
        }

        ConfigurationSection broken = merged.getConfigurationSection("broken_crate");
        if (broken != null) {
            s.brokenItemCount = Math.max(2, broken.getInt("item_count", s.brokenItemCount));
            s.brokenItemScale = broken.getDouble("item_scale", s.brokenItemScale);
            s.brokenItemTransform = broken.getString("item_transform", s.brokenItemTransform);
            s.brokenSpillRadius = broken.getDouble("spill_radius", s.brokenSpillRadius);
            s.brokenSpillHeight = broken.getDouble("spill_height", s.brokenSpillHeight);
            s.brokenSpillTicks = Math.max(1, broken.getInt("spill_ticks", s.brokenSpillTicks));
            s.brokenGravity = Math.max(0.0001D, broken.getDouble("gravity", s.brokenGravity));
            s.brokenLaunchY = broken.getDouble("launch_y", s.brokenLaunchY);
            s.brokenGroundOffset = Math.max(0D, broken.getDouble("ground_offset", s.brokenGroundOffset));
            s.brokenTextGroundOffset = Math.max(0D, broken.getDouble("text_ground_offset", s.brokenTextGroundOffset));
            if (broken.contains("spill_sound")) s.brokenSpillSound = SoundSpec.from(broken.get("spill_sound"));
            s.brokenPickupIntervalTicks = Math.max(1, broken.getInt("pickup_interval_ticks", s.brokenPickupIntervalTicks));
            s.brokenPickupOrder = broken.getString("pickup_order", s.brokenPickupOrder).trim().toUpperCase(Locale.ROOT);
            if (broken.contains("pickup_sound")) s.brokenPickupSound = SoundSpec.from(broken.get("pickup_sound"));
            s.brokenWinnerScale = broken.getDouble("winner_scale", s.brokenWinnerScale);
            s.brokenWinRiseTicks = Math.max(1, broken.getInt("win_rise_ticks", s.brokenWinRiseTicks));
            s.brokenWinRiseHeight = broken.getDouble("win_rise_height", s.brokenWinRiseHeight);
            s.brokenWinFlyTicks = Math.max(1, broken.getInt("win_fly_ticks", s.brokenWinFlyTicks));
            if (broken.contains("win_sound")) s.brokenWinSound = SoundSpec.from(broken.get("win_sound"));
            s.brokenHandRadius = broken.getDouble("hand_radius", s.brokenHandRadius);
            s.brokenHandScatterY = broken.getDouble("hand_scatter_y", s.brokenHandScatterY);
            s.brokenHandScatterTicks = Math.max(1, broken.getInt("hand_scatter_ticks", s.brokenHandScatterTicks));
            s.brokenHandHoldTicks = Math.max(1, broken.getInt("hand_hold_ticks", s.brokenHandHoldTicks));
            s.brokenHandGatherTicks = Math.max(1, broken.getInt("hand_gather_ticks", s.brokenHandGatherTicks));
            s.brokenHandGatherY = broken.getDouble("hand_gather_y", s.brokenHandGatherY);
            s.brokenHandRemoveIntervalTicks = Math.max(1, broken.getInt("hand_remove_interval_ticks", s.brokenHandRemoveIntervalTicks));
            s.brokenHandLiftTicks = Math.max(1, broken.getInt("hand_lift_ticks", s.brokenHandLiftTicks));
            s.brokenHandLiftHeight = broken.getDouble("hand_lift_height", s.brokenHandLiftHeight);
            s.brokenHandWinnerHoldTicks = Math.max(1, broken.getInt("hand_winner_hold_ticks", s.brokenHandWinnerHoldTicks));
            s.brokenHandFlyTicks = Math.max(1, broken.getInt("hand_fly_ticks", s.brokenHandFlyTicks));
            s.brokenHandWinnerScale = broken.getDouble("hand_winner_scale", s.brokenHandWinnerScale);
            if (broken.contains("pop_sound")) s.brokenPopSound = SoundSpec.from(broken.get("pop_sound"));
            if (broken.contains("pop_particle")) s.brokenPopParticle = readParticle(broken.getConfigurationSection("pop_particle"));

            ConfigurationSection sign = broken.getConfigurationSection("sign");
            if (sign != null) {
                s.brokenSignEnabled = sign.getBoolean("enabled", s.brokenSignEnabled);
                s.brokenSignBlockOnly = sign.getBoolean("block_only", s.brokenSignBlockOnly);
                s.brokenSignFallTicks = Math.max(1, sign.getInt("fall_ticks", s.brokenSignFallTicks));
                s.brokenSignDropHeight = sign.getDouble("drop_height", s.brokenSignDropHeight);
                s.brokenSignTiltDegrees = sign.getDouble("tilt_degrees", s.brokenSignTiltDegrees);
                s.brokenSignBounce = Math.max(0D, sign.getDouble("bounce", s.brokenSignBounce));
                s.brokenSignBackOffset = sign.getDouble("back_offset", s.brokenSignBackOffset);
                s.brokenSignGroundOffset = Math.max(0D, sign.getDouble("ground_offset", s.brokenSignGroundOffset));
                s.brokenSignTiltAxis = sign.getString("tilt_axis", s.brokenSignTiltAxis).trim().toUpperCase(Locale.ROOT);
                if (sign.contains("impact_sound")) s.brokenSignImpactSound = SoundSpec.from(sign.get("impact_sound"));
            }

            ConfigurationSection debris = broken.getConfigurationSection("debris");
            if (debris != null) {
                s.brokenDebrisEnabled = debris.getBoolean("enabled", s.brokenDebrisEnabled);
                s.brokenDebrisTemplate = debris.getString("template", s.brokenDebrisTemplate);
                s.brokenDebrisChanceTemplate = debris.getString("chance_template", s.brokenDebrisChanceTemplate);
                s.brokenDebrisShowChance = debris.getBoolean("show_chance", s.brokenDebrisShowChance);
                s.brokenDebrisScale = debris.getDouble("scale", s.brokenDebrisScale);
                s.brokenDebrisOffsetX = debris.getDouble("offset_x", s.brokenDebrisOffsetX);
                s.brokenDebrisOffsetY = debris.getDouble("offset_y", s.brokenDebrisOffsetY);
                s.brokenDebrisOffsetZ = debris.getDouble("offset_z", s.brokenDebrisOffsetZ);
                s.brokenDebrisChanceOffset = debris.getDouble("chance_offset", s.brokenDebrisChanceOffset);
                s.brokenDebrisTiltDegrees = debris.getDouble("tilt_degrees", s.brokenDebrisTiltDegrees);
            }
        }

        ConfigurationSection simple = merged.getConfigurationSection("simple_roll");
        if (simple != null) {
            s.rollAmount = Math.max(1, simple.getInt("roll_amount", s.rollAmount));
            s.rollInterval = Math.max(1, simple.getInt("roll_interval", s.rollInterval));
            s.simpleFinishDelay = Math.max(0, simple.getInt("finish_delay", s.simpleFinishDelay));
            s.simpleYOffset = simple.getDouble("y_offset", s.simpleYOffset);
            s.gravity = simple.getBoolean("gravity", s.gravity);
            s.customNameVisible = simple.getBoolean("custom_name_visible", s.customNameVisible);
            s.nameTemplate = simple.getString("name_template", s.nameTemplate);
        }

        ConfigurationSection holo = merged.getConfigurationSection("hologram_roll");
        if (holo != null) {
            s.hologramLineCount = Math.max(1, holo.getInt("line_count", s.hologramLineCount));
            s.hologramCycleTicks = Math.max(1, holo.getInt("cycle_ticks", s.hologramCycleTicks));
            s.hologramSpinSpeed = holo.getDouble("spin_speed", s.hologramSpinSpeed);
        }

        ConfigurationSection instant = merged.getConfigurationSection("instant");
        if (instant != null) s.instantDelay = Math.max(0, instant.getInt("delay_ticks", s.instantDelay));

        return s;
    }

    public void write(@NotNull ConfigurationSection section) {
        section.set("name", this.name);
        section.set("type", this.type.name());
        section.set("location.y_offset", this.yOffset);
        section.set("location.in_front_distance", this.inFrontDistance);
        section.set("location.use_block_center", this.useBlockCenter);
        section.set("location.hide_hologram_during", this.hideHologramDuring);
        section.set("location.mode", this.locationMode);
        section.set("location.eye_height_offset", this.eyeHeightOffset);
        section.set("location.flatten_look", this.flattenLook);
        section.set("location.detection", this.blockDetection);
        ConfigurationSection block = section.createSection("location.block");
        block.set("mode", this.blockLocationMode);
        block.set("use_center", this.blockUseCenter);
        block.set("x_offset", this.blockXOffset);
        block.set("y_offset", this.blockYOffset);
        block.set("z_offset", this.blockZOffset);
        this.hologram.write(section.createSection("hologram"));

        section.set("particles.enabled", this.particlesEnabled);
        section.set("sounds.spin", this.spinSound.serialize());
        section.set("sounds.spin_interval_ticks", this.spinIntervalTicks);
        section.set("sounds.finish", this.finishSound.serialize());
        ParticleSpec.write(section.createSection("particles.spin"), this.spinParticle);
        ParticleSpec.write(section.createSection("particles.finish"), this.finishParticle);

        section.set("effects.fireworks", this.fireworksOnFinish);
        section.set("effects.firework_count", this.fireworkCount);
        section.set("effects.firework_delay", this.fireworkDelay);

        ConfigurationSection csgo = section.createSection("csgo");
        csgo.set("total_rolls", this.totalRolls);
        csgo.set("duration_ticks", this.durationTicks);
        csgo.set("finish_tick_delay", this.finishDelayTicks);
        csgo.set("visible_radius", this.visibleRadius);
        csgo.set("item_spacing", this.itemSpacing);
        csgo.set("min_scale", this.minScale);
        csgo.set("max_scale", this.maxScale);
        csgo.set("y_offset", this.csgoYOffset);
        csgo.set("text_offset_y", this.textOffsetY);
        csgo.set("show_text", this.showText);
        csgo.set("glow_winner", this.glowWinner);
        csgo.set("glow_color_from_rarity", this.glowColorFromRarity);
        csgo.set("item_glow", this.reelItemGlow);
        csgo.set("item_glow_color", this.reelItemGlowColor);
        csgo.set("text_glow", this.reelTextGlow);
        csgo.set("text_glow_color", this.reelTextGlowColor);
        csgo.set("easing", this.easing.name());
        csgo.set("item_transform", this.itemTransform);
        csgo.set("billboard", this.billboard);
        csgo.set("interpolation_duration", this.interpolationDuration);
        csgo.set("direction", this.direction.name());
        csgo.set("scale_exponent", this.scaleExponent);
        csgo.set("row_offset_x", this.rowOffsetX);
        csgo.set("row_offset_y", this.rowOffsetY);
        csgo.set("row_offset_z", this.rowOffsetZ);
        csgo.set("text_template", this.textTemplate);
        csgo.set("text_scale", this.textScale);
        csgo.set("lock_winner_in_center", this.lockWinnerInCenter);
        csgo.set("center_lock_radius", this.centerLockRadius);
        csgo.set("global_scale", this.globalScale);
        csgo.set("text_color_mode", this.textColorMode);
        ConfigurationSection scales = csgo.createSection("item_scales");
        this.indexScales.forEach((index, value) -> scales.set(String.valueOf(index), value));
        this.itemScales.forEach(scales::set);

        ConfigurationSection circle = section.createSection("circle");
        circle.set("radius", this.circleRadius);
        circle.set("item_count", this.circleItemCount);
        circle.set("duration_ticks", this.circleDurationTicks);
        circle.set("finish_tick_delay", this.circleFinishDelayTicks);
        circle.set("direction", this.circleDirection);
        circle.set("billboard", this.circleBillboard);

        ConfigurationSection wheel = section.createSection("vertical_wheel");
        wheel.set("radius", this.verticalRadius);
        wheel.set("billboard", this.verticalBillboard);
        wheel.set("item_scale", this.verticalItemScale);
        wheel.set("text_scale", this.verticalTextScale);
        wheel.set("text_depth", this.verticalTextDepth);
        wheel.set("winner_scale", this.verticalWinnerScale);
        wheel.set("item_count", this.verticalItemCount);
        wheel.set("duration_ticks", this.verticalDurationTicks);
        wheel.set("finish_tick_delay", this.verticalFinishDelayTicks);
        wheel.set("direction", this.verticalDirection);
        wheel.set("show_chance", this.verticalShowChance);
        wheel.set("chance_template", this.verticalChanceTemplate);
        wheel.set("name_template", this.verticalNameTemplate);
        wheel.set("name_offset_y", this.verticalNameOffsetY);
        wheel.set("chance_offset_y", this.verticalChanceOffsetY);
        wheel.set("chance_scale", this.verticalChanceScale);

        ConfigurationSection broken = section.createSection("broken_crate");
        broken.set("item_count", this.brokenItemCount);
        broken.set("item_scale", this.brokenItemScale);
        broken.set("item_transform", this.brokenItemTransform);
        broken.set("spill_radius", this.brokenSpillRadius);
        broken.set("spill_height", this.brokenSpillHeight);
        broken.set("spill_ticks", this.brokenSpillTicks);
        broken.set("gravity", this.brokenGravity);
        broken.set("launch_y", this.brokenLaunchY);
        broken.set("ground_offset", this.brokenGroundOffset);
        broken.set("text_ground_offset", this.brokenTextGroundOffset);
        broken.set("spill_sound", this.brokenSpillSound.serialize());
        broken.set("pickup_interval_ticks", this.brokenPickupIntervalTicks);
        broken.set("pickup_order", this.brokenPickupOrder);
        broken.set("pickup_sound", this.brokenPickupSound.serialize());
        broken.set("winner_scale", this.brokenWinnerScale);
        broken.set("win_rise_ticks", this.brokenWinRiseTicks);
        broken.set("win_rise_height", this.brokenWinRiseHeight);
        broken.set("win_fly_ticks", this.brokenWinFlyTicks);
        broken.set("win_sound", this.brokenWinSound.serialize());
        broken.set("hand_radius", this.brokenHandRadius);
        broken.set("hand_scatter_y", this.brokenHandScatterY);
        broken.set("hand_scatter_ticks", this.brokenHandScatterTicks);
        broken.set("hand_hold_ticks", this.brokenHandHoldTicks);
        broken.set("hand_gather_ticks", this.brokenHandGatherTicks);
        broken.set("hand_gather_y", this.brokenHandGatherY);
        broken.set("hand_remove_interval_ticks", this.brokenHandRemoveIntervalTicks);
        broken.set("hand_lift_ticks", this.brokenHandLiftTicks);
        broken.set("hand_lift_height", this.brokenHandLiftHeight);
        broken.set("hand_winner_hold_ticks", this.brokenHandWinnerHoldTicks);
        broken.set("hand_fly_ticks", this.brokenHandFlyTicks);
        broken.set("hand_winner_scale", this.brokenHandWinnerScale);
        broken.set("pop_sound", this.brokenPopSound.serialize());
        ParticleSpec.write(broken.createSection("pop_particle"), this.brokenPopParticle);

        ConfigurationSection sign = broken.createSection("sign");
        sign.set("enabled", this.brokenSignEnabled);
        sign.set("block_only", this.brokenSignBlockOnly);
        sign.set("fall_ticks", this.brokenSignFallTicks);
        sign.set("drop_height", this.brokenSignDropHeight);
        sign.set("tilt_degrees", this.brokenSignTiltDegrees);
        sign.set("bounce", this.brokenSignBounce);
        sign.set("back_offset", this.brokenSignBackOffset);
        sign.set("ground_offset", this.brokenSignGroundOffset);
        sign.set("tilt_axis", this.brokenSignTiltAxis);
        sign.set("impact_sound", this.brokenSignImpactSound.serialize());

        ConfigurationSection debris = broken.createSection("debris");
        debris.set("enabled", this.brokenDebrisEnabled);
        debris.set("template", this.brokenDebrisTemplate);
        debris.set("chance_template", this.brokenDebrisChanceTemplate);
        debris.set("show_chance", this.brokenDebrisShowChance);
        debris.set("scale", this.brokenDebrisScale);
        debris.set("offset_x", this.brokenDebrisOffsetX);
        debris.set("offset_y", this.brokenDebrisOffsetY);
        debris.set("offset_z", this.brokenDebrisOffsetZ);
        debris.set("chance_offset", this.brokenDebrisChanceOffset);
        debris.set("tilt_degrees", this.brokenDebrisTiltDegrees);

        ConfigurationSection simple = section.createSection("simple_roll");
        simple.set("roll_amount", this.rollAmount);
        simple.set("roll_interval", this.rollInterval);
        simple.set("finish_delay", this.simpleFinishDelay);
        simple.set("y_offset", this.simpleYOffset);
        simple.set("gravity", this.gravity);
        simple.set("custom_name_visible", this.customNameVisible);
        simple.set("name_template", this.nameTemplate);

        ConfigurationSection holo = section.createSection("hologram_roll");
        holo.set("line_count", this.hologramLineCount);
        holo.set("cycle_ticks", this.hologramCycleTicks);
        holo.set("spin_speed", this.hologramSpinSpeed);

        section.createSection("instant").set("delay_ticks", this.instantDelay);
    }

    private static ParticleSpec readParticle(ConfigurationSection section) {
        return section == null ? ParticleSpec.EMPTY : ParticleSpec.from(section);
    }

    /** Total multiplier for a reel item: global scale * per-reward scale * per-index scale. */
    public double getItemScale(@org.jetbrains.annotations.Nullable String rewardId, int index) {
        double scale = this.globalScale;
        if (rewardId != null) {
            Double byReward = this.itemScales.get(rewardId.toLowerCase(Locale.ROOT));
            if (byReward != null) scale *= byReward;
        }
        Double byIndex = this.indexScales.get(index);
        if (byIndex != null) scale *= byIndex;
        return scale;
    }

    public void setParticlesEnabled(boolean value) { this.particlesEnabled = value; }
    public void setMinScale(double value) { this.minScale = value; }
    public void setMaxScale(double value) { this.maxScale = value; }
    public void setGlowWinner(boolean value) { this.glowWinner = value; }
    public void setGlowColorFromRarity(boolean value) { this.glowColorFromRarity = value; }
    public void setReelItemGlow(boolean value) { this.reelItemGlow = value; }
    public void setReelItemGlowColor(@NotNull String value) { this.reelItemGlowColor = value; }
    public void setReelTextGlow(boolean value) { this.reelTextGlow = value; }
    public void setReelTextGlowColor(@NotNull String value) { this.reelTextGlowColor = value; }
    public void setGlobalScale(double value) { this.globalScale = value; }
    public void setTextColorMode(@NotNull String value) { this.textColorMode = value; }
    public void setItemScale(@NotNull String rewardId, double value) { this.itemScales.put(rewardId.toLowerCase(Locale.ROOT), value); }
    public void setIndexScale(int index, double value) { this.indexScales.put(index, value); }

    public void setName(@NotNull String name) { this.name = name; }
    public void setType(@NotNull WorldAnimationType type) { this.type = type; }
    public void setSpinSound(@NotNull SoundSpec sound) { this.spinSound = sound; }
    public void setSpinIntervalTicks(int value) { this.spinIntervalTicks = Math.max(1, value); }
    public void setFinishSound(@NotNull SoundSpec sound) { this.finishSound = sound; }
    public void setSpinParticle(@NotNull ParticleSpec particle) { this.spinParticle = particle; }
    public void setFinishParticle(@NotNull ParticleSpec particle) { this.finishParticle = particle; }
    public void setFireworksOnFinish(boolean value) { this.fireworksOnFinish = value; }
    public void setFireworkCount(int value) { this.fireworkCount = value; }
    public void setFireworkDelay(int value) { this.fireworkDelay = value; }
    public void setLocationMode(@NotNull String mode) { this.locationMode = mode; }
    public void setYOffset(double value) { this.yOffset = value; }
    public void setCsgoYOffset(double value) { this.csgoYOffset = value; }
    public void setBlockYOffset(double value) { this.blockYOffset = value; }
    public void setItemSpacing(double value) { this.itemSpacing = value; }
    public void setTextOffsetY(double value) { this.textOffsetY = value; }
    public void setTextScale(double value) { this.textScale = value; }
    public void setHologramYOffset(double value) { this.hologram.setYOffset(value); }
    public void setHologramScale(double value) { this.hologram.setScale(value); }
    public void setHologramIconScale(double value) { this.hologram.setIconScale(value); }
    public void setInFrontDistance(int value) { this.inFrontDistance = value; }
    public void setDirection(@NotNull ScrollDirection direction) { this.direction = direction; }
    public void setScaleExponent(double value) { this.scaleExponent = value; }
    public void setTextTemplate(@NotNull String template) { this.textTemplate = template; }
    public void setLockWinnerInCenter(boolean value) { this.lockWinnerInCenter = value; }
    public void setHologramLineGap(double value) { this.hologram.setLineGap(value); }
    public void setTotalRolls(int value) { this.totalRolls = value; }
    public void setDurationTicks(int value) { this.durationTicks = value; }
    public void setFinishDelayTicks(int value) { this.finishDelayTicks = value; }
    public void setCircleRadius(double value) { this.circleRadius = value; }
    public void setCircleItemCount(int value) { this.circleItemCount = Math.max(2, value); }
    public void setCircleDurationTicks(int value) { this.circleDurationTicks = Math.max(1, value); }
    public void setCircleFinishDelayTicks(int value) { this.circleFinishDelayTicks = Math.max(0, value); }
    public void setCircleDirection(@NotNull String value) { this.circleDirection = value.trim().toUpperCase(Locale.ROOT); }
    public void setCircleBillboard(@NotNull String value) { this.circleBillboard = value.trim().toUpperCase(Locale.ROOT); }
    public void setVerticalRadius(double value) { this.verticalRadius = value; }
    public void setVerticalBillboard(@NotNull String value) { this.verticalBillboard = value.trim().toUpperCase(Locale.ROOT); }
    public void setVerticalItemScale(double value) { this.verticalItemScale = value; }
    public void setVerticalTextScale(double value) { this.verticalTextScale = value; }
    public void setVerticalTextDepth(double value) { this.verticalTextDepth = value; }
    public void setVerticalWinnerScale(double value) { this.verticalWinnerScale = value; }
    public void setVerticalItemCount(int value) { this.verticalItemCount = Math.max(2, value); }
    public void setVerticalDurationTicks(int value) { this.verticalDurationTicks = Math.max(1, value); }
    public void setVerticalFinishDelayTicks(int value) { this.verticalFinishDelayTicks = Math.max(0, value); }
    public void setVerticalDirection(@NotNull String value) { this.verticalDirection = value.trim().toUpperCase(Locale.ROOT); }
    public void setVerticalShowChance(boolean value) { this.verticalShowChance = value; }
    public void setVerticalChanceTemplate(@NotNull String value) { this.verticalChanceTemplate = value; }
    public void setVerticalNameTemplate(@NotNull String value) { this.verticalNameTemplate = value; }
    public void setVerticalNameOffsetY(double value) { this.verticalNameOffsetY = value; }
    public void setVerticalChanceOffsetY(double value) { this.verticalChanceOffsetY = value; }
    public void setVerticalChanceScale(double value) { this.verticalChanceScale = value; }

    public void setBrokenItemCount(int value) { this.brokenItemCount = Math.max(2, value); }
    public void setBrokenItemScale(double value) { this.brokenItemScale = value; }
    public void setBrokenItemTransform(@NotNull String value) { this.brokenItemTransform = value; }
    public void setBrokenSpillRadius(double value) { this.brokenSpillRadius = value; }
    public void setBrokenSpillHeight(double value) { this.brokenSpillHeight = value; }
    public void setBrokenSpillTicks(int value) { this.brokenSpillTicks = Math.max(1, value); }
    public void setBrokenGravity(double value) { this.brokenGravity = Math.max(0.0001D, value); }
    public void setBrokenLaunchY(double value) { this.brokenLaunchY = value; }
    public void setBrokenGroundOffset(double value) { this.brokenGroundOffset = Math.max(0D, value); }
    public void setBrokenTextGroundOffset(double value) { this.brokenTextGroundOffset = Math.max(0D, value); }
    public void setBrokenSpillSound(@NotNull SoundSpec value) { this.brokenSpillSound = value; }
    public void setBrokenPickupIntervalTicks(int value) { this.brokenPickupIntervalTicks = Math.max(1, value); }
    public void setBrokenPickupOrder(@NotNull String value) { this.brokenPickupOrder = value.trim().toUpperCase(Locale.ROOT); }
    public void setBrokenPickupSound(@NotNull SoundSpec value) { this.brokenPickupSound = value; }
    public void setBrokenWinnerScale(double value) { this.brokenWinnerScale = value; }
    public void setBrokenWinRiseTicks(int value) { this.brokenWinRiseTicks = Math.max(1, value); }
    public void setBrokenWinRiseHeight(double value) { this.brokenWinRiseHeight = value; }
    public void setBrokenWinFlyTicks(int value) { this.brokenWinFlyTicks = Math.max(1, value); }
    public void setBrokenWinSound(@NotNull SoundSpec value) { this.brokenWinSound = value; }
    public void setBrokenHandRadius(double value) { this.brokenHandRadius = value; }
    public void setBrokenHandScatterY(double value) { this.brokenHandScatterY = value; }
    public void setBrokenHandScatterTicks(int value) { this.brokenHandScatterTicks = Math.max(1, value); }
    public void setBrokenHandHoldTicks(int value) { this.brokenHandHoldTicks = Math.max(1, value); }
    public void setBrokenHandGatherTicks(int value) { this.brokenHandGatherTicks = Math.max(1, value); }
    public void setBrokenHandGatherY(double value) { this.brokenHandGatherY = value; }
    public void setBrokenHandRemoveIntervalTicks(int value) { this.brokenHandRemoveIntervalTicks = Math.max(1, value); }
    public void setBrokenHandLiftTicks(int value) { this.brokenHandLiftTicks = Math.max(1, value); }
    public void setBrokenHandLiftHeight(double value) { this.brokenHandLiftHeight = value; }
    public void setBrokenHandWinnerHoldTicks(int value) { this.brokenHandWinnerHoldTicks = Math.max(1, value); }
    public void setBrokenHandFlyTicks(int value) { this.brokenHandFlyTicks = Math.max(1, value); }
    public void setBrokenHandWinnerScale(double value) { this.brokenHandWinnerScale = value; }
    public void setBrokenPopSound(@NotNull SoundSpec value) { this.brokenPopSound = value; }
    public void setBrokenPopParticle(@NotNull ParticleSpec value) { this.brokenPopParticle = value; }
    public void setBrokenSignEnabled(boolean value) { this.brokenSignEnabled = value; }
    public void setBrokenSignBlockOnly(boolean value) { this.brokenSignBlockOnly = value; }
    public void setBrokenSignFallTicks(int value) { this.brokenSignFallTicks = Math.max(1, value); }
    public void setBrokenSignDropHeight(double value) { this.brokenSignDropHeight = value; }
    public void setBrokenSignTiltDegrees(double value) { this.brokenSignTiltDegrees = value; }
    public void setBrokenSignBounce(double value) { this.brokenSignBounce = Math.max(0D, value); }
    public void setBrokenSignBackOffset(double value) { this.brokenSignBackOffset = value; }
    public void setBrokenSignGroundOffset(double value) { this.brokenSignGroundOffset = Math.max(0D, value); }
    public void setBrokenSignTiltAxis(@NotNull String value) { this.brokenSignTiltAxis = value; }
    public void setBrokenSignImpactSound(@NotNull SoundSpec value) { this.brokenSignImpactSound = value; }
    public void setBrokenDebrisEnabled(boolean value) { this.brokenDebrisEnabled = value; }
    public void setBrokenDebrisTemplate(@NotNull String value) { this.brokenDebrisTemplate = value; }
    public void setBrokenDebrisChanceTemplate(@NotNull String value) { this.brokenDebrisChanceTemplate = value; }
    public void setBrokenDebrisShowChance(boolean value) { this.brokenDebrisShowChance = value; }
    public void setBrokenDebrisScale(double value) { this.brokenDebrisScale = value; }
    public void setBrokenDebrisOffsetX(double value) { this.brokenDebrisOffsetX = value; }
    public void setBrokenDebrisOffsetY(double value) { this.brokenDebrisOffsetY = value; }
    public void setBrokenDebrisOffsetZ(double value) { this.brokenDebrisOffsetZ = value; }
    public void setBrokenDebrisChanceOffset(double value) { this.brokenDebrisChanceOffset = value; }
    public void setBrokenDebrisTiltDegrees(double value) { this.brokenDebrisTiltDegrees = value; }

    public void setRollAmount(int value) { this.rollAmount = value; }
    public void setRollInterval(int value) { this.rollInterval = value; }
    public void setSimpleFinishDelay(int value) { this.simpleFinishDelay = value; }

    @NotNull public String getName() { return name; }
    @NotNull public WorldAnimationType getType() { return type; }
    public double getYOffset() { return yOffset; }
    public int getInFrontDistance() { return inFrontDistance; }
    public boolean isUseBlockCenter() { return useBlockCenter; }
    public boolean isHideHologramDuring() { return hideHologramDuring; }
    @NotNull public String getLocationMode() { return locationMode; }
    public double getEyeHeightOffset() { return eyeHeightOffset; }
    public boolean isFlattenLook() { return flattenLook; }
    @NotNull public String getBlockDetection() { return blockDetection; }
    @NotNull public String getBlockLocationMode() { return blockLocationMode; }
    public boolean isBlockUseCenter() { return blockUseCenter; }
    public double getBlockXOffset() { return blockXOffset; }
    public double getBlockYOffset() { return blockYOffset; }
    public double getBlockZOffset() { return blockZOffset; }
    @NotNull public SoundSpec getSpinSound() { return spinSound; }
    public int getSpinIntervalTicks() { return spinIntervalTicks; }
    @NotNull public SoundSpec getFinishSound() { return finishSound; }
    @NotNull public ParticleSpec getSpinParticle() { return spinParticle; }
    @NotNull public ParticleSpec getFinishParticle() { return finishParticle; }
    public boolean isParticlesEnabled() { return particlesEnabled; }
    public boolean isFireworksOnFinish() { return fireworksOnFinish; }
    public int getFireworkCount() { return fireworkCount; }
    public int getFireworkDelay() { return fireworkDelay; }
    @NotNull public HologramSettings getHologram() { return hologram; }
    public int getTotalRolls() { return totalRolls; }
    public int getDurationTicks() { return durationTicks; }
    public int getFinishDelayTicks() { return finishDelayTicks; }
    public double getCircleRadius() { return circleRadius; }
    public int getCircleItemCount() { return circleItemCount; }
    public int getCircleDurationTicks() { return circleDurationTicks; }
    public int getCircleFinishDelayTicks() { return circleFinishDelayTicks; }
    @NotNull public String getCircleDirection() { return circleDirection; }
    @NotNull public String getCircleBillboard() { return circleBillboard; }
    public double getVerticalRadius() { return verticalRadius; }
    @NotNull public String getVerticalBillboard() { return verticalBillboard; }
    public double getVerticalItemScale() { return verticalItemScale; }
    public double getVerticalTextScale() { return verticalTextScale; }
    public double getVerticalTextDepth() { return verticalTextDepth; }
    public double getVerticalWinnerScale() { return verticalWinnerScale; }
    public int getVerticalItemCount() { return verticalItemCount; }
    public int getVerticalDurationTicks() { return verticalDurationTicks; }
    public int getVerticalFinishDelayTicks() { return verticalFinishDelayTicks; }
    @NotNull public String getVerticalDirection() { return verticalDirection; }
    public boolean isVerticalShowChance() { return verticalShowChance; }
    @NotNull public String getVerticalChanceTemplate() { return verticalChanceTemplate; }
    @NotNull public String getVerticalNameTemplate() { return verticalNameTemplate; }
    public double getVerticalNameOffsetY() { return verticalNameOffsetY; }
    public double getVerticalChanceOffsetY() { return verticalChanceOffsetY; }
    public double getVerticalChanceScale() { return verticalChanceScale; }

    public int getBrokenItemCount() { return brokenItemCount; }
    public double getBrokenItemScale() { return brokenItemScale; }
    @NotNull public String getBrokenItemTransform() { return brokenItemTransform; }
    public double getBrokenSpillRadius() { return brokenSpillRadius; }
    public double getBrokenSpillHeight() { return brokenSpillHeight; }
    public int getBrokenSpillTicks() { return brokenSpillTicks; }
    public double getBrokenGravity() { return brokenGravity; }
    public double getBrokenLaunchY() { return brokenLaunchY; }
    public double getBrokenGroundOffset() { return brokenGroundOffset; }
    public double getBrokenTextGroundOffset() { return brokenTextGroundOffset; }
    @NotNull public SoundSpec getBrokenSpillSound() { return brokenSpillSound; }
    public int getBrokenPickupIntervalTicks() { return brokenPickupIntervalTicks; }
    @NotNull public String getBrokenPickupOrder() { return brokenPickupOrder; }
    @NotNull public SoundSpec getBrokenPickupSound() { return brokenPickupSound; }
    public double getBrokenWinnerScale() { return brokenWinnerScale; }
    public int getBrokenWinRiseTicks() { return brokenWinRiseTicks; }
    public double getBrokenWinRiseHeight() { return brokenWinRiseHeight; }
    public int getBrokenWinFlyTicks() { return brokenWinFlyTicks; }
    @NotNull public SoundSpec getBrokenWinSound() { return brokenWinSound; }
    public double getBrokenHandRadius() { return brokenHandRadius; }
    public double getBrokenHandScatterY() { return brokenHandScatterY; }
    public int getBrokenHandScatterTicks() { return brokenHandScatterTicks; }
    public int getBrokenHandHoldTicks() { return brokenHandHoldTicks; }
    public int getBrokenHandGatherTicks() { return brokenHandGatherTicks; }
    public double getBrokenHandGatherY() { return brokenHandGatherY; }
    public int getBrokenHandRemoveIntervalTicks() { return brokenHandRemoveIntervalTicks; }
    public int getBrokenHandLiftTicks() { return brokenHandLiftTicks; }
    public double getBrokenHandLiftHeight() { return brokenHandLiftHeight; }
    public int getBrokenHandWinnerHoldTicks() { return brokenHandWinnerHoldTicks; }
    public int getBrokenHandFlyTicks() { return brokenHandFlyTicks; }
    public double getBrokenHandWinnerScale() { return brokenHandWinnerScale; }
    @NotNull public SoundSpec getBrokenPopSound() { return brokenPopSound; }
    @NotNull public ParticleSpec getBrokenPopParticle() { return brokenPopParticle; }
    public boolean isBrokenSignEnabled() { return brokenSignEnabled; }
    public boolean isBrokenSignBlockOnly() { return brokenSignBlockOnly; }
    public int getBrokenSignFallTicks() { return brokenSignFallTicks; }
    public double getBrokenSignDropHeight() { return brokenSignDropHeight; }
    public double getBrokenSignTiltDegrees() { return brokenSignTiltDegrees; }
    public double getBrokenSignBounce() { return brokenSignBounce; }
    public double getBrokenSignBackOffset() { return brokenSignBackOffset; }
    public double getBrokenSignGroundOffset() { return brokenSignGroundOffset; }
    @NotNull public String getBrokenSignTiltAxis() { return brokenSignTiltAxis; }
    @NotNull public SoundSpec getBrokenSignImpactSound() { return brokenSignImpactSound; }
    public boolean isBrokenDebrisEnabled() { return brokenDebrisEnabled; }
    @NotNull public String getBrokenDebrisTemplate() { return brokenDebrisTemplate; }
    @NotNull public String getBrokenDebrisChanceTemplate() { return brokenDebrisChanceTemplate; }
    public boolean isBrokenDebrisShowChance() { return brokenDebrisShowChance; }
    public double getBrokenDebrisScale() { return brokenDebrisScale; }
    public double getBrokenDebrisOffsetX() { return brokenDebrisOffsetX; }
    public double getBrokenDebrisOffsetY() { return brokenDebrisOffsetY; }
    public double getBrokenDebrisOffsetZ() { return brokenDebrisOffsetZ; }
    public double getBrokenDebrisChanceOffset() { return brokenDebrisChanceOffset; }
    public double getBrokenDebrisTiltDegrees() { return brokenDebrisTiltDegrees; }

    public int getVisibleRadius() { return visibleRadius; }
    public double getItemSpacing() { return itemSpacing; }
    public double getMinScale() { return minScale; }
    public double getMaxScale() { return maxScale; }
    public double getCsgoYOffset() { return csgoYOffset; }
    public double getTextOffsetY() { return textOffsetY; }
    public boolean isShowText() { return showText; }
    public boolean isGlowWinner() { return glowWinner; }
    public boolean isGlowColorFromRarity() { return glowColorFromRarity; }
    public boolean isReelItemGlow() { return reelItemGlow; }
    @NotNull public String getReelItemGlowColor() { return reelItemGlowColor; }
    public boolean isReelTextGlow() { return reelTextGlow; }
    @NotNull public String getReelTextGlowColor() { return reelTextGlowColor; }
    @NotNull public Easing getEasing() { return easing; }
    @NotNull public String getItemTransform() { return itemTransform; }
    @NotNull public String getBillboard() { return billboard; }
    public int getInterpolationDuration() { return interpolationDuration; }
    @NotNull public ScrollDirection getDirection() { return direction; }
    public double getScaleExponent() { return scaleExponent; }
    public double getRowOffsetX() { return rowOffsetX; }
    public double getRowOffsetY() { return rowOffsetY; }
    public double getRowOffsetZ() { return rowOffsetZ; }
    @NotNull public String getTextTemplate() { return textTemplate; }
    public double getTextScale() { return textScale; }
    public boolean isLockWinnerInCenter() { return lockWinnerInCenter; }
    public double getCenterLockRadius() { return centerLockRadius; }
    public double getGlobalScale() { return globalScale; }
    @NotNull public String getTextColorMode() { return textColorMode; }
    @NotNull public Map<String, Double> getItemScales() { return itemScales; }
    @NotNull public Map<Integer, Double> getIndexScales() { return indexScales; }
    public int getRollAmount() { return rollAmount; }
    public int getRollInterval() { return rollInterval; }
    public int getSimpleFinishDelay() { return simpleFinishDelay; }
    public double getSimpleYOffset() { return simpleYOffset; }
    public boolean isGravity() { return gravity; }
    public boolean isCustomNameVisible() { return customNameVisible; }
    @NotNull public String getNameTemplate() { return nameTemplate; }
    public int getHologramLineCount() { return hologramLineCount; }
    public int getHologramCycleTicks() { return hologramCycleTicks; }
    public double getHologramSpinSpeed() { return hologramSpinSpeed; }
    public int getInstantDelay() { return instantDelay; }
}
