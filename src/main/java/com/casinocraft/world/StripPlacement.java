package com.casinocraft.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

/**
 * Random spread, like vanilla's, plus the spawn strip: on a world that has one, its start chunk
 * is always a strip start (whatever the grid or nearby villages say), and it stands in for its
 * grid cell's usual candidate, so /locate and /casinocraft tp find it too.
 */
public class StripPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<StripPlacement> CODEC = RecordCodecBuilder.<StripPlacement>mapCodec(
            instance -> placementCodec(instance)
                    .and(instance.group(
                            Codec.intRange(0, 4096).fieldOf("spacing").forGetter(RandomSpreadStructurePlacement::spacing),
                            Codec.intRange(0, 4096).fieldOf("separation").forGetter(RandomSpreadStructurePlacement::separation),
                            RandomSpreadType.CODEC.optionalFieldOf("spread_type", RandomSpreadType.LINEAR).forGetter(RandomSpreadStructurePlacement::spreadType)))
                    .apply(instance, StripPlacement::new))
            .validate(p -> p.spacing() <= p.separation() ? DataResult.error(() -> "Spacing has to be larger than separation") : DataResult.success(p));

    public static final StructurePlacementType<StripPlacement> TYPE =
            Registry.register(BuiltInRegistries.STRUCTURE_PLACEMENT, com.casinocraft.CasinoCraft.id("strip_spread"), () -> CODEC);

    public StripPlacement(Vec3i offset, StructurePlacement.FrequencyReductionMethod method, float frequency, int salt,
                          Optional<StructurePlacement.ExclusionZone> exclusion, int spacing, int separation, RandomSpreadType spread) {
        super(offset, method, frequency, salt, exclusion, spacing, separation, spread);
    }

    @Override
    public boolean isStructureChunk(ChunkGeneratorStructureState state, int x, int z) {
        ChunkPos f = SpawnStrip.forced(state.randomState(), state.getLevelSeed());
        if (f != null && f.x == x && f.z == z) return true;
        return super.isStructureChunk(state, x, z);
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
        ChunkPos f = SpawnStrip.known(seed);
        if (f != null && Math.floorDiv(f.x, spacing()) == Math.floorDiv(x, spacing()) && Math.floorDiv(f.z, spacing()) == Math.floorDiv(z, spacing()))
            return f;
        return super.getPotentialStructureChunk(seed, x, z);
    }

    @Override
    public StructurePlacementType<?> type() {
        return TYPE;
    }
}
