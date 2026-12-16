package me.sciguymjm.uberenchant.utils.enchanting;

import me.sciguymjm.uberenchant.api.UberEnchantment;
import me.sciguymjm.uberenchant.api.utils.UberConfiguration;
import me.sciguymjm.uberenchant.api.utils.UberRecord;
import me.sciguymjm.uberenchant.api.utils.random.UberRandom;
import me.sciguymjm.uberenchant.api.utils.random.Weighted;
import me.sciguymjm.uberenchant.api.utils.random.WeightedChance;
import me.sciguymjm.uberenchant.api.utils.random.WeightedEntry;
import me.sciguymjm.uberenchant.utils.FileUtils;
import me.sciguymjm.uberenchant.utils.VersionUtils;
import me.sciguymjm.uberenchant.utils.Versions;
import org.bukkit.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Utility class for internal use.
 */
public class EnchantmentTableUtils {

    public static final Map<UUID, Long> seed = new ConcurrentHashMap<>();

    private static volatile boolean floor_bonus;
    private static volatile Map<Material, Double> bonus_map;
    private static volatile WeightedChance<Integer> weight;

    private static volatile Map<Enchantment, OtherData> other;

    public static void init() {
        floor_bonus = FileUtils.get("/mechanics/enchantment_table.yml", "floor_bonus", false, Boolean.class);
        Map<Material, Double> bonuses = new HashMap<>();
        FileUtils.loadConfig("/mechanics/enchantment_table.yml").getStringList("bonus_blocks").forEach(e -> {
            String[] split = e.split(":");

            Material key = Registry.MATERIAL.get(NamespacedKey.minecraft(split[0]));
            double value;
            try {
                value = Double.parseDouble(split[1]);
            } catch (NumberFormatException err) {
                throw new RuntimeException(err);
            }
            if (key != null && key.isBlock())
                bonuses.put(key, value);
        });
        bonus_map = bonuses;
        weight = new WeightedChance<>(
                new WeightedEntry<>(0, 0.12),
                new WeightedEntry<>(1, 0.22),
                new WeightedEntry<>(2, 0.32),
                new WeightedEntry<>(3, 0.22),
                new WeightedEntry<>(4, 0.12)
        );
        Map<Enchantment, OtherData> integrations = new HashMap<>();
        Plugin ex = Bukkit.getPluginManager().getPlugin("ExcellentEnchants");
        if (ex != null && ex.isEnabled()) {
            YamlConfiguration types = FileUtils.loadConfig(ex, "item_types.yml");
            UberConfiguration.getRecords(record -> record.getKey().getNamespace().equalsIgnoreCase("excellentenchants")).forEach(record -> {
                String name = record.getKey().getKey();
                YamlConfiguration config = FileUtils.loadConfig(ex, "enchants/" + name + ".yml");
                if (config != null) {
                    double weight = config.getInt("Definition.Weight");
                    int minBase = config.getInt("Definition.MinCost.Base");
                    int minPer = config.getInt("Definition.MinCost.Per_Level");
                    int maxBase = config.getInt("Definition.MaxCost.Base");
                    int maxPer = config.getInt("Definition.MaxCost.Per_Level");
                    String targets = config.getString("Definition.PrimaryItems");
                    boolean treasure = config.getBoolean("Distribution.Treasure");
                    List<String> valid = types.getStringList("Categories." + targets + ".Items");
                    integrations.put(record.getEnchant(), new OtherData(weight, minBase, minPer, maxBase, maxPer, valid, treasure));
                }
            });
        }
        other = integrations;
    }

    /**
     * Gets whether the floor bonus is  enabled or not
     *
     * @return Whether it's enabled  or not
     */
    public static boolean floorBonus() {
        return floor_bonus;
    }

    /**
     * Gets a map  of the currently configured floor bonus materials and values
     *
     * @return A map
     */
    public static Map<Material, Double> bonusBlocks() {
        return bonus_map;
    }

    private static int enchantValue(ItemStack item) {
        return switch (VersionUtils.getKey(item.getType()).getKey().toLowerCase()) {
            case "book",
                 "bow",
                 "crossbow",
                 "fishing_rod",
                 "trident" -> 1;
            case "chainmail_boots",
                 "chainmail_chestplate",
                 "chainmail_helmet",
                 "chainmail_leggings" -> 12;
            case "copper_boots",
                 "copper_chestplate",
                 "copper_helmet",
                 "copper_leggings" -> 8;
            case "copper_axe",
                 "copper_hoe",
                 "copper_pickaxe",
                 "copper_shovel",
                 "copper_sword",
                 "copper_spear" -> 13;
            case "armadillo_scute",
                 "diamond_axe",
                 "diamond_boots",
                 "diamond_chestplate",
                 "diamond_helmet",
                 "diamond_hoe",
                 "diamond_leggings",
                 "diamond_pickaxe",
                 "diamond_shovel",
                 "diamond_sword",
                 "diamond_spear"-> 10;
            case "golden_boots",
                 "golden_chestplate",
                 "golden_helmet",
                 "golden_leggings" -> 25;
            case "golden_axe",
                 "golden_hoe",
                 "golden_pickaxe",
                 "golden_shovel",
                 "golden_sword",
                 "golden_spear"-> 22;
            case "iron_boots",
                 "iron_chestplate",
                 "iron_helmet",
                 "iron_leggings",
                 "turtle_helmet" -> 9;
            case "iron_axe",
                 "iron_hoe",
                 "iron_pickaxe",
                 "iron_shovel",
                 "iron_sword",
                 "iron_spear"-> 14;
            case "stone_axe",
                 "stone_hoe",
                 "stone_pickaxe",
                 "stone_shovel",
                 "stone_sword",
                 "stone_spear"-> 5;
            case "leather_boots",
                 "leather_chestplate",
                 "leather_helmet",
                 "leather_leggings",
                 "mace",
                 "netherite_axe",
                 "netherite_boots",
                 "netherite_chestplate",
                 "netherite_helmet",
                 "netherite_hoe",
                 "netherite_leggings",
                 "netherite_pickaxe",
                 "netherite_shovel",
                 "netherite_sword",
                 "netherite_spear",
                 "wooden_axe",
                 "wooden_hoe",
                 "wooden_pickaxe",
                 "wooden_shovel",
                 "wooden_sword",
                 "wooden_spear" -> 15;
            default -> checkMaterial(item);
        };
    }

    private static int checkMaterial(ItemStack item) {
        Material material = item.getType();
        if (material.isAir())
            return 0;
        if (Versions.v1_21_4.atLeast()) {
            if (Tag.ITEMS_WOODEN_TOOL_MATERIALS.isTagged(material) || Tag.ITEMS_NETHERITE_TOOL_MATERIALS.isTagged(material))
                return 15;
            if (Tag.ITEMS_STONE_TOOL_MATERIALS.isTagged(material))
                return 5;
            if (Versions.v1_21_9.atLeast() && Tag.ITEMS_COPPER_TOOL_MATERIALS.isTagged(material))
                return 13;
            if (Tag.ITEMS_IRON_TOOL_MATERIALS.isTagged(material))
                return 14;
            if (Tag.ITEMS_DIAMOND_TOOL_MATERIALS.isTagged(material))
                return 10;
            if (Tag.ITEMS_GOLD_TOOL_MATERIALS.isTagged(material))
                return 22;
            if (Versions.v1_21_11.atLeast() && item.hasItemMeta() && item.getItemMeta().hasEnchantable())
                return item.getItemMeta().getEnchantable();
        }
        return 0;
    }

    /**
     * Utility method for internal use.
     *
     * @param random
     * @param slot
     * @param bonus
     * @param item
     * @return
     */
    public static int getCost(UberRandom random, int slot, int bonus, ItemStack item) {
        int value = enchantValue(item);
        if (value <= 0)
            return 0;
        else {

            int l = random.nextInt(8) + 1 + (bonus >> 1) + random.nextInt(bonus + 1);

            if (bonus > 15)
                l += 2 * (bonus - 15);

            int val1 = max(l / 3, 1);
            int val2 = l * 2 / 3 + 1;
            int val3 = max(l, bonus + 15);

            int min3 = min(val3, 80); //c
            int min2 = min(min3 - 16, val2); //b

            int a = clamp(1, min2 - 8, val1);
            int b = clamp(a + 8, min3 - 16, val2);
            int c = clamp(b + 8, 80, val3);

            return slot == 0 ? a : (slot == 1 ? b : c);
        }
    }

    private static int min(int... values) {
        return Arrays.stream(values).min().orElse(1);
    }

    private static int max(int... values) {
        return Arrays.stream(values).max().orElse(85);
    }

    /**
     * Utility method for internal use.
     *
     * @param player
     * @param item
     * @param slot
     * @param cost
     * @return
     */
    public static CustomList getEnchantmentList(Player player, ItemStack item, int slot, int cost) {
        UberRandom random = new UberRandom(seed.get(player.getUniqueId()) + slot);
        CustomList list = selectEnchantment(random, item, cost, false);

        if (item.getType().equals(Material.BOOK) && list.vanilla.size() > 1)
            list.vanilla.remove(random.nextInt(list.vanilla.size()));
        if (item.getType().equals(Material.BOOK) && list.custom.size() > 1)
            list.custom.remove(random.nextInt(list.custom.size()));
        return list;
    }

    private static int clamp(int i, int j, int k) {
        return Math.max(i, Math.min(j, k));
    }

    /**
     * Utility method for internal use.
     *
     * @param random
     * @param item
     * @param cost
     * @param flag
     * @return
     */
    public static CustomList selectEnchantment(UberRandom random, ItemStack item, int cost, boolean flag) {
        CustomList list = new CustomList(new ArrayList<>(), new ArrayList<>());

        int value = enchantValue(item);

        if (value > 0) {
            cost += 1 + random.nextInt(value / 4 + 1) + random.nextInt(value / 4 + 1);
            float f = (random.nextFloat() + random.nextFloat() - 1.0F) * 0.15F;

            cost = clamp(Math.round((float) cost + (float) cost * f), 1, Integer.MAX_VALUE);

            CustomList available = getAvailable(cost, item, flag);

            Optional<WeightedEnchantment> vInst;
            if (!available.vanilla.isEmpty()) {
                vInst = getRandomItem(random, available.vanilla);
                Objects.requireNonNull(list.vanilla);
                vInst.ifPresent(list.vanilla::add);
            }

            Optional<WeightedEnchantment> cInst;
            if (!available.custom.isEmpty()) {
                cInst = getRandomItem(random, available.custom);
                Objects.requireNonNull(list.custom);
                cInst.ifPresent(list.custom::add);
            }

            while (random.nextInt(50) <= cost) {
                if (!list.vanilla.isEmpty())
                    filter(available, list.vanilla.get(list.vanilla.size() - 1), item);

                if (!list.custom.isEmpty())
                    filter(available, list.custom.get(list.custom.size() - 1), item);

                if (!available.vanilla.isEmpty()) {
                    vInst = getRandomItem(random, available.vanilla);
                    Objects.requireNonNull(list.vanilla);
                    vInst.ifPresent(list.vanilla::add);
                }

                if (!available.custom.isEmpty()) {
                    cInst = getRandomItem(random, available.custom);
                    Objects.requireNonNull(list.custom);
                    cInst.ifPresent(list.custom::add);
                }

                if (available.vanilla.isEmpty() && available.custom.isEmpty())
                    break;

                cost = 2 * cost / 3;
            }
        }
        return list;
    }

    /**
     * Utility method for internal use.
     *
     * @param list
     * @param instance
     */
    public static void filter(CustomList list, WeightedEnchantment instance, ItemStack item) {
        Predicate<WeightedEnchantment> predicate = weightedEnchantment ->
                instance.enchantment.conflictsWith(weightedEnchantment.enchantment) || !EnchantmentUtils.canEnchant(instance.enchantment, item);
        list.vanilla.removeIf(predicate);
        list.custom.removeIf(predicate);
    }

    /**
     * Utility method for internal use.
     *
     * @param cost
     * @param item
     * @param flag
     * @return
     */
    public static CustomList  getAvailable(int cost, ItemStack item, boolean flag) {
        Material type = item.getType();
        //List<WeightedEnchantment> list = new ArrayList<>();
        boolean isBook = type == Material.BOOK;

        CustomList list = new CustomList(new ArrayList<>(), new ArrayList<>());

        Stream<UberRecord> records = UberConfiguration.getRecords().stream();
        if (EnchantmentTableEvents.isInitialized())
            records = UberConfiguration.getRecords().stream().filter(r ->
                !EnchantmentTableEvents.isDisabled(r.getEnchant())
        );
        records.forEach(record -> {
            Enchantment enchantment = record.getEnchant();
            if ((!EnchantmentUtils.isTreasure(enchantment) || flag) && (EnchantmentUtils.canEnchant(enchantment, item) || isBook || record.getCanUseOnAnything())) {
                for (int j = record.getMaxLevel(); j >= record.getMinLevel(); --j) {
                    if (cost >= minCost(j, enchantment) && cost <= maxCost(j, enchantment)) {
                        if (enchantment instanceof UberEnchantment)
                            list.custom.add(new WeightedEnchantment(enchantment, Math.max(j - weight.select(), 1)));
                        else
                            list.vanilla.add(new WeightedEnchantment(enchantment, j));
                        break;
                    }
                }
            }
        });
        return list;
    }

    /**
     * Utility class for internal use.
     */
    public static class WeightedEnchantment implements Weighted<WeightedEnchantment> {

        private final WeightedEnchantment instance;
        private final Enchantment enchantment;
        private final int level;

        public WeightedEnchantment(Enchantment enchantment, int level) {
            this.enchantment = enchantment;
            this.level = level;
            instance = this;
        }

        public Enchantment getEnchantment() {
            return enchantment;
        }

        @Override
        public WeightedEnchantment value() {
            return instance;
        }

        @Override
        public double weight() {
            return rarity();
        }

        public int getLevel() {
            return level;
        }

        private double rarity() {
            return switch (VersionUtils.key(enchantment).toLowerCase()) {
                case "protection",
                     "sharpness",
                     "efficiency",
                     "power",
                     "piercing" -> 10.0;
                case "fire_protection",
                     "feather_falling",
                     "projectile_protection",
                     "smite",
                     "bane_of_arthropods",
                     "knockback",
                     "unbreaking",
                     "loyalty",
                     "quick_charge",
                     "density",
                     "lunge"-> 5.0;
                case "blast_protection",
                     "respiration",
                     "aqua_affinity",
                     "depth_strider",
                     "frost_walker",
                     "fire_aspect",
                     "looting",
                     "sweeping", "sweeping_edge",
                     "fortune",
                     "punch",
                     "flame",
                     "lure",
                     "impaling",
                     "riptide",
                     "multishot",
                     "mending",
                     "breach",
                     "wind_burst",
                     "luck_of_the_sea" -> 2.0;
                case "thorns",
                     "binding_curse",
                     "soul_speed",
                     "swift_sneak",
                     "silk_touch",
                     "infinity",
                     "channeling",
                     "vanishing_curse" -> 1.0;
                default -> customWeight(enchantment);
            };
        }
    }

    public static double customWeight(Enchantment enchantment) {
        double weight = 0.0;
        OtherData data = other.get(enchantment);
        if (data != null)
            weight = data.weight;
        return (enchantment instanceof UberEnchantment uber) ? uber.getRarity().getWeight() : weight;
    }

    private interface Cost {
        int calc(int a, int b);
    }

    public static int minCost(int i, Enchantment e) {
        Cost cost = (int base, int per) -> base + per * (i - 1);
        if (e == null)
            return 1 + 10 * (i - 1);
        return switch (VersionUtils.getKey(e).getKey().toLowerCase()) {
            case "protection",
                 "sharpness" -> cost.calc(1, 11);
            case "fire_protection" -> cost.calc(10, 8);
            case "feather_falling" -> cost.calc(5, 6);
            case "blast_protection",
                 "smite",
                 "bane_of_arthropods",
                 "unbreaking",
                 "lunge"-> cost.calc(5, 8);
            case "projectile_protection" -> cost.calc(3, 6);
            case "respiration",
                 "depth_strider",
                 "frost_walker",
                 "soul_speed" -> cost.calc(10, 10);
            case "aqua_affinity" -> cost.calc(1, 0);
            case "thorns",
                 "fire_aspect" -> cost.calc(10, 20);
            case "binding_curse",
                 "channeling",
                 "vanishing_curse" -> cost.calc(25, 0);
            case "knockback" -> cost.calc(5, 20);
            case "looting",
                 "fortune",
                 "luck_of_the_sea",
                 "lure",
                 "breach",
                 "wind_burst" -> cost.calc(15, 9);
            case "sweeping", "sweeping_edge" -> cost.calc(5, 9);
            case "efficiency",
                 "power",
                 "piercing" -> cost.calc(1, 10);
            case "silk_touch" -> cost.calc(15, 0);
            case "punch",
                 "quick_charge" -> cost.calc(12, 20);
            case "flame",
                 "infinity",
                 "multishot" -> cost.calc(20, 0);
            case "loyalty" -> cost.calc(12, 7);
            case "impaling" -> cost.calc(1, 8);
            case "riptide" -> cost.calc(17, 7);
            case "mending",
                 "swift_sneak" -> cost.calc(25, 25);
            default -> customMin(i, e, cost);
        };
    }

    private static int customMin(int i, Enchantment e, Cost c) {
        int value = 1 + 10 * (i - 1);
        OtherData data = other.get(e);
        if (data != null)
            value = c.calc(data.minBase, data.minPer);
        return value;
    }

    public static int maxCost(int i, Enchantment e) {
        Cost cost = (int base, int per) -> base + per * (i - 1);
        if (e == null)
            return minCost(i, null) + 5;
        return switch (VersionUtils.getKey(e).getKey().toLowerCase()) {
            case "protection" -> cost.calc(12, 11);
            case "fire_protection" -> cost.calc(18, 8);
            case "blast_protection" -> cost.calc(13, 8);
            case "feather_falling" -> cost.calc(11, 6);
            case "projectile_protection" -> cost.calc(9, 6);
            case "respiration" -> cost.calc(40, 10);
            case "aqua_affinity" -> cost.calc(41, 0);
            case "thorns",
                 "fire_aspect" -> cost.calc(60, 20);
            case "binding_curse",
                 "flame",
                 "infinity",
                 "loyalty",
                 "riptide",
                 "channeling",
                 "multishot",
                 "quick_charge",
                 "piercing",
                 "vanishing_curse" -> cost.calc(50, 0);
            case "knockback" -> cost.calc(55, 20);
            case "looting",
                 "fortune",
                 "luck_of_the_sea",
                 "lure" -> cost.calc(65, 9);
            case "efficiency" -> cost.calc(51, 10);
            case "silk_touch" -> cost.calc(65, 0);
            case "unbreaking" -> cost.calc(55, 8);
            case "mending",
                 "swift_sneak" -> cost.calc(75, 25);
            case "depth_strider",
                 "frost_walker",
                 "soul_speed" -> cost.calc(25, 10);
            case "sweeping", "sweeping_edge" -> cost.calc(20, 9);
            case "power" -> cost.calc(16, 10);
            case "sharpness" -> cost.calc(21, 11);
            case "smite",
                 "bane_of_arthropods",
                 "lunge"-> cost.calc(25, 8);
            case "impaling" -> cost.calc(21, 8);
            case "punch" -> cost.calc(37, 20);
            default -> customMax(i, e, cost);
        };
    }

    private static int customMax(int i, Enchantment e, Cost c) {
        int value = minCost(i, e) + 5;
        OtherData data = other.get(e);
        if (data != null)
            value = c.calc(data.maxBase, data.maxPer);
        return value;
    }

    /**
     * Utility method for internal use.
     *
     * @param random
     * @param list
     * @param i
     * @return
     */
    public static Optional<WeightedEnchantment> getRandomItem(UberRandom random, List<WeightedEnchantment> list, int i) {
        if (i <= 0)
            return Optional.empty();
        else
            return getWeightedItem(list, random.nextInt(i));
    }

    /**
     * Utility method for internal use.
     *
     * @param list
     * @param i
     * @return
     */
    public static Optional<WeightedEnchantment> getWeightedItem(List<WeightedEnchantment> list, int i) {
        Iterator<WeightedEnchantment> iterator = list.iterator();

        WeightedEnchantment entry;
        do {
            if (!iterator.hasNext())
                return Optional.empty();

            entry = iterator.next();
            i -= (int) entry.weight();
        } while (i >= 0);

        return Optional.of(entry);
    }

    /**
     * Utility method for internal use.
     *
     * @param list
     * @return
     */
    public static int getTotalWeight(List<WeightedEnchantment> list) {
        long i = 0L;

        WeightedEnchantment entry;

        for (Iterator<WeightedEnchantment> iterator = list.iterator(); iterator.hasNext(); i += (long) entry.weight())
            entry = iterator.next();

        return (int) i;
    }

    /**
     * Utility method for internal use.
     *
     * @param random
     * @param list
     * @return
     */
    public static Optional<WeightedEnchantment> getRandomItem(UberRandom random, List<WeightedEnchantment> list) {
        return getRandomItem(random, list, getTotalWeight(list));
    }

    /**
     * Utility method for internal use.
     *
     * @param vanilla
     * @param custom
     */
    public record CustomList(List<WeightedEnchantment> vanilla, List<WeightedEnchantment> custom) {}

    private record OtherData(double weight, int minBase, int minPer, int maxBase, int maxPer, List<String> targets, boolean treasure) {}
}
