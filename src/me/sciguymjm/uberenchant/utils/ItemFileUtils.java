package me.sciguymjm.uberenchant.utils;

import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.Set;

public class ItemFileUtils extends FileUtils {

    private static final String items = "/other/items.yml";

    public static synchronized void save(ItemStack item, String key) {
        set(items, key.toLowerCase(Locale.ROOT), item);
    }

    public static synchronized ItemStack load(String key) {
        return get(items, key.toLowerCase(Locale.ROOT), ItemStack.class);
    }

    public static synchronized boolean delete(String key) {
        if (!contains(key))
            return false;
        set(items, key, null);
        return true;
    }

    public static synchronized boolean contains(String key) {
        return contains(items, key);
    }

    public static synchronized Set<String> getNames() {
        var config = loadConfig(items);
        return config == null ? Set.of() : config.getKeys(false);
    }
}
