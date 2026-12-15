package ru.lqdfire.ecanimations.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.ExtendedAnimationsPlugin;
import ru.lqdfire.ecanimations.animation.world.WorldAnimationInstance;
import ru.lqdfire.ecanimations.hologram.BlockHologramManager;

/** /eadiag — prints why persistent block holograms are or are not spawning. */
public final class DiagnosticsCommand implements CommandExecutor {

    private final ExtendedAnimationsPlugin plugin;

    public DiagnosticsCommand(@NotNull ExtendedAnimationsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        sender.sendMessage("§8[§6ExtendedAnimations§8] §7Build §f" + ExtendedAnimationsPlugin.BUILD_TAG);
        sender.sendMessage("  §7last reel: §f" + WorldAnimationInstance.getLastReelInfo());
        sender.sendMessage("  §7spin cues played: §f" + WorldAnimationInstance.getSpinCueCount());
        sender.sendMessage("  §7last broken crate: §f" + WorldAnimationInstance.getLastBrokenInfo());
        sender.sendMessage("§8[§6ExtendedAnimations§8] §7Block hologram diagnostics:");
        BlockHologramManager manager = this.plugin.getBlockHologramManager();
        if (manager == null) {
            sender.sendMessage("  §cmanager not initialized - restart the server (PlugMan late-init failed)");
            return true;
        }
        for (String line : manager.diagnostics()) sender.sendMessage("  §7" + line);
        sender.sendMessage("  §7config: §fplugins/ExtendedAnimations/config.yml §7-> block-hologram.enabled");
        return true;
    }
}
