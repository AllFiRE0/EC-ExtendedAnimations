package ru.lqdfire.ecanimations.animation;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.lqdfire.ecanimations.ExtendedAnimationsPlugin;
import ru.lqdfire.ecanimations.animation.menu.LegacyMenuProvider;
import ru.lqdfire.ecanimations.animation.world.EnhancedWorldProvider;
import ru.lqdfire.ecanimations.preset.PresetWriter;
import su.nightexpress.excellentcrates.api.animation.AnimationAPI;
import su.nightexpress.excellentcrates.api.animation.AnimationProfile;
import su.nightexpress.excellentcrates.api.animation.AnimationProvider;
import su.nightexpress.excellentcrates.api.animation.AnimationRegistry;
import su.nightexpress.engine.component.ComponentBundle;
import su.nightexpress.engine.service.ServiceRegistry;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Registers custom animation providers both on normal boot and on late PlugMan loads. */
public final class AnimationRegistrar {

    private static final String DATA_SERVICE =
        "su.nightexpress.excellentcrates.animation.data.AnimationDataService";

    private final ExtendedAnimationsPlugin plugin;
    private boolean registered;

    public AnimationRegistrar(@NotNull ExtendedAnimationsPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isRegistered() {
        return this.registered;
    }

    /** Called from ExcellentCratesModulesRegisteredEvent during a normal server start. */
    public void register(@NotNull AnimationAPI api) {
        if (!this.plugin.addonConfig().isEnabled()) return;
        this.plugin.setAnimationAPI(api);
        AnimationRegistry registry = api.getRegistry();
        if (registry == null) {
            this.plugin.getLogger().warning("ExcellentCrates animation registry is unavailable.");
            return;
        }

        List<AnimationProvider<?>> providers = this.providers();
        writeProfiles();
        providers.forEach(registry::registerProvider);
        this.registered = true;
        this.plugin.getLogger().info("Registered legacy_menu and enhanced_world animation providers.");
    }

    /**
     * PlugMan can load this plugin after ExcellentCrates has already bootstrapped, so the
     * ModulesRegistered event will never fire. In that case we recover the registry from the
     * running ExcellentCrates instance and load our profiles directly.
     */
    public boolean lateRegister() {
        if (!this.plugin.addonConfig().isEnabled()) return false;
        Plugin ec = Bukkit.getPluginManager().getPlugin("ExcellentCrates");
        if (ec == null || !ec.isEnabled()) return false;

        try {
            Object core = field(ec, "core");
            if (core == null) {
                this.plugin.getLogger().warning("Cannot find ExcellentCrates core; restart the server to register animations.");
                return false;
            }

            Object dataService = findDataService(core);
            if (dataService == null) {
                this.plugin.getLogger().warning("Cannot find ExcellentCrates animation data service; restart the server to register animations.");
                return false;
            }

            Object registryRaw = field(dataService, "registry");
            Object ioService = field(dataService, "ioService");
            if (!(registryRaw instanceof AnimationRegistry registry) || ioService == null) {
                this.plugin.getLogger().warning("Cannot access ExcellentCrates animation registry; restart the server to register animations.");
                return false;
            }

            Method loadProfiles = method(ioService.getClass(), "loadProfiles");
            Method loadInstantiators = method(dataService.getClass(), "loadInstantiators");

            List<AnimationProvider<?>> providers = this.providers();
            writeProfiles();
            providers.forEach(registry::registerProvider);

            for (AnimationProvider<?> provider : providers) {
                Object loaded = loadProfiles.invoke(ioService, provider);
                if (loaded instanceof Collection<?> profiles) {
                    for (Object profile : profiles) {
                        if (profile instanceof AnimationProfile animationProfile) {
                            registry.registerProfile(animationProfile);
                        }
                    }
                }
            }
            loadInstantiators.invoke(dataService);

            this.registered = true;
            this.plugin.getLogger().info("Registered providers late via PlugMan. If a crate still reports a missing profile, run /ecrates reload.");
            return true;
        } catch (Throwable exception) {
            this.plugin.getLogger().warning("Late provider registration failed: " + exception);
            this.plugin.getLogger().warning("Restart the server once to register animation providers normally.");
            return false;
        }
    }

    @NotNull
    private List<AnimationProvider<?>> providers() {
        List<AnimationProvider<?>> list = new ArrayList<>();
        list.add(new LegacyMenuProvider());
        list.add(new EnhancedWorldProvider());
        return list;
    }

    private void writeProfiles() {
        Plugin ec = Bukkit.getPluginManager().getPlugin("ExcellentCrates");
        if (ec == null) return;
        Path path = ec.getDataFolder().toPath().resolve("objects").resolve("animations");
        PresetWriter.writeAll(path);
    }

    /** Locates the ExcellentCrates service registry after a late PlugMan load. */
    @Nullable
    public static ServiceRegistry findServices(@NotNull Plugin plugin) {
        Object found = findObject(plugin, value -> value instanceof ServiceRegistry);
        return found instanceof ServiceRegistry registry ? registry : null;
    }

    /** Deep-searches the plugin instance (and its core) for any object matching the predicate. */
    @Nullable
    public static Object findObject(@Nullable Plugin plugin, @NotNull java.util.function.Predicate<Object> matcher) {
        if (plugin == null) return null;
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        Object found = findBy(plugin, seen, 0, matcher);
        if (found != null) return found;
        try {
            Object core = field(plugin, "core");
            if (core == null) return null;
            return findBy(core, Collections.newSetFromMap(new IdentityHashMap<>()), 0, matcher);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Walks the ExcellentCrates component tree; the data service is nested in a bootstrap context. */
    private static Object findDataService(@NotNull Object root) {
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        return findBy(root, seen, 0, value -> DATA_SERVICE.equals(value.getClass().getName()));
    }

    private static Object findBy(@Nullable Object node, @NotNull Set<Object> seen, int depth,
                                 @NotNull java.util.function.Predicate<Object> matcher) {
        if (node == null || depth > 14 || !seen.add(node)) return null;
        if (matcher.test(node)) return node;

        String className = node.getClass().getName();
        if (node instanceof Collection<?> collection) {
            for (Object value : collection) {
                Object found = findBy(value, seen, depth + 1, matcher);
                if (found != null) return found;
            }
            return null;
        }
        if (node instanceof Map<?, ?> map) {
            for (Object value : map.values()) {
                Object found = findBy(value, seen, depth + 1, matcher);
                if (found != null) return found;
            }
            return null;
        }

        // Stay inside NightCore/ExcellentCrates objects; don't walk Bukkit, JDK or NMS graphs.
        if (!className.startsWith("su.nightexpress")) return null;

        if (node instanceof ComponentBundle bundle) {
            for (Object component : bundle.getComponents()) {
                Object found = findBy(component, seen, depth + 1, matcher);
                if (found != null) return found;
            }
        }

        Class<?> type = node.getClass();
        while (type != null && type != Object.class) {
            for (Field field : type.getDeclaredFields()) {
                int modifiers = field.getModifiers();
                if (Modifier.isStatic(modifiers) || field.getType().isPrimitive()) continue;
                try {
                    field.setAccessible(true);
                    Object found = findBy(field.get(node), seen, depth + 1, matcher);
                    if (found != null) return found;
                } catch (Throwable ignored) {
                }
            }
            type = type.getSuperclass();
        }
        return null;
    }

    private static Object field(@NotNull Object target, @NotNull String name) throws Exception {
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            }
        }
        return null;
    }

    @NotNull
    private static Method method(@NotNull Class<?> type, @NotNull String name) throws Exception {
        for (Method method : type.getMethods()) {
            if (method.getName().equals(name)) return method;
        }
        Class<?> current = type;
        while (current != null) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(name)) {
                    method.setAccessible(true);
                    return method;
                }
            }
            current = current.getSuperclass();
        }
        throw new NoSuchMethodException(name);
    }
}
