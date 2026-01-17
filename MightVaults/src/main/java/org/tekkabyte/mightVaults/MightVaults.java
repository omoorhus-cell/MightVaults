package org.tekkabyte.mightVaults;

import org.bukkit.Bukkit;
import org.bukkit.permissions.Permission;
import org.bukkit.plugin.java.JavaPlugin;
import org.tekkabyte.mightVaults.commands.VaultAdminCommand;
import org.tekkabyte.mightVaults.commands.VaultAdminOpenCommand;
import org.tekkabyte.mightVaults.commands.VaultCommand;
import org.tekkabyte.mightVaults.database.DatabaseManager;
import org.tekkabyte.mightVaults.listeners.VaultListener;
import org.tekkabyte.mightVaults.managers.ConfigManager;
import org.tekkabyte.mightVaults.managers.VaultManager;

public class MightVaults extends JavaPlugin {

    private static MightVaults instance;
    private DatabaseManager databaseManager;
    private VaultManager vaultManager;
    private ConfigManager configManager;

    @Override
    public void onEnable() {
        instance = this;

        int maxPages = getConfig().getInt("max-pages", 10);
        for (int i = 1; i <= maxPages; i++) {
            String permName = "mightvaults.vault." + i;
            if (Bukkit.getPluginManager().getPermission(permName) == null) {
                Permission perm = new Permission(permName);

                if (i == 1) {
                    perm.setDefault(Permission.DEFAULT_PERMISSION);
                }

                Bukkit.getPluginManager().addPermission(perm);
            }
        }

        configManager = new ConfigManager(this);
        configManager.loadConfig();

        databaseManager = new DatabaseManager(this);
        if (!databaseManager.initialize()) {
            getLogger().severe("Failed to initialize database! Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        vaultManager = new VaultManager(this);

        registerCommands();

        registerListeners();

        getLogger().info("MightVaults plugin enabled successfully!");
    }

    @Override
    public void onDisable() {
        if (vaultManager != null) {
            vaultManager.saveAllVaults();
        }

        if (databaseManager != null) {
            databaseManager.shutdown();
        }

        getLogger().info("MightVaults plugin disabled successfully!");
    }

    private void registerCommands() {
        getCommand("vault").setExecutor(new VaultCommand(this));
        getCommand("vaultadmin").setExecutor(new VaultAdminCommand(this));
        getCommand("openvault").setExecutor(new VaultAdminOpenCommand(this));
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new VaultListener(this), this);
    }

    public void reload() {
        configManager.loadConfig();
        getLogger().info("Configuration reloaded!");
    }

    public static MightVaults getInstance() {
        return instance;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public VaultManager getVaultManager() {
        return vaultManager;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }
}