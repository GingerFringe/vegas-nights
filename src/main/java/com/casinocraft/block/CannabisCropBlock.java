package com.casinocraft.block;

import com.casinocraft.registry.ModItems;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/** Cannabis: plant the seeds on farmland; a mature plant drops buds and seeds. */
public class CannabisCropBlock extends CropBlock {
    public CannabisCropBlock(Properties p) {
        super(p);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return ModItems.CANNABIS_SEEDS;
    }
}
