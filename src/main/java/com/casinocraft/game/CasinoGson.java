package com.casinocraft.game;

import com.casinocraft.config.CasinoConfig;

/** Small helpers to copy and compare rule objects through JSON. */
final class CasinoGson {
    private CasinoGson() {}

    static <T> T copy(T value, Class<T> type) {
        return CasinoConfig.GSON.fromJson(CasinoConfig.GSON.toJson(value), type);
    }

    static boolean same(Object a, Object b) {
        return CasinoConfig.GSON.toJson(a).equals(CasinoConfig.GSON.toJson(b));
    }
}
