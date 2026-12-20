package com.casinocraft.game;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** One physical game block: everyone using the same block plays at the same table. */
public record Table(ResourceKey<Level> dim, BlockPos pos) {
    public static Table of(net.minecraft.server.level.ServerPlayer p, BlockPos pos) {
        return new Table(p.level().dimension(), pos.immutable());
    }
}
