package ru.lqdfire.ecanimations.animation.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.util.SoundSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Runtime state of one configured spinner. */
public final class SpinnerRuntime {

    private final SpinnerSettings settings;
    private final MenuAnimationInstance animation;

    private int stepIndex;
    private int stepTick;
    private int stepSpins;
    private boolean started;
    private boolean finished;

    public SpinnerRuntime(@NotNull SpinnerSettings settings, @NotNull MenuAnimationInstance animation) {
        this.settings = settings;
        this.animation = animation;
    }

    public void tick(long globalTick) {
        if (this.finished) return;
        if (globalTick < this.settings.getStartTick()) return;
        if (this.settings.getStopTick() >= 0 && globalTick >= this.settings.getStopTick()) {
            finish();
            return;
        }
        if (!this.started) {
            this.started = true;
        }
        long activeTick = globalTick - this.settings.getStartTick() - this.settings.getDelay();
        if (activeTick < 0) return;

        if (this.stepIndex >= this.settings.getSteps().size()) {
            finish();
            return;
        }

        SpinStep step = this.settings.getSteps().get(this.stepIndex);
        this.stepTick++;
        if (this.stepTick < step.interval()) return;

        this.stepTick = 0;
        spin();
        this.stepSpins++;
        if (this.stepSpins >= step.spins()) {
            this.stepSpins = 0;
            this.stepIndex++;
            if (this.stepIndex >= this.settings.getSteps().size()) finish();
        }
    }

    private void spin() {
        ItemStack item = pickItem();
        Inventory inv = this.animation.getInventory();
        List<Integer> slots = this.settings.getSlots();
        if (slots.isEmpty()) {
            this.settings.getSound().play(this.animation.getContextPlayer());
            return;
        }

        switch (this.settings.getMode()) {
            case SEQUENTAL -> {
                ItemStack previous = item;
                for (int i = slots.size() - 1; i >= 0; i--) {
                    int slot = slots.get(i);
                    ItemStack current = safeGet(inv, slot);
                    setSlot(inv, slot, previous);
                    previous = current;
                }
            }
            case SYNCRHONIZED -> {
                for (int slot : slots) setSlot(inv, slot, item);
            }
            case INDEPENDENT -> {
                for (int slot : slots) setSlot(inv, slot, pickItem());
            }
            case RANDOM -> {
                int count = Math.min(this.settings.getRandomSlots(), slots.size());
                List<Integer> copy = new ArrayList<>(slots);
                for (int i = 0; i < count; i++) {
                    int index = ThreadLocalRandom.current().nextInt(copy.size());
                    setSlot(inv, copy.remove(index), pickItem());
                }
            }
        }
        if (!this.settings.isSilent()) this.settings.getSound().play(this.animation.getContextPlayer());
    }

    public void finish() {
        if (this.finished) return;
        this.finished = true;
        if (this.settings.getType() == SpinnerType.REWARD) {
            Inventory inv = this.animation.getInventory();
            for (int slot : this.settings.getSlots()) {
                if (slot >= 0 && slot < inv.getSize()) inv.setItem(slot, this.animation.grantedItem().clone());
            }
        }
    }

    @NotNull
    private ItemStack pickItem() {
        if (this.settings.getType() == SpinnerType.REWARD) {
            return this.settings.isUsePredictedReward() ? this.animation.rolledItem() : this.animation.randomRewardItem();
        }
        Map<String, WeightedItem> items = this.settings.getItems();
        if (items.isEmpty()) return new ItemStack(org.bukkit.Material.GLASS_PANE);
        double total = 0D;
        for (WeightedItem wi : items.values()) total += Math.max(0D, wi.weight());
        if (total <= 0D) return items.values().iterator().next().item().clone();
        double roll = ThreadLocalRandom.current().nextDouble() * total;
        for (WeightedItem wi : items.values()) {
            roll -= Math.max(0D, wi.weight());
            if (roll <= 0D) return wi.item().clone();
        }
        return items.values().iterator().next().item().clone();
    }

    private static ItemStack safeGet(Inventory inventory, int slot) {
        if (slot < 0 || slot >= inventory.getSize()) return new ItemStack(org.bukkit.Material.AIR);
        ItemStack item = inventory.getItem(slot);
        return item == null ? new ItemStack(org.bukkit.Material.AIR) : item.clone();
    }

    private static void setSlot(Inventory inventory, int slot, ItemStack item) {
        if (slot >= 0 && slot < inventory.getSize()) {
            inventory.setItem(slot, item == null ? null : item.clone());
        }
    }

    public boolean isFinished() { return finished; }
}
