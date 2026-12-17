package pc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.microedition.lcdui.Graphics;

/**
 * Webbing someone up is not silent any more. A web holds nearly everyone; only one man in twelve, later on in the game,
 * tears it while he still has all his strength, and calls the others. And whoever sees a man being webbed up calls too:
 * those who hear it come running, and pass it on once.
 */
final class Alarm {
    private Alarm() { }

    private static final int SEES = 250, HEARS = 270, AWAKE = 11000, LEVELS = 60;              // game pixels, thousandths of a second
    private static final class Call { int clock, wait, round; boolean shouts; Call(int clock, int wait, int round, boolean shouts) { this.clock = clock; this.wait = wait; this.round = round; this.shouts = shouts; } }
    private static final List<Call> calls = new ArrayList<>();
    private static final Map<Integer, int[]> awake = new HashMap<>();                          // clock -> time left, his own sight
    private static final class Say { int clock, age; String words; Say(int clock, String words) { this.clock = clock; this.words = words; } }
    private static final List<Say> shouts = new CopyOnWriteArrayList<>();
    private static final List<double[]> threads = new CopyOnWriteArrayList<>();                // torn web: place, speed, age
    private static Object round;

    static void clear() { calls.clear(); awake.clear(); shouts.clear(); threads.clear(); }
    static boolean drawing() { return !shouts.isEmpty() || !threads.isEmpty(); }

    /** Is he one of those who tear the web, and still strong enough for it? */
    static boolean tears(int i) throws ReflectiveOperationException {
        if (Moves.boss() || Game.num("ak", 0) < 5 || Moves.kind(i) == 2) return false;         // the big ones have a rule of their own
        return Moves.health()[i] * 4 > Moves.full(i) * 3 && Math.floorMod(Moves.clockOf(i) * 13 + 7, 12) == 0;
    }

    /** He has torn it: the threads fly, he shouts and goes for Spider-Man. */
    static void torn(int i) throws ReflectiveOperationException {
        int x = Moves.placeX(i), y = Moves.placeY(i);
        for (int k = 0; k < 14; k++) threads.add(new double[] {x + k * 7 % 17 - 8, y - 12 - k * 11 % 34, (k % 2 == 0 ? 1 : -1) * (40 + k * 37 % 110), -50 - k * 53 % 130, 0});
        Game.run("g", 9);
        Moves.look(i, Game.num("bb", 0) >= x ? 1 : -1);
        Game.run("j", i, 3);
        shout(i, 0);
    }

    /** Someone was webbed up here. Who has seen it? (He himself is gone for the game.) */
    static void seen(int victim, int x, int y) throws ReflectiveOperationException {
        if (Moves.boss() || Game.num("ak", 0) < 2) return;
        for (int i = 0; i < Moves.count(); i++) {
            if (i == victim || !free(i)) continue;
            int dx = x - Moves.placeX(i), far = Math.abs(dx);
            if (far > SEES || Math.abs(Moves.placeY(i) - y) > LEVELS || far > 60 && Moves.looksRight(i) != dx > 0) continue;
            if (!Moves.line(Moves.placeX(i), Moves.placeY(i) - 34, x, y - 34)) continue;
            calls.add(new Call(Moves.clockOf(i), 260 + far, 0, true));
        }
    }

    /** He has lost his weapon, and everyone hears of it. */
    static void all(int i, String words) throws ReflectiveOperationException {
        say(i, words);
        int x = Moves.placeX(i), y = Moves.placeY(i);
        for (int n = 0; n < Moves.count(); n++) {
            int far = Math.abs(Moves.placeX(n) - x);
            if (free(n) && far < 460 && Math.abs(Moves.placeY(n) - y) < 2 * LEVELS && !awake.containsKey(Moves.clockOf(n))) calls.add(new Call(Moves.clockOf(n), 200 + far, 1, n != i));
        }
    }

    /** Has someone warned him? */
    static boolean called(int i) throws ReflectiveOperationException { return awake.containsKey(Moves.clockOf(i)); }

    /** Does he look out for Spider-Man, or fight him already? Then nothing that needs surprise works on him. */
    static boolean alerted(int i) throws ReflectiveOperationException {
        int mood = Moves.mood(i);
        return awake.containsKey(Moves.clockOf(i)) || mood >= 3 && mood <= 7;
    }

    /** Awake, on his feet, and with nothing better to do? */
    private static boolean free(int i) throws ReflectiveOperationException {
        return Moves.alive(i) && Moves.mood(i) <= 2 && Moves.standing(i) && Moves.doing(i) != 19 && !Chiefs.is(i) && !(Game.num("ak", 0) == 4 && i == 3);
    }

    /** Is he saying something right now? Then no button is shown on top of it. */
    static boolean says(int i) throws ReflectiveOperationException {
        int clock = Moves.clockOf(i);
        for (Say s : shouts) if (s.clock == clock) return true;
        return false;
    }

    /** A few words over his head. */
    static void say(int i, String words) throws ReflectiveOperationException {
        int clock = Moves.clockOf(i);
        shouts.removeIf(s -> s.clock == clock);
        shouts.add(new Say(clock, words));
    }

    private static void shout(int i, int round) throws ReflectiveOperationException {
        int clock = Moves.clockOf(i), x = Moves.placeX(i), y = Moves.placeY(i);
        say(i, i % 2 == 0 ? "HEY!" : "OVER HERE!");
        if (round > 1) return;
        for (int n = 0; n < Moves.count(); n++) {
            int far = Math.abs(Moves.placeX(n) - x);
            if (n == i || !free(n) || far > HEARS || Math.abs(Moves.placeY(n) - y) > 2 * LEVELS || awake.containsKey(Moves.clockOf(n))) continue;
            calls.add(new Call(Moves.clockOf(n), 380 + far * 2, round + 1, round == 0));
        }
    }

    static void step(int ms) throws ReflectiveOperationException {
        if (round != Moves.round()) { round = Moves.round(); clear(); }
        for (Say s : shouts) if ((s.age += ms) > 900) shouts.remove(s);
        for (double[] t : threads) {
            t[4] += ms;
            t[3] += .42 * ms;
            t[0] += t[2] * ms / 1000;
            t[1] += t[3] * ms / 1000;
            if (t[4] > 620) threads.remove(t);
        }
        for (Call c : new ArrayList<>(calls)) {
            if ((c.wait -= ms) > 0) continue;
            calls.remove(c);
            int i = Troopers.find(c.clock);
            if (i < 0 || !free(i)) continue;
            short[] sight = (short[]) Moves.in("q", short[].class).get(null);
            awake.putIfAbsent(c.clock, new int[] {AWAKE, sight[i]});
            sight[i] = (short) Math.max(sight[i], 420);                                        // he knows now where to look
            Moves.look(i, Game.num("bb", 0) >= Moves.placeX(i) ? 1 : -1);
            Game.run("j", i, 3);
            if (c.shouts) shout(i, c.round);
        }
        for (var it = awake.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if ((e.getValue()[0] -= ms) > 0) continue;
            int i = Troopers.find(e.getKey());
            if (i >= 0) ((short[]) Moves.in("q", short[].class).get(null))[i] = (short) e.getValue()[1];
            it.remove();
        }
    }

    static void draw(Graphics g, int left, int top) {
        try {
            for (double[] t : threads) Webs.put(g, Webs.DROP, t[0] - left, t[1] - top, 1.2, t[4] / 90);
            Game.lettering(16);
            for (Say s : shouts) {
                int i = Troopers.find(s.clock);
                if (i < 0) continue;
                Bubble.draw(g, s.words, Moves.placeX(i) - left, Moves.placeY(i) - top - 66, s.age);
            }
        } catch (ReflectiveOperationException | RuntimeException e) { clear(); }
    }
}
