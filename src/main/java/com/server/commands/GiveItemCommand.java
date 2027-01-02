package com.server.commands;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import com.server.items.CustomItems;
import com.server.items.ItemManager;

public class GiveItemCommand implements CommandExecutor, TabCompleter {
    private final Map<String, Supplier<ItemStack>> itemCreators = new HashMap<>();
    
    public GiveItemCommand() {
        // Register all custom items here
        itemCreators.put("witchhat", CustomItems::createWitchHat);
        itemCreators.put("apprenticeedge", CustomItems::createApprenticeEdge);
        itemCreators.put("emberwood", CustomItems::createEmberwoodStaff);
        itemCreators.put("arcloom", CustomItems::createArcloom);
        itemCreators.put("crownofmagnus", CustomItems::createCrownOfMagnus);
        itemCreators.put("siphonfang", CustomItems::createSiphonFang);
        itemCreators.put("fleshrake", CustomItems::createFleshrake);
        itemCreators.put("shatteredshell", CustomItems::createShatteredShellPickaxe);
         itemCreators.put("rustypickaxe", CustomItems::createRustyCrumbledPickaxe);
        itemCreators.put("rustycrumbled", CustomItems::createRustyCrumbledPickaxe);
        itemCreators.put("rootpickaxe", CustomItems::createRootCrackedPickaxe);
        itemCreators.put("rootcracked", CustomItems::createRootCrackedPickaxe);
        itemCreators.put("copperheadpickaxe", CustomItems::createCopperheadPickaxe);
        itemCreators.put("copperhead", CustomItems::createCopperheadPickaxe);
        itemCreators.put("forgedcopper", CustomItems::createForgedCopperPickaxe);
        itemCreators.put("forgedcopperpickaxe", CustomItems::createForgedCopperPickaxe);

        // Add Wanderer's Weave armor pieces individually
        itemCreators.put("wanderershood", CustomItems::createWanderersWeaveHood);
        itemCreators.put("wandererstunic", CustomItems::createWanderersWeaveTunic);
        itemCreators.put("wandererleggings", CustomItems::createWanderersWeaveLeggings);
        itemCreators.put("wandererboots", CustomItems::createWanderersWeaveBoots);        
        // Add full set option - special case handling in onCommand
        itemCreators.put("wandererset", () -> CustomItems.createWanderersWeaveHood());
        
        // Add fishing rods
        itemCreators.put("bamboorod", CustomItems::createBambooRod);
        itemCreators.put("bamboo", CustomItems::createBambooRod);

        // Starter weapons
        itemCreators.put("greatsword", CustomItems::createRecruitsGreatsword);
        itemCreators.put("recruitsgreatsword", CustomItems::createRecruitsGreatsword);
        itemCreators.put("dagger", CustomItems::createCutpurseDagger);
        itemCreators.put("cutpursedagger", CustomItems::createCutpurseDagger);
        itemCreators.put("woodcuttersaxe", CustomItems::createWoodcuttersAxe);
        itemCreators.put("mallet", CustomItems::createMossrockMallet);
        itemCreators.put("mossrockmallet", CustomItems::createMossrockMallet);
        itemCreators.put("scythe", CustomItems::createFarmhandsScythe);
        itemCreators.put("farmhandsscythe", CustomItems::createFarmhandsScythe);
        itemCreators.put("greenwoodbow", CustomItems::createGreenwoodBow);
        itemCreators.put("crossbow", CustomItems::createTinkersCrossbow);
        itemCreators.put("tinkerscrossbow", CustomItems::createTinkersCrossbow);
        
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length < 1) {
            sender.sendMessage("§cUsage: /giveitem <itemname> [player]");
            sender.sendMessage("§eAvailable items: §f" + String.join(", ", itemCreators.keySet()));
            return true;
        }
        
        String itemName = args[0].toLowerCase();
        
        boolean vanilla = itemName.equals("vanilla");
        if (vanilla && !sender.hasPermission("veilcore.admin")) {
            sender.sendMessage("§cYou do not have permission to give vanilla items.");
            return true;
        }
        boolean isWandererSet = itemName.equals("wandererset");
        if (!vanilla && !itemCreators.containsKey(itemName)) {
            sender.sendMessage("§cUnknown item: " + itemName);
            return true;
        }
        if (vanilla && (args.length < 2 || args.length > 4)) {
            sender.sendMessage("§cUsage: /giveitem vanilla <material> [amount] [player]");
            return true;
        }
        int playerArg = vanilla ? 3 : 1;
        Player targetPlayer = args.length > playerArg ? Bukkit.getPlayerExact(args[playerArg])
                : sender instanceof Player player ? player : null;
        if (targetPlayer == null) {
            sender.sendMessage("§cSpecify an online player.");
            return true;
        }
        if (vanilla) {
            Material type = Material.matchMaterial(args[1]);
            if (type == null || !type.isItem() || type.isAir()) {
                sender.sendMessage("§cInvalid material: " + args[1]);
                return true;
            }
            int amount;
            try {
                amount = args.length >= 3 ? Integer.parseInt(args[2]) : 1;
            } catch (NumberFormatException e) {
                amount = 0;
            }
            if (amount < 1 || amount > 64) {
                sender.sendMessage("§cAmount must be between 1 and 64.");
                return true;
            }
            ItemStack item = ItemManager.applyRarity(new ItemStack(type));
            int given = 0;
            while (given < amount && targetPlayer.getInventory().addItem(item.clone()).isEmpty()) given++;
            sender.sendMessage("§aGave " + given + "x " + type + " to " + targetPlayer.getName());
            return true;
        }

        // Handle special case for Wanderer's Set
        if (isWandererSet) {
            // Give all Wanderer's Weave armor pieces
            ItemStack hood = CustomItems.createWanderersWeaveHood();
            ItemStack tunic = CustomItems.createWanderersWeaveTunic();
            ItemStack leggings = CustomItems.createWanderersWeaveLeggings();
            ItemStack boots = CustomItems.createWanderersWeaveBoots();
            
            // Give each piece
            targetPlayer.getInventory().addItem(hood, tunic, leggings, boots);
            
            // Notify sender and receiver
            sender.sendMessage("§aGave §6§lWanderer's Weave Set §ato " + targetPlayer.getName());
            if (sender != targetPlayer) {
                targetPlayer.sendMessage("§aYou received: §6§lWanderer's Weave Set");
            }
            
            return true;
        }
        
        // Handle normal single item case
        Supplier<ItemStack> itemCreator = itemCreators.get(itemName);
        ItemStack item = itemCreator.get();
        targetPlayer.getInventory().addItem(item);
        
        String itemDisplayName = item.getItemMeta().getDisplayName();
        sender.sendMessage("§aGave " + itemDisplayName + " §ato " + targetPlayer.getName());
        if (sender != targetPlayer) {
            targetPlayer.sendMessage("§aYou received: " + itemDisplayName);
        }
        
        return true;
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            // First argument: item name
            String partialItem = args[0].toLowerCase();
            if ("vanilla".startsWith(partialItem)) completions.add("vanilla");
            completions.addAll(itemCreators.keySet().stream()
                              .filter(item -> item.startsWith(partialItem))
                              .collect(Collectors.toList()));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("vanilla")) {
            for (Material material : Material.values()) {
                if (material.isItem() && !material.isAir() && material.name().toLowerCase().startsWith(args[1].toLowerCase())) {
                    completions.add(material.name().toLowerCase());
                }
            }
        } else if (args.length == (args[0].equalsIgnoreCase("vanilla") ? 4 : 2)) {
            String partialName = args[args.length - 1].toLowerCase();
            completions.addAll(Bukkit.getOnlinePlayers().stream()
                             .map(Player::getName)
                             .filter(name -> name.toLowerCase().startsWith(partialName))
                             .collect(Collectors.toList()));
        }
        
        return completions;
    }
}
