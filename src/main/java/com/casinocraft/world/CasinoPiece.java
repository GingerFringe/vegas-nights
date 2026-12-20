package com.casinocraft.world;

import com.casinocraft.world.design.CasinoDesign;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** The single piece of a generated casino; it builds its part of the casino in each chunk. */
public class CasinoPiece extends StructurePiece {
    private final CasinoDesign design;
    private final Rotation rot;
    private final BlockPos origin;
    private final long seed;

    public CasinoPiece(CasinoDesign design, Rotation rot, BlockPos origin, long seed) {
        super(ModStructures.CASINO_PIECE, 0, CasinoPlacer.box(design, rot, origin));
        this.design = design;
        this.rot = rot;
        this.origin = origin;
        this.seed = seed;
    }

    public CasinoPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.CASINO_PIECE, tag);
        CasinoDesign d = CasinoDesign.byId(tag.getStringOr("Design", "grand"));
        this.design = d == null ? CasinoDesign.GRAND : d;
        this.rot = Rotation.values()[Math.floorMod(tag.getIntOr("Rot", 0), 4)];
        this.origin = new BlockPos(tag.getIntOr("OX", 0), tag.getIntOr("OY", 64), tag.getIntOr("OZ", 0));
        this.seed = tag.getLongOr("Seed", 0);
    }

    public CasinoDesign design() {
        return design;
    }

    public Rotation rotation() {
        return rot;
    }

    public BlockPos origin() {
        return origin;
    }

    public long seed() {
        return seed;
    }

    /**
     * Cuts away any hillside left hanging over the building or street (a strip by spawn can end up
     * against a mountain), up to the ground's surface, so nothing is buried or roofed over by rock.
     */
    private static void clearAbove(WorldGenLevel level, BoundingBox box, BoundingBox clip) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = clip.minX(); x <= clip.maxX(); x++)
            for (int z = clip.minZ(); z <= clip.maxZ(); z++) {
                int top = Math.min(level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, x, z), box.maxY() + 80);
                for (int y = box.maxY() + 1; y < top; y++) {
                    p.set(x, y, z);
                    if (!level.getBlockState(p).isAir()) level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("Design", design.id());
        tag.putInt("Rot", rot.ordinal());
        tag.putInt("OX", origin.getX());
        tag.putInt("OY", origin.getY());
        tag.putInt("OZ", origin.getZ());
        tag.putLong("Seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        // Stay inside this piece's saved box (a casino started by an older version keeps its footprint).
        BoundingBox box = getBoundingBox();
        if (!box.intersects(chunkBox)) return;
        BoundingBox clip = new BoundingBox(Math.max(box.minX(), chunkBox.minX()), Math.max(box.minY(), chunkBox.minY()),
                Math.max(box.minZ(), chunkBox.minZ()), Math.min(box.maxX(), chunkBox.maxX()), Math.min(box.maxY(), chunkBox.maxY()),
                Math.min(box.maxZ(), chunkBox.maxZ()));
        try {
            CasinoPlacer.place(level, design, rot, origin, seed, clip, Block.UPDATE_CLIENTS);
            clearAbove(level, box, clip);
        } catch (RuntimeException e) {
            // A broken building must never take the world down with it: leave this chunk's part unbuilt.
            com.casinocraft.CasinoCraft.LOGGER.error("Could not build part of {} at {}", design, origin, e);
        }
    }
}
