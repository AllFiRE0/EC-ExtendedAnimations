package ru.lqdfire.ecanimations.animation;

import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.animation.core.AbstractAnimationInstance;
import su.nightexpress.excellentcrates.api.animation.AnimationContext;
import su.nightexpress.excellentcrates.api.animation.AnimationInstance;
import su.nightexpress.excellentcrates.api.animation.AnimationProfile;
import su.nightexpress.nightcore.bridge.key.AdaptedKey;

import java.util.function.BiFunction;

/** Generic profile that binds a parsed settings object to an instance factory. */
public final class UniversalProfile implements AnimationProfile {

    private final AdaptedKey key;
    private final String name;
    private final BiFunction<AnimationContext, Runnable, ? extends AbstractAnimationInstance> factory;

    public UniversalProfile(@NotNull AdaptedKey key, @NotNull String name,
                            @NotNull BiFunction<AnimationContext, Runnable, ? extends AbstractAnimationInstance> factory) {
        this.key = key;
        this.name = name;
        this.factory = factory;
    }

    @Override
    @NotNull
    public AdaptedKey getKey() { return this.key; }

    @Override
    @NotNull
    public String getName() { return this.name; }

    @Override
    @NotNull
    public AnimationInstance createInstance(@NotNull AnimationContext context, @NotNull Runnable onComplete) {
        return this.factory.apply(context, onComplete);
    }
}
