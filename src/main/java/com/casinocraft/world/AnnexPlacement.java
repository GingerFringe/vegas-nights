package com.casinocraft.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

/** Places the spawn strip's west extension: exactly one chunk, worked out from the spawn strip. */
public class AnnexPlacement extends StructurePlacement {
    public static final AnnexPlacement INSTANCE = new AnnexPlacement();
    public static final MapCodec<AnnexPlacement> CODEC = MapCodec.unit(INSTANCE);
    public static final StructurePlacementType<AnnexPlacement> TYPE =
            Registry.register(BuiltInRegistries.STRUCTURE_PLACEMENT, com.casinocraft.CasinoCraft.id("spawn_strip_annex"), () -> CODEC);

    private AnnexPlacement() {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1f, 0, Optional.empty());
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        ChunkPos annex = SpawnStrip.annexChunk(state.randomState(), state.getLevelSeed());
        return annex != null && annex.x == x && annex.z == z;
    }

    @Override
    public StructurePlacementType<?> type() {
        return TYPE;
    }
}
