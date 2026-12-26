package pc;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.microedition.lcdui.Graphics;

/**
 * Spider-Man between two of his pictures. The game shows one fixed picture after the other, each for up to a tenth of a
 * second and more, and at sixty pictures a second that looks stiff. Every one of them is put together from the same small
 * pieces, so each is a skeleton: three pieces of the body, the head, two arms and two legs with their joints. Here the
 * skeleton glides from one picture to the next and is there exactly when the game shows it: nothing comes later than before.
 * The figure with joints (Puppet) and the whole pictures of the flips (Sprite) go through here too, so that he glides into
 * every move and out of it again. And there is only ever one of him: when the game has drawn him, nobody else does.
 */
final class Glide {
    private Glide() { }

    // what a skeleton is made of: body (0 hips, 1 belly, 2 chest, 3 head): x, y, turn. Then arms 0 1 and legs 2 3: start x y, turn and length of the
    // upper bone, step to the lower one x y, its turn and length, step to the hand or foot x y, and how that is turned
    private static final int LIMB = 12, EACH = 11, ALL = LIMB + 4 * EACH, SIZE = ALL + 3, END = 16;           // and last what he holds: x, y, turn
    private static final int[] TURNS = {2, 5, 8, 11, LIMB + 2, LIMB + 6, LIMB + 10, LIMB + 13, LIMB + 17, LIMB + 21, LIMB + 24, LIMB + 28, LIMB + 32, LIMB + 35, LIMB + 39, LIMB + 43, ALL + 2};
    private static final boolean[] TURN = new boolean[SIZE];
    static { for (int t : TURNS) TURN[t] = true; }

    /** One small picture of it. role: 0-3 body, 4 + 3 x limb + 0 upper, 1 lower, 2 hand or foot; END and more: sticks to that joint. */
    static final class Part {
        int id, flip, role;
        double cx, cy, sx, sy, ex, ey, th, len;                                              // its middle, its two ends (from his feet), how it is turned as it is drawn
        Part copy() { Part p = new Part(); p.id = id; p.flip = flip; p.role = role; p.cx = cx; p.cy = cy; p.sx = sx; p.sy = sy; p.ex = ex; p.ey = ey; p.th = th; p.len = len; return p; }
    }

    static final class Rig {
        final List<Part> parts = new ArrayList<>();
        double[] v = new double[SIZE];
        final boolean[] has = new boolean[END];
        Layout lay;
        boolean armed, sparks;                                                              // holds something; is there fire or a shell in the picture?

        Rig like() { Rig t = new Rig(); System.arraycopy(has, 0, t.has, 0, END); t.lay = lay; t.armed = armed; t.sparks = sparks; return t; }
    }

    private static final int ARM = 0, FORE = 1, HAND = 2, THIGH = 3, SHIN = 4, FOOT = 5, BODY = 6, HEAD = 7, SCRAP = 8, HELD = 9, SPARK = 10, JOINT = 11, WEAPON = 50;

    /** Someone's small pictures: which of them is what. */
    static final class Layout {
        static final int HIM = 0, MAN = 1, BIG_MAN = 2;
        /** Up to which number, what. */
        private static final int[][] WHAT = {
            {13, THIGH, 26, SHIN, 73, FOOT, 76, JOINT, 99, ARM, 115, FORE, 132, HAND, 221, BODY, 242, HEAD, 9999, SCRAP},
            {14, THIGH, 26, SHIN, 27, BODY, 37, JOINT, 54, FOOT, 72, ARM, 89, FORE, 90, JOINT, 93, HAND, 106, HELD, 134, BODY, 148, HEAD, 9999, SPARK},
            {14, THIGH, 26, SHIN, 27, BODY, 42, FOOT, 53, ARM, 70, FORE, 71, JOINT, 75, HAND, 93, HELD, 122, BODY, 136, HEAD, 9999, SPARK}};

        final Object[] all;
        final int kind;
        private final Map<Integer, BufferedImage> pictures = new HashMap<>();
        private final Map<Integer, double[]> ends = new HashMap<>();
        private final Map<Long, Rig> rigs = new HashMap<>();
        private int scale;

        Layout(Object[] all, int kind) { this.all = all; this.kind = kind; }

        int what(int id) { int[] w = WHAT[kind]; int i = 0; while (id > w[i]) i += 2; return w[i + 1]; }

        /** His own pictures have their own place (see Webs); those of the others in the colours of the one who is drawn now. */
        BufferedImage picture(Graphics g, int id) {
            if (all == Webs.his()) return Webs.picture(g, id);
            if (scale != g.detail()) { scale = g.detail(); pictures.clear(); }
            int key = id + (Troopers.dye() + 2) * 1000;
            if (pictures.containsKey(key)) return pictures.get(key);
            BufferedImage p = null;
            try {
                int[] m = Game.measure(all[id]);
                p = g.render(m[2], m[3], on -> Game.piece(on, all[id], -m[0], -m[1], 0));
            } catch (ReflectiveOperationException | RuntimeException e) { Home.log("glide: a picture was not there", e); }
            pictures.put(key, p);
            return p;
        }

        double[] ends(Graphics g, int id) { double[] e = ends.get(id); if (e == null) ends.put(id, e = longest(picture(g, id), g.detail())); return e; }

        synchronized Rig rig(Graphics g, int set, int number, int way) throws ReflectiveOperationException {
            int[][] pieces = Art.pieces(set, number);
            if (pieces == null) return null;
            long k = ((long) set << 32) | ((long) number << 4) | way & 3;
            if (rigs.containsKey(k)) return rigs.get(k);
            Rig r = build(g, this, pieces, way);
            rigs.put(k, r);
            return r;
        }
    }

    static int drew;                                                                        // for the checks
    private static Object from;
    private static int stamp;
    private static Layout own;

    /** His own small pictures. */
    private static Layout own() {
        if (own == null || from != Game.canvas() || stamp != Textures.stamp() || own.all != Webs.his()) { from = Game.canvas(); stamp = Textures.stamp(); own = new Layout(Webs.his(), Layout.HIM); }
        return own;
    }

    static double[] shown;                                                          // the skeleton as it was drawn last, from where he stands
    static Rig look, before;                                                         // whose small pictures it is drawn with
    private static double[] start;                                                          // where this glide began
    private static double gone, takes;                                                       // how long ago, and how long it lasts
    private static long key;
    private static int elapsed, px, py, waited;
    private static double startX, startY, startTurn;
    private static int source;                                                              // who drew him last: 1 the game, 2 the joints, 3 a whole picture
    private static boolean drawn, toNext;                                                    // has the game drawn him in this picture?
    private static final int SHADE = 76;                                                     // a pattern over a knee, only right in its own picture
    private static final int BLEND = 55, INTO = 75;

    static boolean on() { return true; }

    /** So much time has gone by in the game. */
    static void time(int ms) { waited += ms; Others.time(ms); }

    /** This picture is finished. */
    static void over() { drawn = false; }

    /** The game has drawn him in this picture: a move does not do it once more. */
    static boolean already(double x, double feet) {
        return drawn && Math.abs(x + Game.num("ac", 0) - Game.num("bb", 0)) < 70 && Math.abs(feet + Game.num("ad", 0) - Game.num("bc", 0)) < 70;
    }

    static void forget() { shown = null; look = null; start = null; source = 0; key = -1; }

    // ---- the game draws him --------------------------------------------------------------------------------

    private static double behindX, behindY, midX, midY, went;                                // he is drawn so far behind where the game has put him
    private static boolean seen;

    /**
     * The game is about to draw him, his feet there. True = it is done here. In rolls and take-offs the game moves him in lumps, twenty
     * pixels with every new picture and nothing in between: he is drawn on the way there. Running, falling and swinging are left alone.
     */
    static boolean game(Graphics g, int x, int y, int way) {
        int ms = waited;
        double t = Math.exp(-ms / 28.0);
        behindX *= t;
        behindY *= t;
        boolean done = pose(g, way);
        double[] v = shown;
        if (v == null || unseen) { seen = false; behindX = behindY = 0; return false; }
        double mx = px + (v[0] + v[6]) / 2, my = py + (v[1] + v[7]) / 2, dx = mx - midX, dy = my - midY, d = Math.hypot(dx, dy);
        if (!seen || ms > 100 || d > 48) behindX = behindY = 0;
        else if (d > 10 && (went < 6 || Game.num("aX", 0) == 13)) { behindX -= dx * .7; behindY -= dy * .7; }
        midX = mx; midY = my; went = d; seen = true;
        int sx = (int) Math.round(behindX), sy = (int) Math.round(behindY);
        if (!done && sx == 0 && sy == 0) return false;
        draw(g, done ? pose : v, done ? with : look, x + sx, y + sy);
        return true;
    }

    private static boolean unseen;                                                          // the game leaves him out in this picture
    private static double[] pose;                                                           // what is to be drawn, and with whose small pictures
    private static Rig with;
    private static boolean paint(double[] v, Rig r) { pose = v; with = r; return true; }

    private static boolean pose(Graphics g, int way) {
        try {
            short[] c = Moves.clock();
            int s = c[40], n = Art.frame(5);
            Rig to = rig(g, s, n, way);
            if (unseen = Art.gone()) return false;
            drawn = true;
            if (to == null || !on()) { forget(); return false; }
            int ms = moved();
            int step = c[42], left = Math.max(1, Art.lasts(5, step) - (c[44] & 0xFFFF)), now = c[44] & 0xFFFF;
            long k = ((long) s << 40) | ((long) c[41] << 28) | ((long) step << 16) | ((long) n << 4) | way;
            boolean held = k == key && now <= elapsed && ms > 0 || Art.shows(c[41]);
            elapsed = now;
            if (shown == null || !near(shown, to)) { to(1, k, to); return false; }
            if (k != key || source != 1) {
                double off = apart(shown, to);
                to = same(to);
                key = k;
                toNext = false;
                if (off < 1.6) { start = null; look = to; gone = takes = 0; }
                else begin(source != 1 ? INTO : Math.min(BLEND, Art.shows(c[41]) ? BLEND : (left + now) / 2));
                source = 1;
            } else to = look != null && toNext ? before : same(to);
            Rig aim = to;
            if (start == null || gone >= takes) {                                           // he is in this picture; on to the next one, to be there in time
                if (!toNext) {
                    int next = held ? -1 : Art.after(5);
                    Rig then = next < 0 ? null : rig(g, s, next, way);
                    if (then == null || !near(to.v, then) || next == n) {
                        shown = to.v;
                        look = to;
                        start = null;
                        int state = Game.num("aX", 0);
                        if (state != 8 && state != 19) { hangs = 0; return false; }
                        hangs += ms;
                        return paint(alive(to.v, hangs), to);
                    }
                    hangs = 0;
                    shown = to.v;
                    look = to;
                    before = to;
                    goal = same(then);
                    start = to.v;
                    startTurn = startX = startY = 0;
                    toNext = true;
                    first = now;
                }
            }
            double part;
            if (toNext) {
                if (held) { shown = before.v; look = before; toNext = false; start = null; return false; }
                aim = goal;
                part = Math.min(1, (now - first) / (double) Math.max(1, left + now - first));
            } else { gone += ms; part = Math.min(1, gone / takes); }
            shown = between(start, aim.v, part);
            Rig at = pick(toNext ? before : look, aim, part, .5);
            if (!toNext) { if (at == aim) look = aim; } else look = at;
            return paint(shown, look);
        } catch (ReflectiveOperationException | RuntimeException e) { faults(e); return false; }
    }

    private static int hangs;

    /** One and the same picture for a long time while he flies: arms and legs move a little in the wind. */
    private static double[] alive(double[] a, int ms) {
        double[] v = a.clone();
        double far = Math.min(1, ms / 160.0);
        for (int k = 0; k < 4; k++) {
            int l = LIMB + k * EACH;
            double way = Math.cos(v[l + 2]) < 0 ? 1 : -1, s = Math.sin(ms / 95.0 + (k == 1 || k == 2 ? .9 : 0)) * far * way;
            v[l + 2] += s * (k < 2 ? .13 : .09);
            v[l + 6] += Math.sin(ms / 95.0 - .7 + (k == 1 || k == 2 ? .9 : 0)) * far * way * (k < 2 ? .17 : .15);
        }
        return v;
    }

    private static Rig goal;
    private static int first;

    private static int faulty;
    private static void faults(Exception e) { forget(); if (faulty++ < 3) Home.log("glide: a picture between two others was left out", e); }

    /** How much time since he was drawn last; when he is suddenly somewhere else, nothing glides there. */
    private static int moved() {
        int ms = waited, x = Game.num("bb", 0), y = Game.num("bc", 0);
        waited = 0;
        if (Math.abs(x - px) > 70 || Math.abs(y - py) > 70 || ms > 400) forget();
        px = x;
        py = y;
        return ms;
    }

    private static void to(int who, long k, Rig r) { shown = r.v; look = r; start = null; source = who; key = k; toNext = false; gone = takes = 0; }
    private static void begin(double ms) { start = shown; startTurn = startX = startY = 0; gone = 0; takes = Math.max(1, ms); }

    // ---- a move draws him ------------------------------------------------------------------------------------

    /**
     * A move draws him, with joints (who = 2) or as a whole picture (3): r is that skeleton, from the place x, y on the screen, already turned
     * by turn. True = it is done here (he is still gliding into it, or the game has drawn him already).
     */
    static boolean move(Graphics g, int who, long what, Rig r, double x, double y, double turn) {
        if (!g.onScreen()) return false;
        try {
            if (already(x, y)) return true;
            if (r == null || !on()) { forget(); return false; }
            int ms = moved();
            double ox = Game.num("bb", 0) - Game.num("ac", 0), oy = Game.num("bc", 0) - Game.num("ad", 0);
            if (Math.abs(x - ox) > 70 || Math.abs(y - oy) > 90) return false;               // somebody who only looks like him
            r = shift(r, x - ox, y - oy);
            if (shown == null || !near(shown, r)) { to(who, what, r); return false; }
            r = same(r);
            if (source != who || what != key) {
                begin(source != who ? INTO : 45);
                startX = x - ox; startY = y - oy; startTurn = turn;
                source = who;
                key = what;
                toNext = false;
            }
            gone += ms;
            if (start == null || gone >= takes) {
                rests = who == 2 && what == 0 && stays(shown, r.v) ? rests + ms : 0;
                start = null; shown = r.v; look = r;
                if (rests < 120) return false;
                drew++;
                draw(g, breathes(r.v, rests - 120), r, ox, oy);
                return true;
            }
            rests = 0;
            double p = gone / takes;
            double[] a = start;
            if (turn != startTurn) a = turned(start, startX, startY, turn - startTurn, x - ox, y - oy);     // what he comes from turns with him
            shown = between(a, r.v, p * (2 - p));
            Rig at = pick(look, r, p, .4);
            if (p > .4) look = r;
            drew++;
            draw(g, shown, at, ox, oy);
            return true;
        } catch (RuntimeException e) { faults(e); return false; }
    }

    private static int rests;

    private static boolean stays(double[] a, double[] b) {
        for (int i = 0; i < SIZE; i++) if (Math.abs(TURN[i] ? wrap(a[i] - b[i]) : a[i] - b[i]) > .03) return false;
        return true;
    }

    /** He holds a move and nothing changes: he breathes, hands and feet staying where they are. */
    private static double[] breathes(double[] a, int ms) {
        double d = Math.sin(ms / 260.0) * 1.1;
        double[] v = a.clone();
        for (int i = 0; i < 4; i++) v[i * 3 + 1] += d * (i == 0 ? .5 : i == 1 ? .75 : 1);
        for (int k = 0; k < 4; k++) {
            int l = LIMB + k * EACH;
            double by = d * (k < 2 ? 1 : .5), kx = jx(a, k, 1), ky = jy(a, k, 1) + by / 2, ex = jx(a, k, 2), ey = jy(a, k, 2);
            v[l + 1] += by;
            v[l + 2] = Math.atan2(ky - v[l + 1], kx - v[l]); v[l + 3] = Math.max(1, Math.hypot(kx - v[l], ky - v[l + 1]));
            double fx = kx + a[l + 4], fy = ky + a[l + 5];
            v[l + 6] = Math.atan2(ey - fy, ex - fx); v[l + 7] = Math.max(1, Math.hypot(ex - fx, ey - fy));
        }
        return v;
    }

    /** One of his whole pictures, its middle there, turned around it. */
    static boolean whole(Graphics g, int number, double midX, double midY, double x, double y, int side, double turn) {
        if (!g.onScreen()) return false;
        try {
            if (already(x, y + 28)) return true;
            Rig r = rig(g, Art.his(), number, side > 0 ? 0 : 2);
            if (r != null) {
                Rig t = r.like();
                for (Part p : r.parts) t.parts.add(p);
                t.v = turned(r.v, midX, midY, turn, 0, 0);
                r = t;
            }
            return move(g, 3, number, r, x, y, turn);
        } catch (ReflectiveOperationException | RuntimeException e) { faults(e); return false; }
    }

    // ---- skeletons -------------------------------------------------------------------------------------------

    private static double wrap(double a) { while (a > Math.PI) a -= 2 * Math.PI; while (a < -Math.PI) a += 2 * Math.PI; return a; }

    static double[] between(double[] a, double[] b, double p) {
        double spin = wrap(b[8] - a[8]);
        if (Math.abs(spin) > .6) {                                                          // he turns over: the whole of him turns, both pictures towards each other
            if (Math.abs(spin) > 2.4 && a == rolled) { if (spin * rolls < 0) spin += rolls * 2 * Math.PI; } else if (a != rolled) { rolled = a; rolls = Math.abs(spin) > 2.4 && lastly != 0 ? lastly : Math.signum(spin); if (spin * rolls < 0) spin += rolls * 2 * Math.PI; }
            if (p > .5) lastly = Math.signum(spin);
            double ax = (a[0] + a[6]) / 2, ay = (a[1] + a[7]) / 2, bx = (b[0] + b[6]) / 2, by = (b[1] + b[7]) / 2, x = ax + (bx - ax) * p, y = ay + (by - ay) * p;
            return straight(turned(a, ax, ay, spin * p, x, y), turned(b, bx, by, -spin * (1 - p), x, y), p);
        }
        return straight(a, b, p);
    }

    private static double[] rolled;                                                          // the picture he is turning over from, and which way round
    private static double rolls, lastly;

    private static double[] straight(double[] a, double[] b, double p) {
        double[] v = new double[SIZE];
        for (int i = 0; i < SIZE; i++) v[i] = a[i] + (TURN[i] ? wrap(b[i] - a[i]) : b[i] - a[i]) * p;
        return v;
    }

    /** Turned around a place, which then lies somewhere else. */
    private static double[] turned(double[] a, double fromX, double fromY, double turn, double toX, double toY) {
        double c = Math.cos(turn), s = Math.sin(turn);
        double[] v = a.clone();
        for (int i = 0; i < LIMB; i += 3) place(v, i, a, fromX, fromY, toX, toY, c, s);
        place(v, ALL, a, fromX, fromY, toX, toY, c, s);
        for (int l = LIMB; l < ALL; l += EACH) {
            place(v, l, a, fromX, fromY, toX, toY, c, s);
            place(v, l + 4, a, 0, 0, 0, 0, c, s);
            place(v, l + 8, a, 0, 0, 0, 0, c, s);
        }
        for (int t : TURNS) v[t] = wrap(a[t] + turn);
        return v;
    }

    private static void place(double[] v, int i, double[] a, double fx, double fy, double tx, double ty, double c, double s) {
        double x = a[i] - fx, y = a[i + 1] - fy;
        v[i] = tx + x * c - y * s;
        v[i + 1] = ty + x * s + y * c;
    }

    private static Rig shift(Rig r, double x, double y) {
        if (x == 0 && y == 0) return r;
        Rig t = r.like();
        t.parts.addAll(r.parts);
        t.v = r.v.clone();
        for (int i = 0; i < SIZE; i += i < LIMB ? 3 : EACH) { t.v[i] += x; t.v[i + 1] += y; }
        return t;
    }

    /** The joints of a limb: 0 where it begins, 1 knee or elbow, 2 its end, 3 the middle of the hand or foot. */
    private static double jx(double[] v, int limb, int j) {
        int l = LIMB + limb * EACH;
        double x = v[l];
        if (j > 0) x += Math.cos(v[l + 2]) * v[l + 3];
        if (j > 1) x += v[l + 4] + Math.cos(v[l + 6]) * v[l + 7];
        return j > 2 ? x + v[l + 8] : x;
    }
    private static double jy(double[] v, int limb, int j) {
        int l = LIMB + limb * EACH;
        double y = v[l + 1];
        if (j > 0) y += Math.sin(v[l + 2]) * v[l + 3];
        if (j > 1) y += v[l + 5] + Math.sin(v[l + 6]) * v[l + 7];
        return j > 2 ? y + v[l + 9] : y;
    }

    private static double off(double[] a, int la, double[] b, int lb) {
        double sum = 0;
        for (int j = 0; j < 4; j++) sum += Math.hypot(jx(a, la, j) - jx(b, lb, j), jy(a, la, j) - jy(b, lb, j));
        return sum;
    }

    static double apart(double[] a, Rig b) {
        double most = 0;
        for (int i = 0; i < 4; i++) most = Math.max(most, Math.hypot(a[i * 3] - b.v[i * 3], a[i * 3 + 1] - b.v[i * 3 + 1]));
        for (int k = 0; k < 4; k += 2) most = Math.max(most, Math.min(Math.max(far(a, k, b.v, k), far(a, k + 1, b.v, k + 1)), Math.max(far(a, k, b.v, k + 1), far(a, k + 1, b.v, k))));
        return most;
    }
    private static double far(double[] a, int la, double[] b, int lb) {
        double most = 0;
        for (int j = 0; j < 4; j++) most = Math.max(most, Math.hypot(jx(a, la, j) - jx(b, lb, j), jy(a, la, j) - jy(b, lb, j)));
        return most;
    }

    /** Can he glide from one to the other? Not when he is somewhere else or stands on his head. */
    static boolean near(double[] a, Rig b) {
        return Math.hypot((a[0] + a[6] - b.v[0] - b.v[6]) / 2, (a[1] + a[7] - b.v[1] - b.v[7]) / 2) < 62;
    }

    /** Whose small pictures are drawn between the two: those with more of an arm or leg to be seen, so that none is torn off; else the nearer ones. */
    static Rig pick(Rig a, Rig b, double p, double from) {
        int more = 0;
        for (int i = 4; i < END; i++) more += (b.has[i] ? 1 : 0) - (a.has[i] ? 1 : 0);
        return more > 0 ? b : more < 0 ? a : p > from ? b : a;
    }

    /** The same skeleton, its arms and legs in the order of the one shown now: the left one stays the left one. */
    static Rig same(Rig r) { return same(r, shown, look); }

    static Rig same(Rig r, double[] a, Rig look) {
        Rig t = r;
        double spin = wrap(r.v[8] - a[8]);
        if (Math.abs(spin) > .6) a = turned(a, (a[0] + a[6]) / 2, (a[1] + a[7]) / 2, spin, (r.v[0] + r.v[6]) / 2, (r.v[1] + r.v[7]) / 2);      // compared as if he had turned over already
        if (!r.armed) { t = copy(r); t.v[ALL] = a[ALL] + t.v[6] - a[6]; t.v[ALL + 1] = a[ALL + 1] + t.v[7] - a[7]; t.v[ALL + 2] = a[ALL + 2]; }
        else if (Math.abs(wrap(r.v[ALL + 2] - a[ALL + 2])) > Math.PI / 2) {                   // a stick has no front end
            t = copy(r);
            t.v[ALL + 2] = wrap(t.v[ALL + 2] + Math.PI);
            for (Part p : t.parts) if (p.role == WEAPON) p.th = wrap(p.th + Math.PI);
        }
        for (int k = 0; k < 4; k += 2) {
            if (!r.has[4 + k * 3] && !r.has[5 + k * 3] || !r.has[7 + k * 3] && !r.has[8 + k * 3]) continue;
            double stay = off(a, k, r.v, k) + off(a, k + 1, r.v, k + 1), change = off(a, k, r.v, k + 1) + off(a, k + 1, r.v, k);
            boolean front = inFront(r, k), was = look != null && inFront(look, k);
            if (front != was) stay += 26; else change += 26;                                 // the one in front stays in front, unless it is quite plain
            if (change >= stay) continue;
            if (t == r) t = copy(r);
            int one = LIMB + k * EACH, two = one + EACH;
            for (int i = 0; i < EACH; i++) { double d = t.v[one + i]; t.v[one + i] = t.v[two + i]; t.v[two + i] = d; }
            for (int i = 0; i < 3; i++) { boolean h = t.has[4 + k * 3 + i]; t.has[4 + k * 3 + i] = t.has[7 + k * 3 + i]; t.has[7 + k * 3 + i] = h; }
            for (Part p : t.parts) {
                int q = p.role % 100 - 4 - k * 3;
                if (p.role >= 100 ? p.role - 100 >= 4 + k * 3 && p.role - 100 < 10 + k * 3 : q >= 0 && q < 6) p.role += (p.role % 100 - 4 - k * 3) < 3 ? 3 : -3;
            }
        }
        for (int k = 0; k < 4; k++) if (!r.has[4 + k * 3] && !r.has[5 + k * 3]) {             // one that is not seen in the next picture stays with the body
            if (t == r) t = copy(r);
            int l = LIMB + k * EACH, body = k < 2 ? 6 : 0;
            System.arraycopy(a, l, t.v, l, EACH);
            t.v[l] += t.v[body] - a[body];
            t.v[l + 1] += t.v[body + 1] - a[body + 1];
        }
        return t;
    }

    private static Rig copy(Rig r) { Rig t = r.like(); t.v = r.v.clone(); for (Part p : r.parts) t.parts.add(p.copy()); return t; }

    /** Is the first of the two drawn over the second? */
    private static boolean inFront(Rig r, int k) {
        int one = -1, two = -1, i = 0;
        for (Part p : r.parts) { if (p.role == 4 + k * 3 || p.role == 5 + k * 3) one = i; if (p.role == 7 + k * 3 || p.role == 8 + k * 3) two = i; i++; }
        return one > two;
    }

    // ---- one of the game's pictures as a skeleton ----------------------------------------------------------------

    static Rig rig(Graphics g, int set, int number, int way) throws ReflectiveOperationException { return own().rig(g, set, number, way); }

    private static Part part(Graphics g, int id, int flip, double cx, double cy) { return part(g, own(), id, flip, cx, cy); }
    private static Part part(Graphics g, Layout lay, int id, int flip, double cx, double cy) {
        Part p = new Part();
        p.id = id; p.flip = flip; p.cx = cx; p.cy = cy;
        double[] e = lay.ends(g, id);
        double mx = (flip & 2) != 0 ? -1 : 1, my = (flip & 1) != 0 ? -1 : 1;
        p.sx = cx + mx * e[0]; p.sy = cy + my * e[1]; p.ex = cx + mx * e[2]; p.ey = cy + my * e[3];
        angle(p);
        return p;
    }
    private static void angle(Part p) { p.th = Math.atan2(p.ey - p.sy, p.ex - p.sx); p.len = Math.max(1, Math.hypot(p.ex - p.sx, p.ey - p.sy)); }
    private static void turnRound(Part p) { double x = p.sx, y = p.sy; p.sx = p.ex; p.sy = p.ey; p.ex = x; p.ey = y; angle(p); }

    /** Where a bone begins and ends, found from its picture: along its length, a little inside. */
    private static double[] longest(BufferedImage b, int detail) {
        double[] out = {0, -1, 0, 1};
        if (b != null) {
            double n = 0, x = 0, y = 0, xx = 0, yy = 0, xy = 0, d = detail;
            for (int j = 0; j < b.getHeight(); j++) for (int i = 0; i < b.getWidth(); i++) if (b.getRGB(i, j) >>> 24 > 100) { n++; x += i; y += j; }
            if (n > 0) {
                x /= n; y /= n;
                for (int j = 0; j < b.getHeight(); j++) for (int i = 0; i < b.getWidth(); i++) if (b.getRGB(i, j) >>> 24 > 100) { xx += (i - x) * (i - x); yy += (j - y) * (j - y); xy += (i - x) * (j - y); }
                double a = .5 * Math.atan2(2 * xy, xx - yy), c = Math.cos(a), s = Math.sin(a), l = 0, h = 0, wide = 0;
                for (int j = 0; j < b.getHeight(); j++) for (int i = 0; i < b.getWidth(); i++) if (b.getRGB(i, j) >>> 24 > 100) {
                    double t = (i - x) * c + (j - y) * s; l = Math.min(l, t); h = Math.max(h, t); wide = Math.max(wide, Math.abs((j - y) * c - (i - x) * s));
                }
                double in = Math.min(wide * .75, (h - l) / 4);
                l += in; h -= in;
                double ox = x + .5 - b.getWidth() / 2.0, oy = y + .5 - b.getHeight() / 2.0;
                out = new double[] {(ox + c * l) / d, (oy + s * l) / d, (ox + c * h) / d, (oy + s * h) / d};
            }
        }
        return out;
    }

    private static double gap(double ax, double ay, double bx, double by) { return Math.hypot(ax - bx, ay - by); }

    private static Rig build(Graphics g, Layout lay, int[][] pieces, int way) throws ReflectiveOperationException {
        Object[] all = lay.all;
        List<Part> list = new ArrayList<>(), body = new ArrayList<>(), rest = new ArrayList<>();
        List<List<Part>> kinds = new ArrayList<>();
        for (int i = 0; i < 6; i++) kinds.add(new ArrayList<>());                           // upper arms, forearms, hands, thighs, shins, feet
        Part head = null, held = null;
        boolean sparks = false;
        for (int[] w : pieces) {
            if (w[0] >= all.length || all[w[0]] == null) return null;
            int[] m = Game.measure(all[w[0]]);
            int flip = w[3];
            double cx = w[1] + m[0] + m[2] / 2.0, cy = w[2] + m[1] + m[3] / 2.0;
            if ((flip & 2) != 0) cx = -cx;
            if ((flip & 1) != 0) cy = -cy;
            if ((way & 2) != 0) { cx = -cx; flip ^= 2; }
            if ((way & 1) != 0) { cy = -cy; flip ^= 1; }
            if (m[2] <= 0 || m[3] <= 0) continue;
            Part p = part(g, lay, w[0], flip, cx, cy);
            list.add(p);
            p.role = -1;
            int what = lay.what(p.id);
            if (what == SPARK) { sparks = true; list.remove(p); }
            else if (what <= FOOT) kinds.get(what).add(p);
            else if (what == BODY) body.add(p);
            else if (what == HEAD && head == null) head = p;
            else if (what == HELD && held == null) held = p;
            else rest.add(p);
        }
        for (int i = 0; i < 5; i++) {                                                        // one bone drawn twice, a little apart: the second belongs to the first
            List<Part> two = kinds.get(i);
            if (i == 2 || two.size() < 3) continue;
            Part extra = null; double least = 12;
            for (Part a : two) for (Part b : two) if (a != b && a.id == b.id && a.flip == b.flip && gap(a.cx, a.cy, b.cx, b.cy) < least) { least = gap(a.cx, a.cy, b.cx, b.cy); extra = two.indexOf(a) < two.indexOf(b) ? a : b; }
            if (extra != null) { two.remove(extra); rest.add(extra); }
        }
        if (body.isEmpty() || head == null || kinds.get(0).size() > 2 || kinds.get(1).size() > 2 || kinds.get(3).size() > 2 || kinds.get(4).size() > 2 || body.size() > 5) return null;
        Rig r = new Rig();
        r.lay = lay;
        r.sparks = sparks;
        if (held != null) { held.role = WEAPON; r.armed = true; r.v[ALL] = held.cx; r.v[ALL + 1] = held.cy; r.v[ALL + 2] = held.th; }
        r.parts.addAll(list);
        final Part face = head;
        body.sort((a, b) -> Double.compare(gap(b.cx, b.cy, face.cx, face.cy), gap(a.cx, a.cy, face.cx, face.cy)));      // from the hips up
        Part low = body.get(0), top = body.get(body.size() - 1);
        double tx = (body.size() > 1 ? top.cx : head.cx) - low.cx, ty = (body.size() > 1 ? top.cy : head.cy) - low.cy, tilt = Math.hypot(tx, ty) < 3 ? 0 : wrap(Math.atan2(ty, tx) + Math.PI / 2);
        if ((way & 1) != 0) tilt = wrap(tilt + Math.PI);
        for (int i = 0; i < 4; i++) {
            Part p = i == 3 ? head : i == 0 ? low : i == 2 ? top : body.size() > 2 ? body.get(1) : null;
            boolean own = p != null && p.role < 0;
            if (own) { p.role = i; r.has[i] = true; }
            if (p == null) p = top;
            p.th = tilt;
            r.v[i * 3] = p.cx; r.v[i * 3 + 1] = p.cy; r.v[i * 3 + 2] = tilt;
        }
        for (Part p : body) if (p.role < 0) rest.add(p);
        for (int k = 0; k < 2; k++) limbs(r, kinds.get(k * 3), kinds.get(k * 3 + 1), kinds.get(k * 3 + 2), k * 2, k == 0 ? top : low, rest);
        for (int k = 0; k < 4; k++) {
            int l = LIMB + k * EACH;
            if (r.has[4 + k * 3] && !r.has[5 + k * 3] && r.has[6 + k * 3]) {                 // the lower bone is not seen: it lies between the elbow and the hand
                double dx = r.v[l + 8], dy = r.v[l + 9];
                if (Math.hypot(dx, dy) > 4) { r.v[l + 6] = Math.atan2(dy, dx); r.v[l + 7] = Math.hypot(dx, dy); r.v[l + 8] = r.v[l + 9] = 0; }
            }
        }
        for (int k = 0; k < 4; k++) if (!r.has[4 + k * 3] && !r.has[5 + k * 3]) {             // one that is not seen lies behind the other one, or behind the body
            int l = LIMB + k * EACH, o = k ^ 1;
            if (r.has[4 + o * 3] || r.has[5 + o * 3]) System.arraycopy(r.v, LIMB + o * EACH, r.v, l, EACH);
            else { Part b = k < 2 ? top : low; r.v[l] = b.cx; r.v[l + 1] = b.cy; r.v[l + 2] = r.v[l + 6] = tilt + Math.PI / 2; r.v[l + 3] = r.v[l + 7] = 6; }
        }
        for (Part p : rest) {                                                              // a knee, a scrap: it stays at the joint it lies on
            int best = 0; double least = 1e9;
            for (int i = 0; i < 4; i++) { double d = gap(p.cx, p.cy, r.v[i * 3], r.v[i * 3 + 1]) + (lay.what(p.id) == JOINT ? 6 : 0); if (d < least) { least = d; best = i; } }
            for (int l = 0; l < 4; l++) if (r.has[4 + l * 3] || r.has[5 + l * 3]) for (int j = 0; j < 3; j++) {
                double d = gap(p.cx, p.cy, jx(r.v, l, j), jy(r.v, l, j)) + (lay.what(p.id) == JOINT ? 0 : 8);
                if (d < least) { least = d; best = 4 + l * 3 + j; }
            }
            p.role = 100 + best;
            p.sx = p.cx - (best < 4 ? r.v[best * 3] : jx(r.v, (best - 4) / 3, (best - 4) % 3));
            p.sy = p.cy - (best < 4 ? r.v[best * 3 + 1] : jy(r.v, (best - 4) / 3, (best - 4) % 3));
            p.th = best < 4 ? tilt : 0;
        }
        return r;
    }

    private static void limbs(Rig r, List<Part> upper, List<Part> lower, List<Part> ending, int limb, Part body, List<Part> rest) {
        // which lower bone hangs on which upper one, and by which ends
        if (upper.size() == 2 && lower.size() == 2 && joins(upper.get(0), lower.get(1)) + joins(upper.get(1), lower.get(0)) < joins(upper.get(0), lower.get(0)) + joins(upper.get(1), lower.get(1)))
            lower = List.of(lower.get(1), lower.get(0));
        else if (upper.size() == 2 && lower.size() == 1 && joins(upper.get(1), lower.get(0)) < joins(upper.get(0), lower.get(0))) upper = List.of(upper.get(1), upper.get(0));
        else if (upper.size() == 1 && lower.size() == 2 && joins(upper.get(0), lower.get(1)) < joins(upper.get(0), lower.get(0))) lower = List.of(lower.get(1), lower.get(0));
        List<Part> free = new ArrayList<>(ending);
        for (int i = 0; i < 2; i++) {
            Part u = i < upper.size() ? upper.get(i) : null, f = i < lower.size() ? lower.get(i) : null;
            if (u == null && f == null) continue;
            int l = LIMB + (limb + i) * EACH, role = 4 + (limb + i) * 3;
            if (u != null && f != null) {
                double a = gap(u.ex, u.ey, f.sx, f.sy), b = gap(u.ex, u.ey, f.ex, f.ey), c = gap(u.sx, u.sy, f.sx, f.sy), d = gap(u.sx, u.sy, f.ex, f.ey), least = Math.min(Math.min(a, b), Math.min(c, d));
                if (least == c || least == d) turnRound(u);
                if (least == b || least == d) turnRound(f);
            } else { Part one = u != null ? u : f; if (gap(one.ex, one.ey, body.cx, body.cy) < gap(one.sx, one.sy, body.cx, body.cy)) turnRound(one); }
            double[] v = r.v;
            if (u != null) { u.role = role; r.has[role] = true; v[l] = u.sx; v[l + 1] = u.sy; v[l + 2] = u.th; v[l + 3] = u.len; }
            else { v[l] = f.sx; v[l + 1] = f.sy; v[l + 2] = f.th; v[l + 3] = 0; }
            if (f != null) { f.role = role + 1; r.has[role + 1] = true; v[l + 4] = f.sx - jx(v, limb + i, 1); v[l + 5] = f.sy - jy(v, limb + i, 1); v[l + 6] = f.th; v[l + 7] = f.len; }
            else { v[l + 6] = u.th; v[l + 7] = 0; }
        }
        for (int i = 0; i < 2 && !free.isEmpty(); i++) {                                    // the hand nearest to its end
            Part best = null; double least = 1e9; int at = -1;
            for (Part p : free) for (int k = 0; k < 2; k++) {
                int role = 4 + (limb + k) * 3;
                if (r.has[role + 2] || !r.has[role] && !r.has[role + 1]) continue;
                double d = gap(p.cx, p.cy, jx(r.v, limb + k, 2), jy(r.v, limb + k, 2));
                if (d < least) { least = d; best = p; at = k; }
            }
            if (best == null) break;
            free.remove(best);
            int l = LIMB + (limb + at) * EACH;
            best.role = 6 + (limb + at) * 3;
            best.th = 0;
            r.has[best.role] = true;
            r.v[l + 8] = best.cx - jx(r.v, limb + at, 2);
            r.v[l + 9] = best.cy - jy(r.v, limb + at, 2);
        }
        rest.addAll(free);
    }

    private static double joins(Part u, Part f) {
        return Math.min(Math.min(gap(u.ex, u.ey, f.sx, f.sy), gap(u.ex, u.ey, f.ex, f.ey)), Math.min(gap(u.sx, u.sy, f.sx, f.sy), gap(u.sx, u.sy, f.ex, f.ey)));
    }

    // ---- the figure with joints as a skeleton (called by Puppet, which knows where everything is) ---------------------

    static Rig figure() { Rig r = new Rig(); r.lay = own(); return r; }

    static void body(Graphics g, Rig r, int i, int id, double x, double y, double turn) {
        Part p = part(g, id, 0, x, y);
        p.role = i; p.th = 0;
        r.has[i] = true;
        r.v[i * 3] = x; r.v[i * 3 + 1] = y; r.v[i * 3 + 2] = wrap(turn);
        r.parts.add(p);
    }

    static void limb(Graphics g, Rig r, int limb, int upper, int lower, int end, int flip, double[] a, double[] b, double[] c, double[] hand, double turn) {
        int l = LIMB + limb * EACH, role = 4 + limb * 3;
        double[] v = r.v;
        v[l] = a[0]; v[l + 1] = a[1];
        v[l + 2] = Math.atan2(b[1] - a[1], b[0] - a[0]); v[l + 3] = Math.max(1, Math.hypot(b[0] - a[0], b[1] - a[1]));
        v[l + 4] = v[l + 5] = 0;
        v[l + 6] = Math.atan2(c[1] - b[1], c[0] - b[0]); v[l + 7] = Math.max(1, Math.hypot(c[0] - b[0], c[1] - b[1]));
        v[l + 8] = hand[0] - c[0]; v[l + 9] = hand[1] - c[1]; v[l + 10] = turn;
        Part f = part(g, lower, 0, 0, 0), u = part(g, upper, 0, 0, 0), h = part(g, end, flip, 0, 0);
        if (f.ey < f.sy) turnRound(f);
        if (u.ey < u.sy) turnRound(u);
        f.role = role + 1; u.role = role; h.role = role + 2; h.th = 0;
        for (int i = 0; i < 3; i++) r.has[role + i] = true;
        r.parts.add(f); r.parts.add(u); r.parts.add(h);
    }

    /** The same, looking the other way. */
    static Rig mirror(Rig r) {
        Rig t = r.like();
        t.v = r.v.clone();
        for (int i = 0; i < LIMB; i += 3) { t.v[i] = -t.v[i]; t.v[i + 2] = -t.v[i + 2]; }
        t.v[ALL] = -t.v[ALL];
        for (int l = LIMB; l < ALL; l += EACH) { t.v[l] = -t.v[l]; t.v[l + 4] = -t.v[l + 4]; t.v[l + 8] = -t.v[l + 8]; t.v[l + 2] = wrap(Math.PI - t.v[l + 2]); t.v[l + 6] = wrap(Math.PI - t.v[l + 6]); t.v[l + 10] = -t.v[l + 10]; }
        for (Part p : r.parts) {
            Part q = p.copy();
            q.flip ^= 2; q.cx = -q.cx; q.sx = -q.sx; q.ex = -q.ex;
            if (q.role >= 4 && q.role < END && (q.role - 4) % 3 < 2) angle(q); else q.th = -q.th;
            t.parts.add(q);
        }
        return t;
    }

    static Rig turned(Rig r, double x, double y, double turn, double toX, double toY) {
        Rig t = r.like();
        t.parts.addAll(r.parts);
        t.v = turned(r.v, x, y, turn, toX, toY);
        return t;
    }

    // ---- drawing -----------------------------------------------------------------------------------------------

    static void draw(Graphics g, double[] v, Rig r, double x, double y) {
        for (Part p : r.parts) {
            double cx, cy, turn, stretch = 1;
            int role = p.role;
            if (role < 0 || p.id == SHADE && r.lay.kind == Layout.HIM) continue;
            if (role >= 100) {
                int at = role - 100;
                cx = p.sx + (at < 4 ? v[at * 3] : jx(v, (at - 4) / 3, (at - 4) % 3));
                cy = p.sy + (at < 4 ? v[at * 3 + 1] : jy(v, (at - 4) / 3, (at - 4) % 3));
                turn = at < 4 ? wrap(v[at * 3 + 2] - p.th) : 0;
            } else if (role == WEAPON) { cx = v[ALL]; cy = v[ALL + 1]; turn = wrap(v[ALL + 2] - p.th); }
            else if (role < 4) { cx = v[role * 3]; cy = v[role * 3 + 1]; turn = wrap(v[role * 3 + 2] - p.th); }
            else {
                int limb = (role - 4) / 3, j = (role - 4) % 3, l = LIMB + limb * EACH;
                if (j == 2) { cx = jx(v, limb, 3); cy = jy(v, limb, 3); turn = wrap(v[l + 10] - p.th); }
                else {
                    double ax = jx(v, limb, j), ay = jy(v, limb, j), th = v[l + (j == 0 ? 2 : 6)], len = v[l + (j == 0 ? 3 : 7)];
                    if (j == 1) { ax += v[l + 4]; ay += v[l + 5]; }
                    stretch = Math.max(.75, Math.min(1.35, len / p.len));
                    turn = wrap(th - p.th);
                    double c = Math.cos(turn), s = Math.sin(turn), ox = (p.cx - p.sx) * stretch, oy = (p.cy - p.sy) * stretch;
                    cx = ax + ox * c - oy * s;
                    cy = ay + ox * s + oy * c;
                    if (Math.abs(Math.cos(p.th)) > .3) stretch = 1;                          // only a picture that stands upright can be made longer
                }
            }
            if (role == 1 || (role == 0 || role == 2) && !r.has[1]) stretch = r.lay.kind == Layout.HIM ? 1.25 : 1.3;                           // no gap between hips and chest when he straightens up
            piece(g, r.lay, p.id, p.flip, x + cx, y + cy, turn, stretch);
        }
    }

    /** One small picture, its middle there. */
    static void piece(Graphics g, Layout lay, int id, int flip, double x, double y, double turn, double stretch) {
        BufferedImage b = lay.picture(g, id);
        if (b == null) return;
        double w = b.getWidth() / (double) g.detail(), h = b.getHeight() / (double) g.detail() * stretch;
        if (Math.abs(turn) < .02) { turn = 0; if (stretch == 1) { x = round(x - w / 2, g.detail()) + w / 2; y = round(y - h / 2, g.detail()) + h / 2; } }
        g.hang(b, x + Math.sin(turn) * h / 2, y - Math.cos(turn) * h / 2, w, h, turn, (flip & 2) != 0, (flip & 1) != 0);
    }
    private static double round(double a, int detail) { return Math.rint(a * detail) / detail; }
}
