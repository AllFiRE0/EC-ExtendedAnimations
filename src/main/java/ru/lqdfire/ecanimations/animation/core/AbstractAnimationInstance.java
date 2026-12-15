package ru.lqdfire.ecanimations.animation.core;

import org.jetbrains.annotations.NotNull;
import su.nightexpress.excellentcrates.api.animation.AnimationContext;
import su.nightexpress.excellentcrates.api.animation.AnimationInstance;
import su.nightexpress.excellentcrates.api.reward.Reward;

import java.util.HashMap;
import java.util.Map;

/** Same lifecycle contract as ExcellentCrates' own BaseAnimationInstance. */
public abstract class AbstractAnimationInstance implements AnimationInstance {

    protected final AnimationContext context;
    protected final Runnable onComplete;

    private boolean running;
    private boolean completed;
    protected long tickCount;

    protected AbstractAnimationInstance(@NotNull AnimationContext context, @NotNull Runnable onComplete) {
        this.context = context;
        this.onComplete = onComplete;
    }

    @Override
    public final boolean isRunning() { return this.running; }

    @Override
    public final void start() {
        if (this.running) return;
        this.running = true;
        this.onStart();
    }

    @Override
    public final boolean tick() {
        if (!this.running) return false;
        boolean cont;
        try {
            cont = this.onTick();
        } catch (Throwable ex) {
            ex.printStackTrace();
            cont = false;
        }
        this.tickCount++;
        if (!cont) this.stop();
        return this.running;
    }

    @Override
    public final void stop() {
        if (!this.running) return;
        this.running = false;
        try {
            this.onStop();
        } finally {
            if (!this.completed) {
                this.completed = true;
                this.onComplete.run();
            }
        }
    }

    protected abstract void onStart();
    protected abstract void onStop();
    /** @return true while the animation should continue. */
    protected abstract boolean onTick();

    @NotNull
    protected Map<String, Object> placeholders() {
        Map<String, Object> map = new HashMap<>();
        try {
            String name = this.context.crate().getDisplay().getName();
            map.put("crate_name", name == null || name.isBlank() ? this.context.crate().idString() : name);
        } catch (Throwable ignored) {
            map.put("crate_name", "Crate");
        }
        map.put("player", this.context.player().getName());
        map.put("player_name", this.context.player().getName());
        map.put("tick", this.tickCount);

        try {
            Reward granted = this.context.reward().getGranted();
            if (granted != null) {
                map.put("reward_name", this.context.rewardPreview().getDisplayInfo(granted).name());
                map.put("reward_id", granted.getId());
            }
        } catch (Throwable ignored) {
        }
        map.putIfAbsent("reward_name", "???");
        return map;
    }

    @NotNull
    protected String localized(@NotNull String raw) {
        return ru.lqdfire.ecanimations.util.TextUtil.replace(raw, this.placeholders());
    }
}
