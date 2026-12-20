package com.casinocraft.net;

import com.casinocraft.CasinoCraft;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Two packets carry everything: the server sends screen state, the client sends actions.
 * The server never trusts the client's view of the game, only its requested action.
 */
public final class CasinoPayloads {
    private CasinoPayloads() {}

    /** Server to client: the state of a casino screen. open = true asks the client to open it. */
    public record State(String screen, BlockPos pos, boolean open, CompoundTag data) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(CasinoCraft.id("state"));
        public static final StreamCodec<ByteBuf, State> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, State::screen,
                BlockPos.STREAM_CODEC, State::pos,
                ByteBufCodecs.BOOL, State::open,
                ByteBufCodecs.TRUSTED_COMPOUND_TAG, State::data,
                State::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client to server: a player action on a casino screen. */
    public record Action(String screen, BlockPos pos, String action, CompoundTag args) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(CasinoCraft.id("action"));
        public static final StreamCodec<ByteBuf, Action> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(64), Action::screen,
                BlockPos.STREAM_CODEC, Action::pos,
                ByteBufCodecs.stringUtf8(64), Action::action,
                ByteBufCodecs.COMPOUND_TAG, Action::args,
                Action::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(State.TYPE, State.CODEC);
        PayloadTypeRegistry.playC2S().register(Action.TYPE, Action.CODEC);
    }
}
