package com.casinocraft.client;

import com.casinocraft.entity.CasinoNpc;
import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;
import com.casinocraft.registry.ModSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Music in the clubs. A DJ plays club music; a room with pole dancers and no DJ (the lounge)
 * plays the lounge groove.
 * One loop per room (sources within 20 blocks of one that's already playing are the same room),
 * placed where the DJ or dancer is, so it fades as you walk away. It plays on the Jukebox/Note
 * Blocks volume slider, so players can turn it down there.
 */
public final class ClubMusic {
    private ClubMusic() {}

    private static final double HEAR = 40, SAME_ROOM = 26;
    private static final List<Loop> playing = new ArrayList<>();
    private static int tick;
    private static final boolean DEBUG = Boolean.getBoolean("casinocraft.debugMusic");

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(ClubMusic::tick);
    }

    private static void tick(Minecraft mc) {
        if (++tick % 20 != 0) return;
        if (mc.level == null || mc.player == null) {
            for (Loop l : playing) l.finish();
            playing.clear();
            return;
        }
        // Drop loops that ended, and any the sound engine never started or let go (it can, when it
        // runs out of channels), so they start again.
        playing.removeIf(l -> {
            boolean gone = l.isStopped() || l.done || (tick - l.started > 40 && !mc.getSoundManager().isActive(l));
            if (gone && !l.done) l.finish();
            return gone;
        });
        AABB around = mc.player.getBoundingBox().inflate(HEAR);
        List<CasinoNpc> npcs = mc.level.getEntitiesOfClass(CasinoNpc.class, around);
        List<CasinoNpc> djs = npcs.stream().filter(n -> n.look() == NpcLook.DJ).toList();
        for (CasinoNpc npc : npcs) {
            SoundEvent track = trackFor(npc);
            if (track == null) continue;
            // Dancers in a club with a DJ dance to the DJ's music.
            if (track == ModSounds.MUSIC_LOUNGE && djs.stream().anyMatch(d -> d.distanceToSqr(npc) < 28 * 28)) continue;
            boolean covered = false;
            for (Loop l : playing)
                if (l.track == track && l.source.distanceToSqr(npc) < SAME_ROOM * SAME_ROOM) {
                    covered = true;
                    break;
                }
            if (covered) continue;
            Loop l = new Loop(track, npc);
            l.started = tick;
            playing.add(l);
            mc.getSoundManager().play(l);
            if (DEBUG) com.casinocraft.CasinoCraft.LOGGER.info("[music] {} at {}", track.location(), npc.blockPosition().toShortString());
        }
    }

    private static SoundEvent trackFor(CasinoNpc npc) {
        NpcLook look = npc.look();
        if (look == NpcLook.DJ) return ModSounds.MUSIC_CLUB;
        if (npc.npcPose() == NpcPose.POLE && look.role == NpcLook.Role.PERFORMER) return ModSounds.MUSIC_LOUNGE;
        return null;
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        final SoundEvent track;
        final CasinoNpc source;
        boolean done;
        int started;

        Loop(SoundEvent track, CasinoNpc source) {
            super(track, SoundSource.RECORDS, RandomSource.create());
            this.track = track;
            this.source = source;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.9f;
            this.attenuation = SoundInstance.Attenuation.LINEAR;
            this.x = source.getX();
            this.y = source.getY() + 1;
            this.z = source.getZ();
        }

        void finish() {
            done = true;
            stop();
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (source.isRemoved() || mc.player == null || mc.player.distanceToSqr(source) > (HEAR + 8) * (HEAR + 8)) {
                finish();
                return;
            }
            x = source.getX();
            y = source.getY() + 1;
            z = source.getZ();
        }
    }
}
