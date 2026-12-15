package ru.lqdfire.ecanimations.animation.menu;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.config.HologramSettings;
import ru.lqdfire.ecanimations.util.ItemSpec;
import ru.lqdfire.ecanimations.util.ParticleSpec;
import ru.lqdfire.ecanimations.util.SoundSpec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Complete, fully configurable definition of a GUI opening animation. */
public final class MenuSettings {

    private String name = "Menu Animation";
    private String kind = "MENU";
    private int size = 27;
    private String title = "&6Opening &e%crate_name%&6...";
    private List<Integer> winSlots = new ArrayList<>();
    private int maxTicksToSkip = 40;
    private int completionPause = 40;
    private SoundSpec openSound = SoundSpec.EMPTY;
    private SoundSpec closeSound = SoundSpec.EMPTY;
    private SoundSpec winSound = SoundSpec.EMPTY;
    private boolean simulateRealChances = false;
    private ItemStack filler = null;
    private final Map<String, ContentSpec> content = new LinkedHashMap<>();
    private final Map<String, SpinnerSettings> spinners = new LinkedHashMap<>();
    private final List<ContentChange> contentChanges = new ArrayList<>();
    private HologramSettings hologram = HologramSettings.defaults();
    private ParticleSpec winParticle = ParticleSpec.EMPTY;

    // selection mode
    private int selectionAmount = 1;
    private List<Integer> selectionSlots = new ArrayList<>();
    private int confirmSlot = 49;
    private ItemStack selectedIcon = null;
    private String hintMessage = "";

    @NotNull
    public static MenuSettings read(@NotNull ConfigurationSection section) {
        return read(section, null, null);
    }

    /** Reads a profile and overlays addon-wide defaults for keys the profile does not define. */
    @NotNull
    public static MenuSettings read(@NotNull ConfigurationSection section,
                                    @org.jetbrains.annotations.Nullable ConfigurationSection fallbackMenu,
                                    @org.jetbrains.annotations.Nullable ConfigurationSection fallbackHologram) {
        org.bukkit.configuration.file.YamlConfiguration merged = new org.bukkit.configuration.file.YamlConfiguration();
        if (fallbackMenu != null) fallbackMenu.getValues(true).forEach(merged::set);
        if (fallbackHologram != null) {
            fallbackHologram.getValues(true).forEach((key, value) -> merged.set("hologram." + key, value));
        }
        section.getValues(true).forEach(merged::set);

        MenuSettings s = new MenuSettings();
        s.name = merged.getString("name", s.name);
        s.kind = merged.getString("kind", s.kind).toUpperCase(java.util.Locale.ROOT);
        s.size = merged.getInt("size", s.size);
        s.title = merged.getString("title", s.title);
        s.winSlots.addAll(merged.getIntegerList("win_slots"));
        s.maxTicksToSkip = merged.getInt("close_skip_ticks", s.maxTicksToSkip);
        s.completionPause = merged.getInt("completion_pause", s.completionPause);
        s.openSound = SoundSpec.from(merged.get("open_sound"));
        s.closeSound = SoundSpec.from(merged.get("close_sound"));
        s.winSound = SoundSpec.from(merged.get("win_sound"));
        s.simulateRealChances = merged.getBoolean("simulate_real_chances", false);
        s.hologram = HologramSettings.read(merged.getConfigurationSection("hologram"));
        ConfigurationSection particle = merged.getConfigurationSection("win_particle");
        if (particle != null) s.winParticle = ParticleSpec.from(particle);

        ConfigurationSection filler = merged.getConfigurationSection("filler");
        if (filler != null) s.filler = ItemSpec.parse(filler);

        ConfigurationSection content = merged.getConfigurationSection("content");
        if (content != null) {
            for (String id : content.getKeys(false)) {
                ConfigurationSection cs = content.getConfigurationSection(id);
                if (cs != null) s.content.put(id, ContentSpec.read(cs));
            }
        }
        ConfigurationSection spinners = merged.getConfigurationSection("spinners");
        if (spinners != null) {
            for (String id : spinners.getKeys(false)) {
                ConfigurationSection ss = spinners.getConfigurationSection(id);
                if (ss != null) s.spinners.put(id, SpinnerSettings.read(ss));
            }
        }
        ConfigurationSection changes = merged.getConfigurationSection("content_changes");
        if (changes != null) {
            for (String id : changes.getKeys(false)) {
                ConfigurationSection cs = changes.getConfigurationSection(id);
                if (cs != null) s.contentChanges.add(ContentChange.read(cs));
            }
        }

        s.selectionAmount = Math.max(1, merged.getInt("selection.amount", merged.getInt("selection_amount", 1)));
        s.selectionSlots.addAll(merged.getIntegerList("selection.slots"));
        s.confirmSlot = merged.getInt("selection.confirm_slot", 49);
        ConfigurationSection selected = merged.getConfigurationSection("selection.selected_icon");
        if (selected != null) s.selectedIcon = ItemSpec.parse(selected);
        s.hintMessage = merged.getString("selection.hint", "");
        return s;
    }

    public void write(@NotNull ConfigurationSection section) {
        section.set("name", this.name);
        section.set("kind", this.kind);
        section.set("size", this.size);
        section.set("title", this.title);
        section.set("win_slots", this.winSlots);
        section.set("close_skip_ticks", this.maxTicksToSkip);
        section.set("completion_pause", this.completionPause);
        section.set("simulate_real_chances", this.simulateRealChances);
        section.set("open_sound", this.openSound.serialize());
        section.set("close_sound", this.closeSound.serialize());
        section.set("win_sound", this.winSound.serialize());
        ParticleSpec.write(section.createSection("win_particle"), this.winParticle);
        HologramSettings hologram = this.hologram;
        ConfigurationSection holoSection = section.createSection("hologram");
        hologram.write(holoSection);
        if (this.filler != null) {
            ConfigurationSection filler = section.createSection("filler");
            filler.set("material", this.filler.getType().name());
        }
        for (Map.Entry<String, ContentSpec> e : this.content.entrySet()) e.getValue().write(section.createSection("content." + e.getKey()));
        for (Map.Entry<String, SpinnerSettings> e : this.spinners.entrySet()) e.getValue().write(section.createSection("spinners." + e.getKey()));
        for (int i = 0; i < this.contentChanges.size(); i++) this.contentChanges.get(i).write(section.createSection("content_changes.c" + i));
        section.set("selection.amount", this.selectionAmount);
        section.set("selection.slots", this.selectionSlots);
        section.set("selection.confirm_slot", this.confirmSlot);
        section.set("selection.hint", this.hintMessage);
        if (this.selectedIcon != null) ItemSpec.write(section.createSection("selection.selected_icon"), this.selectedIcon);
    }

    public void setName(@NotNull String name) { this.name = name; }
    public void setKind(@NotNull String kind) { this.kind = kind; }
    public void setSize(int size) { this.size = size; }
    public void setTitle(@NotNull String title) { this.title = title; }
    public void setMaxTicksToSkip(int ticks) { this.maxTicksToSkip = ticks; }
    public void setCompletionPause(int ticks) { this.completionPause = ticks; }
    public void setOpenSound(@NotNull SoundSpec sound) { this.openSound = sound; }
    public void setCloseSound(@NotNull SoundSpec sound) { this.closeSound = sound; }
    public void setWinSound(@NotNull SoundSpec sound) { this.winSound = sound; }
    public void setWinParticle(@NotNull ParticleSpec particle) { this.winParticle = particle; }
    public void setFiller(@org.jetbrains.annotations.Nullable ItemStack filler) { this.filler = filler; }
    public void setSelectionAmount(int amount) { this.selectionAmount = Math.max(1, amount); }
    public void setSelectionSlots(@NotNull List<Integer> slots) { this.selectionSlots = new ArrayList<>(slots); }
    public void setConfirmSlot(int slot) { this.confirmSlot = slot; }
    public void setSelectedIcon(@org.jetbrains.annotations.Nullable ItemStack icon) { this.selectedIcon = icon; }
    public void setHintMessage(@NotNull String message) { this.hintMessage = message; }

    @NotNull public String getName() { return name; }
    @NotNull public String getKind() { return kind; }
    public int getSize() { return size; }
    @NotNull public String getTitle() { return title; }
    @NotNull public List<Integer> getWinSlots() { return winSlots; }
    public int getMaxTicksToSkip() { return maxTicksToSkip; }
    public int getCompletionPause() { return completionPause; }
    @NotNull public SoundSpec getOpenSound() { return openSound; }
    @NotNull public SoundSpec getCloseSound() { return closeSound; }
    @NotNull public SoundSpec getWinSound() { return winSound; }
    public boolean isSimulateRealChances() { return simulateRealChances; }
    @org.jetbrains.annotations.Nullable public ItemStack getFiller() { return filler; }
    @NotNull public Map<String, ContentSpec> getContent() { return content; }
    @NotNull public Map<String, SpinnerSettings> getSpinners() { return spinners; }
    @NotNull public List<ContentChange> getContentChanges() { return contentChanges; }
    @NotNull public HologramSettings getHologram() { return hologram; }
    @NotNull public ParticleSpec getWinParticle() { return winParticle; }
    public int getSelectionAmount() { return selectionAmount; }
    @NotNull public List<Integer> getSelectionSlots() { return selectionSlots; }
    public int getConfirmSlot() { return confirmSlot; }
    @org.jetbrains.annotations.Nullable public ItemStack getSelectedIcon() { return selectedIcon; }
    @NotNull public String getHintMessage() { return hintMessage; }
}
