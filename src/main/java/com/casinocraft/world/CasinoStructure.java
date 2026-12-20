package com.casinocraft.world;

import com.casinocraft.world.design.CasinoDesign;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** A casino that generates on fairly flat land. The design is chosen per structure entry. */
public class CasinoStructure extends Structure {
    public static final MapCodec<CasinoStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            Codec.STRING.fieldOf("design").forGetter(s -> s.design.id())
    ).apply(i, (settings, design) -> new CasinoStructure(settings, CasinoDesign.byId(design))));

    private final CasinoDesign design;

    public CasinoStructure(StructureSettings settings, CasinoDesign design) {
        super(settings);
        this.design = design;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!com.casinocraft.config.CasinoConfig.get().general.generateCasinos) return Optional.empty();
        WorldgenRandom random = ctx.random();
        Rotation rot = Rotation.getRandom(random);
        ChunkPos cp = ctx.chunkPos();
        int sx = CasinoPlacer.sizeX(design, rot), sz = CasinoPlacer.sizeZ(design, rot);
        int x = cp.getMinBlockX(), z = cp.getMinBlockZ();
        // Keep off the strips: the spawn strip, and any strip that may start nearby.
        if (SpawnStrip.onSpawnStrip(ctx.randomState(), ctx.seed(), cp.x, cp.z) || nearStrip(ctx, cp)) return Optional.empty();
        int y = SiteCheck.floorY(ctx, x, z, sx, sz, 2, 14, 1);
        if (y == Integer.MIN_VALUE) return Optional.empty();
        BlockPos origin = new BlockPos(x, y, z);
        long seed = random.nextLong();
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new CasinoPiece(design, rot, origin, seed))));
    }

    /** Whether a strip could start close enough to this chunk for the two to overlap. */
    private static boolean nearStrip(GenerationContext ctx, ChunkPos cp) {
        var set = ctx.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET)
                .getValue(com.casinocraft.CasinoCraft.id("vegas_strip"));
        if (set == null || !(set.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement p))
            return false;
        int sp = p.spacing();
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                ChunkPos s = p.getPotentialStructureChunk(ctx.seed(), cp.x + dx * sp, cp.z + dz * sp);
                if (Math.abs(s.x - cp.x) <= 13 && Math.abs(s.z - cp.z) <= 13) return true;
            }
        return false;
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.CASINO;
    }
}
