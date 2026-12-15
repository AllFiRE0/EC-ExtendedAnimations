package ru.lqdfire.ecanimations.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import ru.lqdfire.ecanimations.ExtendedAnimationsPlugin;

/** /eareload — reloads config.yml and rebuilds the persistent crate holograms. */
public final class ReloadCommand implements CommandExecutor {

    private final ExtendedAnimationsPlugin plugin;

    public ReloadCommand(@NotNull ExtendedAnimationsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("extendedanimations.reload") && !sender.isOp()) {
            sender.sendMessage("§8[§6ExtendedAnimations§8] §cNo permission.");
            return true;
        }
        this.plugin.addonConfig().load(this.plugin);
        boolean rebuilt = this.plugin.initBlockHolograms(null);
        if (rebuilt) {
            sender.sendMessage("§8[§6ExtendedAnimations§8] §aConfig reloaded, block holograms rebuilt.");
        } else {
            sender.sendMessage("§8[§6ExtendedAnimations§8] §eConfig reloaded, but block holograms could not be rebuilt yet (API unavailable).");
        }
        return true;
    }
}
