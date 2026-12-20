package com.casinocraft.world;

import com.casinocraft.CasinoCraft;
import com.casinocraft.entity.NpcLook;
import com.casinocraft.perm.CasinoRegions;
import com.casinocraft.shop.Shop;
import com.casinocraft.world.design.CasinoDesign;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.Optional;
import java.util.Set;

/** Hand-placed buildings (by managers and the build command) and finding generated ones. */
public final class Builds {
    private Builds() {}

    public static final TagKey<Structure> CASINOS = TagKey.create(Registries.STRUCTURE, CasinoCraft.id("casinos"));
    public static final TagKey<Structure> STRIPS = TagKey.create(Registries.STRUCTURE, CasinoCraft.id("strips"));

    public static String label(String what) {
        if ("strip".equals(what)) return "a Vegas strip";
        CasinoDesign d = CasinoDesign.byId(what);
        return d == null ? what : "a " + d.label;
    }

    /** The rotation that puts a building's entrance toward a player looking along yaw. */
    private static Rotation facing(float yaw) {
        int quarter = Math.floorMod(Math.round(yaw / 90f), 4); // 0 south, 1 west, 2 north, 3 east
        return switch (quarter) {
            case 1 -> Rotation.CLOCKWISE_90;
            case 2 -> Rotation.CLOCKWISE_180;
            case 3 -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** Keeps the chunks of a building being placed by hand loaded until it is done; not saved. */
    private static final TicketType BUILD_TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE, "casinocraft:build",
            new TicketType(0L, TicketType.FLAG_LOADING));

    /** Registers the chunk ticket; called once at startup. */
    public static void init() {
        CasinoCraft.LOGGER.debug("Build ticket {}", BUILD_TICKET);
    }

    /**
     * Places a building (or a whole strip) in front of `at`. The building gets protection if that is on.
     * Returns null for an unknown building. Chunks the building covers that are not loaded yet are
     * generated in the background first, so a whole strip never freezes the server; the future
     * completes once the building stands.
     */
    public static CompletableFuture<Void> build(ServerLevel level, String what, BlockPos at, float yaw) {
        Rotation rot = facing(yaw);
        BoundingBox area;
        Runnable place;
        if ("strip".equals(what)) {
            // The road runs away from the player; they stand at the near end of it.
            Rotation r = rot.getRotated(Rotation.CLOCKWISE_90);
            int roadMid = StripLayout.ROAD_Z + 15;
            int[] start = StripLayout.map(r, 0, roadMid);
            BlockPos o = at.below().offset(-start[0], 0, -start[1]);
            // Nudge forward so the player is not inside the first block of the road.
            int[] step = StripLayout.map(r, 1, roadMid);
            BlockPos origin = o.offset(step[0] - start[0], 0, step[1] - start[1]);
            long seed = level.getRandom().nextLong();
            area = StripLayout.box(r, origin);
            CasinoCraft.LOGGER.info("Building a strip at {} turned {}", origin.toShortString(), r);
            place = () -> {
                for (CasinoPiece p : StripLayout.pieces(r, origin, seed)) {
                    CasinoCraft.LOGGER.debug("Strip piece {} at {} turned {}", p.design().id(), p.origin().toShortString(), p.rotation());
                    BoundingBox box = CasinoPlacer.box(p.design(), p.rotation(), p.origin());
                    CasinoPlacer.place(level, p.design(), p.rotation(), p.origin(), seedOf(p), box, Block.UPDATE_CLIENTS);
                }
                CasinoRegions.get(level).add(area);
            };
        } else {
            CasinoDesign d = CasinoDesign.byId(what);
            if (d == null) return null;
            int sx = CasinoPlacer.sizeX(d, rot), sz = CasinoPlacer.sizeZ(d, rot);
            BlockPos origin = switch (rot) {
                case CLOCKWISE_90 -> at.offset(-sx + 1, 0, -sz / 2);
                case CLOCKWISE_180 -> at.offset(-sx / 2, 0, -sz + 1);
                case COUNTERCLOCKWISE_90 -> at.offset(0, 0, -sz / 2);
                default -> at.offset(-sx / 2, 0, 0);
            };
            BlockPos o = origin.below();
            BoundingBox box = CasinoPlacer.box(d, rot, o);
            long seed = level.getRandom().nextLong();
            area = box;
            place = () -> {
                CasinoPlacer.place(level, d, rot, o, seed, box, Block.UPDATE_CLIENTS);
                if (d != CasinoDesign.PLANTER && d != CasinoDesign.BILLBOARD && d != CasinoDesign.ROAD && d != CasinoDesign.SIDE_STREET)
                    CasinoRegions.get(level).add(box);
            };
        }
        int cx1 = area.minX() >> 4, cz1 = area.minZ() >> 4, cx2 = area.maxX() >> 4, cz2 = area.maxZ() >> 4;
        boolean loaded = true;
        for (int cx = cx1; cx <= cx2 && loaded; cx++)
            for (int cz = cz1; cz <= cz2 && loaded; cz++) loaded = level.getChunkSource().hasChunk(cx, cz);
        if (loaded) {
            place.run();
            return CompletableFuture.completedFuture(null);
        }
        ChunkPos center = new ChunkPos((cx1 + cx2) >> 1, (cz1 + cz2) >> 1);
        int radius = Math.max(Math.max(center.x - cx1, cx2 - center.x), Math.max(center.z - cz1, cz2 - center.z));
        CompletableFuture<Void> done = new CompletableFuture<>();
        level.getChunkSource().addTicketAndLoadWithRadius(BUILD_TICKET, center, radius).whenCompleteAsync((ignored, error) -> {
            try {
                if (error != null) throw new IllegalStateException("Could not load the area", error);
                place.run();
                done.complete(null);
            } catch (Throwable t) {
                done.completeExceptionally(t);
            } finally {
                level.getChunkSource().removeTicketWithRadius(BUILD_TICKET, center, radius);
            }
        }, level.getServer());
        return done;
    }

    private static long seedOf(CasinoPiece p) {
        return p.seed();
    }

    /** The usual look for a shop's keeper. */
    public static NpcLook lookFor(Shop shop) {
        return switch (shop) {
            case BAR -> NpcLook.BARTENDER;
            case CLUB_BAR -> NpcLook.MIXOLOGIST;
            case DISPENSARY -> NpcLook.BUDTENDER;
            case SMOKE_SHOP -> NpcLook.SMOKE_CLERK;
            case BLACK_MARKET -> NpcLook.BLACK_MARKET_DEALER;
            case FOOD -> NpcLook.CHEF;
            case CONCIERGE -> NpcLook.CONCIERGE;
            case CHAPEL -> NpcLook.OFFICIANT;
            case GIFT_SHOP -> NpcLook.GIFT_CLERK;
            case STEAKHOUSE -> NpcLook.WAITER;
            case PIZZERIA -> NpcLook.PIZZA_CHEF;
            case SUSHI_BAR -> NpcLook.SUSHI_CHEF;
            case TACO_TRUCK -> NpcLook.TACO_VENDOR;
            case COFFEE_SHOP -> NpcLook.BARISTA;
            case PAWN_SHOP -> NpcLook.PAWNBROKER;
            case GAS_STATION -> NpcLook.GAS_CLERK;
            case CAR_DEALER -> NpcLook.CAR_SALESMAN;
            case HOSPITAL -> NpcLook.NURSE;
            case PHARMACY -> NpcLook.PHARMACIST;
            case CAFETERIA -> NpcLook.CHEF;
        };
    }

    /** Teleports the player to the street in front of the nearest casino ("casino") or strip ("strip"). */
    public static boolean teleportToNearest(ServerPlayer player, String what) {
        ServerLevel level = player.level();
        boolean strip = "strip".equals(what);
        Optional<HolderSet.Named<Structure>> set = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).get(strip ? STRIPS : CASINOS);
        if (set.isEmpty()) return false;
        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, set.get(), player.blockPosition(), 100, false);
        if (found == null) return false;
        BlockPos at = found.getFirst();
        ChunkAccess chunk = level.getChunk(at.getX() >> 4, at.getZ() >> 4, ChunkStatus.STRUCTURE_STARTS);
        StructureStart start = chunk.getStartForStructure(found.getSecond().value());
        if (start == null || !start.isValid()) return false;
        CasinoPiece target = null;
        for (StructurePiece piece : start.getPieces()) {
            if (!(piece instanceof CasinoPiece cp)) continue;
            if (strip ? cp.design() == CasinoDesign.ROAD : cp.design().isCasino()) {
                target = cp;
                break;
            }
        }
        if (target == null) return false;
        CasinoDesign d = target.design();
        BlockPos spot;
        float yaw;
        if (d == CasinoDesign.ROAD) {
            // The north sidewalk in the middle of the strip, looking along the road.
            spot = CasinoPlacer.toWorld(d, target.rotation(), target.origin(), d.width / 2, 1, 3);
            yaw = CasinoPlacer.yaw(target.rotation()) - 90f;
        } else {
            spot = CasinoPlacer.toWorld(d, target.rotation(), target.origin(), d.width / 2, 1, 1);
            yaw = CasinoPlacer.yaw(target.rotation());
        }
        spot = clearSpot(level, spot);
        player.teleportTo(level, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, Set.of(), yaw, 0f, true);
        return true;
    }

    /** The nearest spot to `at` with solid ground and room to stand, so nobody lands in a bench or planter. */
    private static BlockPos clearSpot(ServerLevel level, BlockPos at) {
        level.getChunk(at); // makes sure the blocks are there before looking
        for (int r = 0; r <= 4; r++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        BlockPos p = at.offset(dx, dy, dz);
                        if (free(level, p) && free(level, p.above()) && !free(level, p.below())) return p;
                    }
                }
            }
        }
        return at;
    }

    private static boolean free(ServerLevel level, BlockPos p) {
        var state = level.getBlockState(p);
        return state.getCollisionShape(level, p).isEmpty() && state.getFluidState().isEmpty();
    }
}
