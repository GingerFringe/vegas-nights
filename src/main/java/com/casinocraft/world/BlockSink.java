package com.casinocraft.world;

import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import net.minecraft.world.level.block.state.BlockState;

/** Where a casino design puts its blocks and NPCs, in local (unrotated) coordinates. */
public interface BlockSink {
    void set(int x, int y, int z, BlockState state);

    /** yaw uses Minecraft's convention in local space: 0 faces +z (into the building), 180 faces -z. */
    void npc(double x, double y, double z, float yaw, NpcLook look, NpcPose pose, com.casinocraft.shop.Shop shop);

    /** An NPC with a talk role (see CasinoNpc.role) that may stroll up to walk blocks from its spot. */
    default void npc(double x, double y, double z, float yaw, NpcLook look, NpcPose pose, com.casinocraft.shop.Shop shop, String role, int walk) {
        npc(x, y, z, yaw, look, pose, shop);
    }

    /** Sets the text of the store sign block at (x, y, z), which spans `span` blocks. */
    default void sign(int x, int y, int z, String text, int color, int span) {}
}
