package me.sciguymjm.uberenchant.api.utils;

import me.sciguymjm.uberenchant.api.UberEnchantment;
import me.sciguymjm.uberenchant.api.events.PlayerEquipArmorEvent;
import me.sciguymjm.uberenchant.api.events.UberArmorEquippedEvent;
import me.sciguymjm.uberenchant.utils.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Arrays;

/**
 * Utility class for internal use.
 */
public class ArmorEquippedListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && event.getClickedInventory() instanceof PlayerInventory)
            checkArmorChange(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action.equals(Action.RIGHT_CLICK_AIR) || action.equals(Action.RIGHT_CLICK_BLOCK))
            checkArmorChange(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        checkArmor(event.getPlayer(), 20L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        checkArmor(event.getPlayer(), 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onReload(ServerLoadEvent event) {
        if (event.getType().equals(ServerLoadEvent.LoadType.RELOAD))
            Bukkit.getOnlinePlayers().forEach(player -> checkArmor(player, 1L));
    }

    private void checkArmor(Player player, long delay) {
        Scheduler.later(player, delay, () -> {
            ItemStack[] armor = player.getInventory().getArmorContents();
            for (int n = 0; n < armor.length; n++)
                fireEvents(player, armor[n], n + 36);
        });
    }

    private void checkArmorChange(Player player) {
        ItemStack[] before = player.getInventory().getArmorContents();
        Scheduler.later(player, 1L, () -> {
            ItemStack[] after = player.getInventory().getArmorContents();
            int index = Arrays.mismatch(before, after);
            if (index >= 0)
                fireEvents(player, after[index], index + 36);
        });
    }

    private void fireEvents(Player player, ItemStack item, int slot) {
        if (item == null)
            return;
        Bukkit.getPluginManager().callEvent(new PlayerEquipArmorEvent(player, item, slot));
        if (UberEnchantment.hasEnchantments(item))
            Bukkit.getPluginManager().callEvent(new UberArmorEquippedEvent(player, item, slot));
    }
}
