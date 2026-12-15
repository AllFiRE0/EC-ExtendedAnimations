package ru.lqdfire.ecanimations.preset;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.animation.menu.ContentSpec;
import ru.lqdfire.ecanimations.animation.menu.MenuSettings;
import ru.lqdfire.ecanimations.animation.menu.SpinMode;
import ru.lqdfire.ecanimations.animation.menu.SpinnerSettings;
import ru.lqdfire.ecanimations.animation.menu.SpinnerType;
import ru.lqdfire.ecanimations.animation.menu.WeightedItem;
import ru.lqdfire.ecanimations.animation.world.ScrollDirection;
import ru.lqdfire.ecanimations.animation.world.WorldAnimationType;
import ru.lqdfire.ecanimations.animation.world.WorldSettings;
import ru.lqdfire.ecanimations.config.HologramSettings;
import ru.lqdfire.ecanimations.util.ParticleSpec;
import ru.lqdfire.ecanimations.util.SoundSpec;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Default profiles reproducing the old ExcellentCrates animations with every knob exposed. */
public final class Presets {

    private static final Map<String, MenuSettings> MENU = new LinkedHashMap<>();
    private static final Map<String, WorldSettings> WORLD = new LinkedHashMap<>();

    static {
        buildMenuPresets();
        buildWorldPresets();
    }

    private Presets() {}

    @NotNull
    public static Map<String, MenuSettings> menus() { return MENU; }

    @NotNull
    public static Map<String, WorldSettings> worlds() { return WORLD; }

    // ------------------------------------------------------------------ menu
    private static void buildMenuPresets() {
        MENU.put("csgo", csgo());
        MENU.put("mystery", mystery());
        MENU.put("roulette", roulette());
        MENU.put("enclosing", enclosing());
        MENU.put("storm", storm());
        MENU.put("chests_full", selection("Chests (Pick 3)", 27, 3, slots(10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25)));
        MENU.put("chests_mini", selection("Chests (Pick 1)", 27, 1, slots(10, 11, 12, 13, 14, 15, 16)));
        MENU.put("selective_1", selection("Select 1 Reward", 54, 1, rewardSlots()));
        MENU.put("selective_3", selection("Select 3 Rewards", 54, 3, rewardSlots()));
        MENU.put("hacking_x4", hacking());
        MENU.put("tnt_ignite", tnt());
        MENU.put("anim_1", anim1());
        MENU.put("spin_1", spin("Spin 1", 27, slots(10, 11, 12, 13, 14, 15, 16)));
        MENU.put("spin_3_rows", spin("Spin 3 Rows", 45, slots(10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34)));
        MENU.put("wander", wander());
    }

    private static MenuSettings csgo() {
        MenuSettings s = base("CS:GO Roulette", 27, 13);
        s.getSpinners().put("reward", spinner(SpinnerType.REWARD, SpinMode.SEQUENTAL,
            slots(17, 16, 15, 14, 13, 12, 11, 10, 9),
            List.of("12:1", "12:2", "12:3", "12:4", "5:6", "3:8", "2:10", "1:12"),
            SoundSpec.parse("minecraft:block.note_block.xylophone;0.7;1.0", 1F, 1F, null)));
        List<Integer> border = new ArrayList<>();
        for (int i = 0; i < 27; i++) if (i != 4 && i != 22 && i < 9 || i > 18) border.add(i);
        s.getSpinners().put("border", spinner(SpinnerType.ANIMATION, SpinMode.INDEPENDENT, border,
            List.of("12:1", "12:2", "12:3", "12:4", "5:6", "3:8", "2:10", "1:12"), SoundSpec.EMPTY));
        s.getSpinners().get("border").getItems().putAll(rainbowItems());
        s.getContent().put("arrow_left", staticItem("&e«", Material.ARROW, slots(4)));
        s.getContent().put("arrow_right", staticItem("&e»", Material.ARROW, slots(22)));
        return s;
    }

    private static MenuSettings mystery() {
        MenuSettings s = base("Mystery", 27, 13);
        s.getSpinners().put("reward", spinner(SpinnerType.REWARD, SpinMode.INDEPENDENT, slots(13),
            List.of("12:1", "12:2", "12:3", "12:4", "5:6", "3:8", "2:10", "1:12"),
            SoundSpec.parse("minecraft:block.note_block.xylophone;0.7;1.0", 1F, 1F, null)));
        List<Integer> background = new ArrayList<>();
        for (int i = 0; i < 27; i++) if (i != 13) background.add(i);
        SpinnerSettings bg = spinner(SpinnerType.ANIMATION, SpinMode.INDEPENDENT, background, List.of("126:1"), SoundSpec.EMPTY);
        bg.getItems().putAll(rainbowItems());
        s.getSpinners().put("rainbow", bg);
        return s;
    }

    private static MenuSettings roulette() {
        MenuSettings s = base("Roulette", 45, 20);
        s.getSpinners().put("reward", spinner(SpinnerType.REWARD, SpinMode.SEQUENTAL,
            slots(39, 40, 41, 33, 24, 15, 5, 4, 3, 11, 20, 29),
            List.of("12:1", "12:2", "12:3", "12:4", "5:6", "3:8", "2:10", "1:12"),
            SoundSpec.parse("minecraft:block.note_block.banjo;0.7;1.0", 1F, 1F, null)));
        s.getContent().put("fill", staticItem("&8■", Material.BLACK_STAINED_GLASS_PANE, slots(19, 21)));
        return s;
    }

    private static MenuSettings enclosing() {
        MenuSettings s = base("Enclosing", 45, 22);
        s.getSpinners().put("reward", spinner(SpinnerType.REWARD, SpinMode.SEQUENTAL, ringSlots(45),
            List.of("8:1", "6:3", "4:6", "2:10", "1:14"), SoundSpec.parse("minecraft:block.piston.extend;0.6;1.0", 1F, 1F, null)));
        int[] delays = {13, 19, 25, 31, 37, 43, 49};
        Material[] mats = {Material.BLACK_STAINED_GLASS_PANE, Material.GRAY_STAINED_GLASS_PANE, Material.LIGHT_GRAY_STAINED_GLASS_PANE, Material.WHITE_STAINED_GLASS_PANE};
        for (int i = 0; i < delays.length; i++) {
            s.getSpinners().put("fill_" + i, spinner(SpinnerType.ANIMATION, SpinMode.SYNCRHONIZED, ringLayer(45, i),
                List.of("1:1"), SoundSpec.EMPTY));
            s.getSpinners().get("fill_" + i).setStartTickOverride(delays[i]);
            s.getSpinners().get("fill_" + i).getItems().put("pane", new WeightedItem(new ItemStack(mats[Math.min(mats.length - 1, i / 2)]), 100));
        }
        return s;
    }

    private static MenuSettings storm() {
        MenuSettings s = base("Storm", 54, 49);
        s.getSpinners().put("reward", spinner(SpinnerType.REWARD, SpinMode.SEQUENTAL, slots(49),
            List.of("1:1"), SoundSpec.parse("minecraft:block.amethyst_block.resonate;0.8;1.0", 1F, 1F, null)));
        s.getSpinners().get("reward").setStartTickOverride(83);
        s.getSpinners().put("clouds", spinner(SpinnerType.ANIMATION, SpinMode.SEQUENTAL, slots(9, 10, 11, 12, 13, 14, 15, 16, 17),
            List.of("10:1"), SoundSpec.parse("minecraft:weather.rain;0.4;1.0", 1F, 1F, null)));
        s.getSpinners().get("clouds").getItems().put("cloud", new WeightedItem(new ItemStack(Material.WHITE_STAINED_GLASS_PANE), 100));
        s.getSpinners().put("thunder", spinner(SpinnerType.ANIMATION, SpinMode.SYNCRHONIZED, slots(10, 16, 37, 43),
            List.of("2:1"), SoundSpec.parse("minecraft:entity.lightning_bolt.thunder;0.8;1.0", 1F, 1F, null)));
        s.getSpinners().get("thunder").setStartTickOverride(52);
        s.getSpinners().get("thunder").getItems().put("bolt", new WeightedItem(new ItemStack(Material.YELLOW_STAINED_GLASS_PANE), 100));
        return s;
    }

    private static MenuSettings selection(String name, int size, int amount, List<Integer> slots) {
        MenuSettings s = base(name, size, -1);
        s.setKind("SELECTION");
        s.setSelectionAmount(amount);
        s.setSelectionSlots(slots);
        s.setConfirmSlot(size - 5);
        s.setSelectedIcon(new ItemStack(Material.LIME_STAINED_GLASS_PANE));
        s.setHintMessage("&7Click rewards to select, then confirm.");
        s.setFiller(new ItemStack(Material.GRAY_STAINED_GLASS_PANE));
        return s;
    }

    private static MenuSettings hacking() {
        MenuSettings s = base("Hacking x4", 54, 25);
        s.getSpinners().put("glitch", spinner(SpinnerType.ANIMATION, SpinMode.RANDOM, slots(10, 16, 37, 43),
            List.of("40:2"), SoundSpec.parse("minecraft:block.note_block.hat;0.5;1.2", 1F, 1F, null)));
        s.getSpinners().get("glitch").getItems().putAll(rainbowItems());
        s.getSpinners().put("reward", spinner(SpinnerType.REWARD, SpinMode.INDEPENDENT, slots(25), List.of("1:1"), SoundSpec.EMPTY));
        s.getSpinners().get("reward").setStartTickOverride(60);
        return s;
    }

    private static MenuSettings tnt() {
        MenuSettings s = base("TNT Ignite", 27, 17);
        s.getSpinners().put("reward", spinner(SpinnerType.REWARD, SpinMode.SEQUENTAL, slots(17),
            List.of("1:1"), SoundSpec.parse("minecraft:entity.generic.explode;0.8;1.0", 1F, 1F, null)));
        s.getSpinners().get("reward").setStartTickOverride(50);
        s.getContent().put("torch", staticItem("&cIgnite", Material.REDSTONE_TORCH, slots(13)));
        s.getSpinners().put("fuse", spinner(SpinnerType.ANIMATION, SpinMode.SYNCRHONIZED, slots(12, 14),
            List.of("10:4"), SoundSpec.parse("minecraft:block.redstone_wire.click;0.6;1.0", 1F, 1F, null)));
        s.getSpinners().get("fuse").getItems().put("red", new WeightedItem(new ItemStack(Material.RED_STAINED_GLASS_PANE), 100));
        return s;
    }

    private static MenuSettings anim1() {
        MenuSettings s = base("Anim 1", 54, 49);
        s.getSpinners().put("reveal", spinner(SpinnerType.ANIMATION, SpinMode.SYNCRHONIZED, slots(0, 1, 2, 3, 4, 5, 6, 7, 8),
            List.of("6:8"), SoundSpec.EMPTY));
        s.getSpinners().get("reveal").getItems().put("pane", new WeightedItem(new ItemStack(Material.MAGENTA_STAINED_GLASS_PANE), 100));
        s.getSpinners().put("reward", spinner(SpinnerType.REWARD, SpinMode.INDEPENDENT, slots(49), List.of("1:1"), SoundSpec.EMPTY));
        s.getSpinners().get("reward").setStartTickOverride(48);
        return s;
    }

    private static MenuSettings spin(String name, int size, List<Integer> slots) {
        MenuSettings s = base(name, size, slots.isEmpty() ? 13 : slots.get(slots.size() / 2));
        s.getSpinners().put("reward", spinner(SpinnerType.REWARD, SpinMode.INDEPENDENT, slots,
            List.of("12:1", "10:3", "6:6", "2:12", "1:20"),
            SoundSpec.parse("minecraft:block.note_block.bell;0.6;1.0", 1F, 1F, null)));
        return s;
    }

    private static MenuSettings wander() {
        MenuSettings s = base("Wander", 27, 13);
        s.getSpinners().put("reward", spinner(SpinnerType.REWARD, SpinMode.SEQUENTAL,
            slots(0, 1, 2, 5, 8, 11, 14, 17, 20, 23, 26, 25, 24, 21, 18, 15, 12, 9, 6, 3),
            List.of("20:2", "10:4", "5:8", "1:14"), SoundSpec.EMPTY));
        SpinnerSettings bg = spinner(SpinnerType.ANIMATION, SpinMode.INDEPENDENT, slots(4, 10, 16, 22), List.of("40:2"), SoundSpec.EMPTY);
        bg.getItems().putAll(rainbowItems());
        s.getSpinners().put("frame", bg);
        return s;
    }

    // ----------------------------------------------------------------- world
    private static void buildWorldPresets() {
        WORLD.put("csgo_plus", reelBase("CS:GO Roulette (Enhanced)", WorldAnimationType.CSGO));

        WorldSettings circle = reelBase("Circle Roulette (Enhanced)", WorldAnimationType.CIRCLE);
        circle.setCircleRadius(1.28D);
        circle.setCircleItemCount(12);
        circle.setCircleDurationTicks(120);
        circle.setCircleFinishDelayTicks(40);
        circle.setCircleDirection("COUNTERCLOCKWISE");
        circle.setCircleBillboard("CENTER");
        WORLD.put("circle_plus", circle);

        WorldSettings wheel = reelBase("Vertical Wheel (Enhanced)", WorldAnimationType.VERTICAL_WHEEL);
        wheel.setVerticalRadius(1.12D);
        wheel.setVerticalBillboard("FIXED");
        wheel.setVerticalItemScale(1.68D);
        wheel.setVerticalTextScale(0.84D);
        wheel.setVerticalWinnerScale(1.6D);
        // No crate-name title above the wheel. Any future lines sit in the wheel centre.
        wheel.getHologram().setLines(List.of());
        wheel.setHologramYOffset(0D);
        wheel.setVerticalItemCount(12);
        wheel.setVerticalDurationTicks(120);
        wheel.setVerticalFinishDelayTicks(40);
        wheel.setVerticalDirection("COUNTERCLOCKWISE");
        wheel.setVerticalShowChance(true);
        wheel.setVerticalChanceTemplate("&7Шанс: &e%chance%");
        wheel.setVerticalNameTemplate("&e%reward_name%");
        wheel.setVerticalNameOffsetY(0.62D);
        wheel.setVerticalChanceOffsetY(0.62D);
        wheel.setVerticalChanceScale(0.84D);
        WORLD.put("vertical_wheel_plus", wheel);

        WorldSettings broken = reelBase("Broken Crate (Spill)", WorldAnimationType.BROKEN_CRATE);
        // Block opening: the crate anchor is the block centre (Y+1), items land just above the
        // floor, and the sign slides behind the crate instead of passing through it.
        broken.setBlockYOffset(1.0D);
        broken.setHologramYOffset(0.1D);
        broken.getHologram().setBillboard("FIXED");
        broken.setHologramScale(0.85D);
        broken.setHologramLineGap(0.26D);
        broken.setBrokenItemCount(8);
        broken.setBrokenItemScale(0.55D);
        broken.setBrokenItemTransform("GROUND");
        broken.setBrokenSpillRadius(1.25D);
        broken.setBrokenSpillHeight(-0.9D);
        broken.setBrokenSpillTicks(12);
        broken.setBrokenGravity(0.014D);
        broken.setBrokenLaunchY(0.09D);
        broken.setBrokenGroundOffset(0.06D);
        broken.setBrokenTextGroundOffset(0.02D);
        broken.setBrokenSpillSound(SoundSpec.parse("minecraft:block.chest.open;0.6;0.9", 1F, 1F, null));
        broken.setBrokenPickupIntervalTicks(40);
        broken.setBrokenPickupOrder("RANDOM");
        broken.setBrokenPickupSound(SoundSpec.parse("minecraft:entity.item.pickup;0.55;1.0", 1F, 1F, null));
        broken.setBrokenWinnerScale(1.6D);
        broken.setBrokenWinRiseTicks(18);
        broken.setBrokenWinRiseHeight(1.1D);
        broken.setBrokenWinFlyTicks(20);
        broken.setBrokenWinSound(SoundSpec.parse("minecraft:entity.firework_rocket.launch;0.7;1.0", 1F, 1F, null));
        broken.setBrokenHandRadius(1.15D);
        broken.setBrokenHandScatterY(0.55D);
        broken.setBrokenHandScatterTicks(12);
        broken.setBrokenHandHoldTicks(70);
        broken.setBrokenHandGatherTicks(24);
        broken.setBrokenHandGatherY(0.4D);
        broken.setBrokenHandRemoveIntervalTicks(5);
        broken.setBrokenHandLiftTicks(30);
        broken.setBrokenHandLiftHeight(1.2D);
        broken.setBrokenHandWinnerHoldTicks(60);
        broken.setBrokenHandFlyTicks(16);
        broken.setBrokenHandWinnerScale(1.2D);
        broken.setBrokenPopSound(SoundSpec.parse("minecraft:entity.firework_rocket.blast;0.3;1.5", 1F, 1F, null));
        broken.setBrokenPopParticle(new ParticleSpec(Particle.CLOUD, 10, 0.12D, 0.12D, 0.12D, 0.01D));
        broken.setBrokenSignEnabled(true);
        broken.setBrokenSignBlockOnly(true);
        broken.setBrokenSignFallTicks(18);
        broken.setBrokenSignDropHeight(1.5D);
        broken.setBrokenSignTiltDegrees(72D);
        broken.setBrokenSignBounce(0.16D);
        broken.setBrokenSignBackOffset(0.8D);
        broken.setBrokenSignGroundOffset(0.25D);
        broken.setBrokenSignTiltAxis("X");
        broken.setBrokenSignImpactSound(SoundSpec.parse("minecraft:block.wood.break;0.5;0.85", 1F, 1F, null));
        broken.setBrokenDebrisEnabled(true);
        broken.setBrokenDebrisTemplate("&e%reward_name%");
        broken.setBrokenDebrisChanceTemplate("&7%chance%");
        broken.setBrokenDebrisShowChance(true);
        broken.setBrokenDebrisScale(0.42D);
        broken.setBrokenDebrisOffsetX(0.28D);
        broken.setBrokenDebrisOffsetY(0.04D);
        broken.setBrokenDebrisOffsetZ(0.28D);
        broken.setBrokenDebrisChanceOffset(0.34D);
        broken.setBrokenDebrisTiltDegrees(78D);
        WORLD.put("broken_crate", broken);

        WorldSettings simple = new WorldSettings();
        simple.setName("Simple Roll (Enhanced)");
        simple.setType(WorldAnimationType.SIMPLE_ROLL);
        simple.setSpinSound(SoundSpec.parse("minecraft:ui.button.click;0.5;1.0", 1F, 1F, null));
        simple.setFinishSound(SoundSpec.parse("minecraft:entity.generic.explode;0.7;1.0", 1F, 1F, null));
        simple.setRollAmount(12);
        simple.setRollInterval(5);
        simple.setSimpleFinishDelay(40);
        simple.setSpinParticle(new ParticleSpec(Particle.CLOUD, 2, 0.2D, 0.2D, 0.2D, 0.01D));
        simple.setFinishParticle(new ParticleSpec(Particle.HAPPY_VILLAGER, 16, 0.4D, 0.4D, 0.4D, 0.02D));
        WORLD.put("simple_roll_plus", simple);

        WorldSettings holo = new WorldSettings();
        holo.setName("Hologram Roll");
        holo.setType(WorldAnimationType.HOLOGRAM);
        holo.setSpinSound(SoundSpec.parse("minecraft:block.note_block.hat;0.5;1.1", 1F, 1F, null));
        holo.setFinishSound(SoundSpec.parse("minecraft:entity.firework_rocket.launch;0.8;1.0", 1F, 1F, null));
        holo.setSpinParticle(new ParticleSpec(Particle.END_ROD, 3, 0.2D, 0.2D, 0.2D, 0.01D));
        holo.setFinishParticle(new ParticleSpec(Particle.HAPPY_VILLAGER, 16, 0.4D, 0.4D, 0.4D, 0.02D));
        HologramSettings hs = holo.getHologram();
        hs.setEnabled(true);
        hs.setLines(List.of("&6&l%crate_name%", "&e%reward_name%", "&7Opening..."));
        hs.setPanelEnabled(true);
        WORLD.put("hologram_roll", holo);

        WorldSettings instant = new WorldSettings();
        instant.setName("Instant (No Roll)");
        instant.setType(WorldAnimationType.INSTANT);
        instant.setFireworksOnFinish(false);
        instant.setFinishSound(SoundSpec.parse("minecraft:ui.button.click;0.8;1.0", 1F, 1F, null));
        instant.setFinishParticle(new ParticleSpec(Particle.HAPPY_VILLAGER, 12, 0.3D, 0.3D, 0.3D, 0.02D));
        WORLD.put("instant", instant);

        WorldSettings fireworks = new WorldSettings();
        fireworks.setName("Firework Show");
        fireworks.setType(WorldAnimationType.FIREWORK);
        fireworks.setFireworkCount(6);
        fireworks.setFireworkDelay(6);
        fireworks.setFinishSound(SoundSpec.parse("minecraft:entity.firework_rocket.launch;0.8;1.0", 1F, 1F, null));
        fireworks.setFinishParticle(new ParticleSpec(Particle.HAPPY_VILLAGER, 20, 0.6D, 0.6D, 0.6D, 0.03D));
        WORLD.put("firework", fireworks);
    }

    /** Shared deterministic reel setup for CS:GO, circular orbit and vertical wheel. */
    private static WorldSettings reelBase(String name, WorldAnimationType type) {
        WorldSettings s = new WorldSettings();
        s.setName(name);
        s.setType(type);
        // SMART: in front of the eyes for hand opening, above the crate block for right-click.
        s.setLocationMode("SMART");
        s.setYOffset(0D);
        s.setCsgoYOffset(0D);
        // Right-click opening: 30% lower than the old 2.0 blocks above the crate.
        s.setBlockYOffset(1.4D);
        s.setInFrontDistance(3);
        s.setDirection(ScrollDirection.RIGHT_TO_LEFT);
        s.setTotalRolls(16);
        s.setDurationTicks(120);
        s.setFinishDelayTicks(40);
        s.setLockWinnerInCenter(false);
        s.setTextTemplate("&e%reward_name%");
        s.setSpinSound(SoundSpec.parse("minecraft:block.note_block.bell;0.7;1.0", 1F, 1F, null));
        // One cue per actual reel-slot change; the old fixed "every 5 ticks" spam is gone.
        s.setSpinIntervalTicks(1);
        // Soft chime instead of the scary explosion at the stop.
        s.setFinishSound(SoundSpec.parse("minecraft:block.note_block.chime;0.8;1.0", 1F, 1F, null));
        // No particles/fireworks by default: they cover the reel in front of the face.
        s.setParticlesEnabled(false);
        s.setFireworksOnFinish(false);
        s.setSpinParticle(new ParticleSpec(Particle.CLOUD, 3, 0.2D, 0.2D, 0.2D, 0.01D, false, 0));
        s.setFinishParticle(new ParticleSpec(Particle.HAPPY_VILLAGER, 24, 0.5D, 0.5D, 0.5D, 0.03D, true, 10));
        // 30% smaller reel: final centre item = 0.56 * 0.6 = 0.336 (was 0.48).
        s.setMinScale(0.16D);
        s.setMaxScale(0.6D);
        s.setGlobalScale(0.56D);
        s.setItemSpacing(0.42D);
        s.setTextScale(0.7D);
        s.setTextOffsetY(0.42D);
        s.setGlowWinner(false);
        s.setGlowColorFromRarity(false);
        s.setReelItemGlow(false);
        s.setReelItemGlowColor("#FFFF85");
        s.setReelTextGlow(false);
        s.setReelTextGlowColor("#FFFF85");
        s.setTextColorMode("AUTO");
        HologramSettings holo = s.getHologram();
        holo.setEnabled(true);
        holo.setYOffset(0.385D);
        holo.setLineGap(0.21D);
        holo.setScale(0.7D);
        holo.setIconScale(0.6D);
        // Do not print the won reward above the reel: it spoils the surprise before the spin stops.
        holo.setLines(List.of("&6&l%crate_name%"));
        holo.setColorMode("AUTO");
        holo.setBackgroundEnabled(false);
        holo.setPanelEnabled(false);
        holo.setPanelWidth(4.2D);
        holo.setPanelHeight(1.2D);
        holo.setPanelOpacity(72);
        return s;
    }

    // ---------------------------------------------------------------- helpers
    private static MenuSettings base(String name, int size, int winSlot) {
        MenuSettings s = new MenuSettings();
        s.setName(name);
        s.setSize(size);
        if (winSlot >= 0) s.getWinSlots().add(winSlot);
        s.setTitle("&6Opening &e%crate_name%&6...");
        s.setMaxTicksToSkip(40);
        s.setCompletionPause(40);
        s.setOpenSound(SoundSpec.parse("minecraft:block.chest.open;0.7;1.0", 1F, 1F, null));
        s.setCloseSound(SoundSpec.parse("minecraft:block.chest.close;0.7;1.0", 1F, 1F, null));
        s.setWinSound(SoundSpec.parse("minecraft:entity.firework_rocket.launch;0.8;1.0", 1F, 1F, null));
        s.setWinParticle(new ParticleSpec(Particle.HAPPY_VILLAGER, 12, 0.3D, 0.3D, 0.3D, 0.02D));
        s.setFiller(new ItemStack(Material.BLACK_STAINED_GLASS_PANE));
        return s;
    }

    private static SpinnerSettings spinner(SpinnerType type, SpinMode mode, List<Integer> slots,
                                           List<String> steps, SoundSpec sound) {
        SpinnerSettings s = new SpinnerSettings();
        s.setType(type);
        s.setMode(mode);
        s.getSlots().addAll(slots);
        s.getSteps().clear();
        for (String raw : steps) s.getSteps().add(ru.lqdfire.ecanimations.animation.menu.SpinStep.parse(raw));
        s.setSound(sound);
        return s;
    }

    private static ContentSpec staticItem(String name, Material material, List<Integer> slots) {
        ContentSpec spec = new ContentSpec();
        spec.getSlots().addAll(slots);
        ItemStack item = new ItemStack(material);
        org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(ru.lqdfire.ecanimations.util.TextUtil.component(name));
            item.setItemMeta(meta);
        }
        spec.setItemStack(item);
        return spec;
    }

    private static Map<String, WeightedItem> rainbowItems() {
        Map<String, WeightedItem> map = new LinkedHashMap<>();
        for (Material material : Material.values()) {
            if (material.name().endsWith("_STAINED_GLASS_PANE")) {
                map.put(material.name().toLowerCase(), new WeightedItem(new ItemStack(material), 100));
            }
        }
        return map;
    }

    private static List<Integer> slots(int... values) {
        List<Integer> list = new ArrayList<>();
        for (int v : values) list.add(v);
        return list;
    }

    private static List<Integer> rewardSlots() {
        List<Integer> list = new ArrayList<>();
        list.addAll(Arrays.asList(10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34));
        return list;
    }

    private static List<Integer> ringSlots(int size) {
        List<Integer> list = new ArrayList<>();
        int rows = size / 9;
        for (int i = 0; i < size; i++) list.add(i);
        return list;
    }

    private static List<Integer> ringLayer(int size, int layer) {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < size; i++) list.add(i);
        return list;
    }
}
