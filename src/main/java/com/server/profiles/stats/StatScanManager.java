package com.server.profiles.stats;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import com.server.Main;
import com.server.debug.DebugManager.DebugSystem;
import com.server.enchantments.abilities.utility.ArcNexus;
import com.server.enchantments.abilities.utility.Veilborn;
import com.server.enchantments.elements.CategorizedAffinity;
import com.server.items.ItemStatData;
import com.server.items.VanillaEquipment;
import com.server.profiles.PlayerProfile;
import com.server.profiles.ProfileManager;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;

/** All equipment reads and writes happen on the server thread, after inventory transactions. */
public final class StatScanManager implements Listener {
    private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HAND, EquipmentSlot.OFF_HAND,
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    private static final Set<io.papermc.paper.datacomponent.DataComponentType> IGNORED =
            Set.of(DataComponentTypes.DAMAGE, DataComponentTypes.REPAIR_COST);

    private record PendingAttack(UUID target, int tick, float charge) {}

    private static final class Session {
        final Player player;
        final PlayerProfile profile;
        final Map<EquipmentSlot, ItemStack> snapshot = new EnumMap<>(EquipmentSlot.class);
        boolean queued;
        boolean inventoryDirty;
        boolean scanning;
        PendingAttack pendingAttack;

        Session(Player player, PlayerProfile profile) {
            this.player = player;
            this.profile = profile;
        }
    }

    private final Main plugin;
    private final Map<UUID, Session> sessions = new HashMap<>();
    private final Map<EntityDamageByEntityEvent, Float> attackCharges = new WeakHashMap<>();

    public StatScanManager(Main plugin) {
        this.plugin = plugin;
        // Deterministic safety net for changes made outside normal inventory events.
        plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            for (Session session : List.copyOf(sessions.values())) {
                if (session.player.isOnline()) refresh(session, false, true);
            }
        }, 20L, 20L);
    }

    public void startScanning(Player player) {
        stopScanning(player);
        var profile = ProfileManager.getInstance().getActivePlayerProfile(player.getUniqueId());
        if (profile == null) return;
        // Bukkit's walk-speed setting is twice the movement attribute. Repair a saved zero on
        // profile activation only, leaving temporary slows and stuns during play untouched.
        if (player.getWalkSpeed() == 0) player.setWalkSpeed((float) (2 * PlayerStats.BASE_MOVEMENT_SPEED));
        Session session = new Session(player, profile);
        sessions.put(player.getUniqueId(), session);
        refresh(session, true, true);
    }

    public void stopScanning(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session != null && session.player != player) return;
        sessions.remove(player.getUniqueId());
        ArcNexus.clear(player);
        Veilborn.clear(player);
        PlayerAttributes.clear(player);
    }

    public void scanAndUpdatePlayerStats(Player player) {
        Session session = current(player);
        if (session != null) refresh(session, true, false);
    }

    public void ensureCurrent(Player player) {
        Session session = current(player);
        if (session != null) refresh(session, false, false);
    }

    private Session current(Player player) {
        Session session = sessions.get(player.getUniqueId());
        return session != null && session.player == player
                && session.profile == ProfileManager.getInstance().getActivePlayerProfile(player.getUniqueId())
                ? session : null;
    }

    public void restoreHealth(Player player, double saved) {
        Session session = current(player);
        if (session == null || player.isDead() || !Double.isFinite(saved) || saved <= 0) return;
        player.setHealth(Math.min(saved, player.getAttribute(Attribute.MAX_HEALTH).getValue()));
        session.profile.getStats().setCurrentHealth(player.getHealth());
    }

    // A queued callback is bound to one player object and profile, even across a same-tick reconnect.
    private void queue(Player player, boolean inventory) {
        Session session = current(player);
        if (session == null || session.scanning) return;
        session.inventoryDirty |= inventory;
        if (session.queued) return;
        session.queued = true;
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            session.queued = false;
            if (current(player) != session || !player.isOnline()) return;
            boolean dirty = session.inventoryDirty;
            session.inventoryDirty = false;
            refresh(session, false, dirty);
        });
    }

    @EventHandler
    public void inventoryChanged(PlayerInventorySlotChangeEvent event) {
        queue(event.getPlayer(), VanillaEquipment.needsUpdate(event.getNewItemStack()));
    }

    @EventHandler
    public void equipmentChanged(EntityEquipmentChangedEvent event) {
        if (event.getEntity() instanceof Player player) queue(player, false);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void held(PlayerItemHeldEvent event) {
        queue(event.getPlayer(), false);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void attack(PrePlayerAttackEntityEvent event) {
        if (!event.willAttack()) return;
        Player player = event.getPlayer();
        Session session = current(player);
        if (session == null) return;

        // A held-slot change can arrive in the same tick. Refresh before Paper uses the attack speed.
        refresh(session, false, false);
        // Paper resets the attack cooldown before it fires the damage event.
        session.pendingAttack = new PendingAttack(event.getAttacked().getUniqueId(), Bukkit.getCurrentTick(),
                player.getAttackCooldown());
    }

    // Packets may change equipment before a damage event and before the next server tick.
    @EventHandler(priority = EventPriority.LOWEST)
    public void damage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player target) ensureCurrent(target);
        if (event instanceof EntityDamageByEntityEvent hit && hit.getDamager() instanceof Player attacker) {
            Session session = current(attacker);
            if (session == null) return;
            refresh(session, false, false);

            PendingAttack pending = session.pendingAttack;
            if (pending != null && event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                    && pending.tick() == Bukkit.getCurrentTick() && pending.target().equals(event.getEntity().getUniqueId())) {
                session.pendingAttack = null;
                attackCharges.put(hit, pending.charge());
            }
        }
    }

    public float getAttackCharge(EntityDamageByEntityEvent event, Player player) {
        Float charge = attackCharges.get(event);
        return charge != null ? charge : player.getAttackCooldown();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void shoot(EntityShootBowEvent event) {
        if (event.getEntity() instanceof Player player) ensureCurrent(player);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void interact(PlayerInteractEvent event) {
        ensureCurrent(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void fish(PlayerFishEvent event) {
        ensureCurrent(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void mine(BlockBreakEvent event) {
        ensureCurrent(event.getPlayer());
    }

    private void refresh(Session session, boolean force, boolean inventory) {
        Player player = session.player;
        if (session.scanning || player.isDead() || current(player) != session) return;
        session.scanning = true;
        try {
            var inv = player.getInventory();
            if (inventory) {
                ItemStack[] storage = inv.getStorageContents();
                for (int i = 0; i < storage.length; i++) {
                    ItemStack item = storage[i];
                    if (item == null || !VanillaEquipment.needsUpdate(item)) continue;
                    ItemStack updated = VanillaEquipment.enhance(item);
                    if (updated != item) inv.setItem(i, updated);
                }
            }
            boolean changed = force;
            for (EquipmentSlot slot : SLOTS) {
                ItemStack item = inv.getItem(slot);
                if (item == null) item = ItemStack.empty();
                ItemStack previous = session.snapshot.get(slot);
                if (previous != null && previous.matchesWithoutData(item, IGNORED, true)) continue;
                ItemStack updated = VanillaEquipment.enhance(item);
                if (updated != item) inv.setItem(slot, updated);
                session.snapshot.put(slot, updated.clone());
                changed = true;
            }
            PlayerStats stats = session.profile.getStats();
            if (changed) {
                var bonuses = new ItemStatData.Stats();
                var affinity = new ElementalAffinity();
                var categorized = new CategorizedAffinity();
                for (var entry : session.snapshot.entrySet()) {
                    ItemStack item = entry.getValue();
                    if (item.getType().isAir() || !VanillaEquipment.fits(item.getType(), entry.getKey())) continue;
                    // Only one shield can be actively used at a time.
                    if (entry.getKey() == EquipmentSlot.OFF_HAND && item.getType() == Material.SHIELD
                            && session.snapshot.get(EquipmentSlot.HAND).getType() == Material.SHIELD) continue;
                    bonuses.add(ItemStatData.getStats(item));
                    if (item.hasItemMeta()) scanAffinityFromItem(item, affinity, categorized);
                }
                stats.applyEquipment(bonuses);
                stats.setElementalAffinity(affinity);
                stats.setCategorizedAffinity(categorized);
            }
            if (changed || inventory) stats.applyToPlayer(player);
        } catch (RuntimeException ex) {
            session.snapshot.clear();
            var stats = session.profile.getStats();
            stats.applyEquipment(new ItemStatData.Stats());
            stats.getElementalAffinity().resetAllAffinity();
            stats.getCategorizedAffinity().reset();
            stats.applyToPlayer(player);
            plugin.getLogger().log(Level.WARNING, "Could not update equipment for " + player.getName(), ex);
        } finally {
            session.scanning = false;
        }
    }

    private void scanAffinityFromItem(ItemStack item, ElementalAffinity affinity, 
                                     CategorizedAffinity categorizedAffinity) {
        if (item == null || item.getType() == org.bukkit.Material.AIR) {
            return;
        }
        
        // Get enchantments from item
        List<com.server.enchantments.data.EnchantmentData> enchantments = 
            com.server.enchantments.data.EnchantmentData.getEnchantmentsFromItem(item);
        
        // Add affinity value from each enchantment
        for (com.server.enchantments.data.EnchantmentData enchantData : enchantments) {
            int affinityValue = enchantData.getAffinityValue();
            
            // Get the enchantment class from registry
            com.server.enchantments.data.CustomEnchantment enchant = 
                com.server.enchantments.EnchantmentRegistry.getInstance().getEnchantment(enchantData.getEnchantmentId());
            
            if (enchant == null) continue; // Skip if enchantment class not found
            
            // NEW SYSTEM: Get categorized affinity contributions with quality and level scaling
            int baseOffensive = enchant.getOffensiveAffinityContribution();
            int baseDefensive = enchant.getDefensiveAffinityContribution();
            int baseUtility = enchant.getUtilityAffinityContribution();
            
            // Apply quality and level multipliers to affinity contributions
            double qualityMultiplier = enchantData.getQuality().getEffectivenessMultiplier();
            double levelMultiplier = enchantData.getLevel().getPowerMultiplier();
            double combinedMultiplier = qualityMultiplier * levelMultiplier;
            
            int offensiveContribution = (int) Math.round(baseOffensive * combinedMultiplier);
            int defensiveContribution = (int) Math.round(baseDefensive * combinedMultiplier);
            int utilityContribution = (int) Math.round(baseUtility * combinedMultiplier);
            
            if (enchantData.isHybrid()) {
                // For hybrid enchantments, split affinity between both elements
                com.server.enchantments.elements.HybridElement hybrid = enchantData.getHybridElement();
                com.server.enchantments.elements.ElementType element1 = hybrid.getElement1();
                com.server.enchantments.elements.ElementType element2 = hybrid.getElement2();
                
                // Legacy system: Split 60/40 between element1 and element2
                double element1Affinity = affinityValue * 0.6;
                double element2Affinity = affinityValue * 0.4;
                
                affinity.addAffinity(element1, element1Affinity);
                affinity.addAffinity(element2, element2Affinity);
                
                // NEW SYSTEM: Add categorized affinity (split 60/40 for hybrids)
                if (offensiveContribution > 0) {
                    categorizedAffinity.addOffensive(element1, (int)(offensiveContribution * 0.6));
                    categorizedAffinity.addOffensive(element2, (int)(offensiveContribution * 0.4));
                }
                if (defensiveContribution > 0) {
                    categorizedAffinity.addDefensive(element1, (int)(defensiveContribution * 0.6));
                    categorizedAffinity.addDefensive(element2, (int)(defensiveContribution * 0.4));
                }
                if (utilityContribution > 0) {
                    categorizedAffinity.addUtility(element1, (int)(utilityContribution * 0.6));
                    categorizedAffinity.addUtility(element2, (int)(utilityContribution * 0.4));
                }
                
                if (plugin.isDebugEnabled(DebugSystem.ENCHANTING)) {
                    plugin.debugLog(DebugSystem.ENCHANTING,
                        "Added hybrid affinity: " + hybrid.name() + " -> " + 
                        element1.name() + ": " + element1Affinity + ", " + 
                        element2.name() + ": " + element2Affinity + " | " +
                        enchantData.getQuality().getDisplayName() + " §7x" + 
                        enchantData.getLevel().getDisplayName() + " §7= " + 
                        String.format("%.2fx", combinedMultiplier));
                }
            } else {
                // Regular single-element enchantment
                com.server.enchantments.elements.ElementType element = enchantData.getElement();
                
                // Legacy system
                affinity.addAffinity(element, affinityValue);
                
                // NEW SYSTEM: Add categorized affinity
                if (offensiveContribution > 0) {
                    categorizedAffinity.addOffensive(element, offensiveContribution);
                }
                if (defensiveContribution > 0) {
                    categorizedAffinity.addDefensive(element, defensiveContribution);
                }
                if (utilityContribution > 0) {
                    categorizedAffinity.addUtility(element, utilityContribution);
                }
                
                if (plugin.isDebugEnabled(DebugSystem.ENCHANTING)) {
                    plugin.debugLog(DebugSystem.ENCHANTING,
                        "Added affinity: " + element.name() + ": " + affinityValue + 
                        " (OFF: " + offensiveContribution + ", DEF: " + defensiveContribution + 
                        ", UTIL: " + utilityContribution + ") | " +
                        enchantData.getQuality().getDisplayName() + " §7x" + 
                        enchantData.getLevel().getDisplayName() + " §7= " + 
                        String.format("%.2fx", combinedMultiplier));
                }
            }
        }
    }
}
