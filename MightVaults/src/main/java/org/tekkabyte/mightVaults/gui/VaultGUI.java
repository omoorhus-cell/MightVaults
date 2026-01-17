package org.tekkabyte.mightVaults.gui;

import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.tekkabyte.mightVaults.MightVaults;
import org.tekkabyte.mightVaults.models.VaultData;

import java.util.UUID;

public class VaultGUI implements InventoryHolder {

    private volatile boolean closed = false;

    private final MightVaults plugin;
    private final UUID ownerUuid;
    private final int page;
    private final VaultData vaultData;
    private final Inventory inventory;

    public VaultGUI(MightVaults plugin, UUID ownerUuid, int page) {
        this.plugin = plugin;
        this.ownerUuid = ownerUuid;
        this.page = page;

        this.vaultData = plugin.getVaultManager().getOrCreateVault(ownerUuid, page);

        String title = plugin.getConfigManager().getGUITitle(page);
        this.inventory = Bukkit.createInventory(this, 54, title);

        setupInventory();
    }

    private void setupInventory() {
        ItemStack[] vaultItems = vaultData.getItems();
        int vaultSize = vaultData.getSize();

        int max = Math.min(vaultSize, inventory.getSize());
        for (int i = 0; i < max; i++) {
            ItemStack it = (vaultItems != null && i < vaultItems.length) ? vaultItems[i] : null;
            inventory.setItem(i, it == null ? null : it.clone());
        }
    }

    public void saveToVault() {
        if (closed) return;
        closed = true;

        int vaultSize = vaultData.getSize();
        ItemStack[] items = new ItemStack[vaultSize];

        int max = Math.min(vaultSize, inventory.getSize());
        for (int i = 0; i < max; i++) {
            ItemStack it = inventory.getItem(i);
            items[i] = (it == null ? null : it.clone());
        }

        vaultData.setItems(items);
        plugin.getVaultManager().saveVault(vaultData);

        inventory.clear();
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public int getPage() {
        return page;
    }

    public int getVaultSize() {
        return vaultData.getSize();
    }

    public VaultData getVaultData() {
        return vaultData;
    }
}