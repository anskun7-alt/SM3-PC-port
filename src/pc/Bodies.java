package pc;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * What becomes of the enemies, whatever was done to them:
 *   - nobody stays in the air. The phone game lets a man fall only in one of its movements; left in any other one
 *     above the ground he hung there for ever. Here he falls, and falls the way the game has it;
 *   - nobody vanishes. A beaten man was taken away; now he lies where he fell, out cold (see Moves.leave);
 *   - a web holds. On the phone a man was out of it after a second or two; now only a few are strong enough to
 *     tear it (see Alarm.tears), and the others stay in it.
 */
final class Bodies {
    private Bodies() { }

    private static final int FALLS = 24, WEBBED = 17, DAZED = 18, A_MOMENT = 140, HOLDS = 9000, STAYS_DAZED = 2600;
    private static final Map<Integer, Integer> above = new HashMap<>();                     // clock of one without ground under him -> since when
    private static final Map<Integer, Integer> held = new HashMap<>();                      // whose web was made to hold: webbed, or dazed
    private static final Set<Integer> stood = new HashSet<>();                              // who has had ground under him in this round
    private static Object round;
    static void afresh() { above.clear(); stood.clear(); held.clear(); }

    /** Once in every picture, after all moves. ours: a move of Spider-Man's carries someone right now. */
    static void step(int ms, boolean ours) throws ReflectiveOperationException {
        if (round != Moves.round()) { round = Moves.round(); above.clear(); stood.clear(); held.clear(); }
        for (int i = Moves.boss() ? 1 : 0; i < Moves.count(); i++) {
            if (Game.num("ak", 0) == 4 && i == 3) continue;                                // the story needs him
            int clock = Moves.clockOf(i), x = Moves.placeX(i), y = Moves.placeY(i), doing = Moves.doing(i);
            if (Moves.mood(i) == 9) { if (y > 0) Moves.leave(i); above.remove(clock); continue; }
            web(i, clock, doing);
            if (stands(x, y)) { stood.add(clock); above.remove(clock); continue; }
            if (ours) continue;
            if (!stood.contains(clock) || doing == 19 || doing == FALLS || doing == 26 || doing >= 34 && doing <= 42 || Chiefs.leaps(i) || floor(x, y) < 0) { above.remove(clock); continue; }
            if (above.merge(clock, ms, Integer::sum) < A_MOMENT) continue;
            above.remove(clock);
            ((short[]) Moves.in("h", short[].class).get(null))[i] = (short) y;              // how far he falls is counted from here
            Game.run("e", i, FALLS);
        }
    }

    private static void web(int i, int clock, int doing) throws ReflectiveOperationException {
        if (doing != WEBBED && doing != DAZED || Moves.mood(i) != 8) { held.remove(clock); return; }
        Integer before = held.put(clock, doing);
        if (before != null && before == doing) return;
        if (Alarm.tears(i) || Moves.strong(i)) return;
        Moves.waitsAtLeast(i, doing == WEBBED ? HOLDS : STAYS_DAZED);
    }

    /** Ground under his feet, or under one of them? */
    static boolean stands(int x, int y) throws ReflectiveOperationException {
        return Moves.ground(x, y) || Moves.ground(x - 10, y) || Moves.ground(x + 10, y);
    }

    /** The first floor below that place: a street, a roof, an awning. -1 = there is none. */
    static int floor(int x, int y) throws ReflectiveOperationException {
        int rows = Moves.rows();
        for (int row = Math.max(0, (y + 4) / 22); row < rows; row++) if (Moves.ground(x, row * 22)) return row * 22;
        return -1;
    }
}
