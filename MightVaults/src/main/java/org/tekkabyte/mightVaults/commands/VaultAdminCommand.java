package org.tekkabyte.mightVaults.commands;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.tekkabyte.mightVaults.MightVaults;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class VaultAdminCommand implements CommandExecutor, TabCompleter {

    private final MightVaults plugin;

    public VaultAdminCommand(MightVaults plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("mightvaults.admin")) {
            sender.sendMessage(plugin.getConfigManager().getMessage("no-permission"));
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "reload":
                handleReload(sender);
                break;

            case "info":
                if (args.length < 2) {
                    sender.sendMessage("§cUsage: /vaultadmin info <player>");
                    return true;
                }
                handleInfo(sender, args[1]);
                break;

            case "clear":
                if (args.length < 3) {
                    sender.sendMessage("§cUsage: /vaultadmin clear <player> <page|all>");
                    return true;
                }
                handleClear(sender, args[1], args[2]);
                break;

            default:
                sendHelp(sender);
                break;
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§9=== MightVaults Admin Commands ===");
        sender.sendMessage("§b/vaultadmin reload §7- Reload configuration");
        sender.sendMessage("§b/vaultadmin info <player> §7- Show player vault information");
        sender.sendMessage("§b/vaultadmin clear <player> <page|all> §7- Clear a specific vault page (or all)");
        sender.sendMessage("§b/openvault <player> <vault> §7- Opens player vaults");
    }

    private void handleReload(CommandSender sender) {
        try {
            plugin.reload();
            sender.sendMessage(plugin.getConfigManager().getMessage("config-reloaded"));
        } catch (Exception e) {
            sender.sendMessage("§cError reloading configuration: " + e.getMessage());
        }
    }

    private void handleInfo(CommandSender sender, String playerName) {
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(playerName);

        if (!offlinePlayer.hasPlayedBefore() && !offlinePlayer.isOnline()) {
            sender.sendMessage(plugin.getConfigManager().getMessage("player-not-found"));
            return;
        }

        UUID playerUuid = offlinePlayer.getUniqueId();

        try {
            int vaultSize = 54;
            int itemCount = plugin.getVaultManager().getPlayerItemCount(playerUuid);

            sender.sendMessage(plugin.getConfigManager().getFormattedMessage("vault-info",
                    "player", offlinePlayer.getName(),
                    "size", String.valueOf(vaultSize),
                    "items", String.valueOf(itemCount)
            ));
        } catch (Exception e) {
            sender.sendMessage("§cError retrieving vault information: " + e.getMessage());
        }
    }

    private void handleClear(CommandSender sender, String playerName, String pageArg) {
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(playerName);

        if (!offlinePlayer.hasPlayedBefore() && !offlinePlayer.isOnline()) {
            sender.sendMessage(plugin.getConfigManager().getMessage("player-not-found"));
            return;
        }

        UUID playerUuid = offlinePlayer.getUniqueId();

        try {
            if (pageArg.equalsIgnoreCase("all")) {
                plugin.getVaultManager().clearPlayerVaults(playerUuid);
                sender.sendMessage(plugin.getConfigManager().getFormattedMessage("vault-cleared",
                        "player", offlinePlayer.getName()
                ));
                return;
            }

            int page;
            try {
                page = Integer.parseInt(pageArg);
            } catch (NumberFormatException e) {
                sender.sendMessage("§cUsage: /vaultadmin clear <player> <page|all>");
                sender.sendMessage("§cExample: /vaultadmin clear " + offlinePlayer.getName() + " 1");
                return;
            }

            if (page < 1) {
                sender.sendMessage("§cVault page must be 1 or higher.");
                return;
            }

            boolean existed = plugin.getVaultManager().clearPlayerVaultPage(playerUuid, page);

            if (existed) {
                sender.sendMessage("§aCleared vault page §e" + page + "§a for §e" + offlinePlayer.getName() + "§a.");
            } else {
                sender.sendMessage("§eNo saved data existed for §e" + offlinePlayer.getName() + "§e vault page " + page + ".");
            }

        } catch (Exception e) {
            sender.sendMessage("§cError clearing vault: " + e.getMessage());
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("mightvaults.admin")) {
            return new ArrayList<>();
        }

        if (args.length == 1) {
            return Arrays.asList("reload", "info", "clear");
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("clear"))) {
            List<String> playerNames = new ArrayList<>();
            Bukkit.getOnlinePlayers().forEach(player -> playerNames.add(player.getName()));
            return playerNames;
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("clear")) {
            List<String> out = new ArrayList<>();
            out.add("all");
            for (int i = 1; i <= 10; i++) out.add(String.valueOf(i));
            return out;
        }

        return new ArrayList<>();
    }
}