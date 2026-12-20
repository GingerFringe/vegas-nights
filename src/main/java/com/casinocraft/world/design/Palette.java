package com.casinocraft.world.design;

import com.casinocraft.entity.NpcLook;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** The materials and crowd that give each casino its style. */
public record Palette(
        Block floor, Block floorAccent, Block floorTrim,
        Block wall, Block pillar, Block trim, Block ceiling, Block light,
        Block window, Block counter, Block counterStair, Block counterStairSlab, Block stool,
        Block curtain, Block stage, Block bars, Block plant,
        List<NpcLook> guests, NpcLook dealer, NpcLook cashier, NpcLook bartender,
        List<NpcLook> performers) {
}
