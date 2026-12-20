package com.casinocraft.world;

import com.casinocraft.config.CasinoConfig;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** A whole Vegas strip: a road lined with a casino, a hotel, clubs, shops and billboards. */
public class StripStructure extends Structure {
    public static final MapCodec<StripStructure> CODEC = simpleCodec(StripStructure::new);

    public StripStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!CasinoConfig.get().general.generateStrips) return Optional.empty();
        WorldgenRandom random = ctx.random();
        Rotation rot = Rotation.getRandom(random);
        ChunkPos cp = ctx.chunkPos();
        int sx = StripLayout.sizeX(rot), sz = StripLayout.sizeZ(rot);
        // Centered on the start chunk so every piece stays within reach of it.
        int x0 = cp.getMiddleBlockX() - sx / 2, z0 = cp.getMiddleBlockZ() - sz / 2;
        // A new world's spawn strip always goes ahead; no other strip starts close to it.
        net.minecraft.world.level.ChunkPos spawnStrip = SpawnStrip.forced(ctx.randomState(), ctx.seed());
        boolean atSpawn = spawnStrip != null && spawnStrip.equals(cp);
        if (!atSpawn && SpawnStrip.crowds(spawnStrip, cp.x, cp.z)) return Optional.empty();
        int y = SiteCheck.floorY(ctx, x0, z0, sx, sz, 4, 30, 8);
        if (y == Integer.MIN_VALUE && atSpawn) y = SiteCheck.anyFloorY(ctx, x0, z0, sx, sz);
        if (y == Integer.MIN_VALUE) return Optional.empty();
        BlockPos origin = new BlockPos(x0, y, z0);
        long seed = random.nextLong();
        return Optional.of(new GenerationStub(new BlockPos(cp.getMiddleBlockX(), y, cp.getMiddleBlockZ()),
                builder -> StripLayout.pieces(rot, origin, seed, atSpawn).forEach(builder::addPiece)));
    }

    /** The spawn strip goes wherever it was put, whatever the biome there; other strips keep to their biomes. */
    @Override
    public Optional<GenerationStub> findValidGenerationPoint(GenerationContext ctx) {
        net.minecraft.world.level.ChunkPos spawnStrip = SpawnStrip.forced(ctx.randomState(), ctx.seed());
        if (spawnStrip != null && spawnStrip.equals(ctx.chunkPos())) return findGenerationPoint(ctx);
        return super.findValidGenerationPoint(ctx);
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.STRIP;
    }
}
