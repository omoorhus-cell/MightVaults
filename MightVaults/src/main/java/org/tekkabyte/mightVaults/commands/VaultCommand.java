package org.tekkabyte.mightVaults.commands;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.tekkabyte.mightVaults.MightVaults;
import org.tekkabyte.mightVaults.gui.VaultGUI;

import java.util.UUID;

public class VaultCommand implements CommandExecutor {

    private final MightVaults plugin;

    public VaultCommand(MightVaults plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("This command can only be used by players!");
            return true;
        }

        if (!player.hasPermission("mightvaults.use")) {
            player.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.5f);
            return true;
        }

        int page = 1;

        if (args.length > 0) {
            try {
                page = Integer.parseInt(args[0]);
                if (page < 1 || page > plugin.getConfigManager().getMaxPages()) {
                    player.sendMessage(plugin.getConfigManager().getMessage("invalid-page"));
                    player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.5f);
                    return true;
                }
            } catch (NumberFormatException e) {
                player.sendMessage(plugin.getConfigManager().getMessage("invalid-page"));
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.5f);
                return true;
            }
        }

        if (!player.hasPermission("mightvaults.vault." + page)) {
            player.sendMessage(plugin.getConfigManager().getMessage("no-vault-permission"));
            return true;
        }

        UUID owner = player.getUniqueId();

        if (!plugin.getVaultManager().openVault(owner, page)) {
            player.sendMessage(plugin.getConfigManager().getMessage("vault-already-open relog please"));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.5f);
            return true;
        }

        try {
            VaultGUI vaultGUI = new VaultGUI(plugin, owner, page);
            player.openInventory(vaultGUI.getInventory());
            player.sendMessage(plugin.getConfigManager().getMessage("vault-opened"));
            Bukkit.getScheduler().runTaskLater(plugin, () ->
                            player.playSound(player.getLocation(), Sound.BLOCK_BARREL_OPEN, 1.0f, 1.0f),
                    1L);
        } catch (Exception e) {
            plugin.getVaultManager().closeVault(owner, page);
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.5f);
            plugin.getLogger().severe("Error opening vault for player " + player.getName() + ": " + e.getMessage());
            player.sendMessage(plugin.getConfigManager().getMessage("database-error"));
        }

        return true;
    }
}