package pc;

import java.util.ArrayList;
import java.util.List;
import javax.microedition.lcdui.Graphics;

/**
 * Jumping and the way from a jump into a blow.
 *
 * The phone's jump drifted along at its top and then dropped like a stone, at full speed from the first moment.
 * Now it is one even arc (see Art for its first half): here the fall begins slowly and gets faster.
 *
 * The punch button in the air did nothing at all. Now he draws back his fist and flies at whoever is in front of
 * him; pressed again, a kick follows. On the ground, with the next enemy a few steps away, he leaps at him first
 * and then hits, where he used to hit the air.
 */
final class Air {
    private Air() { }

    private static final int NONE = 0, PUNCH = 1, KICK = 2, LEAP = 3;
    private static final int WIND = 70, OUT = 250, KICK_WIND = 55, KICK_OUT = 285, STOP = 60, REACH = 50, FALLS = 19, LANDS = 6;
    private static final double HEAVY = 1150, FASTEST = 492;                                // how fast a fall grows, and the game's own speed, in game pixels a second
    private static int move = NONE, time, side, stop, from, to, high;
    private static double x, y, vx, vy;
    private static boolean kicked;
    private static final List<Integer> struck = new ArrayList<>();
    private static final List<int[]> marks = new java.util.concurrent.CopyOnWriteArrayList<>();                             // where a blow landed, and since when

    private static int was, wasX, wasY;                                                     // the picture before
    private static double speedX, speedY, fallen, falling = -1;                             // how he moves; the fall (its speed, -1 = the game's own)
    private static short[] health;

    static boolean busy() { return move != NONE; }
    static boolean drawing() { return !marks.isEmpty(); }
    static void afresh() { clear(); marks.clear(); struck.clear(); }
    static void clear() { move = NONE; falling = -1; }

    // ---- the fall -------------------------------------------------------------------------------------

    /** First thing in every picture: the game has moved him, at full speed; at the beginning of a fall that is too fast. */
    static void fall(int ms, boolean busy) throws ReflectiveOperationException {
        int now = Game.num("aX", 0), px = Game.num("bb", 0), py = Game.num("bc", 0);
        boolean near = Math.abs(px - wasX) < 60 && Math.abs(py - wasY) < 60;
        if (now != FALLS || busy || !Art.jump() || Game.flag("R", false) || !near) falling = -1;
        else {
            if (was != FALLS) { falling = was == 8 ? 170 : was == 10 ? 150 : move == NONE && speedY > 0 ? Math.min(FASTEST, speedY) : 60; fallen = wasY; }
            if (falling >= 0) {
                falling += HEAVY * ms / 1000;
                fallen += falling * ms / 1000;
                if (falling >= FASTEST) falling = -1;
                else if (py > fallen) { py = (int) Math.round(fallen); Moves.place(px, py); }
                else fallen = py;
            }
        }
        if (ms > 0 && near) { speedX = speedX * .5 + .5 * (px - wasX) * 1000 / ms; speedY = speedY * .5 + .5 * (py - wasY) * 1000 / ms; } else speedX = speedY = 0;
        was = now;
        wasX = px;
        wasY = py;
    }

    // ---- the blows ------------------------------------------------------------------------------------

    /** The marks fade. */
    static void old(int ms) {
        for (int[] m : marks) m[2] += ms;
        marks.removeIf(m -> m[2] > 110);
    }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        hands();
        if (move != NONE) { if (move == LEAP) leap(ms); else fly(ms); return; }
        if (!free || !Buttons.hands() || !Art.ready() || Game.num("ak", 0) == 1 || Game.flag("R", false) || Game.flag("al", false) || Game.flag("X", false)) return;
        int now = Game.num("aX", 0);
        if (now == 8 || now == 10 || now == 11 || now == 16 || now == FALLS) begin();
        else if (now <= 5 && Game.num("br", -1) < 0 && Game.num("bs", -1) < 0 && Game.num("bt", -1) < 0) leapAt();
    }

    private static void held() throws ReflectiveOperationException {
        Moves.noWeb();
        Game.run("l", Venom.HELD);
        Game.setNum("bk", 0);
    }

    private static void begin() throws ReflectiveOperationException {
        x = Game.num("bb", 0);
        y = Game.num("bc", 0);
        if (Moves.ground((int) x, (int) y) && speedY >= 0 || floor(y, y + 12) > 0 && speedY >= 0) return;   // nearly down: the usual punch follows
        Buttons.handsUsed();
        side = Moves.way() != 0 ? Moves.way() : Game.flag("U", false) ? 1 : -1;
        Fury.face(side);
        vx = Math.max(-240, Math.min(240, speedX));
        vy = Math.max(-260, Math.min(260, speedY));
        kicked = false;
        blow(PUNCH);
        held();
        fly(0);
    }

    private static void blow(int what) throws ReflectiveOperationException {
        move = what;
        time = stop = 0;
        struck.clear();
        int enemy = next(130, 90);
        if (enemy < 0) { if (side * vx < 130) vx = side * 130; return; }                    // nobody there: a blow into the air
        double rest = Math.max(0, side * (Moves.placeX(enemy) - x) - (what == KICK ? 46 : 34)), high = Moves.placeY(enemy) - 8 - y, in = .17;
        vx = side * Math.min(430, rest / in);
        vy = Math.max(-300, Math.min(450, high / in - HEAVY * .55 * in / 2));
    }

    /** The next one in front of him a blow could reach. */
    private static int next(int far, int off) throws ReflectiveOperationException {
        int best = -1;
        for (int i = 0; i < Moves.people(); i++) {
            int ahead = side * (Moves.placeX(i) - (int) x);
            if (ahead < -8 || ahead > far || Math.abs(Moves.placeY(i) - y) > off || !hittable(i) || !Moves.line((int) x, (int) y, Moves.placeX(i), Moves.placeY(i))) continue;
            if (best < 0 || ahead < side * (Moves.placeX(best) - (int) x)) best = i;
        }
        return best;
    }

    private static boolean hittable(int i) throws ReflectiveOperationException {
        if (!Moves.alive(i) || Game.num("ak", 0) == 4 && i == 3) return false;
        return i == 0 && Moves.boss() ? !Game.ask("k", true) : (Moves.standing(i) || Moves.doing(i) == 22) && !Moves.thrown(i);
    }

    private static void fly(int ms) throws ReflectiveOperationException {
        time += ms;
        if (Game.ask("h", false)) { move = NONE; return; }                                  // he was hit
        if (Game.num("aX", 0) != Venom.HELD) held();                                        // with no floor under him the game lets him fall: not now
        Moves.noWeb();
        boolean kick = move == KICK;
        int wind = kick ? KICK_WIND : WIND, out = kick ? KICK_OUT : OUT;
        if (stop > 0) { stop -= ms; time -= ms; }                                           // the moment a blow lands
        else {
            vy = Math.min(FASTEST, vy + HEAVY * (time < out ? .55 : 1) * ms / 1000);
            double nx = x + vx * ms / 1000, ny = y + vy * ms / 1000;
            int ahead = (int) nx + side * 22;
            if (Moves.solid(ahead, (int) y - 14) || Moves.solid(ahead, (int) y - 34) || ahead < Game.num("au", 0) - 20 || ahead > Game.num("av", 1 << 20) + 20) { nx = x; vx = 0; }
            if (vy < 0 && Moves.solid((int) nx, (int) ny - 52)) { ny = y; vy = 0; }
            int floor = vy > 0 ? floor(y, ny) : -1;
            x = nx;
            if (floor > 0) {
                y = floor;
                Moves.place((int) x, floor);
                move = NONE;
                Game.run("l", LANDS);
                Game.setNum("bk", 0);
                return;
            }
            y = ny;
        }
        if (time < wind) { if (kick) Art.picture(186); else Art.pose(Art.AIR_WIND); }
        else if (time < out) { if (kick) Art.picture(155); else Art.pose(Art.AIR_PUNCH); }
        else Art.picture(kick ? 64 : 120);
        Moves.place((int) Math.round(x), (int) Math.round(y));
        if (time >= wind && time < out) land(kick);
        if (!kicked && !kick && time > wind + 50 && Buttons.hands()) { Buttons.handsUsed(); kicked = true; blow(KICK); return; }
        if (time < out + 60) return;
        move = NONE;                                                                        // the game lets him fall on from here
        Game.run("l", FALLS);
        Game.setNum("bk", FALLS);
        speedY = Math.max(0, vy);
        was = 0;
    }

    /** Floor he falls onto between two heights, or -1. */
    private static int floor(double from, double to) throws ReflectiveOperationException {
        for (int row = ((int) Math.ceil(from / 22)) * 22; row <= to; row += 22)
            for (int dx = -12; dx <= 12; dx += 12) if (Moves.ground((int) x + dx, row) && !Moves.solid((int) x + dx, row - 10)) return row;
        return -1;
    }

    private static void land(boolean kick) throws ReflectiveOperationException {
        for (int i = 0; i < Moves.people(); i++) {
            int ex = Moves.placeX(i), ey = Moves.placeY(i), ahead = side * (ex - (int) x);
            if (struck.contains(i) || ahead < -12 || ahead > REACH || Math.abs(ey - y) > 27 || !hittable(i)) continue;
            struck.add(i);
            stop = STOP;
            vx *= .25;
            vy = Math.min(vy, kick ? -40 : -70);
            mark(ex - side * 8, kick ? (int) y - 4 : (int) y - 35);
            Game.run("g", 9);
            Game.run("x", kick ? 140 : 70);
            Blood.splash(ex, ey - 38, side, kick ? 5 : 3, ey);
            if (i == 0 && Moves.boss()) { Game.run("p", kick ? 30 : 20); continue; }
            Moves.beat(i, side, kick ? 60 : 40, kick);
        }
    }

    // ---- the leap at someone a few steps away ------------------------------------------------------------

    private static void leapAt() throws ReflectiveOperationException {
        x = Game.num("bb", 0);
        y = Game.num("bc", 0);
        side = Moves.way() != 0 ? Moves.way() : Game.flag("U", false) ? 1 : -1;
        int enemy = next(140, 10);
        if (enemy < 0) return;
        int far = side * (Moves.placeX(enemy) - (int) x);
        if (far < 44) return;
        from = (int) x;
        to = Moves.placeX(enemy) - side * 34;
        for (int at = from; side * (to - at) > 0; at += side * 11) if (!Moves.ground(at, (int) y)) return;
        high = Math.min(16, far / 8);
        Buttons.handsUsed();
        Fury.face(side);
        move = LEAP;
        time = 0;
        held();
        leap(0);
    }

    private static void leap(int ms) throws ReflectiveOperationException {
        time += ms;
        if (Game.ask("h", false)) { move = NONE; return; }                                  // he was hit
        if (Game.num("aX", 0) != Venom.HELD) held();                                        // with no floor under him the game lets him fall: not now
        Moves.noWeb();
        int takes = 90 + Math.abs(to - from);
        double part = Math.min(1, time / (double) takes);
        if (part < .28) Art.picture(13); else if (part < .62) Art.picture(128); else Art.pose(Art.AIR_WIND);
        Moves.place((int) Math.round(from + (to - from) * part), (int) Math.round(y - high * Math.sin(part * Math.PI)));
        if (part < 1) return;
        move = NONE;
        Game.run("l", 0);
        Game.run("y");
        if (Game.num("br", -1) < 0) { Buttons.again(); return; }
        Game.run("V");                                                                      // and now the blow: he has drawn back his fist on the way
        if (Game.num("aX", 0) == 38) { short[] c = Moves.clock(); c[42] = c[47] = 2; c[44] = 0; }
    }

    // ---- what is seen -----------------------------------------------------------------------------

    /** The punches of the game itself leave a mark too: somebody close to him loses strength while he hits. */
    private static void hands() throws ReflectiveOperationException {
        short[] now = Moves.health();
        if (health != null && health.length == now.length && Buttons.hits() > 0)
            for (int i = 0; i < Moves.people(); i++) {
                int lost = health[i] - now[i], way = Moves.placeX(i) >= Game.num("bb", 0) ? 1 : -1;
                if (lost > 0 && lost < 300 && Moves.far(i) < 70 && Math.abs(Moves.placeY(i) - Game.num("bc", 0)) < 50) mark(Moves.placeX(i) - way * 8, Moves.placeY(i) - (Buttons.hits() == 3 ? 24 : 36));
            }
        health = now.clone();
    }

    static void mark(int x, int y) { marks.add(new int[] {x, y, 0}); }

    static void draw(Graphics g, int left, int top) {
        for (int[] m : new ArrayList<>(marks)) {
            int t = m[2], px = m[0] - left, py = m[1] - top, in = 2 + t / 12, out = in + 7 - t / 22;
            g.setColor(t < 45 ? 0xFFFFFF : 0xFFE08A);
            for (int d = 0; d < 8; d++) {
                double a = d * Math.PI / 4 + .25, longer = d % 2 == 0 ? 1.35 : 1;
                g.drawLine(px + (int) (Math.cos(a) * in), py + (int) (Math.sin(a) * in), px + (int) (Math.cos(a) * out * longer), py + (int) (Math.sin(a) * out * longer));
            }
            if (t < 40) g.fillRect(px - 2, py - 2, 5, 5);
        }
    }
}
