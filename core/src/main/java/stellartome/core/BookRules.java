package stellartome.core;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;

/** What may go into the tome, the keys books are stored under, and which book belongs to which mod. */
public final class BookRules {
    /**
     * Guide items that always fit in the tome even though their names don't look like books. Unlike the config
     * whitelist these also apply to existing config files. The config blacklist still overrides them.
     */
    private static final String[] BUILT_IN_ITEMS = {
            "matteroverdrive:data_pad", "mo:data_pad",
            // Tinkers' Construct for 1.16 and newer, and its ports. (Its encyclopedia matches by name.)
            "tconstruct:materials_and_you", "tconstruct:puny_smelting", "tconstruct:mighty_smelting",
            "tconstruct:tinkers_gadgetry", "tconstruct:fantastic_foundry",
    };
    /**
     * Whole words in the names of items that are used up, such as Silent Gear's blueprint package. A tome turned into
     * one would be lost with it, so these are refused even if another word looks like a book. The config whitelist
     * still overrides them.
     */
    private static final Set<String> USED_UP_WORDS = Set.of(
            "package", "parcel", "loot", "lootbag", "lootbox", "lootcrate", "reward", "gift", "present", "crate",
            "bag", "pouch", "sack", "satchel", "backpack", "capsule", "bottle", "flask", "vial", "potion", "bucket",
            "egg", "pearl", "scroll");
    /** Mods whose blocks are documented in another mod's book. The config adds more. */
    private static final String[] BUILT_IN_ALIASES = {"immersivepetroleum=immersiveengineering"};

    private BookRules() {
    }

    // ---- What may go in

    /** Whether an item may be put into the tome, by its registry name and metadata (0 where there is none). */
    public static boolean canStore(String itemId, int meta) {
        if (itemId == null || matches(TomeSettings.blacklistedItems, itemId, meta)) {
            return false;
        }
        if (TomeSettings.allowAnyItem || matches(BUILT_IN_ITEMS, itemId, meta)
                || matches(TomeSettings.whitelistedItems, itemId, meta)) {
            return true;
        }
        String namespace = namespace(itemId);
        if ("minecraft".equals(namespace) || isUsedUp(itemId)) {
            return false;
        }
        for (String mod : TomeSettings.blacklistedMods) {
            if (namespace.equalsIgnoreCase(mod.trim())) {
                return false;
            }
        }
        String path = itemId.substring(itemId.indexOf(':') + 1).toLowerCase(Locale.ROOT);
        for (String word : TomeSettings.whitelistedNames) {
            String w = word.trim().toLowerCase(Locale.ROOT);
            if (!w.isEmpty() && path.contains(w)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether an item may be put in with the add button in the tome's screen: any modded item that isn't blacklisted.
     * Each version also leaves out what would lose the tome when used, such as blocks and food.
     */
    public static boolean canForce(String itemId, int meta) {
        return canStore(itemId, meta) || TomeSettings.forceAdd && itemId != null
                && !"minecraft".equals(namespace(itemId)) && !isUsedUp(itemId)
                && !matches(TomeSettings.blacklistedItems, itemId, meta);
    }

    private static boolean isUsedUp(String itemId) {
        // Names can also be written likeThis on old versions.
        String path = itemId.substring(itemId.indexOf(':') + 1).replaceAll("([a-z0-9])([A-Z])", "$1_$2");
        for (String word : path.toLowerCase(Locale.ROOT).split("[^a-z]+")) {
            if (USED_UP_WORDS.contains(word)) {
                return true;
            }
        }
        return false;
    }

    /** Names an inventory slot and what is in it, so that a click can't add something that has just moved there. */
    public static String slotKey(int slot, String itemId) {
        return slot + "@" + itemId;
    }

    public static int slotOf(String slotKey) {
        return Integer.parseInt(slotKey.substring(0, slotKey.indexOf('@')));
    }

    private static boolean matches(String[] entries, String itemId, int meta) {
        for (String raw : entries) {
            String entry = raw.trim();
            if (entry.equals(itemId) || entry.equals(itemId + ":" + meta)) {
                return true;
            }
        }
        return false;
    }

    public static String namespace(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? "minecraft" : id.substring(0, colon);
    }

    // ---- Keys

    /** {@code base}, or {@code base1}, {@code base2}, ... whichever is not yet used. */
    public static String uniqueKey(Collection<String> used, String base) {
        if (!used.contains(base)) {
            return base;
        }
        for (int i = 1; ; i++) {
            if (!used.contains(base + i)) {
                return base + i;
            }
        }
    }

    // ---- Duplicates

    /** Whether any of {@code added} is already in {@code existing}, or appears twice in {@code added}. */
    public static boolean anyDuplicate(Collection<String> existing, Collection<String> added) {
        Set<String> seen = new HashSet<>(existing);
        for (String identity : added) {
            if (identity != null && !seen.add(identity)) {
                return true;
            }
        }
        return false;
    }

    // ---- Books and mods

    /**
     * The mods a stored book counts as being for: its key (with and without trailing digits), the mod that made it and
     * the namespace of its item id.
     */
    public static Set<String> modsOf(String key, String creator, String itemId) {
        Set<String> mods = new LinkedHashSet<>();
        if (key != null) {
            mods.add(canonical(key.replaceAll("\\d+$", "")));
            mods.add(canonical(key));
        }
        if (creator != null) {
            mods.add(canonical(creator));
        }
        if (itemId != null) {
            mods.add(canonical(namespace(itemId)));
        }
        mods.remove("");
        return mods;
    }

    /** The first key (in map order) whose book is for {@code mod}, or null. */
    public static <S> String findBook(Map<String, S> books, String mod, BiFunction<String, S, Set<String>> modsOf) {
        for (Map.Entry<String, S> entry : books.entrySet()) {
            if (modsOf.apply(entry.getKey(), entry.getValue()).contains(mod)) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** A mod id in lower case, replaced by its alias target if it has one. */
    public static String canonical(String mod) {
        String lower = mod.toLowerCase(Locale.ROOT);
        Map<String, String> aliases = new HashMap<>();
        for (String[] list : new String[][] {BUILT_IN_ALIASES, TomeSettings.modAliases}) {
            for (String entry : list) {
                int eq = entry.indexOf('=');
                if (eq > 0 && eq < entry.length() - 1) {
                    aliases.put(entry.substring(0, eq).trim().toLowerCase(Locale.ROOT),
                            entry.substring(eq + 1).trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        return aliases.getOrDefault(lower, lower);
    }
}
