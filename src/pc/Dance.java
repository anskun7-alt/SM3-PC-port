package pc;

import javax.microedition.lcdui.Graphics;

/**
 * A boss is beaten: before the story goes on, Spider-Man dances. He struts, points with both hands to the
 * left and the right, throws his arms up and swings his hips. All of it is made of his own pictures.
 * The boss stays on the ground until he is done; the takedown or the web button ends it sooner.
 */
final class Dance {
    private Dance() { }

    // animation, step, side (1 as he stands, -1 turned round), how far to the side, how high, thousandths of a second
    private static final int[][] STEPS = {
        {74, 1, 1, 0, 0, 420},
        {4, 1, 1, 4, 0, 130}, {4, 2, 1, 8, 1, 130}, {5, 1, 1, 12, 0, 130}, {2, 2, 1, 15, 0, 130}, {4, 1, 1, 18, 0, 130}, {4, 2, 1, 22, 1, 130}, {5, 1, 1, 26, 0, 130},
        {34, 2, 1, 26, 0, 150}, {39, 2, 1, 28, 0, 260}, {34, 2, 1, 26, 0, 110}, {39, 2, -1, 24, 0, 260}, {34, 2, -1, 26, 0, 110}, {39, 2, 1, 28, 0, 170}, {39, 2, -1, 24, 0, 170},
        {18, 0, 1, 22, 0, 190}, {18, 0, -1, 30, 2, 190}, {18, 0, 1, 22, 0, 190}, {18, 0, -1, 30, 2, 190}, {18, 0, 1, 23, 0, 130}, {18, 0, -1, 29, 2, 130}, {18, 0, 1, 23, 0, 130}, {18, 0, -1, 29, 2, 130},
        {52, 0, 1, 26, 0, 80}, {74, 1, -1, 26, 0, 80}, {52, 0, -1, 26, 0, 80}, {74, 1, 1, 26, 0, 80},
        {18, 0, 1, 24, 0, 190}, {18, 0, -1, 28, 2, 190}, {18, 0, 1, 24, 0, 190}, {39, 2, 1, 28, 0, 380}, {74, 1, 1, 26, 0, 620},
    };
    private static final int WAITS = 3500;
    private static int time = -1, waited, x, y, side, room;
    private static Object done;                                                            // the level it was already danced in
    private static short[] lies;

    static boolean busy() { return time >= 0; }
    static void clear() { time = -1; lies = null; }

    /** The boss lies there and the game would now go on. */
    private static boolean beaten() throws ReflectiveOperationException {
        if (!Moves.boss() || Moves.health()[0] > 0) return false;
        int kind = Game.num("aA", -1), doing = Moves.doing(0);
        return kind == 0 ? doing == 25 : kind == 1 ? doing == 9 : kind == 2 && doing == 48;
    }

    static void step(int ms) throws ReflectiveOperationException {
        if (done == Moves.map() || !beaten()) { if (time >= 0) end(); return; }
        short[] clock = Moves.clock();                                                     // his last animation does not come to its end
        int at = Moves.bossClock() * 8;
        if (lies == null) { lies = java.util.Arrays.copyOfRange(clock, at, at + 8); waited = 0; } else System.arraycopy(lies, 0, clock, at, 8);
        if (time < 0) {
            waited += ms;
            if (waited > WAITS) { end(); return; }
            if (waited < 350 || Venom.busy() || Fury.busy() || Sense.busy() || !Venom.stands()) return;
            x = Game.num("bb", 0);
            y = Game.num("bc", 0);
            if (!Moves.ground(x, y)) return;
            side = Game.flag("U", false) ? 1 : -1;
            Sense.clear();
            for (room = 0; room < 34 && Moves.ground(x + side * (room + 8), y) && Moves.open(x, x + side * (room + 8), y); ) room += 2;
            time = 0;
            Moves.noWeb();
            Game.run("l", Venom.HELD);
            Game.setNum("bk", 0);
        }
        time += ms;
        int left = time, n = 0;
        while (n < STEPS.length && left >= STEPS[n][5]) left -= STEPS[n++][5];
        if (n == STEPS.length || time > 600 && Buttons.takedown() || Game.num("aX", 0) != Venom.HELD) { Buttons.used(); end(); return; }
        int[] s = STEPS[n];
        Moves.noWeb();
        Fury.face(side * s[2]);
        Moves.pose(s[0], s[1], -s[4]);
        Moves.place(x + side * s[3] * room / 34, y);
    }

    private static void end() {
        done = level();
        if (time >= 0 && Game.num("aX", 0) == Venom.HELD) { Fury.face(side); Game.run("l", 0); }
        clear();
    }

    private static Object level() { try { return Moves.map(); } catch (ReflectiveOperationException e) { return null; } }

    /** Music in the air. */
    static void draw(Graphics g, int left, int top) {
        if (time < 900) return;
        for (int i = 0; i < 4; i++) {
            int t = (time + i * 310) % 1240, from = i % 2 == 0 ? -1 : 1;
            if (time - t < 800) continue;
            int px = Game.num("bb", 0) - left + from * (20 + i * 5) + (int) (4 * Math.sin(t / 130.0)), py = y - top - 44 - t / 34;
            for (int pass = 0; pass < 2; pass++) {
                int o = pass == 0 ? 1 : 0;
                g.setColor(pass == 0 ? 0x101020 : t > 1000 ? 0x9AA0C0 : 0xFFFFFF);
                g.fillRect(px - o, py + 7 - o, 4 + 2 * o, 3 + 2 * o);
                g.fillRect(px + 3 - o, py - o, 1 + 2 * o, 9 + 2 * o);
                if (i % 2 == 0) g.fillRect(px + 4 - o, py - o, 3 + 2 * o, 2 + 2 * o);
                else { g.fillRect(px + 3 - o, py - o, 8 + 2 * o, 2 + 2 * o); g.fillRect(px + 10 - o, py - o, 1 + 2 * o, 9 + 2 * o); g.fillRect(px + 7 - o, py + 7 - o, 4 + 2 * o, 3 + 2 * o); }
            }
        }
    }
}
