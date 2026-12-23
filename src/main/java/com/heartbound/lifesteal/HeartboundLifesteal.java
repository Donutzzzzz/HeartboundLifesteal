package com.heartbound.lifesteal;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.UUID;

public final class HeartboundLifesteal extends JavaPlugin implements Listener {
    private static final int STARTING_HEARTS = 10;
    private static final int MAX_HEARTS = 20;
    private static final int REVIVE_HEARTS = 10;
    private NamespacedKey beaconKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        beaconKey = new NamespacedKey(this, "revive_beacon");
        Bukkit.getPluginManager().registerEvents(this, this);
        registerBeaconRecipe();
        getLogger().info("Heartbound Lifesteal enabled.");
    }

    private void registerBeaconRecipe() {
        ItemStack result = createBeacon();
        NamespacedKey recipeKey = new NamespacedKey(this, "revive_beacon_recipe");
        Bukkit.removeRecipe(recipeKey);
        ShapedRecipe recipe = new ShapedRecipe(recipeKey, result);
        recipe.shape("DSD", "GTG", "DSD");
        recipe.setIngredient('D', Material.DIAMOND_BLOCK);
        recipe.setIngredient('S', Material.NETHERITE_SCRAP);
        recipe.setIngredient('G', Material.GOLD_BLOCK);
        recipe.setIngredient('T', Material.TOTEM_OF_UNDYING);
        Bukkit.addRecipe(recipe);
    }

    private ItemStack createBeacon() {
        ItemStack item = new ItemStack(Material.BEACON);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§d§lRevive Beacon");
        meta.setLore(java.util.List.of("§7Use with §f/revive <player>", "§7to restore an eliminated player", "§7to 10 hearts."));
        meta.getPersistentDataContainer().set(beaconKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isBeacon(ItemStack item) {
        if (item == null || item.getType() != Material.BEACON || !item.hasItemMeta()) return false;
        Byte marker = item.getItemMeta().getPersistentDataContainer().get(beaconKey, PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }

    private String path(UUID uuid) { return "players." + uuid; }

    private int hearts(UUID uuid) {
        return getConfig().getInt(path(uuid) + ".hearts", STARTING_HEARTS);
    }

    private boolean eliminated(UUID uuid) {
        return getConfig().getBoolean(path(uuid) + ".eliminated", false);
    }

    private void setHearts(UUID uuid, int amount) {
        getConfig().set(path(uuid) + ".hearts", Math.max(0, Math.min(MAX_HEARTS, amount)));
        saveConfig();
    }

    private void setEliminated(UUID uuid, boolean value) {
        getConfig().set(path(uuid) + ".eliminated", value);
        saveConfig();
    }

    private void applyMaxHealth(Player player, boolean fill) {
        AttributeInstance attribute = player.getAttribute(Attribute.MAX_HEALTH);
        if (attribute == null) return;
        double max = Math.max(2.0, hearts(player.getUniqueId()) * 2.0);
        attribute.setBaseValue(max);
        if (fill) player.setHealth(max);
        else if (player.getHealth() > max) player.setHealth(max);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!getConfig().contains(path(player.getUniqueId()) + ".hearts")) {
            setHearts(player.getUniqueId(), STARTING_HEARTS);
            setEliminated(player.getUniqueId(), false);
        }
        applyMaxHealth(player, false);
        if (eliminated(player.getUniqueId())) {
            player.setGameMode(GameMode.ADVENTURE);
            player.setAllowFlight(false);
            player.setFlying(false);
            player.sendMessage("§cYou are eliminated. Another player can revive you with a Revive Beacon.");
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        UUID victimId = victim.getUniqueId();
        if (eliminated(victimId)) return;

        setHearts(victimId, hearts(victimId) - 1);
        Player killer = victim.getKiller();
        if (killer != null && !killer.getUniqueId().equals(victimId) && !eliminated(killer.getUniqueId())) {
            setHearts(killer.getUniqueId(), hearts(killer.getUniqueId()) + 1);
            applyMaxHealth(killer, false);
            double max = killer.getAttribute(Attribute.MAX_HEALTH).getBaseValue();
            killer.setHealth(Math.min(max, killer.getHealth() + 2.0));
            killer.sendMessage("§a+1 heart! §7You now have §f" + hearts(killer.getUniqueId()) + "§7 hearts.");
        }

        if (hearts(victimId) <= 0) {
            setEliminated(victimId, true);
            victim.sendMessage("§cYou have run out of hearts and are eliminated! A Revive Beacon can bring you back.");
        } else {
            victim.sendMessage("§c-1 heart. §7You now have §f" + hearts(victimId) + "§7 hearts.");
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        new BukkitRunnable() {
            @Override public void run() {
                if (!player.isOnline()) return;
                applyMaxHealth(player, true);
                if (eliminated(player.getUniqueId())) {
                    player.setGameMode(GameMode.ADVENTURE);
                    player.setAllowFlight(false);
                    player.setFlying(false);
                }
            }
        }.runTaskLater(this, 1L);
    }

    @EventHandler public void protectFromDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && eliminated(player.getUniqueId())) event.setCancelled(true);
    }

    @EventHandler public void protectCombat(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player attacker && eliminated(attacker.getUniqueId())) event.setCancelled(true);
        if (event.getEntity() instanceof Player target && eliminated(target.getUniqueId())) event.setCancelled(true);
    }

    @EventHandler public void protectBreak(BlockBreakEvent event) {
        if (eliminated(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler public void protectPlace(BlockPlaceEvent event) {
        if (eliminated(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler public void protectInteract(PlayerInteractEvent event) {
        if (eliminated(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler public void protectDrop(PlayerDropItemEvent event) {
        if (eliminated(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler public void protectPickup(PlayerPickupItemEvent event) {
        if (eliminated(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler public void protectInventory(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && eliminated(player.getUniqueId())) event.setCancelled(true);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("revive")) return false;
        if (!(sender instanceof Player reviver)) {
            sender.sendMessage("Only players can use a Revive Beacon.");
            return true;
        }
        if (eliminated(reviver.getUniqueId())) {
            reviver.sendMessage("§cEliminated players cannot use Revive Beacons.");
            return true;
        }
        if (args.length != 1) {
            reviver.sendMessage("§eUsage: /revive <player>");
            return true;
        }
        ItemStack hand = reviver.getInventory().getItemInMainHand();
        if (!isBeacon(hand)) {
            reviver.sendMessage("§cYou must hold a crafted Revive Beacon in your main hand.");
            return true;
        }

        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        UUID targetId = target.getUniqueId();
        if (target.getName() == null || !getConfig().contains(path(targetId) + ".hearts")) {
            reviver.sendMessage("§cThat player has not joined this server before.");
            return true;
        }
        if (!eliminated(targetId)) {
            reviver.sendMessage("§cThat player is not eliminated.");
            return true;
        }

        setHearts(targetId, REVIVE_HEARTS);
        setEliminated(targetId, false);
        hand.setAmount(hand.getAmount() - 1);
        Player onlineTarget = Bukkit.getPlayer(targetId);
        if (onlineTarget != null) {
            onlineTarget.setGameMode(GameMode.SURVIVAL);
            onlineTarget.setAllowFlight(false);
            onlineTarget.setFlying(false);
            applyMaxHealth(onlineTarget, true);
            onlineTarget.sendMessage("§dYou have been revived with 10 hearts!");
        }
        reviver.sendMessage("§aRevived " + (target.getName() == null ? args[0] : target.getName()) + " with 10 hearts!");
        return true;
    }
}
