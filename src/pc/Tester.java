package pc;

/**
 * Only for a copy that is started with -Dsm3.test=true, to try things out: every level is open, F5 takes a boss to
 * the part of the fight where he gets stronger, F6 fills the bars and Spider-Man's health. Nothing of it runs otherwise.
 */
public final class Tester {
    private static final boolean ON = Boolean.getBoolean("sm3.test");
    private static volatile boolean weaken, fill;

    private Tester() { }

    /** A key; true when it was one of the two. */
    public static boolean key(int code) {
        if (!ON || code != java.awt.event.KeyEvent.VK_F5 && code != java.awt.event.KeyEvent.VK_F6) return false;
        if (Game.playing()) { if (code == java.awt.event.KeyEvent.VK_F5) weaken = true; else fill = true; }
        return true;
    }

    static void step() {
        if (!ON) return;
        try {
            if (Game.num("am", 14) < 14) Game.setNum("am", 14);
            if (fill) { fill = false; Spikes.fill(); Fury.most(); Blast.fill(); Game.setNum("aY", FULL); }
            if (weaken) { weaken = false; Bosses.weaken(); }
        } catch (ReflectiveOperationException | RuntimeException e) {
            Home.log("test keys", e);
        }
    }

    private static final int FULL = 1024;
}
