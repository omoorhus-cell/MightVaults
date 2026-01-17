package org.tekkabyte.mightVaults.managers;

import org.bukkit.entity.Player;
import org.tekkabyte.mightVaults.MightVaults;
import org.tekkabyte.mightVaults.models.VaultData;

import java.sql.SQLException;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VaultManager {

    private static final int FORCED_VAULT_SIZE = 54;

    private final MightVaults plugin;

    private final Map<UUID, Map<Integer, VaultData>> loadedVaults = new ConcurrentHashMap<>();

    private final Set<VaultKey> openVaults = ConcurrentHashMap.newKeySet();
    private final Set<VaultKey> savingVaults = ConcurrentHashMap.newKeySet();

    public VaultManager(MightVaults plugin) {
        this.plugin = plugin;
    }

    public boolean openVault(UUID owner, int page) {
        return openVaults.add(new VaultKey(owner, page));
    }

    public void closeVault(UUID owner, int page) {
        openVaults.remove(new VaultKey(owner, page));
    }

    public boolean hasOpenVault(UUID owner, int page) {
        return openVaults.contains(new VaultKey(owner, page));
    }

    public boolean beginSave(UUID owner, int page) {
        return savingVaults.add(new VaultKey(owner, page));
    }

    public void endSave(UUID owner, int page) {
        savingVaults.remove(new VaultKey(owner, page));
    }

    public VaultData getOrCreateVault(UUID owner, int page) {
        VaultData vault = getLoadedVault(owner, page);
        if (vault != null) return vault;

        try {
            vault = plugin.getDatabaseManager().loadVault(owner, page);
            if (vault != null) {
                vault = ensureForcedSize(owner, page, vault);
                cacheVault(vault);
                return vault;
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to load vault for " + owner + " page " + page + ": " + e.getMessage());
        }

        Player player = plugin.getServer().getPlayer(owner);
        int vaultSize = getPlayerVaultSize(player);

        vault = new VaultData(owner, page, vaultSize);
        if (vault.getItems() == null || vault.getItems().length != vaultSize) {
            vault.setItems(new org.bukkit.inventory.ItemStack[vaultSize]);
        }

        cacheVault(vault);
        return vault;
    }

    public VaultData getLoadedVault(UUID owner, int page) {
        Map<Integer, VaultData> pages = loadedVaults.get(owner);
        return pages == null ? null : pages.get(page);
    }

    public void cacheVault(VaultData vault) {
        loadedVaults.computeIfAbsent(vault.getPlayerUuid(), k -> new ConcurrentHashMap<>())
                .put(vault.getPage(), vault);
    }

    public void saveVault(VaultData vault) {
        UUID owner = vault.getPlayerUuid();
        int page = vault.getPage();

        if (!beginSave(owner, page)) return;

        try {
            plugin.getDatabaseManager().saveVault(
                    owner,
                    page,
                    vault.getSize(),
                    vault.getItems()
            );
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to save vault: " + e.getMessage());
        } finally {
            endSave(owner, page);
        }
    }

    public void savePlayerVaults(UUID owner) {
        Map<Integer, VaultData> pages = loadedVaults.get(owner);
        if (pages != null) {
            for (VaultData v : pages.values()) saveVault(v);
        }
    }

    public void saveAllVaults() {
        for (UUID owner : loadedVaults.keySet()) savePlayerVaults(owner);
    }

    public void unloadPlayerVaults(UUID owner) {
        savePlayerVaults(owner);
        loadedVaults.remove(owner);
    }

    public void clearPlayerVaults(UUID owner) {
        try {
            plugin.getDatabaseManager().deletePlayerVaults(owner);
            loadedVaults.remove(owner);
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to clear vaults for " + owner + ": " + e.getMessage());
        }
    }

    public boolean clearPlayerVaultPage(UUID owner, int page) {
        VaultKey key = new VaultKey(owner, page);
        openVaults.remove(key);
        savingVaults.remove(key);

        boolean deleted = false;

        try {
            deleted = plugin.getDatabaseManager().deletePlayerVault(owner, page);
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to clear vault page for " + owner + " page " + page + ": " + e.getMessage());
            return false;
        }

        Map<Integer, VaultData> pages = loadedVaults.get(owner);
        if (pages != null) {
            pages.remove(page);
            if (pages.isEmpty()) {
                loadedVaults.remove(owner);
            }
        }

        return deleted;
    }

    public int getPlayerVaultSize(Player player) {
        return FORCED_VAULT_SIZE;
    }

    public int getPlayerItemCount(UUID playerUuid) {
        try {
            return plugin.getDatabaseManager().getVaultItemCount(playerUuid);
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to get item count for " + playerUuid + ": " + e.getMessage());
            return 0;
        }
    }

    private VaultData ensureForcedSize(UUID owner, int page, VaultData loaded) {
        int currentSize = loaded.getSize();
        if (currentSize == FORCED_VAULT_SIZE) return loaded;

        org.bukkit.inventory.ItemStack[] oldItems = loaded.getItems();
        org.bukkit.inventory.ItemStack[] newItems = new org.bukkit.inventory.ItemStack[FORCED_VAULT_SIZE];

        if (oldItems != null) {
            System.arraycopy(oldItems, 0, newItems, 0, Math.min(oldItems.length, newItems.length));
        }

        VaultData migrated = new VaultData(owner, page, FORCED_VAULT_SIZE);
        migrated.setItems(newItems);

        try {
            plugin.getDatabaseManager().saveVault(owner, page, FORCED_VAULT_SIZE, newItems);
            plugin.getLogger().info("Migrated vault " + owner + " page " + page + " from " + currentSize + " to " + FORCED_VAULT_SIZE + " slots.");
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to migrate vault size for " + owner + " page " + page + ": " + e.getMessage());
        }

        return migrated;
    }

    public static final class VaultKey {
        public final UUID owner;
        public final int page;

        public VaultKey(UUID owner, int page) {
            this.owner = owner;
            this.page = page;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof VaultKey k)) return false;
            return page == k.page && Objects.equals(owner, k.owner);
        }

        @Override
        public int hashCode() {
            return Objects.hash(owner, page);
        }
    }
}