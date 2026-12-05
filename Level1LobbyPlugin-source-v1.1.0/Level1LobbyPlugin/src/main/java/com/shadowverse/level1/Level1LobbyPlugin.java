package com.shadowverse.level1;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class Level1LobbyPlugin extends JavaPlugin implements Listener {
    // Player inventory slot 17: top row, last slot of the main inventory (not hotbar).
    private static final int LOBBY_SLOT = 17;
    private NamespacedKey lobbyKey;

    @Override
    public void onEnable() {
        lobbyKey = new NamespacedKey(this, "lobby_item");
        getConfig().addDefault("lobby-world", "world");
        getConfig().addDefault("lobby-slot", LOBBY_SLOT);
        getConfig().options().copyDefaults(true);
        saveConfig();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Level1Lobby enabled. Lobby world: " + getLobbyWorldName());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(this, () -> refreshLobbyItem(event.getPlayer()));
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTask(this, () -> refreshLobbyItem(event.getPlayer()));
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        // Do not let the special navigation item drop on death.
        event.getDrops().removeIf(this::isLobbyItem);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        // Protect the special item wherever it is, and protect its reserved slot
        // against cursor placement, number-key swaps, offhand swaps and shift-clicks.
        boolean clickedSpecial = isLobbyItem(event.getCurrentItem());
        boolean cursorSpecial = isLobbyItem(event.getCursor());
        boolean clickedReservedSlot = event.getClickedInventory() != null
                && event.getClickedInventory().equals(player.getInventory())
                && event.getSlot() == getLobbySlot();

        if (clickedSpecial || cursorSpecial || clickedReservedSlot) {
            event.setCancelled(true);
        }

        if (clickedSpecial) {
            if (getLevel(player) != 1) {
                refreshLobbyItem(player);
                return;
            }
            World lobby = Bukkit.getWorld(getLobbyWorldName());
            if (lobby == null) {
                player.sendMessage("§cLobby world '" + getLobbyWorldName() + "' is not loaded.");
                return;
            }
            player.closeInventory();
            player.teleportAsync(lobby.getSpawnLocation()).thenAccept(success ->
                    Bukkit.getScheduler().runTask(this, () -> {
                        if (success && player.isOnline()) player.sendMessage("§aTeleported to Lobby!");
                    }));
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (isLobbyItem(event.getOldCursor())) {
            event.setCancelled(true);
            return;
        }
        int slot = getLobbySlot();
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot == slot && event.getView().getInventory(0).equals(event.getWhoClicked().getInventory())) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (isLobbyItem(event.getItemDrop().getItemStack())) event.setCancelled(true);
    }

    private void refreshLobbyItem(Player player) {
        removeLobbyItems(player);
        if (getLevel(player) != 1) return;

        int slot = getLobbySlot();
        ItemStack occupying = player.getInventory().getItem(slot);
        if (occupying != null && !occupying.getType().isAir()) {
            int empty = player.getInventory().firstEmpty();
            if (empty == -1) {
                player.sendMessage("§cYour LOBBY item could not be added. Free one inventory slot and rejoin.");
                return;
            }
            player.getInventory().setItem(empty, occupying);
        }
        player.getInventory().setItem(slot, createLobbyItem());
    }

    private void removeLobbyItems(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isLobbyItem(contents[i])) player.getInventory().setItem(i, null);
        }
    }

    private ItemStack createLobbyItem() {
        ItemStack item = new ItemStack(Material.REDSTONE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§cLOBBY");
        meta.setLore(List.of("§7Click to teleport to the Lobby"));
        meta.getPersistentDataContainer().set(lobbyKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    private boolean isLobbyItem(ItemStack item) {
        return item != null && item.getType() == Material.REDSTONE && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(lobbyKey, PersistentDataType.BYTE);
    }

    private int getLevel(Player player) {
        return getConfig().getInt("levels." + player.getUniqueId(), 1);
    }

    private void setLevel(Player player, int level) {
        getConfig().set("levels." + player.getUniqueId(), level);
        saveConfig();
        refreshLobbyItem(player);
    }

    private int getLobbySlot() {
        int slot = getConfig().getInt("lobby-slot", LOBBY_SLOT);
        return (slot >= 9 && slot <= 35) ? slot : LOBBY_SLOT;
    }

    private String getLobbyWorldName() {
        return getConfig().getString("lobby-world", "world");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("level")) return false;
        if (!sender.hasPermission("level1lobby.admin")) {
            sender.sendMessage("§cYou do not have permission.");
            return true;
        }
        if (args.length != 3 || !args[0].equalsIgnoreCase("set")) {
            sender.sendMessage("§eUsage: /level set <player> <1|2|3>");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("§cPlayer is not online.");
            return true;
        }
        int level;
        try {
            level = Integer.parseInt(args[2]);
        } catch (NumberFormatException ex) {
            sender.sendMessage("§cLevel must be 1, 2 or 3.");
            return true;
        }
        if (level < 1 || level > 3) {
            sender.sendMessage("§cLevel must be 1, 2 or 3.");
            return true;
        }
        setLevel(target, level);
        sender.sendMessage("§a" + target.getName() + " is now Level " + level + ".");
        target.sendMessage("§eYour level is now " + level + ".");
        return true;
    }
}
