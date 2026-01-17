package org.tekkabyte.mightVaults.models;

import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class VaultData {

    private UUID playerUuid;
    private int page;
    private int size;
    private ItemStack[] items;

    public VaultData() {
    }

    public VaultData(UUID playerUuid, int page, int size) {
        this.playerUuid = playerUuid;
        this.page = page;
        this.size = size;
        this.items = new ItemStack[size];
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    public void setPlayerUuid(UUID playerUuid) {
        this.playerUuid = playerUuid;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public ItemStack[] getItems() {
        return items;
    }

    public void setItems(ItemStack[] items) {
        this.items = items;
    }

}
