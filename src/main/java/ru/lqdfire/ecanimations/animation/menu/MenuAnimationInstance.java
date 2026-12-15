package ru.lqdfire.ecanimations.animation.menu;

import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.ExtendedAnimationsPlugin;
import ru.lqdfire.ecanimations.animation.core.AbstractAnimationInstance;
import ru.lqdfire.ecanimations.animation.core.HologramController;
import su.nightexpress.excellentcrates.api.animation.AnimationContext;
import su.nightexpress.excellentcrates.api.reward.Reward;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Generic GUI animation engine: reproduces every legacy menu animation from config. */
public final class MenuAnimationInstance extends AbstractAnimationInstance {

    private final MenuSettings settings;
    private final Map<String, SpinnerRuntime> runtimes = new LinkedHashMap<>();
    private final Set<Integer> selectedSlots = new java.util.HashSet<>();
    private final HologramController hologram;

    private MenuHolder holder;
    private Inventory inventory;
    private boolean closing;
    private boolean finished;
    private int finishTick;

    public MenuAnimationInstance(@NotNull AnimationContext context, @NotNull Runnable onComplete, @NotNull MenuSettings settings) {
        super(context, onComplete);
        this.settings = settings;
        this.hologram = new HologramController(settings.getHologram());
    }

    @Override
    protected void onStart() {
        int size = Math.max(9, Math.min(54, this.settings.getSize() / 9 * 9));
        this.holder = new MenuHolder(this, this.settings);
        this.inventory = Bukkit.createInventory(this.holder, size,
            ru.lqdfire.ecanimations.util.TextUtil.component(localized(this.settings.getTitle())));
        this.holder.setInventory(this.inventory);
        var listener = ExtendedAnimationsPlugin.get().getMenuListener();
        if (listener != null) listener.register(this.holder, this);

        ItemStack filler = this.settings.getFiller();
        if (filler != null) {
            for (int i = 0; i < size; i++) this.inventory.setItem(i, filler.clone());
        }
        for (ContentSpec spec : this.settings.getContent().values()) {
            for (int slot : spec.getSlots()) {
                if (slot >= 0 && slot < size) this.inventory.setItem(slot, spec.getItem());
            }
        }
        for (Map.Entry<String, SpinnerSettings> e : this.settings.getSpinners().entrySet()) {
            this.runtimes.put(e.getKey(), new SpinnerRuntime(e.getValue(), this));
        }

        this.settings.getOpenSound().play(this.context.player());
        this.context.player().openInventory(this.inventory);
        this.hologram.spawn(this.context.location(), placeholders());
    }

    @Override
    protected boolean onTick() {
        if (this.closing) return false;

        if (this.context.player().getOpenInventory() == null ||
            this.context.player().getOpenInventory().getTopInventory() != this.inventory) {
            if (this.tickCount < this.settings.getMaxTicksToSkip()) {
                forceFinish();
            } else {
                return false;
            }
        }

        if (this.finished) {
            this.finishTick++;
            if (this.finishTick >= this.settings.getCompletionPause()) return false;
            return true;
        }

        for (SpinnerRuntime runtime : this.runtimes.values()) runtime.tick(this.tickCount);

        for (ContentChange change : this.settings.getContentChanges()) {
            if (change.getTick() != this.tickCount) continue;
            applyChange(change);
        }

        if (this.settings.getHologram().isEnabled() && this.tickCount % this.settings.getHologram().getUpdateTicks() == 0) {
            this.hologram.update(placeholders());
        }
        this.hologram.tick(this.tickCount);
        return true;
    }

    @Override
    protected void onStop() {
        this.closing = true;
        this.hologram.remove();
        if (this.context.player().getOpenInventory() != null &&
            this.context.player().getOpenInventory().getTopInventory() == this.inventory) {
            this.context.player().closeInventory();
        }
        this.settings.getCloseSound().play(this.context.player());
        this.inventory.clear();
    }

    public void onInventoryClosed() {
        if (this.closing) return;
        if (this.tickCount < this.settings.getMaxTicksToSkip()) forceFinish();
        else stop();
    }

    public void handleClick(int slot) {
        if (!"SELECTION".equals(this.settings.getKind())) return;
        if (slot == this.settings.getConfirmSlot()) {
            if (this.selectedSlots.size() >= this.settings.getSelectionAmount()) {
                this.context.player().sendMessage(ru.lqdfire.ecanimations.util.TextUtil.component(
                    localized(ExtendedAnimationsPlugin.get().addonConfig().getMessages().selectionConfirm)));
                forceFinish();
            }
            return;
        }
        if (!this.settings.getSelectionSlots().contains(slot)) return;
        if (this.selectedSlots.contains(slot)) {
            this.selectedSlots.remove(slot);
        } else {
            if (this.selectedSlots.size() >= this.settings.getSelectionAmount()) {
                this.context.player().sendMessage(ru.lqdfire.ecanimations.util.TextUtil.component(
                    localized(ExtendedAnimationsPlugin.get().addonConfig().getMessages().selectionLimit)));
                return;
            }
            this.selectedSlots.add(slot);
        }
        ItemStack icon = this.settings.getSelectedIcon();
        for (int selected : this.selectedSlots) {
            if (icon != null) this.inventory.setItem(selected, icon.clone());
        }
        ru.lqdfire.ecanimations.util.SoundSpec.parse("minecraft:block.note_block.iron_xylophone;0.8;1.0", 1F, 1F, null)
            .play(this.context.player());
    }

    /** Force the final reward to be displayed and prepare GUI close. */
    public void forceFinish() {
        if (this.finished) return;
        this.finished = true;
        for (SpinnerRuntime runtime : this.runtimes.values()) runtime.finish();
        ItemStack granted = grantedItem();
        for (int slot : this.settings.getWinSlots()) {
            if (slot >= 0 && slot < this.inventory.getSize()) this.inventory.setItem(slot, granted.clone());
        }
        this.settings.getWinSound().play(this.context.player());
        if (this.context.location() != null) this.settings.getWinParticle().play(this.context.location());
    }

    @NotNull public org.bukkit.entity.Player getContextPlayer() { return this.context.player(); }
    @NotNull public Inventory getInventory() { return this.inventory; }
    @NotNull public MenuSettings getSettings() { return this.settings; }
    @NotNull public Map<String, SpinnerRuntime> getRuntimes() { return this.runtimes; }

    @NotNull
    public ItemStack grantedItem() {
        try {
            Reward reward = this.context.reward().getGranted();
            if (reward != null) {
                ItemStack item = this.context.rewardPreview().createPreviewItem(reward);
                if (item != null) return item;
            }
        } catch (Throwable ignored) {
        }
        return new ItemStack(org.bukkit.Material.AIR);
    }

    @NotNull
    public ItemStack rolledItem() {
        try {
            Reward reward = this.context.reward().getRolled();
            if (reward != null) {
                ItemStack item = this.context.rewardPreview().createPreviewItem(reward);
                if (item != null) return item;
            }
        } catch (Throwable ignored) {
        }
        return grantedItem();
    }

    @NotNull
    public ItemStack randomRewardItem() {
        List<Reward> available = this.context.availableRewards();
        if (available == null || available.isEmpty()) return grantedItem();
        try {
            Reward reward = available.get(ThreadLocalRandom.current().nextInt(available.size()));
            ItemStack item = this.context.rewardPreview().createPreviewItem(reward);
            return item == null ? grantedItem() : item;
        } catch (Throwable ignored) {
            return grantedItem();
        }
    }

    private void applyChange(@NotNull ContentChange change) {
        String action = change.getAction();
        List<Integer> slots = new ArrayList<>(change.getSlots());
        ContentSpec spec = this.settings.getContent().get(change.getContentId());
        if (spec != null && slots.isEmpty()) slots.addAll(spec.getSlots());
        if ("CLEAR".equals(action)) {
            for (int slot : slots) if (slot >= 0 && slot < this.inventory.getSize()) this.inventory.setItem(slot, null);
            return;
        }
        ItemStack item = change.getItem();
        if (item.getType() == org.bukkit.Material.AIR && spec != null) item = spec.getItem();
        for (int slot : slots) if (slot >= 0 && slot < this.inventory.getSize()) this.inventory.setItem(slot, item.clone());
    }
}
