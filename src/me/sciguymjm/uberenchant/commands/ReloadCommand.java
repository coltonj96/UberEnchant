package me.sciguymjm.uberenchant.commands;

import me.sciguymjm.uberenchant.api.utils.UberConfiguration;
import me.sciguymjm.uberenchant.commands.abstraction.UberCommand;
import me.sciguymjm.uberenchant.utils.Scheduler;
import me.sciguymjm.uberenchant.utils.enchanting.AnvilEvents;
import me.sciguymjm.uberenchant.utils.enchanting.EnchantmentTableEvents;
import me.sciguymjm.uberenchant.utils.enchanting.EnchantmentTableUtils;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;

/**
 * For internal use.
 */
public class ReloadCommand extends UberCommand implements CommandExecutor {

    @Override
    public boolean onCmd() {
        action(() -> Scheduler.global(() -> {
            Bukkit.getOnlinePlayers().forEach(player -> Scheduler.forEntity(player, () -> {
                InventoryView view = player.getOpenInventory();
                if (view.getType().equals(InventoryType.ANVIL) || view.getType().equals(InventoryType.ENCHANTING))
                    view.close();
            }, null));
            UberConfiguration.reloadAll();
            EnchantmentTableEvents.init();
            EnchantmentTableUtils.init();
            AnvilEvents.init();
        }));
        return true;
    }
}
