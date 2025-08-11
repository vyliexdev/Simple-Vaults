package org.vyliex.dev.simpleVaults;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public class SimpleVaults extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getCommand("pv").setExecutor(this);
        getCommand("pvbak").setExecutor(this);
        getLogger().info("Simple-Vaults enabled!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (label.equalsIgnoreCase("pv")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("This command can only be used by players.");
                return true;
            }

            if (args.length != 1) {
                player.sendMessage(ChatColor.RED + "Usage: /pv <1-" + getMaxVaults() + ">");
                return true;
            }

            int id;
            try {
                id = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "Invalid number.");
                return true;
            }

            if (id < 1 || id > getMaxVaults()) {
                player.sendMessage(ChatColor.RED + "Vault number must be between 1 and " + getMaxVaults() + ".");
                return true;
            }

            openVault(player.getUniqueId(), id, player, true);
            return true;
        }

        if (label.equalsIgnoreCase("pvbak")) {
            if (!(sender instanceof Player admin)) {
                sender.sendMessage("This command can only be used by players.");
                return true;
            }

            if (!admin.hasPermission("simplevault.admin")) {
                admin.sendMessage(ChatColor.RED + "You don't have permission to use this command.");
                return true;
            }

            if (args.length != 2) {
                admin.sendMessage(ChatColor.RED + "Usage: /pvbak <player> <number>");
                return true;
            }

            OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
            if (!target.hasPlayedBefore()) {
                admin.sendMessage(ChatColor.RED + "Player not found.");
                return true;
            }

            int id;
            try {
                id = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                admin.sendMessage(ChatColor.RED + "Invalid number.");
                return true;
            }

            if (id < 1 || id > getMaxVaults()) {
                admin.sendMessage(ChatColor.RED + "Vault number must be between 1 and " + getMaxVaults() + ".");
                return true;
            }

            openVault(target.getUniqueId(), id, admin, false);
            return true;
        }

        return false;
    }

    private void openVault(UUID ownerUUID, int id, Player viewer, boolean isSelf) {
        String title = ChatColor.GOLD + "Vault #" + id;
        if (!isSelf) {
            title += " (Viewing)";
        }
        if (title.length() > 32) {
            title = title.substring(0, 32);
        }

        Inventory vault = Bukkit.createInventory(null, 54, title);
        File file = getVaultFile(ownerUUID, id);

        if (file.exists()) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            for (int i = 0; i < 54; i++) {
                if (config.contains("slot." + i)) {
                    ItemStack item = config.getItemStack("slot." + i);
                    vault.setItem(i, item);
                }
            }
        }

        viewer.openInventory(vault);

        Bukkit.getScheduler().runTaskTimer(this, task -> {
            if (viewer.getOpenInventory().getTopInventory() != vault) {
                saveVault(ownerUUID, id, vault);
                task.cancel();
            }
        }, 0L, 10L);
    }

    private void saveVault(UUID ownerUUID, int id, Inventory vault) {
        File file = getVaultFile(ownerUUID, id);
        YamlConfiguration config = new YamlConfiguration();

        boolean hasItems = false;
        for (int i = 0; i < 54; i++) {
            ItemStack item = vault.getItem(i);
            if (item != null && item.getType() != Material.AIR) {
                config.set("slot." + i, item);
                hasItems = true;
            }
        }

        if (hasItems) {
            try {
                config.save(file);
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else {
            if (file.exists()) {
                file.delete();
            }
        }
    }

    private File getVaultFile(UUID uuid, int id) {
        File dir = new File(getDataFolder(), "vaults");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return new File(dir, uuid + "-" + id + ".yml");
    }

    private int getMaxVaults() {
        return getConfig().getInt("max-vaults", 3);
    }
}