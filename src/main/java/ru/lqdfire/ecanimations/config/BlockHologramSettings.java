package ru.lqdfire.ecanimations.config;

import org.bukkit.Color;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Settings for the persistent hologram shown above physical crate blocks. */
public final class BlockHologramSettings {

    private boolean enabled = false;
    private double yOffset = 1.4D;
    private boolean useCenter = true;
    private double xOffset = 0D;
    private double zOffset = 0D;

    private List<String> lines = List.of("&6&l%crate_name%", "&e%reward_name% &8| &7%chance%");
    private double lineGap = 0.22D;
    private double baseHeight = 0.0D;
    private double textScale = 0.77D;
    private List<Double> lineScales = List.of(0.77D, 0.308D);
    private double collapsedYOffset = -0.088D;
    private int textOpacity = -1;
    private int[] backgroundColor = new int[] {0, 0, 0, 0};
    private boolean seeThrough = true;
    private boolean shadow = true;
    /** Legacy keys: kept as fallback for both text and item when the split keys are absent. */
    private boolean glow = true;
    private String glowColor = "#FFAA00";
    private boolean textGlow = true;
    private String textGlowColor = "#FFAA00";
    private boolean itemGlow = true;
    private String itemGlowColor = "#FFAA00";
    private String billboard = "CENTER";
    private String alignment = "CENTER";
    private double textViewDistance = 20D;
    private List<Double> lineViewDistances = List.of(20D, 5D);
    private String colorMode = "AUTO";

    private boolean itemEnabled = true;
    private double itemYOffset = -0.3D;
    private double itemScale = 0.33D;
    private String itemTransform = "GUI";
    private double itemViewDistance = 5D;

    private int changeTicks = 40;
    private int refreshTicks = 20;
    private int hideFallbackTicks = 600;
    private boolean hideDuringOpen = true;

    private boolean fadeEnabled = true;
    private int fadeInTicks = 10;
    private int fadeOutTicks = 10;
    private double fadeViewDistance = 8D;

    private final Map<String, CrateOverride> crateOverrides = new HashMap<>();

    public static final class CrateOverride {
        public boolean enabled = true;
        public List<String> lines = null;
    }

    public static BlockHologramSettings read(@Nullable ConfigurationSection section) {
        BlockHologramSettings s = new BlockHologramSettings();
        if (section == null) return s;

        s.enabled = section.getBoolean("enabled", s.enabled);
        s.yOffset = section.getDouble("y_offset", s.yOffset);
        s.useCenter = section.getBoolean("use_center", s.useCenter);
        s.xOffset = section.getDouble("x_offset", s.xOffset);
        s.zOffset = section.getDouble("z_offset", s.zOffset);

        List<String> lines = section.getStringList("lines");
        if (!lines.isEmpty()) s.lines = lines;
        s.lineGap = section.getDouble("line_gap", s.lineGap);
        s.baseHeight = section.getDouble("base_height", s.baseHeight);
        s.textScale = section.getDouble("text_scale", s.textScale);
        s.lineScales = readDoubleList(section, "line_scales", s.lineScales);
        s.collapsedYOffset = section.getDouble("collapsed_y_offset", s.collapsedYOffset);
        s.textOpacity = section.getInt("opacity", s.textOpacity);
        s.backgroundColor = readColor(section.get("background_color"), s.backgroundColor);
        s.seeThrough = section.getBoolean("see_through", s.seeThrough);
        s.shadow = section.getBoolean("shadow", s.shadow);
        s.glow = section.getBoolean("glow", s.glow);
        s.glowColor = section.getString("glow_color", s.glowColor);
        s.textGlow = section.contains("text_glow") ? section.getBoolean("text_glow") : s.glow;
        s.textGlowColor = section.contains("text_glow_color")
            ? section.getString("text_glow_color", s.textGlowColor) : s.glowColor;
        s.itemGlow = section.contains("item_glow") ? section.getBoolean("item_glow") : s.glow;
        s.itemGlowColor = section.contains("item_glow_color")
            ? section.getString("item_glow_color", s.itemGlowColor) : s.glowColor;
        s.billboard = section.getString("billboard", s.billboard).trim().toUpperCase(Locale.ROOT);
        s.alignment = section.getString("alignment", s.alignment).trim().toUpperCase(Locale.ROOT);
        s.textViewDistance = section.getDouble("text_view_distance", s.textViewDistance);
        s.lineViewDistances = readDoubleList(section, "line_view_distances", s.lineViewDistances);
        s.colorMode = section.getString("color_mode", s.colorMode).trim().toUpperCase(Locale.ROOT);

        ConfigurationSection item = section.getConfigurationSection("item");
        if (item != null) {
            s.itemEnabled = item.getBoolean("enabled", s.itemEnabled);
            s.itemYOffset = item.getDouble("y_offset", s.itemYOffset);
            s.itemScale = item.getDouble("scale", s.itemScale);
            s.itemTransform = item.getString("transform", s.itemTransform);
            s.itemViewDistance = item.getDouble("view_distance", s.itemViewDistance);
        }

        int changeSeconds = section.getInt("change_seconds", -1);
        if (changeSeconds > 0) s.changeTicks = Math.max(1, changeSeconds * 20);
        else s.changeTicks = Math.max(1, section.getInt("change_ticks", s.changeTicks));
        s.refreshTicks = Math.max(1, section.getInt("refresh_ticks", s.refreshTicks));

        s.hideDuringOpen = section.getBoolean("hide_during_open", s.hideDuringOpen);
        int hideSeconds = section.getInt("hide_fallback_seconds", -1);
        if (hideSeconds > 0) s.hideFallbackTicks = Math.max(1, hideSeconds * 20);
        else s.hideFallbackTicks = Math.max(1, section.getInt("hide_fallback_ticks", s.hideFallbackTicks));

        s.fadeEnabled = section.getBoolean("fade_enabled", s.fadeEnabled);
        s.fadeInTicks = Math.max(1, section.getInt("fade_in_ticks", s.fadeInTicks));
        s.fadeOutTicks = Math.max(1, section.getInt("fade_out_ticks", s.fadeOutTicks));
        s.fadeViewDistance = Math.max(0D, section.getDouble("fade_view_distance", s.fadeViewDistance));

        ConfigurationSection crates = section.getConfigurationSection("crates");
        if (crates != null) {
            for (String id : crates.getKeys(false)) {
                ConfigurationSection entry = crates.getConfigurationSection(id);
                CrateOverride override = new CrateOverride();
                if (entry != null) {
                    override.enabled = entry.getBoolean("enabled", true);
                    if (!entry.getStringList("lines").isEmpty()) override.lines = entry.getStringList("lines");
                }
                s.crateOverrides.put(id.toLowerCase(Locale.ROOT), override);
            }
        }
        return s;
    }

    /** Writes a fresh, enabled block-hologram section into an existing config that lacks one. */
    public static void writeDefaults(@NotNull ConfigurationSection section) {
        section.set("enabled", true);
        section.set("y_offset", 1.4D);
        section.set("use_center", true);
        section.set("x_offset", 0D);
        section.set("z_offset", 0D);
        section.set("hide_during_open", true);
        section.set("lines", List.of("&6&l%crate_name%", "&e%random_item% &8| &7%chance%"));
        section.set("line_gap", 0.22D);
        section.set("base_height", 0.0D);
        section.set("text_scale", 0.77D);
        section.set("line_scales", List.of(0.77D, 0.308D));
        section.set("collapsed_y_offset", -0.088D);
        section.set("billboard", "CENTER");
        section.set("alignment", "CENTER");
        section.set("opacity", -1);
        section.set("background_color", List.of(0, 0, 0, 0));
        section.set("see_through", true);
        section.set("shadow", true);
        section.set("glow", true);
        section.set("glow_color", "#FFAA00");
        section.set("text_glow", true);
        section.set("text_glow_color", "#FFAA00");
        section.set("item_glow", true);
        section.set("item_glow_color", "#FFAA00");
        section.set("text_view_distance", 20D);
        section.set("line_view_distances", List.of(20D, 5D));
        section.set("color_mode", "AUTO");
        ConfigurationSection item = section.createSection("item");
        item.set("enabled", true);
        item.set("y_offset", -0.3D);
        item.set("scale", 0.33D);
        item.set("transform", "GUI");
        item.set("view_distance", 5D);
        section.set("change_seconds", 2);
        section.set("refresh_ticks", 20);
        section.set("hide_fallback_ticks", 200);
        section.set("fade_enabled", true);
        section.set("fade_in_ticks", 10);
        section.set("fade_out_ticks", 10);
        section.set("fade_view_distance", 8D);
        section.set("crates", new java.util.LinkedHashMap<String, Object>());
    }

    @NotNull
    private static List<Double> readDoubleList(@NotNull ConfigurationSection section, @NotNull String path,
                                               @NotNull List<Double> fallback) {
        if (!section.contains(path)) return fallback;
        List<Double> values = new ArrayList<>();
        for (Object raw : section.getList(path, List.of())) {
            try {
                values.add(Double.parseDouble(String.valueOf(raw)));
            } catch (NumberFormatException ignored) {
            }
        }
        return values.isEmpty() ? fallback : values;
    }

    private static int[] readColor(@Nullable Object raw, int[] fallback) {
        if (raw instanceof List<?> list && list.size() >= 3) {
            int[] value = new int[] {255, 0, 0, 0};
            try {
                for (int i = 0; i < 3; i++) value[i + 1] = Integer.parseInt(String.valueOf(list.get(i)));
                if (list.size() >= 4) value[0] = Integer.parseInt(String.valueOf(list.get(3)));
                return value;
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        if (raw instanceof String text) {
            String hex = text.replace("#", "");
            if (hex.length() == 6) {
                try {
                    return new int[] {255, Integer.parseInt(hex.substring(0, 2), 16),
                        Integer.parseInt(hex.substring(2, 4), 16), Integer.parseInt(hex.substring(4, 6), 16)};
                } catch (NumberFormatException ignored) {
                    return fallback;
                }
            }
        }
        return fallback;
    }

    public boolean isEnabled() { return enabled; }
    public double getYOffset() { return yOffset; }
    public boolean isUseCenter() { return useCenter; }
    public double getXOffset() { return xOffset; }
    public double getZOffset() { return zOffset; }
    @NotNull public List<String> getLines() { return lines; }
    public double getLineGap() { return lineGap; }
    public double getBaseHeight() { return baseHeight; }
    public double getTextScale() { return textScale; }
    /** Per-line text scale in display units; falls back to text_scale when not specified. */
    public double getLineScale(int index) {
        return index >= 0 && index < this.lineScales.size()
            ? this.lineScales.get(index) : this.textScale;
    }
    /** Y offset used by the crate-name line when the reward line and icon are out of range. */
    public double getCollapsedYOffset() { return collapsedYOffset; }
    public int getTextOpacity() { return textOpacity; }
    @NotNull public Color backgroundColor() {
        int[] c = backgroundColor;
        return Color.fromARGB(clamp(c[0]), clamp(c[1]), clamp(c[2]), clamp(c[3]));
    }
    public boolean isSeeThrough() { return seeThrough; }
    public boolean isShadow() { return shadow; }
    public boolean isGlow() { return glow; }
    @NotNull public String getGlowColor() { return glowColor; }
    public boolean isTextGlow() { return textGlow; }
    @NotNull public String getTextGlowColor() { return textGlowColor; }
    public boolean isItemGlow() { return itemGlow; }
    @NotNull public String getItemGlowColor() { return itemGlowColor; }
    @NotNull public String getBillboard() { return billboard; }
    @NotNull public String getAlignment() { return alignment; }
    public double getTextViewDistance() { return textViewDistance; }

    /** Per-line view distance in blocks; falls back to text_view_distance when not specified. */
    public double getLineViewDistance(int index) {
        return index >= 0 && index < this.lineViewDistances.size()
            ? this.lineViewDistances.get(index) : this.textViewDistance;
    }

    @NotNull public String getColorMode() { return colorMode; }
    public boolean isItemEnabled() { return itemEnabled; }
    public double getItemYOffset() { return itemYOffset; }
    public double getItemScale() { return itemScale; }
    @NotNull public String getItemTransform() { return itemTransform; }
    public double getItemViewDistance() { return itemViewDistance; }
    public int getChangeTicks() { return changeTicks; }
    public int getRefreshTicks() { return refreshTicks; }
    public boolean isHideDuringOpen() { return hideDuringOpen; }
    public int getHideFallbackTicks() { return hideFallbackTicks; }
    public boolean isFadeEnabled() { return fadeEnabled; }
    public int getFadeInTicks() { return fadeInTicks; }
    public int getFadeOutTicks() { return fadeOutTicks; }
    public double getFadeViewDistance() { return fadeViewDistance; }

    @Nullable
    public CrateOverride crateOverride(@NotNull String id) {
        return crateOverrides.get(id.toLowerCase(Locale.ROOT));
    }

    public boolean isCrateEnabled(@NotNull String id) {
        CrateOverride override = crateOverride(id);
        return override == null || override.enabled;
    }

    @NotNull
    public List<String> linesFor(@NotNull String id) {
        CrateOverride override = crateOverride(id);
        return override != null && override.lines != null ? override.lines : lines;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
