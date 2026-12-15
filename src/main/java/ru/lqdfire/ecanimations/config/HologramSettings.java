package ru.lqdfire.ecanimations.config;

import org.bukkit.Color;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.lqdfire.ecanimations.util.ItemSpec;

import java.util.ArrayList;
import java.util.List;

/** Fully configurable holographic text shown above the crate during an animation. */
public final class HologramSettings {

    private boolean enabled = false;
    private List<String> lines = new ArrayList<>();
    private double lineGap = 0.3D;
    private double yOffset = 1.4D;
    private double scale = 1.0D;
    private double iconScale = 1.0D;
    private String billboard = "CENTER";
    private boolean seeThrough = false;
    private boolean shadow = true;
    private String colorMode = "AUTO";
    private boolean glow = false;
    private String glowColor = "#FFFF85";
    private boolean iconGlow = false;
    private String iconGlowColor = "#FFFF85";
    private boolean backgroundEnabled = false;
    private int[] backgroundColor = new int[]{64, 0, 0, 0};
    private int opacity = -1;
    private int updateTicks = 5;
    private boolean bobEnabled = false;
    private double bobAmplitude = 0.08D;
    private double bobSpeed = 0.15D;
    private boolean spinEnabled = false;
    private double spinSpeed = 2.0D;
    private ItemStack icon = null;
    private double iconOffsetY = 0.6D;
    private boolean panelEnabled = false;
    private double panelWidth = 3.2D;
    private double panelHeight = 1.1D;
    private int panelOpacity = 96;

    public static HologramSettings defaults() {
        HologramSettings s = new HologramSettings();
        s.lines.add("&6&l%crate_name%");
        s.lines.add("&7%reward_name%");
        return s;
    }

    @NotNull
    public static HologramSettings read(@Nullable ConfigurationSection section) {
        HologramSettings s = defaults();
        if (section == null) return s;

        s.enabled = section.getBoolean("enabled", s.enabled);
        if (section.contains("lines")) s.lines = new ArrayList<>(section.getStringList("lines"));
        s.lineGap = section.getDouble("line-gap", s.lineGap);
        s.yOffset = section.getDouble("y-offset", s.yOffset);
        s.scale = section.getDouble("scale", s.scale);
        s.iconScale = section.getDouble("icon-scale", s.iconScale);
        s.billboard = section.getString("billboard", s.billboard);
        s.seeThrough = section.getBoolean("see-through", s.seeThrough);
        s.shadow = section.getBoolean("shadow", s.shadow);
        s.colorMode = section.getString("color-mode", s.colorMode);
        s.glow = section.getBoolean("glow", s.glow);
        s.glowColor = section.getString("glow-color", s.glowColor);
        s.iconGlow = section.getBoolean("icon-glow", s.iconGlow);
        s.iconGlowColor = section.getString("icon-glow-color", s.iconGlowColor);
        s.backgroundEnabled = section.getBoolean("background-enabled", s.backgroundEnabled);
        List<Integer> bg = section.getIntegerList("background-color");
        if (bg.size() == 4) s.backgroundColor = new int[]{bg.get(0), bg.get(1), bg.get(2), bg.get(3)};
        s.opacity = section.getInt("opacity", s.opacity);
        s.updateTicks = Math.max(1, section.getInt("update-ticks", s.updateTicks));
        s.bobEnabled = section.getBoolean("bob-enabled", s.bobEnabled);
        s.bobAmplitude = section.getDouble("bob-amplitude", s.bobAmplitude);
        s.bobSpeed = section.getDouble("bob-speed", s.bobSpeed);
        s.spinEnabled = section.getBoolean("spin-enabled", s.spinEnabled);
        s.spinSpeed = section.getDouble("spin-speed", s.spinSpeed);
        ConfigurationSection iconSection = section.getConfigurationSection("icon");
        if (iconSection != null) s.icon = ItemSpec.parse(iconSection);
        s.iconOffsetY = section.getDouble("icon-offset-y", s.iconOffsetY);
        s.panelEnabled = section.getBoolean("panel-enabled", s.panelEnabled);
        s.panelWidth = section.getDouble("panel-width", s.panelWidth);
        s.panelHeight = section.getDouble("panel-height", s.panelHeight);
        s.panelOpacity = section.getInt("panel-opacity", s.panelOpacity);
        return s;
    }

    public void write(@NotNull ConfigurationSection section) {
        section.set("enabled", this.enabled);
        section.set("lines", this.lines);
        section.set("line-gap", this.lineGap);
        section.set("y-offset", this.yOffset);
        section.set("scale", this.scale);
        section.set("icon-scale", this.iconScale);
        section.set("billboard", this.billboard);
        section.set("see-through", this.seeThrough);
        section.set("shadow", this.shadow);
        section.set("color-mode", this.colorMode);
        section.set("glow", this.glow);
        section.set("glow-color", this.glowColor);
        section.set("icon-glow", this.iconGlow);
        section.set("icon-glow-color", this.iconGlowColor);
        section.set("background-enabled", this.backgroundEnabled);
        section.set("background-color", List.of(this.backgroundColor[0], this.backgroundColor[1], this.backgroundColor[2], this.backgroundColor[3]));
        section.set("opacity", this.opacity);
        section.set("update-ticks", this.updateTicks);
        section.set("bob-enabled", this.bobEnabled);
        section.set("bob-amplitude", this.bobAmplitude);
        section.set("bob-speed", this.bobSpeed);
        section.set("spin-enabled", this.spinEnabled);
        section.set("spin-speed", this.spinSpeed);
        section.set("icon-offset-y", this.iconOffsetY);
        section.set("panel-enabled", this.panelEnabled);
        section.set("panel-width", this.panelWidth);
        section.set("panel-height", this.panelHeight);
        section.set("panel-opacity", this.panelOpacity);
        if (this.icon != null) ItemSpec.write(section.createSection("icon"), this.icon);
    }

    @Nullable
    public static Color parseColor(@Nullable String raw) {
        if (raw == null) return null;
        String hex = raw.replace("#", "");
        if (hex.length() != 6) return null;
        try {
            return Color.fromRGB(Integer.parseInt(hex.substring(0, 2), 16),
                Integer.parseInt(hex.substring(2, 4), 16), Integer.parseInt(hex.substring(4, 6), 16));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    @Nullable public Color glowColor() { return parseColor(this.glowColor); }
    @Nullable public Color iconGlowColor() { return parseColor(this.iconGlowColor); }

    @Nullable public Color backgroundColor() {
        if (!this.backgroundEnabled) return null;
        int[] c = this.backgroundColor;
        return Color.fromARGB(Math.max(0, Math.min(255, c[0])), Math.max(0, Math.min(255, c[1])),
            Math.max(0, Math.min(255, c[2])), Math.max(0, Math.min(255, c[3])));
    }

    @Nullable public Color panelBackgroundColor() {
        int[] c = this.backgroundColor;
        return Color.fromARGB(Math.max(0, Math.min(255, this.panelOpacity)),
            Math.max(0, Math.min(255, c[1])), Math.max(0, Math.min(255, c[2])),
            Math.max(0, Math.min(255, c[3])));
    }

    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public void setBillboard(@NotNull String value) { this.billboard = value; }
    public void setLines(@NotNull List<String> lines) { this.lines = new ArrayList<>(lines); }
    public void setLineGap(double lineGap) { this.lineGap = lineGap; }
    public void setYOffset(double value) { this.yOffset = value; }
    public void setScale(double value) { this.scale = value; }
    public void setIconScale(double value) { this.iconScale = value; }
    public void setPanelEnabled(boolean value) { this.panelEnabled = value; }
    public void setPanelWidth(double value) { this.panelWidth = value; }
    public void setPanelHeight(double value) { this.panelHeight = value; }
    public void setPanelOpacity(int value) { this.panelOpacity = value; }
    public void setColorMode(@NotNull String value) { this.colorMode = value; }
    public void setGlow(boolean value) { this.glow = value; }
    public void setGlowColor(@NotNull String value) { this.glowColor = value; }
    public void setIconGlow(boolean value) { this.iconGlow = value; }
    public void setIconGlowColor(@NotNull String value) { this.iconGlowColor = value; }
    public void setBackgroundEnabled(boolean value) { this.backgroundEnabled = value; }

    public boolean isEnabled() { return enabled; }
    @NotNull public List<String> getLines() { return lines; }
    public double getLineGap() { return lineGap; }
    public double getYOffset() { return yOffset; }
    public double getScale() { return scale; }
    public double getIconScale() { return iconScale; }
    @NotNull public String getBillboard() { return billboard; }
    @NotNull public String getColorMode() { return colorMode; }
    public boolean isGlow() { return glow; }
    @NotNull public String getGlowColor() { return glowColor; }
    public boolean isIconGlow() { return iconGlow; }
    @NotNull public String getIconGlowColor() { return iconGlowColor; }
    public boolean isBackgroundEnabled() { return backgroundEnabled; }
    public boolean isSeeThrough() { return seeThrough; }
    public boolean isShadow() { return shadow; }
    public int getOpacity() { return opacity; }
    public int getUpdateTicks() { return updateTicks; }
    public boolean isBobEnabled() { return bobEnabled; }
    public double getBobAmplitude() { return bobAmplitude; }
    public double getBobSpeed() { return bobSpeed; }
    public boolean isSpinEnabled() { return spinEnabled; }
    public double getSpinSpeed() { return spinSpeed; }
    @Nullable public ItemStack getIcon() { return icon; }
    public double getIconOffsetY() { return iconOffsetY; }
    public boolean isPanelEnabled() { return panelEnabled; }
    public double getPanelWidth() { return panelWidth; }
    public double getPanelHeight() { return panelHeight; }
    public int getPanelOpacity() { return panelOpacity; }
}
