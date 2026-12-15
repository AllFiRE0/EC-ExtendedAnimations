package ru.lqdfire.ecanimations.hologram;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import ru.lqdfire.ecanimations.ExtendedAnimationsPlugin;
import ru.lqdfire.ecanimations.config.BlockHologramSettings;
import ru.lqdfire.ecanimations.util.TextUtil;
import su.nightexpress.engine.id.Identifier;
import su.nightexpress.engine.service.ServiceRegistry;
import su.nightexpress.excellentcrates.api.CoreServices;
import su.nightexpress.excellentcrates.api.crate.Crate;
import su.nightexpress.excellentcrates.api.crate.CratesAPI;
import su.nightexpress.excellentcrates.api.crate.block.BlockAPI;
import su.nightexpress.excellentcrates.api.crate.block.position.CratePosition;
import su.nightexpress.excellentcrates.api.crate.block.position.CratePositionRegistry;
import su.nightexpress.excellentcrates.api.crate.pipeline.PipelineChain;
import su.nightexpress.excellentcrates.api.crate.pipeline.PipelinePhase;
import su.nightexpress.excellentcrates.api.crate.pipeline.PipelineStage;
import su.nightexpress.excellentcrates.api.crate.pipeline.PipelineStageOrder;
import su.nightexpress.excellentcrates.api.crate.pipeline.component.CrateSourcePipelineComponent;
import su.nightexpress.excellentcrates.api.crate.pipeline.component.PipelineComponentKeys;
import su.nightexpress.excellentcrates.api.crate.pipeline.context.PipelineContext;
import su.nightexpress.excellentcrates.api.reward.Reward;
import su.nightexpress.excellentcrates.api.reward.RewardsAPI;
import su.nightexpress.excellentcrates.api.reward.crate.CrateRewardEntry;
import su.nightexpress.excellentcrates.api.reward.crate.CrateRewardsComponent;
import su.nightexpress.excellentcrates.api.reward.preview.RewardPreviewAPI;
import su.nightexpress.excellentcrates.api.reward.registry.RewardId;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Persistent holograms above physical crate blocks, with a cycling random reward preview. */
public final class BlockHologramManager implements Listener {

    private static final float VIEW_MULTIPLIER = 64F;
    private static final String TAG_KEY = "block-hologram";
    private static boolean validationStageRegistered;

    private final ExtendedAnimationsPlugin plugin;
    private final BlockHologramSettings settings;
    private final CratesAPI cratesAPI;
    private final RewardsAPI rewardsAPI;
    private final RewardPreviewAPI previewAPI;
    private CratePositionRegistry positions;

    private final Map<String, Hologram> holograms = new HashMap<>();
    private final Map<String, List<WeightedReward>> rewardCache = new HashMap<>();
    /** Hologram key -> tick when the auto-restore fallback fires. */
    private final Map<String, Long> suppressed = new HashMap<>();
    private final Set<String> warnedWorlds = new HashSet<>();
    /** Last suppression attempt, shown by /eadiag to debug side-face clicks. */
    private String lastSuppress = "none";
    private BukkitRunnable task;
    private long ticks;
    private boolean sweptLegacyDisplays;

    public BlockHologramManager(@NotNull ExtendedAnimationsPlugin plugin,
                                @NotNull BlockHologramSettings settings,
                                @Nullable ServiceRegistry services) {
        this(plugin, settings,
            services == null ? null : services.get(CoreServices.CRATES),
            services == null ? null : services.get(CoreServices.REWARDS));
    }

    public BlockHologramManager(@NotNull ExtendedAnimationsPlugin plugin,
                                @NotNull BlockHologramSettings settings,
                                @Nullable CratesAPI cratesAPI,
                                @Nullable RewardsAPI rewardsAPI) {
        this.plugin = plugin;
        this.settings = settings;
        this.cratesAPI = cratesAPI;
        this.rewardsAPI = rewardsAPI;
        this.previewAPI = this.rewardsAPI == null ? null : this.rewardsAPI.getView();
        refreshPositions();
    }

    @NotNull
    private NamespacedKey tagKey() {
        return new NamespacedKey(this.plugin, TAG_KEY);
    }

    /** Re-resolves the position registry because /ecrates reload can replace it. */
    private void refreshPositions() {
        BlockAPI blockAPI = this.cratesAPI == null ? null : this.cratesAPI.blocks().orElse(null);
        this.positions = blockAPI == null ? null : blockAPI.getPositionRegistry();
    }

    public int hologramCount() {
        return this.holograms.size();
    }

    /** True when ExcellentCrates has a physical crate registered at this exact block. */
    public boolean isCrateBlock(@org.jetbrains.annotations.Nullable Location location) {
        if (location == null || this.positions == null) return false;
        try {
            return this.positions.getCrateAt(location) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public void start() {
        if (!this.settings.isEnabled()) return;
        if (this.cratesAPI == null || this.positions == null) {
            this.plugin.getLogger().warning("Block holograms disabled: ExcellentCrates block/reward API unavailable.");
            return;
        }
        this.plugin.getServer().getPluginManager().registerEvents(this, this.plugin);
        registerValidationStage();
        reconcile();
        this.task = new BukkitRunnable() {
            @Override
            public void run() {
                ticks++;
                if (ticks % Math.max(1, settings.getRefreshTicks()) == 0) reconcile();
                if (ticks % settings.getChangeTicks() == 0) cycleRewards();
                if (ticks % 5L == 0L) updateProximity();
                for (Hologram hologram : holograms.values()) hologram.tickFade();
                // Re-assert hidden state every tick: cycling rewards, teleports or a client
                // that ignores one visibility flag must never bring the idle hologram back
                // while the opening animation is still running.
                for (String key : suppressed.keySet()) {
                    Hologram hologram = holograms.get(key);
                    if (hologram != null) hologram.setHidden(true);
                }
                suppressed.entrySet().removeIf(entry -> {
                    if (ticks < entry.getValue()) return false;
                    Hologram hologram = holograms.get(entry.getKey());
                    if (hologram != null) hologram.setHidden(false);
                    return true;
                });
            }
        };
        this.task.runTaskTimer(this.plugin, 20L, 1L);
        if (this.holograms.isEmpty()) {
            this.plugin.getLogger().warning("Block holograms: 0 crate blocks found. Run /eadiag to see registered positions.");
        } else {
            this.plugin.getLogger().info("Block holograms enabled (" + this.holograms.size() + " crate blocks).");
        }
    }

    public void stop() {
        if (this.task != null) {
            this.task.cancel();
            this.task = null;
        }
        HandlerList.unregisterAll(this);
        for (Hologram hologram : this.holograms.values()) hologram.remove();
        this.holograms.clear();
        this.rewardCache.clear();
        this.suppressed.clear();
    }

    /** Text used by /eadiag to diagnose a server where no holograms appear. */
    @NotNull
    public List<String> diagnostics() {
        List<String> out = new ArrayList<>();
        out.add("config.enabled=" + this.settings.isEnabled() + " task=" + (this.task != null));
        out.add("cratesAPI=" + (this.cratesAPI != null) + " positions=" + (this.positions != null)
            + " previewAPI=" + (this.previewAPI != null));
        out.add("holograms=" + this.holograms.size() + " suppressed=" + this.suppressed.size()
            + " ticks=" + this.ticks);
        out.add("lastSuppress=" + this.lastSuppress);
        int collapsed = 0;
        int hidden = 0;
        for (Hologram hologram : this.holograms.values()) {
            if (hologram.collapsed) collapsed++;
            if (hologram.hidden) hidden++;
        }
        out.add("collapsed=" + collapsed + "/" + this.holograms.size()
            + " hidden=" + hidden + "/" + this.holograms.size());
        if (this.cratesAPI == null) return out;
        try {
            for (Crate crate : this.cratesAPI.registry().crates()) {
                Identifier id = crate.getId();
                String crateId = id == null ? "?" : id.value();
                Set<CratePosition> cratePositions =
                    (this.positions == null || id == null) ? Set.of() : this.positions.getCratePositions(id);
                out.add("crate=" + crateId + " positions=" + (cratePositions == null ? 0 : cratePositions.size()));
                if (cratePositions == null) continue;
                for (CratePosition position : cratePositions) {
                    World world = worldOf(position);
                    out.add("  pos=" + position.position().serialize());
                    out.add("  worldKey=" + position.worldKey().asString());
                    out.add("  resolvedWorld=" + (world == null ? "NULL" : world.getName()));
                }
            }
        } catch (Throwable exception) {
            out.add("scan error: " + exception);
        }
        return out;
    }

    /**
     * Suppresses the persistent hologram only after ExcellentCrates has validated the crate
     * item/key and affordability. The pre-start event fires before validation, so hiding there
     * made the hologram disappear even when the opening was rejected (for example, no key).
     */
    private void registerValidationStage() {
        if (validationStageRegistered || this.cratesAPI == null) return;
        try {
            var pipeline = this.cratesAPI.pipeline();
            if (pipeline == null) return;
            PipelineStage stage = new PipelineStage() {
                @Override
                public void intercept(@NotNull Player player, @NotNull Crate crate,
                                      @NotNull PipelineContext context, @NotNull PipelineChain chain) {
                    try {
                        // Always use the live manager: /eareload replaces this instance, while the
                        // pipeline stage is registered only once for the whole server session.
                        BlockHologramManager manager = null;
                        try {
                            manager = ExtendedAnimationsPlugin.get().getBlockHologramManager();
                        } catch (IllegalStateException ignored) {
                        }
                        if (manager != null && manager.settings.isHideDuringOpen()) {
                            Identifier id = crate.getId();
                            CrateSourcePipelineComponent source =
                                context.getComponentOrNull(PipelineComponentKeys.CRATE_SOURCE);
                            Location location = source == null ? null : source.getLocation();
                            if (id != null && location != null) manager.suppress(id.value(), location);
                        }
                    } catch (Throwable exception) {
                        BlockHologramManager.this.plugin.debug("Validation suppression failed: " + exception);
                    } finally {
                        chain.proceed(player, context);
                    }
                }
            };
            pipeline.registerStage(PipelinePhase.VALIDATION,
                PipelineStageOrder.VALIDATE_ITEM + 100, stage);
            validationStageRegistered = true;
            this.plugin.debug("Registered validated-open hologram suppression stage.");
        } catch (Throwable exception) {
            this.plugin.getLogger().warning("Could not register validated-open hologram stage: " + exception);
        }
    }

    /** Called by our world animation when it starts; also acts as a fallback if the event is unavailable. */
    public void suppress(@NotNull String crateId, @NotNull Location location) {
        if (!this.settings.isHideDuringOpen()) return;
        World world = location.getWorld();
        if (world == null) return;
        String key = findKey(world, location, crateId);
        Hologram hologram = this.holograms.get(key);
        this.lastSuppress = "crate=" + crateId + " world=" + world.getName()
            + " at=" + location.getBlockX() + "," + location.getBlockY() + "," + location.getBlockZ()
            + " -> " + key + (hologram == null ? " (NO_MATCH)" : " (hidden)");
        if (hologram == null) return;
        hologram.setHidden(true);
        this.suppressed.put(key, this.ticks + Math.max(1, this.settings.getHideFallbackTicks()));
    }

    /** Called by our world animation when it stops so the hologram returns immediately. */
    public void restore(@NotNull String crateId, @NotNull Location location) {
        World world = location.getWorld();
        if (world == null) return;
        String key = findKey(world, location, crateId);
        if (this.suppressed.remove(key) == null) return;
        Hologram hologram = this.holograms.get(key);
        if (hologram != null) hologram.setHidden(false);
    }

    /** Rebuilds the hologram set from the live ExcellentCrates position registry. */
    private void reconcile() {
        refreshPositions();
        if (this.positions == null) {
            if (this.warnedWorlds.add("positions:null")) {
                this.plugin.getLogger().warning("Block hologram scan skipped: crate position registry is unavailable.");
            }
            return;
        }

        Set<String> seen = new HashSet<>();
        boolean scanOk = true;
        try {
            for (Crate crate : this.cratesAPI.registry().crates()) {
                Identifier id = crate.getId();
                if (id == null) continue;
                String crateId = id.value();
                if (!this.settings.isCrateEnabled(crateId)) continue;

                Set<CratePosition> cratePositions = this.positions.getCratePositions(id);
                if (cratePositions == null) continue;
                for (CratePosition position : cratePositions) {
                    World world = worldOf(position);
                    if (world == null) {
                        String worldKey = position.worldKey().asString();
                        if (this.warnedWorlds.add(worldKey)) {
                            this.plugin.getLogger().warning(
                                "Block hologram: cannot resolve world '" + worldKey + "' for crate " + crateId);
                        }
                        continue;
                    }
                    try {
                        Location block = position.position().toLocation(world);
                        String key = key(world, block, crateId);
                        seen.add(key);
                        Hologram hologram = this.holograms.get(key);
                        if (hologram == null) {
                            hologram = new Hologram(key, crateId, world, block);
                            this.holograms.put(key, hologram);
                        }
                        hologram.refreshText(crate);
                    } catch (Throwable exception) {
                        if (this.warnedWorlds.add("spawn:" + crateId)) {
                            this.plugin.getLogger().warning(
                                "Block hologram: failed to spawn for crate " + crateId + ": " + exception);
                        }
                    }
                }
            }
        } catch (Throwable exception) {
            scanOk = false;
            this.plugin.debug("Block hologram scan failed: " + exception);
        }

        // Never wipe live holograms because one reload threw halfway through the scan.
        if (!scanOk) return;

        this.holograms.entrySet().removeIf(entry -> {
            if (seen.contains(entry.getKey())) return false;
            entry.getValue().remove();
            return true;
        });

        if (!this.sweptLegacyDisplays) {
            sweepStaleDisplays();
            // Keep sweeping until crate positions exist; only then can legacy positions be matched.
            if (!this.holograms.isEmpty()) this.sweptLegacyDisplays = true;
        }
    }

    /** One-time cleanup of displays left by an older build or a failed shutdown. */
    private void sweepStaleDisplays() {
        Set<UUID> keep = new HashSet<>();
        Map<World, List<Location>> textPositions = new HashMap<>();
        Map<World, List<Location>> itemPositions = new HashMap<>();

        for (Hologram hologram : this.holograms.values()) {
            keep.addAll(hologram.entityIds());
            World world = hologram.base.getWorld();
            if (world == null) continue;

            int count = settings.linesFor(hologram.crateId).size();
            List<Location> texts = textPositions.computeIfAbsent(world, ignored -> new ArrayList<>());
            for (int i = 0; i < count; i++) {
                double y = hologram.base.getY() + settings.getBaseHeight()
                    + (count - 1 - i) * settings.getLineGap();
                texts.add(new Location(world, hologram.base.getX(), y, hologram.base.getZ()));
                if (i == 0) {
                    texts.add(new Location(world, hologram.base.getX(),
                        hologram.base.getY() + settings.getBaseHeight() + settings.getCollapsedYOffset(),
                        hologram.base.getZ()));
                }
            }
            if (settings.isItemEnabled()) {
                itemPositions.computeIfAbsent(world, ignored -> new ArrayList<>()).add(
                    new Location(world, hologram.base.getX(),
                        hologram.base.getY() + settings.getItemYOffset(), hologram.base.getZ()));
            }
        }

        for (World world : Bukkit.getWorlds()) {
            List<Location> texts = textPositions.getOrDefault(world, List.of());
            List<Location> items = itemPositions.getOrDefault(world, List.of());
            for (Display display : world.getEntitiesByClass(Display.class)) {
                if (keep.contains(display.getUniqueId())) continue;
                String tag = display.getPersistentDataContainer().get(tagKey(), PersistentDataType.STRING);
                if (tag != null && !this.holograms.containsKey(tag)) {
                    display.remove();
                    continue;
                }
                boolean stale = false;
                if (display instanceof TextDisplay) {
                    for (Location expected : texts) {
                        if (near(display.getLocation(), expected)) {
                            stale = true;
                            break;
                        }
                    }
                } else if (display instanceof ItemDisplay) {
                    for (Location expected : items) {
                        if (near(display.getLocation(), expected)) {
                            stale = true;
                            break;
                        }
                    }
                }
                if (stale) display.remove();
            }
        }
    }

    private static boolean near(@NotNull Location a, @NotNull Location b) {
        return a.getWorld() == b.getWorld() && a.distanceSquared(b) <= 0.01D;
    }

    private void cycleRewards() {
        for (Map.Entry<String, Hologram> entry : this.holograms.entrySet()) {
            Hologram hologram = entry.getValue();
            List<WeightedReward> rewards = this.rewardCache.computeIfAbsent(entry.getKey(), key -> {
                Crate crate = findCrate(hologram.crateId);
                return crate == null ? List.of() : readRewards(crate);
            });
            hologram.show(rewards.isEmpty() ? null : pick(rewards), rewards);
        }
    }

    /** Moves the crate-name line down while the reward line and icon are outside their view range. */
    private void updateProximity() {
        if (this.holograms.isEmpty()) return;
        double detailDistance = Math.max(settings.getLineViewDistance(1), settings.getItemViewDistance());
        for (Hologram hologram : this.holograms.values()) hologram.updateProximity(detailDistance);
    }

    @Nullable
    private Crate findCrate(@NotNull String crateId) {
        for (Crate crate : this.cratesAPI.registry().crates()) {
            Identifier id = crate.getId();
            if (id != null && id.value().equalsIgnoreCase(crateId)) return crate;
        }
        return null;
    }

    @NotNull
    private List<WeightedReward> readRewards(@NotNull Crate crate) {
        List<WeightedReward> result = new ArrayList<>();
        try {
            CrateRewardsComponent component = this.rewardsAPI.getRewardsComponent(crate);
            if (component == null) return result;
            for (CrateRewardEntry entry : component.getRewards()) {
                Identifier rewardId = entry.getRewardId();
                if (rewardId == null) continue;
                Reward reward = this.rewardsAPI.getRegistry().get(new RewardId(crate.getId(), rewardId));
                if (reward == null) continue;
                double weight = Math.max(0D, reward.getWeight());
                result.add(new WeightedReward(reward, weight));
            }
        } catch (Throwable exception) {
            this.plugin.debug("Failed to read rewards for " + crate.getId() + ": " + exception);
        }
        return result;
    }

    @NotNull
    private static WeightedReward pick(@NotNull List<WeightedReward> rewards) {
        double total = 0D;
        for (WeightedReward reward : rewards) total += reward.weight;
        if (total <= 0D) return rewards.get(ThreadLocalRandom.current().nextInt(rewards.size()));
        double roll = ThreadLocalRandom.current().nextDouble(total);
        for (WeightedReward reward : rewards) {
            roll -= reward.weight;
            if (roll <= 0D) return reward;
        }
        return rewards.get(rewards.size() - 1);
    }

    @Nullable
    private static World worldOf(@NotNull CratePosition position) {
        var key = position.worldKey();
        String full = key.asString();
        String value = key.value();
        // ExcellentCrates stores the DIMENSION key (minecraft:overworld), not the Bukkit world name
        // ("world"). Compare using the very same key generator ExcellentCrates used when saving it.
        for (World world : Bukkit.getWorlds()) {
            try {
                var own = su.nightexpress.nightcore.bridge.BukkitKeys.getKey(world);
                if (own == null) continue;
                if (own.asString().equalsIgnoreCase(full) || own.value().equalsIgnoreCase(value)) return world;
            } catch (Throwable ignored) {
            }
        }
        for (String candidate : new String[] {value, key.asMinimalString(), full}) {
            World world = Bukkit.getWorld(candidate);
            if (world != null) return world;
            int colon = candidate.indexOf(':');
            if (colon >= 0) {
                world = Bukkit.getWorld(candidate.substring(colon + 1));
                if (world != null) return world;
            }
        }
        for (World world : Bukkit.getWorlds()) {
            if (world.getName().equalsIgnoreCase(value) || world.getName().equalsIgnoreCase(key.asMinimalString())) {
                return world;
            }
        }
        String alias = switch (value.toLowerCase(Locale.ROOT)) {
            case "overworld" -> "world";
            case "the_nether" -> "world_nether";
            case "the_end" -> "world_end";
            default -> null;
        };
        return alias == null ? null : Bukkit.getWorld(alias);
    }

    @NotNull
    private static String key(@NotNull World world, @NotNull Location location, @NotNull String crateId) {
        return world.getName() + ":" + location.getBlockX() + ":" + location.getBlockY()
            + ":" + location.getBlockZ() + ":" + crateId.toLowerCase(Locale.ROOT);
    }

    /** Finds the hologram for a click that can land on a side face or an adjacent block. */
    @NotNull
    private String findKey(@NotNull World world, @NotNull Location location, @NotNull String crateId) {
        String exact = key(world, location, crateId);
        if (this.holograms.containsKey(exact)) return exact;
        for (int delta : new int[] {-1, 1}) {
            Location shifted = location.clone();
            shifted.setY(location.getY() + delta);
            String candidate = key(world, shifted, crateId);
            if (this.holograms.containsKey(candidate)) return candidate;
        }
        // A right-click on the side of a chest reports the neighbouring block. Fall back to the
        // closest hologram of the same crate in the same world, within a small radius.
        String nearest = null;
        double best = Double.MAX_VALUE;
        for (Map.Entry<String, Hologram> entry : this.holograms.entrySet()) {
            Hologram hologram = entry.getValue();
            if (!hologram.crateId.equalsIgnoreCase(crateId)) continue;
            if (!hologram.base.getWorld().getName().equalsIgnoreCase(world.getName())) continue;
            double distance = hologram.base.distance(location);
            if (distance < best) {
                best = distance;
                nearest = entry.getKey();
            }
        }
        return nearest != null && best <= 3.5D ? nearest : exact;
    }

    private final class Hologram {
        private final String key;
        private final String crateId;
        private final Location base;
        private final List<TextDisplay> lines = new ArrayList<>();
        private ItemDisplay item;
        private String crateName = "";
        private boolean collapsed;
        private boolean hidden;
        private float detailAlpha = 1F;
        private double detailDistance = 5D;
        private double nearestPlayerDistance = Double.MAX_VALUE;

        private Hologram(@NotNull String key, @NotNull String crateId, @NotNull World world, @NotNull Location block) {
            this.key = key;
            this.crateId = crateId;
            this.base = block.clone();
            // Always anchor to the integer block cell: +0.5 is the block centre.
            this.base.setX(block.getBlockX() + 0.5D + settings.getXOffset());
            this.base.setZ(block.getBlockZ() + 0.5D + settings.getZOffset());
            this.base.setY(block.getBlockY() + settings.getYOffset());
            spawnLines();
            spawnItem();
        }

        private void spawnLines() {
            int count = settings.linesFor(crateId).size();
            for (int i = 0; i < count; i++) {
                final int lineIndex = i;
                Location location = this.base.clone();
                // First configured line is the topmost one; the item sits below all text lines.
                location.setY(this.base.getY() + settings.getBaseHeight()
                    + (count - 1 - lineIndex) * settings.getLineGap());
                TextDisplay display = location.getWorld().spawn(location, TextDisplay.class, entity -> {
                    entity.getPersistentDataContainer().set(tagKey(), PersistentDataType.STRING, this.key);
                    // Display entities must not survive a crash and be spawned a second time.
                    entity.setPersistent(false);
                    entity.setAlignment(alignment(settings.getAlignment()));
                    entity.setBillboard(billboard(settings.getBillboard()));
                    float scale = (float) settings.getLineScale(lineIndex);
                    entity.setTransformation(new Transformation(
                        new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
                    entity.setSeeThrough(settings.isSeeThrough());
                    entity.setShadowed(settings.isShadow());
                    entity.setTextOpacity((byte) settings.getTextOpacity());
                    entity.setBackgroundColor(settings.backgroundColor());
                    entity.setViewRange(viewRange(settings.getLineViewDistance(lineIndex)));
                    if (settings.isTextGlow()) {
                        entity.setGlowing(true);
                        Color color = parseColor(settings.getTextGlowColor());
                        if (color != null) entity.setGlowColorOverride(color);
                    }
                    entity.setInterpolationDuration(0);
                });
                this.lines.add(display);
            }
        }

        private void spawnItem() {
            if (!settings.isItemEnabled()) return;
            Location location = this.base.clone();
            location.setY(this.base.getY() + settings.getItemYOffset());
            this.item = location.getWorld().spawn(location, ItemDisplay.class, entity -> {
                entity.getPersistentDataContainer().set(tagKey(), PersistentDataType.STRING, this.key);
                entity.setPersistent(false);
                try {
                    entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.valueOf(
                        settings.getItemTransform().toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException ignored) {
                    entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
                }
                entity.setBillboard(billboard(settings.getBillboard()));
                entity.setViewRange(viewRange(settings.getItemViewDistance()));
                entity.setInterpolationDuration(0);
                float scale = (float) settings.getItemScale();
                entity.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
                if (settings.isItemGlow()) {
                    entity.setGlowing(true);
                    Color color = parseColor(settings.getItemGlowColor());
                    if (color != null) entity.setGlowColorOverride(color);
                }
            });
        }

        /** Moves only the crate-name line when nobody is close enough to see the reward line/icon. */
        private void updateProximity(double detailDistance) {
            World world = this.base.getWorld();
            if (world == null || this.lines.isEmpty()) return;
            this.detailDistance = detailDistance;
            this.nearestPlayerDistance = Double.MAX_VALUE;
            boolean expanded = false;
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getWorld() == null) continue;
                if (!player.getWorld().getName().equalsIgnoreCase(world.getName())) continue;
                double distance = player.getLocation().distance(this.base);
                if (distance < this.nearestPlayerDistance) this.nearestPlayerDistance = distance;
                if (distance <= detailDistance) expanded = true;
            }
            this.setCollapsed(!expanded);
        }

        private void setCollapsed(boolean collapsed) {
            if (this.collapsed == collapsed) return;
            this.collapsed = collapsed;
            TextDisplay name = this.lines.get(0);
            Location location = name.getLocation();
            double expandedY = this.base.getY() + settings.getBaseHeight()
                + (this.lines.size() - 1) * settings.getLineGap();
            location.setY(collapsed
                ? this.base.getY() + settings.getBaseHeight() + settings.getCollapsedYOffset()
                : expandedY);
            name.teleport(location);
        }

        private void refreshText(@NotNull Crate crate) {
            try {
                String name = crate.getDisplay().getName();
                if (name != null) this.crateName = name;
            } catch (Throwable ignored) {
            }
        }

        private void show(@Nullable WeightedReward selected, @NotNull List<WeightedReward> all) {
            double total = 0D;
            for (WeightedReward reward : all) total += reward.weight;
            String rewardName = "";
            String rewardId = "";
            String chance = "-";
            ItemStack stack = null;
            if (selected != null) {
                Reward reward = selected.reward;
                rewardId = String.valueOf(reward.getId());
                try {
                    var info = previewAPI.getDisplayInfo(reward);
                    if (info != null && info.name() != null) rewardName = info.name();
                } catch (Throwable ignored) {
                }
                if (rewardName.isBlank()) rewardName = rewardId;
                chance = total > 0D
                    ? String.format(Locale.US, "%.1f%%", selected.weight / total * 100D) : "-";
                try {
                    stack = previewAPI.createPreviewItem(reward);
                } catch (Throwable ignored) {
                    stack = null;
                }
            }

            String crateTitle = this.crateName.isBlank() ? this.crateId : this.crateName;
            Map<String, Object> placeholders = new LinkedHashMap<>();
            placeholders.put("crate_name", crateTitle);
            placeholders.put("crate", crateTitle);
            placeholders.put("reward_name", rewardName);
            placeholders.put("random_item", rewardName);
            placeholders.put("item_name", rewardName);
            placeholders.put("reward_id", rewardId);
            placeholders.put("chance", chance);

            List<String> templates = settings.linesFor(this.crateId);
            for (int i = 0; i < this.lines.size(); i++) {
                String template = i < templates.size() ? templates.get(i) : "";
                this.lines.get(i).text(TextUtil.component(
                    TextUtil.replace(template, placeholders), settings.getColorMode()));
            }
            if (this.item != null && stack != null) this.item.setItemStack(stack);
        }

        /** Smoothly approaches the visibility target for the random reward line and its icon. */
        private void tickFade() {
            if (this.hidden) return;
            double outer = Math.max(this.detailDistance + 0.5D, settings.getFadeViewDistance());
            double target;
            if (this.nearestPlayerDistance == Double.MAX_VALUE) {
                target = 0D;
            } else if (this.nearestPlayerDistance <= this.detailDistance) {
                target = 1D;
            } else if (!settings.isFadeEnabled() || this.nearestPlayerDistance >= outer) {
                target = 0D;
            } else {
                target = (outer - this.nearestPlayerDistance) / Math.max(0.001D, outer - this.detailDistance);
            }
            float goal = (float) Math.max(0D, Math.min(1D, target));
            if (this.detailAlpha < goal) {
                this.detailAlpha = Math.min(goal, this.detailAlpha + 1F / Math.max(1, settings.getFadeInTicks()));
            } else if (this.detailAlpha > goal) {
                this.detailAlpha = Math.max(goal, this.detailAlpha - 1F / Math.max(1, settings.getFadeOutTicks()));
            }
            applyDetailVisual();
        }

        /** Hidden state always wins over fade; zero view range removes text and glow outlines. */
        private void applyDetailVisual() {
            int baseOpacity = settings.getTextOpacity() < 0 ? 255 : settings.getTextOpacity();
            for (int i = 0; i < this.lines.size(); i++) {
                TextDisplay line = this.lines.get(i);
                if (this.hidden) {
                    // Belt and braces: some clients still draw TextDisplay text when only
                    // invisible/viewRange are changed, so also zero the opacity and scale.
                    line.setInvisible(true);
                    line.setViewRange(0.00001F);
                    line.setTextOpacity((byte) 0);
                    line.setTransformation(new Transformation(
                        new Vector3f(), new AxisAngle4f(), new Vector3f(0F, 0F, 0F), new AxisAngle4f()));
                    continue;
                }
                line.setInvisible(false);
                if (i == 0) {
                    line.setViewRange(viewRange(settings.getLineViewDistance(i)));
                    line.setTextOpacity((byte) settings.getTextOpacity());
                    // Hidden state zeroes this line's scale. It must be restored here too,
                    // otherwise the crate-name line stays invisible after the animation ends.
                    float nameScale = (float) settings.getLineScale(i);
                    line.setTransformation(new Transformation(
                        new Vector3f(), new AxisAngle4f(),
                        new Vector3f(nameScale, nameScale, nameScale), new AxisAngle4f()));
                    continue;
                }
                float alpha = this.detailAlpha;
                double blocks = Math.max(settings.getLineViewDistance(i), settings.getFadeViewDistance());
                line.setViewRange(alpha <= 0.001F ? 0F : viewRange(blocks * alpha));
                line.setTextOpacity((byte) Math.round(baseOpacity * alpha));
                float baseScale = (float) settings.getLineScale(i);
                float scale = baseScale * (0.7F + 0.4F * alpha);
                line.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
            }
            if (this.item != null) {
                if (this.hidden) {
                    this.item.setInvisible(true);
                    this.item.setViewRange(0.00001F);
                    this.item.setTransformation(new Transformation(
                        new Vector3f(), new AxisAngle4f(), new Vector3f(0F, 0F, 0F), new AxisAngle4f()));
                    return;
                }
                float alpha = this.detailAlpha;
                double blocks = Math.max(settings.getItemViewDistance(), settings.getFadeViewDistance());
                this.item.setInvisible(alpha <= 0.001F);
                this.item.setViewRange(alpha <= 0.001F ? 0F : viewRange(blocks * alpha));
                float scale = (float) settings.getItemScale() * alpha;
                this.item.setTransformation(new Transformation(
                    new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
            }
        }

        private void setHidden(boolean hidden) {
            this.hidden = hidden;
            applyDetailVisual();
        }

        @NotNull
        private Set<UUID> entityIds() {
            Set<UUID> ids = new HashSet<>();
            for (TextDisplay line : this.lines) ids.add(line.getUniqueId());
            if (this.item != null) ids.add(this.item.getUniqueId());
            return ids;
        }

        private void remove() {
            for (TextDisplay line : this.lines) line.remove();
            this.lines.clear();
            if (this.item != null) this.item.remove();
            this.item = null;
        }
    }

    @NotNull
    private static Display.Billboard billboard(@NotNull String raw) {
        try {
            return Display.Billboard.valueOf(raw);
        } catch (IllegalArgumentException ignored) {
            return Display.Billboard.CENTER;
        }
    }

    @NotNull
    private static TextDisplay.TextAlignment alignment(@NotNull String raw) {
        try {
            return TextDisplay.TextAlignment.valueOf(raw);
        } catch (IllegalArgumentException ignored) {
            return TextDisplay.TextAlignment.CENTER;
        }
    }

    private static float viewRange(double blocks) {
        return (float) Math.max(0.001D, Math.min(64D, blocks)) / VIEW_MULTIPLIER;
    }

    @Nullable
    private static Color parseColor(@NotNull String raw) {
        String hex = raw.replace("#", "");
        if (hex.length() != 6) return null;
        try {
            return Color.fromRGB(Integer.parseInt(hex.substring(0, 2), 16),
                Integer.parseInt(hex.substring(2, 4), 16), Integer.parseInt(hex.substring(4, 6), 16));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private record WeightedReward(@NotNull Reward reward, double weight) {}
}
