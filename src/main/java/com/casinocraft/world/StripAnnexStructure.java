package com.casinocraft.world;

import com.casinocraft.config.CasinoConfig;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * The spawn strip's west extension: the boulevard carries on past the three casinos the strip
 * itself doesn't have, so the strip by spawn has all five. It is a structure of its own because
 * one structure's pieces can only reach 8 chunks from where it starts; it lines up with the strip
 * by working out the strip's rotation and height exactly as the strip does.
 */
public class StripAnnexStructure extends Structure {
    public static final MapCodec<StripAnnexStructure> CODEC = simpleCodec(StripAnnexStructure::new);

    public StripAnnexStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if (!CasinoConfig.get().general.generateStrips) return Optional.empty();
        ChunkPos strip = SpawnStrip.forced(ctx.randomState(), ctx.seed());
        if (strip == null) return Optional.empty();
        Rotation rot = SpawnStrip.stripRotation(ctx.seed(), strip);
        if (!StripLayout.annexChunk(rot, strip).equals(ctx.chunkPos())) return Optional.empty();
        int sx = StripLayout.sizeX(rot), sz = StripLayout.sizeZ(rot);
        int x0 = strip.getMiddleBlockX() - sx / 2, z0 = strip.getMiddleBlockZ() - sz / 2;
        // The same height the strip worked out for itself (same lot, same checks).
        int y = SiteCheck.floorY(ctx, x0, z0, sx, sz, 4, 30, 8);
        if (y == Integer.MIN_VALUE) y = SiteCheck.anyFloorY(ctx, x0, z0, sx, sz);
        BlockPos origin = new BlockPos(x0, y, z0);
        BoundingBox box = StripLayout.annexBox(rot, origin);
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(new BlockPos(box.getCenter().getX(), y, box.getCenter().getZ()),
                builder -> StripLayout.annexPieces(rot, origin, seed).forEach(builder::addPiece)));
    }

    /** Goes wherever the spawn strip is, whatever the biome. */
    @Override
    public Optional<GenerationStub> findValidGenerationPoint(GenerationContext ctx) {
        return findGenerationPoint(ctx);
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.STRIP_ANNEX;
    }
}
