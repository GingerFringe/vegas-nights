package com.casinocraft.entity;

/** How a casino NPC holds itself. */
public enum NpcPose {
    STAND, SIT, CHEER, DEAL, SING, PLAY_MUSIC, DANCE, DRINK, DJ, POLE, SMOKE, WAVE, BOUNCE, LOUNGE,
    // 2.4: scared. Kneeling with hands on the head, or flat on the floor.
    COWER, PRONE;

    public static NpcPose byIndex(int i) {
        NpcPose[] v = values();
        return i >= 0 && i < v.length ? v[i] : STAND;
    }
}
