package com.casinocraft;

import com.casinocraft.entity.NpcLook;
import com.casinocraft.entity.NpcPose;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Which build this is. The full build has everything. The clean build (made with
 * {@code ./gradlew build -Pedition=clean}, for upload sites with stricter content rules) leaves
 * out the cannabis items and the dispensary, and puts dressed performers where the pole
 * dancers would be.
 */
public final class Edition {
    private Edition() {}

    public static final boolean CLEAN = read();

    private static boolean read() {
        try (InputStream in = Edition.class.getResourceAsStream("/casinocraft-edition.properties")) {
            if (in == null) return false;
            Properties p = new Properties();
            p.load(in);
            return "clean".equals(p.getProperty("edition"));
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean isDancer(NpcLook look) {
        return look == NpcLook.LOUNGE_DANCER_RED || look == NpcLook.LOUNGE_DANCER_BLACK
                || look == NpcLook.LOUNGE_DANCER_SILVER || look == NpcLook.GO_GO_DANCER;
    }

    /** In the clean build, a dancer becomes a singer, sax player or (dressed) dancer. */
    public static NpcLook look(NpcLook look, int seed) {
        if (!CLEAN || !isDancer(look)) return look;
        return switch (Math.floorMod(seed, 3)) {
            case 0 -> NpcLook.SINGER;
            case 1 -> NpcLook.SAXOPHONIST;
            default -> NpcLook.DANCER;
        };
    }

    public static NpcPose pose(NpcLook original, NpcLook now, NpcPose pose) {
        if (original == now) return pose;
        return switch (now) {
            case SINGER -> NpcPose.SING;
            case SAXOPHONIST -> NpcPose.PLAY_MUSIC;
            default -> NpcPose.DANCE;
        };
    }
}
