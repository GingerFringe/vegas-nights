package com.casinocraft.world;

import com.casinocraft.CasinoCraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

public final class ModStructures {
    private ModStructures() {}

    public static final StructureType<CasinoStructure> CASINO =
            Registry.register(BuiltInRegistries.STRUCTURE_TYPE, CasinoCraft.id("casino"), () -> CasinoStructure.CODEC);

    public static final StructureType<StripStructure> STRIP =
            Registry.register(BuiltInRegistries.STRUCTURE_TYPE, CasinoCraft.id("strip"), () -> StripStructure.CODEC);

    public static final StructureType<StripAnnexStructure> STRIP_ANNEX =
            Registry.register(BuiltInRegistries.STRUCTURE_TYPE, CasinoCraft.id("strip_annex"), () -> StripAnnexStructure.CODEC);

    public static final StructurePieceType CASINO_PIECE =
            Registry.register(BuiltInRegistries.STRUCTURE_PIECE, CasinoCraft.id("casino_piece"), (StructurePieceType) CasinoPiece::new);

    public static void init() {
        // class load registers the types
        AnnexPlacement.TYPE.getClass();
    }
}
