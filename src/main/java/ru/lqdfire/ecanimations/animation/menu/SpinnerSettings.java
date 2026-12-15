package ru.lqdfire.ecanimations.animation.menu;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.util.ItemSpec;
import ru.lqdfire.ecanimations.util.SoundSpec;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One configurable spinner run (the engine used by all old GUI animations). */
public final class SpinnerSettings {

    private SpinnerType type = SpinnerType.ANIMATION;
    private SpinMode mode = SpinMode.INDEPENDENT;
    private List<Integer> slots = new ArrayList<>();
    private int startTick = 0;
    private int stopTick = -1;
    private int delay = 0;
    private final List<SpinStep> steps = new ArrayList<>();
    private SoundSpec sound = SoundSpec.EMPTY;
    private List<String> rarities = List.of("*");
    private final Map<String, WeightedItem> items = new LinkedHashMap<>();
    private int randomSlots = 1;
    private boolean usePredictedReward = true;
    private boolean silent = false;

    @NotNull
    public static SpinnerSettings read(@NotNull ConfigurationSection section) {
        SpinnerSettings s = new SpinnerSettings();
        s.type = SpinnerType.parse(section.getString("type", "ANIMATION"), SpinnerType.ANIMATION);
        s.mode = SpinMode.parse(section.getString("mode", "INDEPENDENT"), SpinMode.INDEPENDENT);
        s.slots.addAll(section.getIntegerList("slots"));
        s.startTick = Math.max(0, section.getInt("start_tick", 0));
        s.stopTick = section.getInt("stop_tick", -1);
        s.delay = Math.max(0, section.getInt("delay", 0));
        s.randomSlots = Math.max(1, section.getInt("random_slots", 1));
        s.usePredictedReward = section.getBoolean("use_predicted_reward", true);
        s.silent = section.getBoolean("silent", false);
        s.sound = SoundSpec.from(section.getConfigurationSection("sound"));
        if (s.sound == SoundSpec.EMPTY && section.contains("sound")) s.sound = SoundSpec.from(section.getString("sound"));
        List<String> rarities = section.getStringList("rarities");
        if (!rarities.isEmpty()) s.rarities = rarities;

        List<String> rawSteps = section.getStringList("steps");
        if (rawSteps.isEmpty() && section.contains("spins")) {
            rawSteps = new ArrayList<>();
            Object spins = section.get("spins");
            if (spins instanceof List<?> list) {
                for (Object o : list) rawSteps.add(String.valueOf(o));
            } else if (spins != null) {
                rawSteps.add(String.valueOf(spins));
            }
        }
        for (String raw : rawSteps) s.steps.add(SpinStep.parse(raw));
        if (s.steps.isEmpty()) s.steps.add(new SpinStep(12, 1));

        ConfigurationSection items = section.getConfigurationSection("items");
        if (items != null) {
            for (String id : items.getKeys(false)) {
                ConfigurationSection itemSection = items.getConfigurationSection(id);
                if (itemSection == null) continue;
                ItemStack stack = ItemSpec.parse(itemSection);
                double chance = itemSection.getDouble("chance", itemSection.getDouble("weight", 100D));
                s.items.put(id, new WeightedItem(stack, chance));
            }
        }
        return s;
    }

    public void write(@NotNull ConfigurationSection section) {
        section.set("type", this.type.name());
        section.set("mode", this.mode.name());
        section.set("slots", this.slots);
        section.set("start_tick", this.startTick);
        section.set("stop_tick", this.stopTick);
        section.set("delay", this.delay);
        section.set("random_slots", this.randomSlots);
        section.set("use_predicted_reward", this.usePredictedReward);
        section.set("silent", this.silent);
        section.set("rarities", this.rarities);
        List<String> raw = new ArrayList<>();
        for (SpinStep step : this.steps) raw.add(step.spins() + ":" + step.interval());
        section.set("steps", raw);
        section.set("sound", this.sound.serialize());

        ConfigurationSection items = section.createSection("items");
        for (Map.Entry<String, WeightedItem> entry : this.items.entrySet()) {
            ConfigurationSection itemSection = items.createSection(entry.getKey());
            ItemSpec.write(itemSection, entry.getValue().item());
            itemSection.set("chance", entry.getValue().weight());
        }
    }

    public int totalTicks() {
        int total = this.delay;
        for (SpinStep step : this.steps) total += step.totalTicks();
        return total;
    }

    public void setType(@NotNull SpinnerType type) { this.type = type; }
    public void setMode(@NotNull SpinMode mode) { this.mode = mode; }
    public void setSound(@NotNull SoundSpec sound) { this.sound = sound; }
    public void setStartTickOverride(int tick) { this.startTick = Math.max(0, tick); }

    @NotNull public SpinnerType getType() { return type; }
    @NotNull public SpinMode getMode() { return mode; }
    @NotNull public List<Integer> getSlots() { return slots; }
    public int getStartTick() { return startTick; }
    public int getStopTick() { return stopTick; }
    public int getDelay() { return delay; }
    @NotNull public List<SpinStep> getSteps() { return steps; }
    @NotNull public SoundSpec getSound() { return sound; }
    @NotNull public List<String> getRarities() { return rarities; }
    @NotNull public Map<String, WeightedItem> getItems() { return items; }
    public int getRandomSlots() { return randomSlots; }
    public boolean isUsePredictedReward() { return usePredictedReward; }
    public boolean isSilent() { return silent; }
}
