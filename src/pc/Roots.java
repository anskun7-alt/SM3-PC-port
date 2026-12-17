package pc;

import java.util.HashMap;
import java.util.Map;
import javax.microedition.lcdui.Graphics;

/**
 * The way to beat the big ones: Down and the web button in front of one who is still too strong for a takedown. Two web
 * balls glue his feet to the ground. He cannot walk, shoot or strike, and every blow lands; he pulls at the web, and after
 * a few seconds he has torn it. The next time it takes him a little less.
 */
final class Roots {
    private Roots() { }

    private static final int EVERY = 90, FLIES = 110, BALLS = 2, THROWS = 330, HOLDS = 5200, LEAST = 3000, FAR = 250;
    private static final Map<Integer, int[]> held = new HashMap<>();                        // clock -> time left, where he stands, how long the web has been there
    private static final Map<Integer, Integer> often = new HashMap<>();
    private static Object round;
    private static int time = -1, who, side, x, y;

    static boolean busy() { return time >= 0; }
    static boolean drawing() { return time >= 0 || !held.isEmpty(); }
    static void afresh() { time = -1; held.clear(); often.clear(); }
    static void clear() { time = -1; }
    static boolean holds(int i) throws ReflectiveOperationException { return !held.isEmpty() && held.containsKey(Moves.clockOf(i)); }

    /** The one he would web: big, still strong, in front of him or on the side of the direction held. */
    static int one() throws ReflectiveOperationException {
        int px = Game.num("bb", 0), py = Game.num("bc", 0), way = Moves.way() != 0 ? Moves.way() : Game.flag("U", false) ? 1 : -1, best = -1;
        for (int i = Moves.boss() ? 1 : 0; i < Moves.count(); i++) {
            int ahead = Moves.way() == 0 ? Moves.far(i) : way * (Moves.placeX(i) - px);
            if (ahead < 8 || ahead > FAR || Math.abs(Moves.placeY(i) - py) > 12 || !Moves.canWeb(i) || !Moves.strong(i) || Chiefs.leaps(i) || holds(i) || !Moves.line(px, py, Moves.placeX(i), Moves.placeY(i))) continue;
            if (best < 0 || Moves.far(i) < Moves.far(best)) best = i;
        }
        return best;
    }

    /** Those who are held, in every picture. */
    static void hold(int ms) throws ReflectiveOperationException {
        if (round != Moves.round()) { round = Moves.round(); held.clear(); often.clear(); time = -1; }
        for (var it = held.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            int[] h = e.getValue();
            int i = Troopers.find(e.getKey());
            if (i < 0 || !Moves.alive(i)) { it.remove(); continue; }
            h[0] -= ms;
            h[2] += ms;
            int doing = Moves.doing(i), mood = Moves.mood(i);
            if (h[0] <= 0) {
                it.remove();
                Alarm.torn(i);
                Alarm.say(i, "RAAAH!");
                continue;
            }
            if (doing >= 24 && doing <= 43 || mood == 8 || mood == 9) {                       // thrown over after all, or in the web altogether
                if (doing >= 24 && doing <= 43) it.remove();
                continue;
            }
            ((short[]) Moves.in("k", short[].class).get(null))[i] = (short) h[1];
            if (mood != 6 && doing != 22 && doing != 23) Game.run("j", i, 6);
            if (doing != 0 && doing != 16 && doing != 22 && doing != 23) Game.run("e", i, 0);
            Moves.waits(i, 500);                                                            // he does not get to his own blow
        }
    }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        if (time >= 0) {
            int before = time, i = Troopers.find(who);
            time += ms;
            if (Game.num("aX", 0) != Venom.HELD) { time = -1; return; }
            Body.hold();
            Moves.place(x, y);
            if (before < FLIES && time >= FLIES && i >= 0 && Moves.alive(i)) {
                int n = often.merge(who, 1, Integer::sum);
                held.put(who, new int[] {Math.max(LEAST, HOLDS - (n - 1) * 900), Moves.placeX(i), 0});
                Game.run("g", 9);
                Alarm.say(i, "MY FEET!");
            }
            if (time < THROWS) return;
            time = -1;
            Game.run("l", 0);
            return;
        }
        int now = Game.num("aX", 0);
        if (!free || !Input.ownWeb() || Game.num("ak", 0) < 2 || !(Venom.stands() || now == 40) || Game.flag("X", false)) return;
        int i = one();
        if (i < 0) return;
        Prompts.offer("Web his feet", Prompts.DOWN, Moves.webButton());
        if (!Buttons.web || !Moves.downHeld()) return;
        Buttons.used();
        who = Moves.clockOf(i);
        x = Game.num("bb", 0);
        y = Game.num("bc", 0);
        side = Moves.placeX(i) >= x ? 1 : -1;
        time = 0;
        Game.setFlag("R", false);
        Fury.face(side);
        Body.hold();
        Game.run("g", 7);
    }

    static void draw(Graphics g, int left, int top) {
        try {
            for (var e : held.entrySet()) {
                int i = Troopers.find(e.getKey());
                if (i < 0) continue;
                int[] h = e.getValue();
                double grown = Body.grown(h[2] + FLIES, EVERY, FLIES, BALLS);
                int shake = h[0] < 1500 ? h[2] / 45 % 2 * 2 - 1 : h[2] % 1300 < 220 ? h[2] / 45 % 2 : 0, ex = h[1] - left + shake, feet = Moves.placeY(i) - top;        // he pulls at it, and at the end it gives way
                Webs.put(g, Webs.NET, ex, feet - 4, 1.35 * grown, 1.05 * grown, 0);        // the game's own web on the ground, over his feet
            }
            if (time < 0) return;
            int i = Troopers.find(who);
            if (i >= 0) Body.balls(g, x - left, y - top, side, time, Moves.placeX(i) - side * 4 - left, Moves.placeY(i) - 7 - top, EVERY, FLIES, BALLS);
        } catch (ReflectiveOperationException | RuntimeException e) { time = -1; }
    }
}
