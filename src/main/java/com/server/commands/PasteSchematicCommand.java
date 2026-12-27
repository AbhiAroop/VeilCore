package com.server.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.server.Main;

public class PasteSchematicCommand implements CommandExecutor {

    private final Main plugin;

    public PasteSchematicCommand(Main plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        String name = args.length > 0 ? args[0] : "white-castle";

        player.sendMessage("§aLoading schematic: §f" + name);
        player.chat("//schem load " + name);

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            player.sendMessage("§aPasting...");
            player.chat("//paste -a");
        }, 20L);

        return true;
    }
}
