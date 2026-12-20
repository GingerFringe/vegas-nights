package com.casinocraft.perm;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.List;

/** Areas of casinos built with commands or the handbook (generated ones are found through their structure). */
public class CasinoRegions extends SavedData {
    public static final Codec<CasinoRegions> CODEC = BoundingBox.CODEC.listOf().xmap(CasinoRegions::new, r -> r.boxes);
    public static final SavedDataType<CasinoRegions> TYPE = new SavedDataType<>("casinocraft_regions", CasinoRegions::new, CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final List<BoundingBox> boxes;

    public CasinoRegions() {
        this(List.of());
    }

    private CasinoRegions(List<BoundingBox> boxes) {
        this.boxes = new ArrayList<>(boxes);
    }

    public static CasinoRegions get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public boolean contains(BlockPos pos) {
        for (BoundingBox b : boxes) if (b.isInside(pos)) return true;
        return false;
    }

    public void add(BoundingBox box) {
        boxes.add(box);
        setDirty();
    }

    /** Removes every region containing the position; returns how many were removed. */
    public int removeAt(BlockPos pos) {
        int n = boxes.size();
        boxes.removeIf(b -> b.isInside(pos));
        if (boxes.size() != n) setDirty();
        return n - boxes.size();
    }
}
