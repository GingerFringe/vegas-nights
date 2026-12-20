package com.casinocraft.perm;

import com.casinocraft.CasinoCraft;
import com.casinocraft.config.CasinoConfig;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.levelgen.structure.Structure;

/** Keeps generated casinos and strips intact: only managers can break or place blocks inside them, and explosions leave them standing. */
public final class Protection {
    private Protection() {}

    public static final TagKey<Structure> PROTECTED = TagKey.create(Registries.STRUCTURE, CasinoCraft.id("protected"));

    public static boolean enabled() {
        return CasinoConfig.get().general.protectCasinos;
    }

    public static boolean isProtected(ServerLevel level, BlockPos pos) {
        if (!enabled()) return false;
        return level.structureManager().getStructureWithPieceAt(pos, PROTECTED).isValid()
                || CasinoRegions.get(level).contains(pos);
    }

    /** Inside a generated casino or strip building, or one built by command, whether or not protection is on. */
    public static boolean inCasino(ServerLevel level, BlockPos pos) {
        return level.structureManager().getStructureWithPieceAt(pos, PROTECTED).isValid()
                || CasinoRegions.get(level).contains(pos);
    }

    /**
     * No monsters spawn here: anywhere inside a casino's or strip's whole lot (streets, gaps
     * between buildings, rooftops) or within 10 blocks of its edge, not just inside the buildings.
     */
    public static boolean mobFree(ServerLevel level, BlockPos pos) {
        if (CasinoRegions.get(level).contains(pos)) return true;
        var sm = level.structureManager();
        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (var e : sm.getAllStructuresAt(pos).entrySet()) {
            if (!registry.wrapAsHolder(e.getKey()).is(PROTECTED)) continue;
            boolean[] hit = {false};
            sm.fillStartsForStructure(e.getKey(), e.getValue(), start -> {
                if (!hit[0] && start.getBoundingBox().inflatedBy(10).isInside(pos)) hit[0] = true;
            });
            if (hit[0]) return true;
        }
        return false;
    }

    private static boolean bypass(ServerPlayer p) {
        return p.isCreative() && Managers.isOwner(p) || Managers.can(p, CasinoConfig.get().permissions.managersBypassProtection);
    }

    public static void init() {
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> {
            if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return true;
            if (bypass(sp) || !isProtected(sl, pos)) return true;
            sp.displayClientMessage(Component.literal("This casino is protected. Ask a casino manager."), true);
            return false;
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
            var item = player.getItemInHand(hand).getItem();
            if (!(item instanceof BlockItem) && !(item instanceof BucketItem)) return InteractionResult.PASS;
            boolean gameBlock = sl.getBlockState(hit.getBlockPos()).getBlock() instanceof com.casinocraft.block.GameBlock;
            if (player.isShiftKeyDown() || !gameBlock) {
                // placing against a block: check where it would go
                BlockPos target = hit.getBlockPos().relative(hit.getDirection());
                if (!bypass(sp) && isProtected(sl, target)) {
                    sp.displayClientMessage(Component.literal("This casino is protected. Ask a casino manager."), true);
                    return InteractionResult.FAIL;
                }
            }
            return InteractionResult.PASS;
        });
    }
}
