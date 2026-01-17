package org.tekkabyte.mightVaults.listeners;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.tekkabyte.mightVaults.MightVaults;
import org.tekkabyte.mightVaults.gui.VaultGUI;

public class VaultListener implements Listener {

    private final MightVaults plugin;

    public VaultListener(MightVaults plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof VaultGUI)) return;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof VaultGUI)) return;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player player)) return;

        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof VaultGUI gui)) return;

        gui.saveToVault();
        plugin.getVaultManager().closeVault(gui.getOwnerUuid(), gui.getPage());
        Bukkit.getScheduler().runTaskLater(plugin, () ->
                        player.playSound(player.getLocation(), Sound.BLOCK_BARREL_CLOSE, 1.0f, 1.0f),
                1L
        );
    }
}