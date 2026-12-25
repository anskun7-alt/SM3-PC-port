package pc;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Every kind of enemy has a job of its own (BALANCE_PLAN, section 10). The game knows three bodies; who is what follows
 * from his body, the level, and the number of his clock, so that it is the same man every time the level is played.
 *
 *   thug       fists only. Brave in a group: the last one standing loses heart, hangs back, and any web holds him.
 *   bat man    from level 4, in green. Blocks ordinary blows from the front: webs, throws, or a blow from behind.
 *   knife man  from level 6, in dark red. Steps back out of ordinary blows, except while he strikes himself or his
 *              feet are webbed. Less strength than the others.
 *   big man    the web yank does not move him: he hits instead.
 */
final class Roles {
    private Roles() { }

    static final int NONE = 0, THUG = 1, BAT = 2, KNIFE = 3, GUNMAN = 4, BIG = 5;
    private static final Map<Integer, Integer> last = new HashMap<>();                       // clock -> his strength a moment ago
    private static final Set<Integer> known = new HashSet<>();
    private static Object round;
    private static int most, coward = -1;
    /** For the test runs only: the first man is this. */
    static int test;

    static int of(int i) throws ReflectiveOperationException {
        if (i < 0 || i >= Moves.count() || Moves.boss() || Chiefs.is(i) || Troopers.is(i)) return NONE;
        int kind = Moves.kind(i), level = Game.num("ak", 0), pick = Math.floorMod(Moves.clockOf(i) * 7 + level, 5);
        if (test != 0 && i == 0 && kind != 2) return test;
        if (kind == 2) return BIG;
        if (kind == 1) return GUNMAN;
        if (level >= 4 && pick == 0) return BAT;
        if (level >= 6 && pick == 1) return KNIFE;
        return THUG;
    }

    /** For the pictures: 0 = as he is, 6 = bat man, 7 = knife man. */
    static int look(int clock) {
        try { int r = of(Troopers.find(clock)); return r == BAT ? 6 : r == KNIFE ? 7 : 0; } catch (ReflectiveOperationException | RuntimeException e) { return 0; }
    }

    /** The last one of a group: he has lost heart. */
    static boolean lostHeart(int i) throws ReflectiveOperationException { return coward >= 0 && Moves.clockOf(i) == coward; }

    private static boolean plainBlow() {
        int s = Game.num("aX", 0);
        return s == 38 || s == 39 || s == 36 || s == 37 || s == 26 || s == 27 || s == 30 || s == 31;
    }

    static void step() throws ReflectiveOperationException {
        if (round != Moves.round()) { round = Moves.round(); last.clear(); known.clear(); most = 0; coward = -1; }
        if (Moves.boss() || Game.num("ak", 0) < 2 || !Options.moves) return;
        short[] health = Moves.health(), full = Moves.fulls();
        int px = Game.num("bb", 0), alive = 0, one = -1;
        boolean plain = plainBlow();
        for (int i = 0; i < Moves.count(); i++) {
            if (!Moves.alive(i)) continue;
            int clock = Moves.clockOf(i), role = of(i), ex = Moves.placeX(i), ey = Moves.placeY(i);
            if (Moves.canWeb(i) && Math.abs(ex - px) < 420) { alive++; one = i; }
            if (known.add(clock) && role == KNIFE) { health[i] = (short) Math.max(1, health[i] * 7 / 10); full[i] = (short) Math.max(1, full[i] * 7 / 10); }
            Integer was = last.get(clock);
            if (was != null && health[i] < was && plain && Moves.mood(i) != 9 && Math.abs(ex - px) < 70) {
                boolean facesHim = Moves.looksRight(i) == px > ex, strikes = Moves.doing(i) >= 3 && Moves.doing(i) <= 10;
                if (role == BAT && facesHim) {                                               // the bat is in the way
                    health[i] = was.shortValue();
                    Game.run("e", i, 0);
                    Moves.waits(i, 250);
                    Alarm.say(i, "BLOCKED");
                    Game.run("g", 9);
                } else if (role == KNIFE && !strikes && !Gentle.held(clock)) {               // he is not there any more
                    int away = ex >= px ? 1 : -1, to = ex + away * 30;
                    health[i] = was.shortValue();
                    Game.run("e", i, 0);
                    if (Moves.ground(to, ey) && Moves.open(ex, to, ey)) Moves.drag(i, to, ey);
                    Moves.waits(i, 200);
                    Alarm.say(i, "MISSED");
                }
            }
            last.put(clock, (int) health[i]);
        }
        most = Math.max(most, alive);
        if (most >= 2 && alive == 1 && of(one) == THUG) {
            if (coward != Moves.clockOf(one)) { coward = Moves.clockOf(one); Alarm.say(one, "Stay away!"); }
            Moves.waitsAtLeast(one, 900);                                                   // he hangs back
        } else if (alive != 1) coward = -1;
    }
}