package com.casinocraft.block;

import com.casinocraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The text of a storefront sign. The block holding it is the viewer's leftmost block of a row of
 * `span` sign blocks; the text is drawn centered across the whole row.
 */
public class StoreSignBlockEntity extends BlockEntity {
    public String text = "";
    public int color = 0xFFE8B730;
    public int span = 1;

    public StoreSignBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.STORE_SIGN_ENTITY, pos, state);
    }

    public void set(String text, int color, int span) {
        this.text = text == null ? "" : text.length() > 40 ? text.substring(0, 40) : text;
        this.color = 0xFF000000 | color;
        this.span = Math.max(1, Math.min(16, span));
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putString("Text", text);
        out.putInt("Color", color);
        out.putInt("Span", span);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        text = in.getStringOr("Text", "");
        color = in.getIntOr("Color", 0xFFE8B730);
        span = Math.max(1, Math.min(16, in.getIntOr("Span", 1)));
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
        return saveCustomOnly(provider);
    }
}
