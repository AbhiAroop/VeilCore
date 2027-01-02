package com.server.commands;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import com.server.Main;

public class PasteSchematicCommand implements CommandExecutor, TabCompleter {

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

        if (args.length == 0) {
            List<String> available = getSchematicNames();
            player.sendMessage("§cUsage: /pasteschem <name>");
            if (!available.isEmpty()) {
                player.sendMessage("§7Available: §f" + String.join("§7, §f", available));
            }
            return true;
        }

        String name = args[0];

        player.sendMessage("§aLoading schematic: §f" + name);
        player.chat("//schem load " + name);

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            player.sendMessage("§aPasting...");
            player.chat("//paste -a");
        }, 20L);

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            List<String> matches = new ArrayList<>();
            for (String name : getSchematicNames()) {
                if (name.toLowerCase().startsWith(prefix)) {
                    matches.add(name);
                }
            }
            return matches;
        }
        return Collections.emptyList();
    }

    private List<String> getSchematicNames() {
        List<String> names = new ArrayList<>();
        File schemDir = new File(plugin.getDataFolder().getParentFile(), "FastAsyncWorldEdit/schematics");
        if (schemDir.isDirectory()) {
            File[] files = schemDir.listFiles((dir, name) ->
                    name.endsWith(".schem") || name.endsWith(".schematic"));
            if (files != null) {
                for (File f : files) {
                    String name = f.getName();
                    names.add(name.substring(0, name.lastIndexOf('.')));
                }
            }
        }
        return names;
    }
}
