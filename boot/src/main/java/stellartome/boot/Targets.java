package stellartome.boot;

import java.lang.reflect.InvocationTargetException;
import java.util.List;

/**
 * The versions inside this jar. The build puts each version's classes in a package of its own; this finds the one for
 * the running game. Everything goes through reflection, so classes for other versions are never touched.
 */
final class Targets {
    private Targets() {
    }

    /** Calls {@code method(Object[])} of the running version's {@code mc.<type>} class. */
    static void call(String minecraft, String loader, String type, String method, Object... args) {
        String name = "stellartome." + packageFor(minecraft, loader) + ".mc." + type;
        try {
            Class.forName(name, true, Targets.class.getClassLoader()).getMethod(method, Object[].class)
                    .invoke(null, (Object) args);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            throw cause instanceof RuntimeException runtime ? runtime
                    : new IllegalStateException("Stellar Tome failed to start on Minecraft " + minecraft, cause);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Stellar Tome has no version for Minecraft " + minecraft + " on " + loader,
                    e);
        }
    }

    /** For example {@code v1_21_1_fabric}. The build uses the same names. */
    static String packageFor(String minecraft, String loader) {
        String version = minecraft;
        if (minecraft.startsWith("26.")) {
            // Hotfix releases (26.2.1) use the version they belong to.
            for (String line : List.of("26.1", "26.2", "26.3")) {
                if (minecraft.equals(line) || minecraft.startsWith(line + ".")) {
                    version = line.equals("26.1") ? "26.1.2" : line;
                }
            }
        }
        return "v" + version.replace('.', '_') + "_" + loader;
    }

    /** The running Minecraft version, from the list of mods both Forge and NeoForge keep. */
    static String minecraftFromModList(String modListClass) {
        try {
            Class<?> type = Class.forName(modListClass);
            Object list = null;
            try {
                list = type.getMethod("get").invoke(null);
            } catch (NoSuchMethodException e) {
                // Forge 26: everything on ModList is static.
            }
            for (Object mod : (List<?>) type.getMethod("getMods").invoke(list)) {
                Class<?> info = interfaceNamed(mod.getClass(), "IModInfo");
                if ("minecraft".equals(info.getMethod("getModId").invoke(mod))) {
                    return info.getMethod("getVersion").invoke(mod).toString();
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Stellar Tome could not find out the Minecraft version", e);
        }
        throw new IllegalStateException("Stellar Tome could not find out the Minecraft version");
    }

    private static Class<?> interfaceNamed(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            for (Class<?> i : c.getInterfaces()) {
                if (i.getSimpleName().equals(name)) {
                    return i;
                }
            }
        }
        return type;
    }
}
