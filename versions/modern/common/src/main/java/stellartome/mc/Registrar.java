package stellartome.mc;

import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/** How a loader registers things. {@code name} is the path of the id; the namespace is always ours. */
public interface Registrar {
    <T> void register(ResourceKey<? extends Registry<T>> registry, String name, Supplier<T> value);
}
