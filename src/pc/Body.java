package pc;

import java.awt.image.BufferedImage;
import javax.microedition.lcdui.Graphics;

/**
 * Spider-Man at the other end of his web. Whatever hangs on it - a rocket, a bench, a man - he turns with it: he leans
 * against the pull, his feet step around, his hands stay on the web. In the air he turns head over heels with it, and
 * on a wall or under a ceiling he crouches on his feet and works with both hands. All of it is drawn with joints (see Puppet).
 */
final class Body {
    private Body() { }

    private static final int AFTER = 260, BOX = 150;
    private static int time = -1, way, x, y;

    /** Has he just let go of something? His arms and his body follow it for a moment. */
    static boolean busy() { return time >= 0; }
    static void clear() { time = -1; }

    /** He has let go of it, to this side (he stands on the ground). */
    static void follow(int to) throws ReflectiveOperationException {
        time = 0;
        way = to;
        x = Game.num("bb", 0);
        y = Game.num("bc", 0);
        Fury.face(to);
        hold();
    }

    /** Nothing can hit him, and the game draws nobody: he is drawn here. */
    static void hold() throws ReflectiveOperationException {
        Moves.noWeb();
        if (Game.num("aX", 0) != Venom.HELD) { Game.run("l", Venom.HELD); Game.setNum("bk", 0); }
        Art.pose(Art.NOBODY);
    }

    static void step(int ms) throws ReflectiveOperationException {
        if (time < 0) return;
        time += ms;
        if (Game.num("aX", 0) != Venom.HELD) { time = -1; return; }
        if (time >= AFTER) { time = -1; Game.run("l", 0); return; }
        hold();
        Moves.place(x, y);
    }

    private static final double[][] THROWN = {
        // time  hips      back and head           hands              feet             elbows knees    width of shoulders, hips, body
        {0,    0, -24,    6, 12, 16, 4,       22, -38,   16, -36,   13, 3, -14, 3,   -1, -1, 1, 1,    4, 2.5, .9},
        {60,   5, -22,   20, 32, 42, 18,      30, -34,    4, -22,   17, 3, -16, 3,   -1, -1, 1, 1,    4, 2.5, .9},
        {130,  5, -21,   24, 38, 48, 20,      28, -24,   -8, -24,   17, 3, -16, 3,   -1, -1, 1, 1,    4, 2.5, .9},
        {260, -1, -25,    2, 4, 6, 4,         17, -22,  -16, -23,   12, 3, -12, 3,   -1, 1, 1, -.6,   6.5, 3.5, 1}};

    static void draw(Graphics g, int left, int top) {
        if (time >= 0) Puppet.draw(g, Puppet.at(THROWN, time), x - left, y - top, way, 229, 116, true, true);
    }

    /** On the ground with something on his web, which is there (from his feet); the answer is where his hand is. pull: 0 = it only lies there, 1 = it flies around him. */
    static int[] swings(Graphics g, double x, double feet, double tx, double ty, double pull, boolean web) {
        int side = tx >= 0 ? 1 : -1;
        double far = Math.min(1, Math.abs(tx) / 44), lean = far * pull, low = Math.max(0, Math.min(1, (ty + 20) / 20));
        double[] v = new double[Puppet.SIZE];
        v[Puppet.HIPS_X] = -1 - 4 * lean; v[Puppet.HIPS_Y] = -24 + 3 * lean + 4 * low;
        v[Puppet.BELLY] = 3 - 14 * lean + 12 * low; v[Puppet.WAIST] = 4 - 22 * lean + 18 * low; v[Puppet.CHEST] = 5 - 26 * lean + 24 * low; v[Puppet.HEAD] = 4 - 8 * lean + 14 * low;
        double sx = -3 - 10 * lean + 7 * low, sy = -42 + 3 * lean + 8 * low, dx = Math.abs(tx) - sx, dy = ty - sy, d = Math.max(1, Math.hypot(dx, dy));
        v[Puppet.HAND_X] = sx + dx / d * 22; v[Puppet.HAND_Y] = sy + dy / d * 22;
        v[Puppet.HAND2_X] = sx + dx / d * 16; v[Puppet.HAND2_Y] = sy + dy / d * 16 + 2;
        v[Puppet.FOOT_X] = 6 + 9 * far; v[Puppet.FOOT_Y] = 3; v[Puppet.FOOT2_X] = -6 - 9 * far; v[Puppet.FOOT2_Y] = 3;
        v[Puppet.ELBOW] = v[Puppet.ELBOW2] = -1; v[Puppet.KNEE] = 1; v[Puppet.KNEE2] = far > .5 ? 1 : -1;
        v[Puppet.SHOULDERS] = 6.5 - 3 * far; v[Puppet.HIPS] = 3.5 - 1.2 * far; v[Puppet.WIDE] = 1 - .12 * far;
        Puppet.draw(g, v, x, feet, side, far > .45 ? 229 : 222, 116, true, true);
        if (web) Webs.string(g, (int) (x + side * v[Puppet.HAND_X]), (int) (feet + v[Puppet.HAND_Y]), (int) (x + tx), (int) (feet + ty));
        return new int[] {(int) (x + side * v[Puppet.HAND_X]), (int) (feet + v[Puppet.HAND_Y])};
    }

    /** In the leap, with something heavy on the web: both hands hold it, the legs are pulled along. The answer is where his hands are. */
    static int[] slings(Graphics g, double x, double feet, int side, double tx, double ty) {
        double sx = 2, sy = -38, dx = side * (tx - x) - sx, dy = ty - feet - sy, d = Math.max(1, Math.hypot(dx, dy)), front = Math.max(-1, Math.min(1, dx / d));
        double[] v = {0, 0, -24,   8 - 26 * front, 10 - 36 * front, 12 - 42 * front, 6 - 10 * front,   sx + dx / d * 20, sy + dy / d * 20, sx + dx / d * 17 - 3, sy + dy / d * 17 + 2,
                12 - 16 * front, -2, -8 - 8 * front, -8,   -1, -1, 1, 1,   4, 2.6, .92};
        Puppet.draw(g, v, x, feet, side, 229, 116, true, true);
        return new int[] {(int) (x + side * v[Puppet.HAND_X]), (int) (feet + v[Puppet.HAND_Y])};
    }

    /** The last place on the way there that is not in a wall: whatever swings around him stays out of them. half: how wide it is. */
    static double inside(double from, double y, double to, double half) throws ReflectiveOperationException {
        int way = to >= from ? 1 : -1;
        double at = from;
        while (way * (to - at) > 0) {
            double next = way * (to - at) > 6 ? at + way * 6 : to;
            if (Moves.solid((int) (next + way * half), (int) y)) return at;
            at = next;
        }
        return to;
    }

    /** The same upwards: not through the ceiling. */
    static double below(double x, double from, double to, double half) throws ReflectiveOperationException {
        double at = from;
        while (at > to) {
            double next = Math.max(to, at - 6);
            if (Moves.solid((int) x, (int) (next - half))) return at;
            at = next;
        }
        return to;
    }

    /** In the air and the thing is close: he turns on the spot, and his foot sends it back. part 0 to 1. */
    static void kicks(Graphics g, double x, double feet, int side, double part) {
        double[] a = {0, 0, -22,   16, 26, 34, 22,   10, -24,   -6, -26,    8, -8,   6, -6,   -1, -1, 1, 1,   4, 2.4, .9},
                b = {0, -4, -24,   -34, -46, -52, -20,   -18, -50,   -30, -32,   27, -30,   4, -6,   -1, -1, 1, 1,   4, 2.4, .9}, v = new double[Puppet.SIZE];
        double out = Math.max(0, Math.min(1, (part - .55) / .3));
        out = out * out * (3 - 2 * out);
        for (int i = 0; i < v.length; i++) v[i] = a[i] + (b[i] - a[i]) * out;
        double c = Math.cos(Math.min(1, part / .6) * Math.PI * 2);                                  // once around himself before it
        v[Puppet.WIDE] *= .55 + .45 * Math.abs(c);
        Puppet.draw(g, v, x, feet, c >= 0 ? side : -side, 229, 116, true, true);
    }

    /** In the air: rolled up, or (open 0 to 1) stretched out again, turned so far around his belly. */
    static void flips(Graphics g, double x, double feet, int side, double turn, double open, double tx, double ty, boolean web) {
        double[] a = {0, 0, -20,   28, 52, 78, 58,   12, -14,   10, -12,    8, -6,   5, -5,   -1, -1, 1, 1,   3.5, 2.3, .9},
                b = {0, 0, -22,   -6, -10, -8, 2,   23, -44,  -14, -46,   13, 2, -12, 4,   -1, 1, 1, 1,   5, 3, .95}, v = new double[Puppet.SIZE];
        for (int i = 0; i < v.length; i++) v[i] = a[i] + (b[i] - a[i]) * open;
        double cx = x, cy = feet - 24;
        turned(g, v, cx, cy, 0, -24, side, turn, 229, 116);
        if (!web) return;
        double hx = side * v[Puppet.HAND_X], hy = v[Puppet.HAND_Y] + 24, c = Math.cos(turn), s = Math.sin(turn);
        Webs.string(g, (int) (cx + hx * c - hy * s), (int) (cy + hx * s + hy * c), (int) tx, (int) ty);
    }

    /** The figure turned around one of its points (px, py from the feet), which lies at x, y. */
    static void turned(Graphics g, double[] v, double x, double y, double px, double py, int side, double turn, int head, int hand) {
        if (g.onScreen() && Glide.move(g, 2, 1, Glide.turned(Puppet.rig(g, v, side, head, hand, hand), side * px, py, turn, 0, 0), x, y, turn)) return;
        BufferedImage p = g.render(BOX, BOX, on -> Puppet.draw(on, v, BOX / 2.0 - side * px, BOX / 2.0 - py, side, head, hand, true, true));
        g.hang(p, x + Math.sin(turn) * BOX / 2, y - Math.cos(turn) * BOX / 2, BOX, BOX, turn);
    }

    /** On the ground, low, both hands out: one web after the other, from the left and from the right hand. part: how far the two webs have come, 0 = none. */
    static void shoots(Graphics g, double x, double feet, int side, int time, double tx, double ty, double part) {
        double beat = Math.sin(time / 45.0), in = Math.min(1, time / 70.0), low = Math.max(0, Math.min(1, (ty - feet + 34) / 30));
        double sx = 5 + 3 * low, sy = -38 + 5 * low, dx = Math.max(8, side * (tx - x) - sx), dy = ty - feet - sy, d = Math.hypot(dx, dy);
        double[] v = {0, 1, -21 - 3 * (1 - in), 8 + 8 * low, 14 + 12 * low, 18 + 16 * low, 4 + 14 * low, sx + dx / d * (19 + 3 * beat), sy + dy / d * (19 + 3 * beat), sx + dx / d * (19 - 3 * beat) - 2, sy + dy / d * (19 - 3 * beat) + 5,
                15, 3, -13, 3, -1, -1, 1, 1, 4, 2.6, .9};
        Puppet.draw(g, v, x, feet, side, 229, 116, true, true);
        if (part <= 0) return;
        Webs.shot(g, (int) (x + side * v[Puppet.HAND_X]), (int) (feet + v[Puppet.HAND_Y]), (int) tx, (int) ty - 5, part);
        Webs.shot(g, (int) (x + side * v[Puppet.HAND2_X]), (int) (feet + v[Puppet.HAND2_Y]), (int) tx, (int) ty + 5, part * .9 + (part >= 1 ? .1 : 0));
    }

    /**
     * The same stance, but web balls instead of strings: one after the other, from the left and from the right hand. Each one
     * flies, and bursts on him. every: the time between two of them; flight: how long one is on its way; count: how many.
     */
    static void balls(Graphics g, double x, double feet, int side, int time, double tx, double ty, int every, int flight, int count) {
        int n = Math.max(0, Math.min(count - 1, time / every)), in = time - n * every;
        double kick = Math.exp(-in / 85.0), low = Math.max(0, Math.min(1, (ty - feet + 34) / 30)), beat = n % 2 == 0 ? kick : -kick;
        double sx = 5 + 3 * low, sy = -38 + 5 * low, dx = Math.max(8, side * (tx - x) - sx), dy = ty - feet - sy, d = Math.hypot(dx, dy);
        // one arm goes out with the ball while the other is drawn back to the chest, and his whole body turns with them
        double near = 14.5 + 8.5 * beat, off = 14.5 - 8.5 * beat, done = Math.max(0, Math.min(1, (time - (count - 1) * every - 150) / 160.0));
        double[] v = {0, 2 - 2.5 * kick + 1.5 * beat, -21 + 1.5 * kick, 8 + 8 * low + 3 * beat, 14 + 12 * low + 5 * beat, 18 + 16 * low + 7 * beat, 4 + 14 * low, sx + dx / d * near, sy + dy / d * near + 3 * (1 - beat), sx + dx / d * off - 2, sy + dy / d * off + 2 + 3 * (1 + beat),
                15, 3, -13, 3, -1, -1, 1, 1, 4 + 1.5 * beat, 2.6, .9};
        if (done > 0) v = Combos.mix(v, Combos.STANDS, done);                                // the last one has left his hand: he stands up again
        Puppet.draw(g, v, x, feet, side, 229, 116, true, true);
        for (int i = 0; i < count; i++) {
            double t = time - i * every;
            if (t < 0 || t > flight + 120) continue;
            int h = i % 2 * 2;
            double hx = x + side * (v[Puppet.HAND_X + h] + 3), hy = feet + v[Puppet.HAND_Y + h], ex = tx, ey = ty + (i * 7 % 3 - 1) * 8, part = t / flight, turn = Math.atan2(ey - hy, ex - hx);
            if (part < 1) {
                double bx = hx + (ex - hx) * part, by = hy + (ey - hy) * part;
                for (int k = 1; k <= 2; k++) if (Math.hypot(bx - hx, by - hy) > k * 10) Webs.put(g, Webs.DROP, bx - Math.cos(turn) * k * 10, by - Math.sin(turn) * k * 10 + (k == 1 ? 2 : -2), 1.1 - k * .2, t / 50);
                Webs.put(g, Webs.BALL, bx, by, 1.15, turn);
            } else {                                                                          // it bursts
                double out = (t - flight) / 120;
                for (int k = 0; k < 6; k++) { double a = k * Math.PI / 3 + i; Webs.put(g, Webs.DROP, ex + Math.cos(a) * 16 * out, ey + Math.sin(a) * 12 * out, 1.2 - out * .7, a); }
            }
        }
    }

    /** How much web has grown on the one the balls hit: a step with every ball, which spreads in a moment. 0 to 1. */
    static double grown(int time, int every, int flight, int count) {
        double sum = 0;
        for (int i = 0; i < count; i++) { double in = Math.max(0, Math.min(1, (time - i * every - flight) / 110.0)); sum += 1 - (1 - in) * (1 - in); }
        return sum / count;
    }

    /** Someone else pulls at his web: he flies after it, both arms stretched out, his legs behind him. */
    static void pulled(Graphics g, double x, double feet, double tx, double ty) {
        int side = tx >= x ? 1 : -1;
        double dx = side * (tx - x), dy = ty - feet + 38, d = Math.max(1, Math.hypot(dx, dy)), ux = dx / d, uy = dy / d, lean = Math.toDegrees(Math.atan2(ux, -uy));
        lean = Math.min(130, lean);
        double[] v = {0, 0, -24,   lean * .5, lean * .62, lean * .74, lean * .5,   ux * 20 + 6, -38 + uy * 20 + 4, ux * 18 + 3, -38 + uy * 18 + 8,
                -14 * ux, -24 + 22 * Math.max(.2, 1 - uy) - 8 * uy, -20 * ux, -24 + 18 * Math.max(.2, 1 - uy) - 12 * uy,   -1, -1, 1, 1,   4, 2.6, .9};
        Puppet.draw(g, v, x, feet, side, 229, 116, true, true);
        Webs.string(g, (int) (x + side * v[Puppet.HAND_X]), (int) (feet + v[Puppet.HAND_Y]), (int) tx, (int) ty);
    }

    /** Does he hang on a wall or under a ceiling, and not move? */
    static boolean hangs() {
        int now = Game.num("aX", 0);
        return Game.flag("R", false) && (Game.flag("S", false) ? now == 0 || now == 2 : now == 1 || now == 3);
    }

    /** The surface he hangs on: how far he is turned. */
    private static double turn() { return Game.flag("S", false) ? Math.PI : Game.flag("T", false) ? -Math.PI / 2 : Math.PI / 2; }
    private static int wallX() { return Game.flag("S", false) ? Game.num("bb", 0) : Game.num("bb", 0) + (Game.flag("T", false) ? WALL : -WALL); }
    private static final int WALL = 20;

    private static boolean clung, was;

    /** Around every step of the moves: once he is no longer drawn here, the game draws him again. */
    static void before() { was = clung; clung = false; }
    static void after() {
        if (was && !clung && Game.flag("R", false) && Game.num("aX", 0) <= 3) Game.run("l", Game.num("aX", 0));
    }

    /** On a wall or under a ceiling he is drawn here until the next picture, and stays where he is. */
    static void clings(int atX, int atY) throws ReflectiveOperationException {
        clung = true;
        Moves.noWeb();
        Moves.place(atX, atY);
        Art.hide(5);
    }

    /**
     * He crouches there on his feet, both hands at the webs. tx, ty: where the thing is (on the screen). part: how far the two webs
     * have come; haul: he pulls, one hand after the other (a time), or 0.
     */
    static void cling(Graphics g, int left, int top, double tx, double ty, double part, int haul, double wide) {
        double turn = turn(), c = Math.cos(turn), s = Math.sin(turn), ax = wallX() - left, ay = Game.num("bc", 0) - top - (Game.flag("S", false) ? 0 : 8);
        double wx = tx - ax, wy = ty - ay, lx = wx * c + wy * s, ly = -wx * s + wy * c;                   // the same place, seen from his feet
        double[] v = {0, 0, -12,   0, 0, 0, 0,   0, 0, 0, 0,   12, 3, -12, 3,   -.7, .7, 1, -1,   6.5, 3.5, 1};
        double bend = Math.max(-38, Math.min(38, Math.toDegrees(Math.atan2(lx, Math.max(10, -ly)))));
        v[Puppet.BELLY] = bend * .3; v[Puppet.WAIST] = bend * .55; v[Puppet.CHEST] = bend * .75; v[Puppet.HEAD] = bend * .8;
        double pull = haul > 0 ? Math.sin(haul / 70.0) : 0;
        v[Puppet.HIPS_Y] += haul > 0 ? Math.abs(pull) * 2 : 0;
        double[][] from = {{7 + bend * .18, -29}, {-7 + bend * .18, -29}};
        for (int h = 0; h < 2; h++) {
            double dx = lx - from[h][0], dy = ly - from[h][1], d = Math.max(1, Math.hypot(dx, dy)), out = haul > 0 ? 16 + (h == 0 ? 6 : -6) * pull : 22;
            v[Puppet.HAND_X + 2 * h] = from[h][0] + dx / d * out;
            v[Puppet.HAND_Y + 2 * h] = from[h][1] + dy / d * out;
        }
        turned(g, v, ax, ay, 0, 0, 1, turn, 222, 116);
        for (int h = 0; h < 2; h++) {
            double hx = v[Puppet.HAND_X + 2 * h], hy = v[Puppet.HAND_Y + 2 * h], sx = ax + hx * c - hy * s, sy = ay + hx * s + hy * c, off = (h == 0 ? 1 : -1) * wide;
            if (part > 0) Webs.shot(g, (int) sx, (int) sy, (int) (tx + off * c), (int) (ty + off * s), part);
        }
    }
}
