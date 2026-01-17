package org.tekkabyte.mightVaults.managers;

import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.tekkabyte.mightVaults.MightVaults;

public class ConfigManager {

    private final MightVaults plugin;
    private FileConfiguration config;

    public ConfigManager(MightVaults plugin) {
        this.plugin = plugin;
    }

    public void loadConfig() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        config = plugin.getConfig();
    }

    public String getString(String path, String defaultValue) {
        return config.getString(path, defaultValue);
    }

    public int getInt(String path, int defaultValue) {
        return config.getInt(path, defaultValue);
    }

    public boolean getBoolean(String path, boolean defaultValue) {
        return config.getBoolean(path, defaultValue);
    }

    public String getMessage(String path) {
        return ChatColor.translateAlternateColorCodes('&', config.getString("messages." + path, ""));
    }

    public String getMessage(String path, String placeholder, String value) {
        return getMessage(path).replace("{" + placeholder + "}", value);
    }

    public String getFormattedMessage(String path, String... replacements) {
        String message = getMessage(path);
        for (int i = 0; i < replacements.length; i += 2) {
            if (i + 1 < replacements.length) {
                message = message.replace("{" + replacements[i] + "}", replacements[i + 1]);
            }
        }
        return message;
    }

    public int getDefaultVaultSize() {
        return config.getInt("vault.default-size", 27);
    }

    public int getMaxPages() {
        return config.getInt("vault.max-pages", 100);
    }

    public String getGUITitle(int page) {
        return ChatColor.translateAlternateColorCodes('&',
                config.getString("gui.title", "&9Private Vault - Page {page}")
                        .replace("{page}", String.valueOf(page)));
    }
}