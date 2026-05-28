package com.passport.paper;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public class ModsCommand implements BasicCommand {

    private final PassportPlugin plugin;

    public ModsCommand(PassportPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(@NotNull CommandSourceStack source, @NotNull String[] args) {
        CommandSender sender = source.getSender();
        Player target;

        if (args.length == 0) {
            if (sender instanceof Player) {
                target = (Player) sender;
            } else {
                sender.sendMessage("Console must specify a player.");
                return;
            }
        } else if (args.length == 1) {
            if (!sender.hasPermission("hackingnotcheating.viewothers")) {
                sender.sendMessage(Component.text("You don't have permission to view other players' mods.", NamedTextColor.RED));
                return;
            }
            target = Bukkit.getPlayer(args[0]);
            if (target == null) {
                sender.sendMessage(Component.text("Player not found: " + args[0], NamedTextColor.RED));
                return;
            }
        } else {
            sender.sendMessage(Component.text("Usage: /mods [player]", NamedTextColor.RED));
            return;
        }

        List<PassportPlugin.ModInfo> mods = plugin.getModsForPlayer(target.getUniqueId());
        if (mods.isEmpty()) {
            sender.sendMessage(Component.text("No mod data available for " + target.getName() + ".", NamedTextColor.YELLOW));
            return;
        }

        if (sender instanceof Player) {
            if ("CUSTOM".equals(plugin.getGuiType())) {
                // Send packet to open fancy client-side GUI
                plugin.sendCustomGuiPacket((Player) sender, mods, target.getName());
            } else {
                // Default: chest GUI
                plugin.getGuiListener().openGUI((Player) sender, mods, target.getName());
            }
        } else {
            // Console fallback
            sender.sendMessage(Component.text("Mods of " + target.getName() + ":", NamedTextColor.AQUA));
            for (PassportPlugin.ModInfo mod : mods) {
                String prefix = plugin.isBlacklisted(mod) ? " [!] " : "     ";
                sender.sendMessage(Component.text(prefix + mod.name() + " (" + mod.id() + ")",
                        plugin.isBlacklisted(mod) ? NamedTextColor.DARK_RED : NamedTextColor.GREEN));
            }
        }
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack source, @NotNull String[] args) {
        if (args.length == 1 && source.getSender().hasPermission("hackingnotcheating.viewothers")) {
            String partial = args[0].toLowerCase();
            List<String> suggestions = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase().startsWith(partial)) suggestions.add(player.getName());
            }
            return suggestions;
        }
        return List.of();
    }
}