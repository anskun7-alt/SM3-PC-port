package pc;

import java.util.ArrayList;
import java.util.List;
import javax.microedition.lcdui.Graphics;

/**
 * Two moves for a crowd.
 * The web blast, red suit only: Up and the takedown button. A web to each of the four nearest, all at once; they stand
 * there wrapped up and dazed for a few seconds. It takes all the web he carries; the WEB bar shows when there is enough again.
 * The leg sweep, both suits: Down and the takedown button. Low, around once; whoever stands right beside him falls on his back.
 */
final class Blast {
    private Blast() { }

    private static final int NONE = 0, BLAST = 1, SWEEP = 2;
    private static final int OUT = 130, WOUND = 420, BLAST_END = 620, HELD = 4200, FAR = 250;
    private static final int LOW = 100, AROUND = 290, SWEEP_END = 440, REACH = 58;
    private static final double FULL = 100, PER_SECOND = 3.4, BLOW = 4;
    private static int move = NONE, time, x, y, lit;
    private static double web = FULL;
    private static short[] health;
    private static Object round;
    private static final List<Integer> caught = new ArrayList<>(), down = new ArrayList<>();

    static boolean busy() { return move != NONE; }
    static void clear() { move = NONE; caught.clear(); }
    private static boolean meter() { return !Moves.black() && Input.ownWeb() && Game.num("ak", 0) > 1; }

    static void fill() { web = FULL; }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        if (round != Moves.round()) { round = Moves.round(); clear(); web = FULL; health = null; }
        fill(ms);
        if (move == BLAST) { blast(ms); return; }
        if (move == SWEEP) { sweep(ms); return; }
        if (!free || Game.num("ak", 0) < 2 || !Input.ownWeb() || !Venom.stands()) return;
        x = Game.num("bb", 0);
        y = Game.num("bc", 0);
        List<Integer> near = near();
        boolean blast = Skills.has(Skills.BLAST), sweeps = Skills.has(Skills.SWEEP), many = blast && !Moves.black() && web >= FULL && near.size() > 2, close = sweeps && beside() > 1;
        if (many) Prompts.offer("Web blast", Prompts.SPECIAL);
        if (close) Prompts.offer("Leg sweep", Prompts.DOWN, Prompts.ACTION);
        if (blast && Buttons.special && !Combos.wants() && !Input.upHeld() && Moves.way() == 0 && !Moves.black() && web >= FULL && !near.isEmpty()) {
            caught.clear();
            caught.addAll(near);
            web = 0;
            begin(BLAST);
            Game.run("g", 7);
        } else if (sweeps && Buttons.hands() && Moves.downHeld() && Art.ready() && beside() > 0) {
            Buttons.handsUsed();
            down.clear();
            begin(SWEEP);
        }
    }

    private static void begin(int what) throws ReflectiveOperationException {
        Buttons.used();
        move = what;
        time = 0;
        Moves.noWeb();
        Game.run("l", Venom.HELD);
        Game.setNum("bk", 0);
    }

    /** It comes back by itself, and a little faster with every blow of his hands. */
    private static void fill(int ms) throws ReflectiveOperationException {
        short[] now = Moves.health();
        boolean before = web >= FULL;
        web = Math.min(FULL, web + PER_SECOND * ms / 1000);
        if (health != null && health.length == now.length && move == NONE)
            for (int i = 0; i < Moves.people(); i++) {
                int lost = health[i] - now[i];
                if (lost > 0 && lost < 300 && Math.abs(Moves.placeX(i) - Game.num("bb", 0)) < 80) web = Math.min(FULL, web + BLOW);
            }
        health = now.clone();
        if (!before && web >= FULL) lit = 900; else if (lit > 0) lit -= ms;
    }

    private static List<Integer> near() throws ReflectiveOperationException {
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < Moves.people(); i++)
            if (Moves.canWeb(i) && Moves.mood(i) != 8 && !Chiefs.is(i) && Math.abs(Moves.placeX(i) - x) < FAR && Math.abs(Moves.placeY(i) - y) < 60 && Moves.line(x, y, Moves.placeX(i), Moves.placeY(i))) all.add(i);
        while (all.size() > 4) {
            int far = all.get(0);
            for (int i : all) if (far(i) > far(far)) far = i;
            all.remove((Integer) far);
        }
        return all;
    }

    /** Enough of them around him for the web blast, and enough web? */
    static boolean crowd() throws ReflectiveOperationException {
        if (web < FULL || !Venom.stands()) return false;
        x = Game.num("bb", 0);
        y = Game.num("bc", 0);
        return near().size() > 2;
    }

    private static int far(int i) throws ReflectiveOperationException { return Math.abs(Moves.placeX(i) - x); }

    private static int beside() throws ReflectiveOperationException {
        int n = 0;
        for (int i = Moves.boss() ? 1 : 0; i < Moves.count(); i++) if (trips(i)) n++;
        return n;
    }

    private static boolean trips(int i) throws ReflectiveOperationException {
        return Moves.canWeb(i) && !Chiefs.is(i) && far(i) < REACH && Math.abs(Moves.placeY(i) - y) < 10;
    }

    private static void blast(int ms) throws ReflectiveOperationException {
        int was = time;
        time += ms;
        if (Game.num("aX", 0) != Venom.HELD) { clear(); return; }                              // he was hit
        Moves.noWeb();
        Moves.pose(time < OUT ? 18 : 59, 0);
        Moves.place(x, y);
        if (was < OUT && time >= OUT) {
            Game.run("g", 9);
            for (int i : caught) if (Moves.canWeb(i)) Game.run("e", i, 17);
        }
        if (was < WOUND && time >= WOUND) {
            boolean[] webbed = (boolean[]) Moves.in("a", boolean[].class).get(null);
            for (int i : caught) {
                if (!Moves.alive(i)) continue;
                webbed[i] = true;
                Game.run("j", i, 8);                                                           // dazed, as the game has it
                Game.run("e", i, 18);
                Moves.waits(i, HELD);
            }
        }
        if (time < BLAST_END) return;
        clear();
        Game.run("l", 0);
    }

    private static void sweep(int ms) throws ReflectiveOperationException {
        time += ms;
        if (Game.num("aX", 0) != Venom.HELD) { clear(); return; }
        Moves.noWeb();
        boolean right = Game.flag("U", false);
        Art.pose(Art.NOBODY);                                                                  // he is drawn with joints, see draw
        if (time >= LOW && time < AROUND) {
            if (time >= (LOW + AROUND) / 2) right = !right;                                    // in front of him first, then behind him
            for (int i = Moves.boss() ? 1 : 0; i < Moves.count(); i++) {
                int dx = Moves.placeX(i) - x;
                if (!trips(i) || down.contains(Moves.clockOf(i)) || Math.abs(dx) > 8 && dx > 0 != right) continue;
                down.add(Moves.clockOf(i));
                if (Fair.blocked(Fair.SWEEP, i)) continue;
                Game.run("g", 9);
                Moves.look(i, right ? -1 : 1);
                Game.run("e", i, 38);
                Game.run("g", i, 25);
            }
        }
        Moves.place(x, y);
        if (time < SWEEP_END) return;
        clear();
        Game.run("l", 0);
    }

    // see Puppet: up, down on one leg, the other one out, around, and up again
    private static final double[][] LEGS = {
        // time   hips      back and head            hands             feet              elbows knees   width of shoulders, hips, body
        {0,    -1, -25,    2, 4, 6, 4,        17, -22,  -16, -23, 12, 3, -12, 3,   -1, 1, 1, -.6,  6.5, 3.5, 1},
        {100,  -3, -14,   14, 24, 32, 12,     12, -6,   -14, -4,  -2, 3,  14, 1,   -1, 1, 1, 1,    5, 3, .95},
        {160,  -4, -13,  -12, -18, -20, 4,    -6, -2,   -20, -2,  -4, 3,  27, 0,   -1, 1, 1, 1,    5, 3, .95},
        {200,  -2, -13,    0, 2, 4, 4,         8, -4,   -14, -3,  -2, 3,   6, 5,   -1, 1, 1, 1,    5, 3, .95},
        {245,   2, -13,   14, 22, 26, 2,      20, -2,     8, -2,   2, 3, -29, 0,   -1, 1, 1, -1,   5, 3, .95},
        {290,   2, -13,   16, 26, 32, 10,     18, -2,     6, -2,   4, 3, -25, 2,   -1, 1, 1, -1,   5, 3, .95},
        {360,   1, -18,   12, 20, 24, 8,      18, -14,  -8, -14,   9, 3, -12, 3,   -1, 1, 1, -.6,  5.5, 3, .95},
        {440,  -1, -25,    2, 4, 6, 4,        17, -22,  -16, -23, 12, 3, -12, 3,   -1, 1, 1, -.6,  6.5, 3.5, 1}};

    static void draw(Graphics g, int left, int top) {
        if (move == SWEEP) { Puppet.draw(g, Puppet.at(LEGS, time), x - left, y - top, Game.flag("U", false) ? 1 : -1, 229, 116, true, true); return; }
        if (move != BLAST) return;
        for (int i : new ArrayList<>(caught)) {
            try {
                int way = Moves.placeX(i) >= x ? 1 : -1, tx = Moves.placeX(i) - left, ty = Moves.placeY(i) - top;
                if (time < WOUND + 60) Webs.shot(g, x - left + way * 14, y - top - 32, tx - way * 6, ty - 30, time / (double) OUT);
                if (time > OUT) Webs.wraps(g, tx, ty, (time - OUT) / 260.0, false, 0);
            } catch (ReflectiveOperationException | RuntimeException e) { return; }
        }
    }

    /** The WEB bar, red suit: in the place where the black suit has its two. */
    static void bar(Graphics g) {
        if (meter()) Spikes.bar(g, 0, web / FULL, "WEB", 0x5A7FB0, 0xE8F0FF, lit > 0);
    }
}
