package pc;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.microedition.lcdui.Graphics;

/**
 * The gang leaders: one waits on the way through every level that has no boss of its own. He is one of the game's
 * big men, larger than all others and in colours of his own (see Troopers), with far more strength and moves
 * nobody else has:
 *   - he lowers his head and runs Spider-Man over; against a wall he knocks himself out,
 *   - he leaps at him and shakes the ground: only who stands where he lands is hit, the dust hurts nobody,
 *   - hit too often in a row, he strikes back.
 * Before each of them he crouches and the spider-sense warns. Hit him hard enough then, or web him, and nothing comes
 * of it. Afterwards he is out of breath: that is the moment.
 * Everything works on him a little; webs and takedowns for good once half his strength is gone.
 */
final class Chiefs {
    private Chiefs() { }

    private static final String[] NAMES = {"THE RAM", "QUAKE", "WARLORD"};
    static final int CLOCK = 962;
    private static final int NONE = 0, WARNS = 1, RUNS = 2, LEAPS = 3, STRIKES = 4, RESTS = 5;
    private static final int FLIGHT = 720, HIGH = 105, SPEED = 250, FAR = 110;
    private static final int RUN_HURTS = 70, LEAP_HURTS = 70, BLOW_HURTS = 45;              // of 1024; the game's own bombs take more
    private static int act, next, time, pause, lost, seen, from, to, floor, way, level, calm, shown;
    private static boolean hit, alone;
    private static int full, left;
    private static final List<double[]> waves = new CopyOnWriteArrayList<>();               // x, y, way, how far it has come
    private static final List<double[]> stones = new CopyOnWriteArrayList<>();              // x, y, speed x and y, age, size

    /** A new level: there he is. */
    static void begins(int strength, int in) { clear(); level = in; full = strength; left = strength; pause = 2200; shown = 0; lost = 0; calm = 0; seen = strength; alone = false; }
    static void nobody() { clear(); full = 0; }
    private static void clear() { act = NONE; waves.clear(); stones.clear(); }

    static int look() { return 1 + Math.max(0, level - 3) % NAMES.length; }
    static boolean is(int i) throws ReflectiveOperationException { return full > 0 && i >= 0 && i < Moves.count() && Moves.clockOf(i) == CLOCK; }
    /** Not yet nearly beaten: nothing ends it at one blow. */
    static boolean strong(int i) throws ReflectiveOperationException { return is(i) && Moves.health()[i] * 2 > full; }
    /** Is he in the air, on purpose? */
    static boolean leaps(int i) throws ReflectiveOperationException { return act == LEAPS && is(i); }
    /** The spider-sense. */
    static boolean warns() { return act == WARNS; }
    static boolean drawing() { return full > 0 && (shown > 0 || act != NONE || !waves.isEmpty() || !stones.isEmpty()); }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        if (full == 0) return;
        for (double[] s : stones) {
            s[4] += ms; s[3] += ms * .9; s[0] += s[2] * ms / 1000; s[1] += s[3] * ms / 1000;
            if (s[4] > 460) stones.remove(s);
        }
        int i = Troopers.find(CLOCK);
        if (i < 0 || !Moves.alive(i)) {
            if (left > 0) {                                                                // beaten: he gets some strength back for it
                left = 0;
                shown = 1500;
                Game.setNum("aY", Math.min(1024, Game.num("aY", 0) + (int) Difficulty.by(450, 300, 150)));
                Game.run("x", 400);
            }
            act = NONE;
            waves.clear();
            shown = Math.max(0, shown - ms);
            return;
        }
        left = Math.max(0, Moves.health()[i]);
        int px = Game.num("bb", 0), py = Game.num("bc", 0), x = Moves.placeX(i), y = Moves.placeY(i), far = px - x;
        boolean close = Math.abs(far) < 330 && Math.abs(py - y) < 190;
        shown = close || act != NONE ? 1200 : Math.max(0, shown - ms);
        if (Game.num("U", 0) != 0 || !free) return;                                        // a talk box, or one of Spider-Man's own moves
        wave(ms);
        int doing = Moves.doing(i);
        if (seen > left) { lost += seen - left; calm = 0; } else if ((calm += ms) > 1500) lost = 0;
        seen = left;
        if (Roots.holds(i)) { act = NONE; lost = 0; pause = Math.max(pause, 700); return; }    // his feet are webbed to the ground
        if (act != NONE) { go(i, ms, doing, px, py); return; }
        pause -= ms;
        if (doing > 22 || doing == 17 || doing == 18 || doing == 19 || !close || Game.num("aY", 1) <= 0) return;
        if (pause > 0 || doing == 22) return;
        if (lost > full / 4 && Math.abs(far) < 62 && Math.abs(py - y) < 30) { begin(i, STRIKES, far); return; }
        boolean level = Math.abs(py - y) < 24, straight = way(x, px, y);
        boolean canRun = level && straight && Math.abs(far) > 56, canLeap = straight && Math.abs(far) < 250 && py > y - 130;
        int like = look();
        if (like == 1 && level && Math.abs(far) <= 56) { begin(i, STRIKES, far); return; }
        if (canLeap && (like == 2 || like == 3 && (time & 1) == 0 || !canRun)) begin(i, LEAPS, far);
        else if (canRun) begin(i, RUNS, far);
    }

    /** Floor all the way, and nothing to run into. */
    static boolean way(int x, int to, int y) throws ReflectiveOperationException {
        int s = to > x ? 1 : -1;
        if (!Moves.open(x, to, y)) return false;
        for (int at = x; s * (to - at) >= 0; at += s * 16) if (!Moves.ground(at, y)) return false;
        return true;
    }

    private static void begin(int i, int what, int far) throws ReflectiveOperationException {
        act = WARNS;
        next = what;
        time = 0;
        hit = false;
        lost = 0;
        way = far >= 0 ? 1 : -1;
        from = Moves.placeX(i);
        floor = Moves.placeY(i);
        Game.run("e", i, 0);
        Moves.look(i, way);
    }

    private static void go(int i, int ms, int doing, int px, int py) throws ReflectiveOperationException {
        time += ms;
        boolean air = act == LEAPS;
        if (doing >= 17 && doing != 22 && !air || Moves.thrown(i)) {                       // a web, a throw, he was knocked down
            act = NONE;
            pause = 2600;
            return;
        }
        if (act == RESTS) {
            if (doing != 0 || time > 1600) { act = NONE; if (doing == 0) Moves.again(i); pause = Difficulty.pause((level > 6 ? 2400 : 3000) + (from & 511)); return; }
            Moves.drag(i, Moves.placeX(i), floor);
            Art.still(CLOCK, 109 + time / 170 % 3);
            return;
        }
        if (act == WARNS && lost > full / 12) {                                            // hit hard before he gets going: it comes to nothing
            act = NONE;
            lost = 0;
            pause = 2200;
            Game.run("e", i, 22);
            Alarm.say(i, "ARGH!");
            return;
        }
        if (doing != 0) Game.run("e", i, 0);                                               // once he is on his way blows hurt him, but do not stop him
        Moves.look(i, way);
        int x = Moves.placeX(i);
        if (act == WARNS) {                                                                 // he gathers himself
            int wait = next == STRIKES ? 420 : level > 6 ? 620 : 760;
            Moves.drag(i, from + (time / 45 & 1), floor);
            Art.still(CLOCK, next == STRIKES ? 90 : next == LEAPS ? 103 + time / 110 % 3 : time / 130 % 2 == 0 ? 100 : 99);
            if (next == RUNS && time % 130 < ms) stone(from - way * 14, floor, -way * 70);
            if (time < wait) return;
            act = next;
            time = 0;
            if (act == LEAPS) {
                to = Math.max(from - 240, Math.min(from + 240, px));
                while (to != from && !way(from, to, floor)) to += to > from ? -Math.min(16, to - from) : Math.min(16, from - to);
                dust(from);
            }
            Game.run("g", 7);
            return;
        }
        if (act == RUNS) {
            int ahead = x + way * (int) Math.round((SPEED + (level > 6 ? 40 : 0)) * Math.min(1, .5 + time / 400.0) * ms / 1000);
            Art.still(CLOCK, 20 + time / 48 % 10);
            if (time % 90 < ms) stone(x - way * 10, floor, -way * 60);
            if (!hit && touches(ahead, floor, 24)) { hit = true; strike(RUN_HURTS); }
            if (!Moves.open(ahead, ahead + way * 14, floor)) {                             // into the wall: out cold
                dust(x + way * 12);
                Game.run("x", 350);
                Game.run("g", 9);
                Game.run("g", i, Math.max(1, full / 20));
                if (!Moves.alive(i)) { act = NONE; return; }
                Game.run("e", i, 18);
                Game.run("j", i, 8);
                act = NONE;
                pause = 3200;
                return;
            }
            if (!Moves.ground(ahead + way * 12, floor) || time > 1150 || hit && time > 250 || way * (x - px) > 120) { rest(); return; }
            Moves.drag(i, ahead, floor);
            return;
        }
        if (act == LEAPS) {
            double part = Math.min(1, time / (double) FLIGHT);
            Moves.drag(i, from + (int) Math.round((to - from) * part), floor - (int) Math.round(HIGH * 4 * part * (1 - part)));
            Art.still(CLOCK, part < .25 ? 99 : part < .7 ? 22 : 23);
            if (part < 1) return;
            dust(to);
            Game.run("x", 420);
            Game.run("g", 4);
            if (touches(to, floor, 28)) strike(LEAP_HURTS);
            waves.add(new double[] {to + 16, floor, 1, 0});
            waves.add(new double[] {to - 16, floor, -1, 0});
            for (int n = 0; n < 12; n++) stone(to + n * 7 - 40, floor, (n - 6) * 22);
            rest();
            return;
        }
        Art.still(CLOCK, time < 60 ? 90 : 92);                                             // STRIKES
        Moves.drag(i, from + way * Math.min(22, time / 4), floor);
        if (!hit && time >= 60 && touches(from + way * 34, floor, 34)) { hit = true; strike(BLOW_HURTS); }
        if (time > 300) { act = NONE; Moves.again(i); pause = 2600; }
    }

    private static void rest() { act = RESTS; time = 0; }

    /** Is Spider-Man there? */
    private static boolean touches(int x, int y, int near) throws ReflectiveOperationException {
        return Math.abs(Game.num("bb", 0) - x) < near && Game.num("bc", 0) > y - 46 && Game.num("bc", 0) < y + 40;
    }

    private static void strike(int hard) throws ReflectiveOperationException {
        if (Moves.safe() || Game.ask("j", false)) return;
        Air.mark(Game.num("bb", 0), Game.num("bc", 0) - 34);
        Game.run("g", 9);
        Moves.reel(hard);
    }

    /** Only dust and stones: it hurts nobody. */
    private static void wave(int ms) throws ReflectiveOperationException {
        for (double[] w : waves) {
            double go = ms * .3;
            w[0] += w[2] * go;
            w[3] += go;
            int x = (int) w[0], y = (int) w[1];
            if (w[3] > FAR || !Moves.ground(x, y) || !Moves.open(x, x, y)) { waves.remove(w); continue; }
            if ((int) (w[3] / 14) != (int) ((w[3] - go) / 14)) stone(x, y, w[2] * 30);

        }
    }

    private static void dust(int x) { Moves.dust(x, floor); }
    private static void stone(double x, double y, double fast) { if (stones.size() < 70) stones.add(new double[] {x, y - 3, fast, -90 - Math.abs(x * 7 % 90), 0, 2 + Math.abs(x % 3)}); }

    // ---- what is seen -------------------------------------------------------------------------------------

    static void draw(Graphics g, int leftX, int top) {
        for (double[] w : waves) {
            double fades = 1 - w[3] / (FAR + 60.0);
            for (int n = 0; n < 4; n++) {                                                  // the floor breaks open and closes again
                int x = (int) (w[0] - w[2] * n * 8) - leftX, high = (int) ((20 - n * 5) * fades), y = (int) w[1] - top;
                if (high < 2) continue;
                g.setColor(0x2A1E2C);
                g.fillRect(x - 4, y - high - 1, 9, high + 4);
                g.setColor(n == 0 ? 0xFFE9A8 : n == 1 ? 0xE0A050 : 0x9A6A58);
                g.fillRect(x - 3, y - high, 7, high + 2);
                g.setColor(0xFFFFFF);
                if (n == 0) g.fillRect(x - 1, y - high, 3, 3);
            }
        }
        for (double[] s : stones) {
            int size = (int) s[5];
            g.setColor(0x2A1E2C);
            g.fillRect((int) s[0] - leftX - 1, (int) s[1] - top - 1, size + 2, size + 2);
            g.setColor(s[4] < 160 ? 0xD8C0A8 : 0x8E7688);
            g.fillRect((int) s[0] - leftX, (int) s[1] - top, size, size);
        }
        if (shown <= 0) return;
        int wide = 190, x = (g.getClipWidth() - wide) / 2, y = 24;                          // his name and his strength, as with the bosses
        Game.lettering(16);
        Game.write(g, NAMES[look() - 1], g.getClipWidth() / 2, y - Game.lineHeight() - 1, 17);
        g.setColor(0x000000);
        g.fillRect(x - 2, y - 2, wide + 4, 10);
        g.setColor(0x4A0A0A);
        g.fillRect(x, y, wide, 6);
        g.setColor(left * 2 > full ? 0xE01818 : 0xF0A020);                                 // orange: now he can be finished
        g.fillRect(x, y, Math.max(0, wide * left / full), 6);
        g.setColor(0xFFFFFF);
        g.fillRect(x + wide / 2, y - 1, 1, 8);
    }
}
