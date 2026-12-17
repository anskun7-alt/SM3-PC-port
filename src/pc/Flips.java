package pc;

import javax.microedition.lcdui.Graphics;

/**
 * The way he moves through the air, as in the films. The red suit is light: layouts backwards, a split, a twist with his
 * arms out. The black one is heavy and fast: double rolls, a corkscrew head first, both hands out like claws. One after the
 * other they are seen when he leaps and when he lets go of a swing.
 * From the swing he also strikes. Punch: red kicks with both feet and flips off his man again; black falls on him with all
 * his weight and drives him into the ground. Web: red webs one from up there, black tears him off his feet.
 */
final class Flips {
    private Flips() { }

    private static final int SHOWS = 560, NONE = 0, FLIES = 1, OFF = 2, REACH = 210, DEEP = 170;
    private static final double[]
            TUCK =   {0, 0, -20,   28, 52, 78, 58,      12, -14,   10, -12,    8, -6,    5, -5,   -1, -1, 1, 1,      3.5, 2.3, .9},
            SPREAD = {0, 0, -22,   -6, -10, -8, 2,      23, -44,  -14, -46,   13, 2,   -12, 4,    -1, 1, 1, 1,       5, 3, .95},
            ARCH =   {0, 0, -24,   -14, -26, -36, -30, -14, -56,  -20, -52,    7, 6,     2, 8,     1, 1, .4, .4,     4, 2.6, .95},
            SPLIT =  {0, 0, -24,   4, 8, 10, 0,         20, -52,  -21, -42,   26, -17, -25, -9,   -1, 1, -.6, 1,     6, 3.5, 1},
            PERCHED = {0, 0, -19,  14, 24, 30, 4,       23, -30,  -19, -34,   11, -1,  -10, -3,   -1, 1, 1.2, -1.2,  6.5, 3.5, 1},
            DIVE =   {0, 0, -24,   2, 2, 2, -14,       -12, -18,  -15, -21,    2, 6,    -3, 7,     1, 1, .3, .3,     4, 2.6, .9},
            CLAWS =  {0, 0, -20,   20, 34, 44, 2,       27, -42,   24, -30,  -12, -2,  -18, -7,   -.8, -1, 1, 1,     5, 3, 1},
            FEET =   {0, -2, -24,  -34, -46, -52, -14, -20, -48,  -26, -38,   27, -26,  26, -20,  1, 1, 1, 1,        4, 2.4, .95};
    /** What he does: the pose at the start and the one at the end; how often he turns (forwards is +), how often he spins around himself. */
    private record Style(double[] from, double[] to, double turns, double twists) { }
    private static final Style[] RED = {new Style(ARCH, PERCHED, -1, 0), new Style(SPLIT, SPREAD, 1, 0), new Style(SPREAD, PERCHED, -1, 1)},
            BLACK = {new Style(TUCK, CLAWS, 2, 0), new Style(DIVE, CLAWS, 1, 2), new Style(CLAWS, TUCK, 1, 0)};

    private static int shown = -1, next, last, side = 1;
    private static Style style;
    private static int move = NONE, time, target, webTime = -1, webTo;
    private static double x, y, vx, vy;
    private static boolean hard, hidden;

    static boolean busy() { return move != NONE; }
    static boolean drawing() { return move != NONE || shown >= 0 || webTime >= 0; }
    static void clear() { move = NONE; shown = webTime = -1; }

    private static boolean swings(int now) { return now == 15 || now == 17; }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        int now = Game.num("aX", 0), before = last;
        last = now;
        if (webTime >= 0 && (webTime += ms) > 260) webTime = -1;
        if (move != NONE) { fly(ms); return; }
        boolean starts = now == 13 && before != 13 || now == 16 && swings(before);
        if (free && starts && Art.ready() && Game.num("ak", 0) > 1) {
            Style[] all = Moves.black() ? BLACK : RED;
            style = all[next++ % all.length];
            shown = 0;
            side = Game.flag("U", false) ? 1 : -1;
        }
        if (shown >= 0) {
            shown += ms;
            boolean air = now == 13 || now == 14 || now == 16 || now == 19;
            if (!free || !air || shown > SHOWS) {
                shown = -1;
                if (hidden && free && now == Game.num("aX", 0)) Game.run("l", now);          // the game draws him again
                hidden = false;
            } else { Art.hide(5); hidden = true; }
        }
        if (!free || !swings(now) || !Input.ownWeb() || Game.num("ak", 0) < 2 || Moves.boss()) return;
        int i = one();
        if (i < 0) return;
        boolean black = Moves.black();
        Prompts.offer(black ? "Swing smash" : "Swing kick", Prompts.ACTION);
        Prompts.offer(black ? "Tear him down" : "Web him", Moves.webButton());
        if (Buttons.web && webTime < 0) {
            Buttons.used();
            webTime = 0;
            webTo = Moves.clockOf(i);
            Game.run("g", 7);
            if (black && !Moves.strong(i)) { Moves.look(i, Game.num("bb", 0) >= Moves.placeX(i) ? 1 : -1); Game.run("e", i, 38); Game.run("g", i, 35); }
            else Game.run("e", i, 17);
            return;
        }
        if (!Buttons.hands()) return;
        Buttons.handsUsed();
        target = Moves.clockOf(i);
        x = Game.num("bb", 0);
        y = Game.num("bc", 0);
        side = Moves.placeX(i) >= x ? 1 : -1;
        time = 0;
        move = FLIES;
        hard = black;
        Game.setFlag("X", false);
        Fury.face(side);
        Body.hold();
        Game.run("g", 8);
    }

    /** The nearest one he can reach from the swing. */
    private static int one() throws ReflectiveOperationException {
        int px = Game.num("bb", 0), py = Game.num("bc", 0), best = -1, least = REACH;
        for (int i = 0; i < Moves.count(); i++) {
            int far = Math.abs(Moves.placeX(i) - px), low = Moves.placeY(i) - py;
            if (far >= least || low < -30 || low > DEEP || !Moves.canWeb(i) || !Moves.line(px, py, Moves.placeX(i), Moves.placeY(i))) continue;
            least = far;
            best = i;
        }
        return best;
    }

    private static void fly(int ms) throws ReflectiveOperationException {
        time += ms;
        if (Game.num("aX", 0) != Venom.HELD && Game.num("aX", 0) != 19) { move = NONE; return; }
        Body.hold();
        double s = ms / 1000.0;
        int i = Troopers.find(target);
        if (move == FLIES) {
            if (i < 0 || !Moves.alive(i) || time > 700) { falls(); return; }
            double tx = Moves.placeX(i) - side * (hard ? 6 : 30), ty = Moves.placeY(i) - (hard ? 22 : 14), dx = tx - x, dy = ty - y, d = Math.hypot(dx, dy), go = (hard ? 560 : 480) * s;
            if (d > go) { x += dx / d * go; y += dy / d * go; Moves.place((int) x, (int) y); return; }
            x = tx;
            y = ty;
            Game.run("g", 9);
            Game.run("x", hard ? 260 : 120);
            boolean strong = Moves.strong(i);
            int way = side, ex = Moves.placeX(i), floor = Moves.placeY(i);
            Moves.look(i, -way);
            Game.run("e", i, strong ? 22 : 38);
            Game.run("g", i, strong ? 40 : hard ? 80 : 65);
            Blood.splash(ex, floor - 30, way, 8, floor);
            if (hard) {                                                                   // into the ground with him, and who stands beside them falls too
                for (int n = 0; n < Moves.count(); n++) {
                    if (Moves.clockOf(n) == target || !Moves.canWeb(n) || Math.abs(Moves.placeX(n) - ex) > 46 || Math.abs(Moves.placeY(n) - floor) > 12) continue;
                    Game.run("e", n, Moves.strong(n) ? 22 : 38);
                    Game.run("g", n, 30);
                }
                Moves.dust(ex, floor);
                Moves.place((int) x, floor);
                move = NONE;
                Game.run("l", 6);
                Game.setNum("bk", 0);
                return;
            }
            move = OFF;
            time = 0;
            vx = -side * 130;
            vy = -300;
            return;
        }
        vy += 900 * s;                                                                     // he flips back off him
        x = Body.inside(x, y - 26, x + vx * s, 16);
        double to = y + vy * s;
        if (vy < 0 && Moves.solid((int) x, (int) to - 54)) { vy = 0; to = y; }
        int floor = vy > 0 ? Bodies.floor((int) x, (int) y - 8) : -1;
        if (floor > 0 && to >= floor) { Moves.place((int) x, floor); move = NONE; Game.run("l", 6); Game.setNum("bk", 0); return; }
        y = to;
        Moves.place((int) x, (int) y);
        if (time > 620) falls();
    }

    private static void falls() throws ReflectiveOperationException {
        move = NONE;
        Game.run("l", 19);
        Game.setNum("bk", 19);
    }

    private static void show(Graphics g, double[] a, double[] b, double part, double turns, double twists, int px, int feet) {
        double open = part < .62 ? 0 : (part - .62) / .38, soft = part * part * (3 - 2 * part);
        open = open * open * (3 - 2 * open);
        double[] v = new double[Puppet.SIZE];
        for (int i = 0; i < v.length; i++) v[i] = a[i] + (b[i] - a[i]) * open;
        double c = Math.cos(soft * twists * Math.PI * 2);
        v[Puppet.WIDE] *= .5 + .5 * Math.abs(c);
        Body.turned(g, v, px, feet - 24, 0, -24, c >= 0 ? side : -side, side * soft * turns * Math.PI * 2, 229, 116);
    }

    static void draw(Graphics g, int left, int top) {
        int px = Game.num("bb", 0) - left, feet = Game.num("bc", 0) - top;
        try {
            if (webTime >= 0) {
                int i = Troopers.find(webTo);
                if (i >= 0) { Webs.shot(g, px + side * 8, feet - 40, Moves.placeX(i) - left, Moves.placeY(i) - 30 - top, webTime / 100.0); if (webTime > 100) Webs.wraps(g, Moves.placeX(i) - left, Moves.placeY(i) - top, (webTime - 100) / 160.0, false, 0); }
            }
        } catch (ReflectiveOperationException | RuntimeException e) { webTime = -1; }
        if (move == FLIES) Body.turned(g, hard ? CLAWS : FEET, px, feet - 24, 0, -24, side, side * (hard ? .9 : .25), 229, 116);
        else if (move == OFF) show(g, ARCH, PERCHED, Math.min(1, time / 600.0), -1, 0, px, feet);
        else if (shown >= 0 && style != null) show(g, style.from, style.to, Math.min(1, shown / (double) SHOWS), style.turns, style.twists, px, feet);
    }
}
