package net.fabricmc.loader.api;

import java.util.Optional;

public interface FabricLoader {
    static FabricLoader getInstance() {
        throw new UnsupportedOperationException();
    }

    Optional<ModContainer> getModContainer(String id);
}
