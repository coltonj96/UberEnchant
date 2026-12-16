package me.sciguymjm.uberenchant.commands;

import me.sciguymjm.uberenchant.commands.abstraction.UberTabCommand;
import me.sciguymjm.uberenchant.utils.ItemFileUtils;
import me.sciguymjm.uberenchant.utils.Reply;
import me.sciguymjm.uberenchant.utils.Scheduler;
import me.sciguymjm.uberenchant.utils.enchanting.EnchantmentUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class ItemCommand extends UberTabCommand {

    @Override
    public boolean onCmd() {
        if (args.length != 0)
            switch (args[0].toLowerCase()) {
                case "save" -> action("save", this::save);
                case "load" -> action("load", this::load);
                case "delete" -> action("delete", this::delete);
                default -> EnchantmentUtils.help(player, "uitem");
            }
        else
            response("&6%1$s", command.getUsage());
        return true;
    }

    @Override
    public List<String> onTab() {
        List<String> list = new ArrayList<>();
        if (args.length == 1) {
            add(list, "uber.item.save", "save" );
            add(list, "uber.item.load", "load" );
            add(list, "uber.item.delete", "delete" );
        }
        if (args.length == 2)
            if (args[0].equalsIgnoreCase("load") || args[0].equalsIgnoreCase("delete"))
                list.addAll(ItemFileUtils.getNames());
        if (args.length == 3 && args[0].equalsIgnoreCase("load") && hasPermission("uber.item.load.others"))
            list.addAll(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());

        return list;
    }

    private void save() {
        if (player == null) {
            localized("&c", "actions.item.console", args[0]);
            return;
        }
        if (args.length < 2) {
            response(Reply.ARGUMENTS);
            return;
        }
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().equals(Material.AIR)) {
            response(Reply.HOLD_ITEM);
            return;
        }
        if (args.length == 2) {
            ItemFileUtils.save(item, args[1]);
            localized("&a", "actions.item.save.success", args[1]);
        }
    }

    private void load() {
        Player target = player;
        if (args.length < 2) {
            response(Reply.ARGUMENTS);
            return;
        }
        if (args.length == 3) {
            if (!hasPermission("uber.item.load.others")) {
                response(Reply.PERMISSIONS);
                return;
            }
            target = Bukkit.getPlayerExact(args[2]);
            if (target == null) {
                localized("&c", "actions.item.load.player.fail");
                return;
            }
        }
        if (target == null) {
            localized("&c", "actions.item.console", args[0]);
            return;
        }
        ItemStack item = ItemFileUtils.load(args[1]);
        if (item == null) {
            localized("&c", "actions.item.load.fail", args[1]);
            return;
        }
        if (args.length != 3) {
            if (give(player, item))
                localized("&a", "actions.item.load.success", args[1]);
            else
                localized("&c", "actions.item.load.inventory");
            return;
        }
        Player recipient = target;
        Scheduler.forEntity(recipient, () -> {
            boolean fits = give(recipient, item);
            String name = recipient.getDisplayName();
            reply(() -> {
                if (fits)
                    localized("&a", "actions.item.load.player.success", name, args[1]);
                else
                    localized("&c", "actions.item.load.player.inventory", name);
            });
        }, () -> reply(() -> localized("&c", "actions.item.load.player.fail")));
    }

    private boolean give(Player recipient, ItemStack item) {
        var remaining = recipient.getInventory().addItem(item);
        remaining.values().forEach(stack -> recipient.getWorld().dropItemNaturally(recipient.getLocation(), stack));
        return remaining.isEmpty();
    }

    private void reply(Runnable message) {
        if (player != null)
            Scheduler.forEntity(player, message, null);
        else
            Scheduler.global(message);
    }

    private void delete() {
        if (args.length < 2) {
            response(Reply.ARGUMENTS);
            return;
        }
        if (ItemFileUtils.delete(args[1]))
            localized("&a", "actions.item.delete.success", args[1]);
        else
            localized("&c", "actions.item.delete.fail", args[1]);
    }
}
