package org.tekkabyte.mightVaults.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.bukkit.inventory.ItemStack;
import org.tekkabyte.mightVaults.MightVaults;
import org.tekkabyte.mightVaults.models.VaultData;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class DatabaseManager {

    private final MightVaults plugin;
    private HikariDataSource dataSource;

    public DatabaseManager(MightVaults plugin) {
        this.plugin = plugin;
    }

    public boolean initialize() {
        try {
            setupConnectionPool();
            createTables();
            return true;
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to initialize database: " + e.getMessage());
            return false;
        }
    }

    private void setupConnectionPool() {
        HikariConfig config = new HikariConfig();

        File dataFolder = plugin.getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }

        String dbFile = plugin.getConfigManager().getString("database.file", "vaults.db");
        String jdbcUrl = "jdbc:h2:" + new File(dataFolder, dbFile).getAbsolutePath();

        config.setJdbcUrl(jdbcUrl);
        config.setDriverClassName("org.h2.Driver");
        config.setMaximumPoolSize(plugin.getConfigManager().getInt("database.pool.maximum-pool-size", 10));
        config.setMinimumIdle(plugin.getConfigManager().getInt("database.pool.minimum-idle", 2));
        config.setConnectionTimeout(plugin.getConfigManager().getInt("database.pool.connection-timeout", 30000));
        config.setIdleTimeout(plugin.getConfigManager().getInt("database.pool.idle-timeout", 600000));
        config.setMaxLifetime(plugin.getConfigManager().getInt("database.pool.max-lifetime", 1800000));

        this.dataSource = new HikariDataSource(config);
    }

    private void createTables() throws SQLException {
        String createVaultsTable = """
                CREATE TABLE IF NOT EXISTS player_vaults (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    player_uuid VARCHAR(36) NOT NULL,
                    vault_page INT NOT NULL DEFAULT 1,
                    vault_size INT NOT NULL DEFAULT 27,
                    items_data TEXT,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE (player_uuid, vault_page)
                )
                """;

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(createVaultsTable);
        }
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public void saveVault(UUID playerUuid, int page, int size, ItemStack[] items) throws SQLException {
        String sql = """
                MERGE INTO player_vaults (player_uuid, vault_page, vault_size, items_data, updated_at)
                KEY (player_uuid, vault_page)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP)
                """;

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, playerUuid.toString());
            statement.setInt(2, page);
            statement.setInt(3, size);
            statement.setString(4, ItemSerializer.serialize(items));

            statement.executeUpdate();
        }
    }

    public VaultData loadVault(UUID playerUuid, int page) throws SQLException {
        String sql = "SELECT * FROM player_vaults WHERE player_uuid = ? AND vault_page = ?";

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, playerUuid.toString());
            statement.setInt(2, page);

            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    VaultData vaultData = new VaultData();
                    vaultData.setPlayerUuid(playerUuid);
                    vaultData.setPage(result.getInt("vault_page"));
                    vaultData.setSize(result.getInt("vault_size"));

                    String itemsData = result.getString("items_data");
                    if (itemsData != null && !itemsData.isEmpty()) {
                        vaultData.setItems(ItemSerializer.deserialize(itemsData));
                    } else {
                        vaultData.setItems(new ItemStack[vaultData.getSize()]);
                    }

                    return vaultData;
                }
            }
        }

        return null;
    }

    public List<VaultData> loadAllPlayerVaults(UUID playerUuid) throws SQLException {
        String sql = "SELECT * FROM player_vaults WHERE player_uuid = ? ORDER BY vault_page";
        List<VaultData> vaults = new ArrayList<>();

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, playerUuid.toString());

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    VaultData vaultData = new VaultData();
                    vaultData.setPlayerUuid(playerUuid);
                    vaultData.setPage(result.getInt("vault_page"));
                    vaultData.setSize(result.getInt("vault_size"));

                    String itemsData = result.getString("items_data");
                    if (itemsData != null && !itemsData.isEmpty()) {
                        vaultData.setItems(ItemSerializer.deserialize(itemsData));
                    } else {
                        vaultData.setItems(new ItemStack[vaultData.getSize()]);
                    }

                    vaults.add(vaultData);
                }
            }
        }

        return vaults;
    }

    public void deletePlayerVaults(UUID playerUuid) throws SQLException {
        String sql = "DELETE FROM player_vaults WHERE player_uuid = ?";

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, playerUuid.toString());
            statement.executeUpdate();
        }
    }

    public boolean deletePlayerVault(UUID playerUuid, int page) throws SQLException {
        String sql = "DELETE FROM player_vaults WHERE player_uuid = ? AND vault_page = ?";

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, playerUuid.toString());
            statement.setInt(2, page);

            int rows = statement.executeUpdate();
            return rows > 0;
        }
    }

    public int getVaultItemCount(UUID playerUuid) throws SQLException {
        String sql = "SELECT items_data FROM player_vaults WHERE player_uuid = ?";
        int totalItems = 0;

        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, playerUuid.toString());

            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    String itemsData = result.getString("items_data");
                    if (itemsData != null && !itemsData.isEmpty()) {
                        ItemStack[] items = ItemSerializer.deserialize(itemsData);
                        for (ItemStack item : items) {
                            if (item != null) {
                                totalItems += item.getAmount();
                            }
                        }
                    }
                }
            }
        }

        return totalItems;
    }

    public void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}