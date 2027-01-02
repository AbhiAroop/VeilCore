package com.server.commands;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import com.server.Main;
import com.server.entities.mobs.CaeloraMob;

public class SpawnCustomMobCommand implements CommandExecutor, TabCompleter {

    private final Main plugin;
    
    public SpawnCustomMobCommand(Main plugin) {
        this.plugin = plugin;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return true;
        }
        
        Player player = (Player) sender;
        
        // Check permission
        if (!player.hasPermission("veilcore.spawnmob")) {
            player.sendMessage("§cYou don't have permission to use this command.");
            return true;
        }
        
        // Check arguments
        if (args.length < 1) {
            player.sendMessage("§cUsage: /spawnmob <type> [animation]");
            return true;
        }
        
        String mobType = args[0].toLowerCase(Locale.ROOT);
        
        var manager = plugin.getCustomEntityManager();
        var definition = manager.getMobRegistry().getMobType(mobType);
        if (definition == null) {
            player.sendMessage("§cUnknown mob type: " + mobType);
            return true;
        }
        String clip = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "spawn";
        if (definition instanceof CaeloraMob resident) {
            var clips = resident.clips();
            if (args.length > 2 || (!clips.isEmpty() && !clips.contains(clip))) {
                player.sendMessage("§cUsage: /spawnmob " + mobType + " [" + String.join("|", clips.stream().sorted().toList()) + "]");
                return true;
            }
        }
        var entity = definition instanceof CaeloraMob resident
                ? resident.spawn(player.getLocation(), clip)
                : manager.spawnCustomMobByType(mobType, player.getLocation());
        if (entity == null) {
            player.sendMessage("§cCould not spawn " + mobType + ". Check that VeilCoreModels has loaded "
                    + definition.getModelId() + " and check the server log.");
        } else if (definition instanceof CaeloraMob) {
            player.sendMessage("§aSpawned " + definition.getCustomName() + " §7(" + clip + ").");
            if (!clip.equals("death")) player.sendMessage("§7Right-click to interact. Sneak + right-click for the signature gesture.");
        } else {
            player.sendMessage("§aSpawned a " + mobType + ".");
        }
        
        return true;
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        var registry = plugin.getCustomEntityManager().getMobRegistry();
        if (args.length == 2 && registry.getMobType(args[0]) instanceof CaeloraMob resident) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            return resident.clips().stream().filter(clip -> clip.startsWith(prefix)).sorted().toList();
        }
        if (args.length == 1) {
            // Get all registered mob types from the registry
            var mobTypes = registry.getMobTypes();
            
            // Return matching mob types
            String prefix = args[0].toLowerCase(Locale.ROOT);
            if (prefix.startsWith("cae")) {
                return mobTypes.values().stream().filter(CaeloraMob.class::isInstance)
                        .map(mob -> mob.getModelId()).filter(id -> id.startsWith(prefix)).sorted().toList();
            }
            return mobTypes.keySet().stream()
                    .filter(type -> type.startsWith(prefix))
                    .sorted()
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}
