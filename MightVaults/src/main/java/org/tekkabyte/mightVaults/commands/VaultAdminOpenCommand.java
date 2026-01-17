package org.tekkabyte.mightVaults.commands;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.tekkabyte.mightVaults.MightVaults;
import org.tekkabyte.mightVaults.gui.VaultGUI;

import java.util.UUID;

public class VaultAdminOpenCommand implements CommandExecutor {

    private final MightVaults plugin;

    public VaultAdminOpenCommand(MightVaults plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!sender.hasPermission("mightvaults.admin")) {
            sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage("§cUsage: /openvault <player> [page]");
            return true;
        }

        if (!(sender instanceof Player adminViewer)) {
            sender.sendMessage("§cOnly players can open vault GUIs.");
            return true;
        }

        String targetName = args[0];
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(targetName);

        if (!offlinePlayer.hasPlayedBefore() && !offlinePlayer.isOnline()) {
            sender.sendMessage(plugin.getConfigManager().getMessage("player-not-found"));
            return true;
        }

        int page = 1;

        if (args.length > 1) {
            try {
                page = Integer.parseInt(args[1]);
                if (page < 1 || page > plugin.getConfigManager().getMaxPages()) {
                    sender.sendMessage(plugin.getConfigManager().getMessage("invalid-page"));
                    return true;
                }
            } catch (NumberFormatException e) {
                sender.sendMessage(plugin.getConfigManager().getMessage("invalid-page"));
                return true;
            }
        }

        UUID owner = offlinePlayer.getUniqueId();
        if (!plugin.getVaultManager().openVault(owner, page)) {
            sender.sendMessage(plugin.getConfigManager().getMessage("vault-already-open"));
            return true;
        }

        try {
            VaultGUI vaultGUI = new VaultGUI(plugin, owner, page);
            adminViewer.openInventory(vaultGUI.getInventory());
            Bukkit.getScheduler().runTaskLater(plugin, () ->
                            adminViewer.playSound(adminViewer.getLocation(), Sound.BLOCK_BARREL_OPEN, 1.0f, 1.0f),
                    1L);
            adminViewer.sendMessage(plugin.getConfigManager().getFormattedMessage(
                    "vault-opened-other",
                    "player", offlinePlayer.getName()
            ));
        } catch (Exception e) {
            plugin.getVaultManager().closeVault(owner, page);

            plugin.getLogger().severe("Error opening vault for player " + targetName + ": " + e.getMessage());
            sender.sendMessage(plugin.getConfigManager().getMessage("database-error"));
        }

        return true;
    }
}