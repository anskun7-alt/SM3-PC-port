package pc;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import javax.microedition.lcdui.Graphics;

/**
 * Once the story is finished he changes between the red and the black suit whenever he likes, with a button of its own.
 * As in the film: something black creeps up to his foot, climbs him in veins that run together while he tries to brush
 * it off, closes over his head, and settles into the suit. To get rid of it he takes hold of it at the chest and tears
 * it off; it hangs on in long strings, is thrown to the ground and crawls away. The pictures of the other suit are
 * loaded the way the game does it at the start of a level.
 */
final class Suit {
    private Suit() { }

    private static final int COVERS = 1400, ENDS = 2350, TORN = 2000, WIDE = 130, HIGH = 112, FEET = 92;
    private static volatile boolean asked;
    private static volatile int time = -1;
    private static int x, y, side;
    private static boolean toBlack, below;
    private static volatile java.util.Map<Integer, BufferedImage> worn;                    // the black suit he has on while the red one is already there
    private static final List<Goo> goo = new ArrayList<>();

    /** The level in which the story gives it to him: he begins it in red, and it comes to him. Once, not again after every defeat. */
    private static final int COMES = 4;
    private static boolean came, waits;

    static void afresh() {
        time = -1;
        asked = false;
        waits = false;
        if (came || !Options.moves || Game.num("ak", 0) != COMES || !Moves.black()) return;
        try {
            int doing = Game.num("aX", 0);
            change(false);
            Game.run("l", doing);
            waits = true;
        } catch (ReflectiveOperationException | RuntimeException e) { Home.log("the suit did not come to him", e); }
    }
    static void ask() { asked = true; }
    static boolean busy() { return time >= 0; }
    /** Has he finished the story? The last level is open, and there is a score in it. */
    static boolean earned() {
        if (Game.num("am", 1) < 14) return false;
        if (Boolean.getBoolean("sm3.test")) return true;
        try {
            short[] scores = (short[]) Moves.in("a", short[].class).get(null);
            return scores != null && scores.length > 13 && scores[13] > 0;
        } catch (ReflectiveOperationException | RuntimeException e) { return false; }
    }

    static void step(int ms) {
        boolean now = asked;
        asked = false;
        try {
            if (time >= 0) { go(ms); return; }
            if (!now && !waits || !Game.playing() || Game.num("U", 0) != 0 || Game.flag("aP", false)) return;
            if (!waits && !earned()) { Suit.note("Finish the story to change suits"); return; }
            if (Moves.busy() || !Venom.stands()) return;
            if (waits) came = true;
            waits = false;
            toBlack = !Moves.black();
            x = Game.num("bb", 0);
            y = Game.num("bc", 0);
            side = Game.flag("U", false) ? 1 : -1;
            grow();
            worn = null;
            below = false;                                                                 // the red one comes under the black as soon as the black one has been seen here (see draw)
            time = 0;
            Body.hold();
            Game.run("g", 7);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Home.log("the suit could not be changed", e);
            time = -1;
        }
    }

    private static volatile String note = "";
    private static volatile long noteUntil;
    static void note(String text) { note = text; noteUntil = System.currentTimeMillis() + 1800; }

    /** What reaches out of him while it climbs: how high on him, and from when. */
    private static void grow() {
        goo.clear();
        int[][] at = {{-9, 8}, {9, 12}, {-7, 22}, {8, 27}, {-6, 34}, {9, 38}, {-8, 43}, {6, 47}, {-2, 53}, {3, 52}};
        for (int i = 0; i < at.length; i++) {
            int way = at[i][0] < 0 ? -1 : 1;
            Goo t = new Goo(side * at[i][0], -at[i][1], 90 - side * way * (50 - i * 4), 12 + i * 7 % 7, 3 + i % 2);
            t.curl = side * way * 150;
            t.sway = 26;
            t.beat = i * 97;
            t.wait = 330 + at[i][1] * 11;
            goo.add(t);
        }
    }

    private static void go(int ms) throws ReflectiveOperationException {
        int was = time, now = was + ms;
        Body.hold();
        Moves.place(x, y);
        if (toBlack) {
            if (was < 360 && now >= 360) Game.run("g", 8);
            if (was < COVERS && now >= COVERS) {
                change(true);
                Body.hold();
                Game.run("g", 9);
                Game.run("x", 160);
            }
        } else {
            if (!below && (worn != null || now > 250)) { below = true; change(false); Body.hold(); }
            if (was < 300 && now >= 300 || was < 840 && now >= 840) Game.run("g", 8);
            if (was < 1330 && now >= 1330) { Game.run("g", 9); Game.run("x", 160); }
        }
        time = now;
        if (time < (toBlack ? ENDS : TORN)) return;
        time = -1;
        Game.run("l", 0);
    }

    /** The other pictures, as the game loads them at the beginning of a level. */
    private static void change(boolean black) throws ReflectiveOperationException {
        Object canvas = Game.canvas();
        Method pictures = own(canvas, "a", true, int.class, byte[].class), bytes = own(canvas, "b", false, int.class), load = own(canvas, "d", false, int.class), clock = own(canvas, "b", false, int.class, int.class, int.class);
        Object[] h = (Object[]) pictures.invoke(canvas, 13316, bytes.invoke(canvas, black ? 13324 : 13329));
        Object i = pictures.invoke(canvas, 13317, bytes.invoke(canvas, black ? 13325 : 13326)), j = pictures.invoke(canvas, 13318, bytes.invoke(canvas, black ? 13327 : 13328));
        if (!black) for (int n = 247; n <= 256; n++) h[n] = h[268];
        Object f = pictures.invoke(canvas, 13315, black ? bytes.invoke(canvas, 13323) : null);
        Class<?> type = h.getClass();
        Moves.in("h", type).set(null, h);
        Moves.in("i", type).set(null, i);
        Moves.in("j", type).set(null, j);
        Moves.in("f", type).set(null, f);
        Moves.in("w", boolean.class).set(null, black);
        Game.setFlag("ap", black);
        Moves.in("aq", boolean.class).set(null, black);                                    // for the rest of the level, and when it is played again
        load.invoke(canvas, 13312);
        load.invoke(canvas, 13313);
        clock.invoke(canvas, 7, 13312, 25);
        int stands = black || Game.num("ak", 0) == 14 ? 1 : 0;
        Game.setNum("aW", stands);
        Game.run("l", stands);
        Game.run("l", Venom.HELD);
    }

    /** One of the game's own routines. list: it answers with a row of pictures. */
    private static Method own(Object canvas, String name, boolean list, Class<?>... types) throws NoSuchMethodException {
        for (Class<?> k = canvas.getClass(); k != null; k = k.getSuperclass()) {
            for (Method m : k.getDeclaredMethods()) {
                if (!m.getName().equals(name) || !java.util.Arrays.equals(m.getParameterTypes(), types)) continue;
                Class<?> r = m.getReturnType();
                boolean right = list ? r.isArray() && r.getComponentType().getName().equals("b") : types.length > 1 || name.equals("d") ? r == void.class : r == byte[].class;
                if (!right) continue;
                m.setAccessible(true);
                return m;
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static final double[][] CLIMBS = {
            {0, 0, -27, 4, 6, 8, 10, 10, -24, -9, -24, 9, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {260, -1, -26, 10, 16, 24, 50, 14, -31, -6, -33, 9, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {540, -1, -24, 16, 28, 38, 60, 15, -16, 4, -19, 9, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {690, -1, -24, 15, 26, 35, 56, 12, -23, 8, -13, 9, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {880, 2, -25, -8, -14, -20, -30, 21, -38, -19, -42, 9, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {1060, 0, -25, 4, 2, -2, 14, 18, -29, -18, -48, 9, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {1260, 0, -23, 9, 17, 25, 38, 13, -52, 3, -54, 9, 0, -9, 0, 1, 1, 1, 1, 4, 2.5, .95},
            {1450, -2, -18, 16, 28, 40, 56, 12, -22, 2, -20, 9, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {1830, 1, -28, -3, -6, -8, -10, 13, -27, -12, -27, 9, 0, -9, 0, -1, -1, 1, 1, 4.6, 2.5, 1},
            {2060, 0, -27.5, 2, 4, 6, 30, 15, -38, -10, -24, 9, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {2350, 0, -27, 4, 6, 8, 10, 10, -24, -9, -24, 9, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95}};
    private static final double[][] TEARS = {
            {0, 0, -27, 4, 6, 8, 10, 10, -24, -9, -24, 9, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {250, -1, -26, 8, 14, 20, 36, 6, -39, 3, -35, 10, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {500, 1, -25, -8, -14, -22, -36, 22, -44, -18, -41, 11, 0, -10, 0, -1, -1, 1, 1, 4.5, 2.5, 1},
            {790, -1, -24, 10, 18, 26, 38, 7, -44, 2, -49, 11, 0, -10, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {1090, 1, -25, -6, -12, -20, -38, 19, -58, -15, -60, 11, 0, -10, 0, -1, -1, 1, 1, 4.5, 2.5, 1},
            {1330, -2, -22, 16, 28, 40, 44, 22, -14, 11, -10, 11, 0, -10, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {1640, -1, -25, 10, 18, 24, 32, 12, -22, -3, -22, 10, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95},
            {2000, 0, -27, 4, 6, 8, 10, 10, -24, -9, -24, 9, 0, -9, 0, -1, -1, 1, 1, 4, 2.5, .95}};

    private static double hash(int a, int b) { int n = a * 374761393 + b * 668265263; n = (n ^ n >>> 13) * 1274126177; return ((n ^ n >>> 16) & 1023) / 1023.0; }
    private static double noise(double a, double b) {
        int i = (int) Math.floor(a), j = (int) Math.floor(b);
        double p = a - i, q = b - j;
        p = p * p * (3 - 2 * p);
        q = q * q * (3 - 2 * q);
        return (hash(i, j) * (1 - p) + hash(i + 1, j) * p) * (1 - q) + (hash(i, j + 1) * (1 - p) + hash(i + 1, j + 1) * p) * q;
    }
    private static double part(double from, double to, double at) { double p = Math.max(0, Math.min(1, (at - from) / (to - from))); return p * p * (3 - 2 * p); }

    private static final int[] SUIT = {0x040C1C, 0x081424, 0x0C2034, 0x143859, 0x1A4B78, 0x245582, 0x286DB6};

    /** The black on him, point by point on his own picture. */
    private static void paint(BufferedImage b, BufferedImage old, int now) {
        int[] d = ((DataBufferInt) b.getRaster().getDataBuffer()).getData();
        int w = b.getWidth(), s = w / WIDE;
        double front = part(330, 1360, now) * 1.1, sets = part(COVERS + 30, 2000, now) * 1.05;
        double torn = .4 * part(290, 500, now) + .4 * part(830, 1090, now) + .4 * part(1120, 1340, now), wet = part(0, 240, now);
        int[] was = old == null ? null : ((DataBufferInt) old.getRaster().getDataBuffer()).getData();
        for (int i = 0; i < d.length; i++) {
            int c = d[i], alpha = c >>> 24;
            if (alpha < 24) continue;
            double gx = ((i % w) / (double) s - WIDE / 2.0) * side, up = FEET - (i / w) / (double) s, n = noise(gx * .23 + 40, up * .23 + 9), edge;
            if (toBlack && now < COVERS) {
                double at = up / 56 * .68 + n * .2 + .03;
                if (Math.abs(Math.sin(gx * .38 + 2.4 * Math.sin(up * .16) + n * 5)) < .2) at -= .21;       // veins run ahead
                edge = front - at;
            } else if (toBlack) edge = n * .65 + (1 - up / 56) * .35 - sets;                               // it dries into the suit, from the head down
            else edge = Math.hypot(gx - 2, (up - 35) * .9) / 46 * .72 + n * .28 - torn;                     // open at the chest first
            if (edge < 0) continue;
            if (was != null) {                                                             // the black suit itself, its own sign and eyes on it, until it is torn away there
                int o = was[i];
                if (edge < .028) o = 0xFF000000 | (noise(gx * .6, up * .6) > .5 ? Goo.RIM : Goo.BODY); else if (edge < .06 || o >>> 24 < 24) o = 0xFF000000 | Goo.DARK;
                d[i] = o | 0xFF000000;
                continue;
            }
            double l = ((c >> 16 & 255) * .4 + (c >> 8 & 255) * .4 + (c & 255) * .35), shine = noise(gx * .3 + 7, up * .22 - now / 190.0);
            // the suit's own colours: from its shadow to its light, as bright as he is there, and it glistens
            double bright = l / 62;
            if (!toBlack || now < COVERS) bright = bright * .6 * (toBlack ? 1 : wet) + (toBlack ? 0 : bright * (1 - wet));
            if (shine > .86) bright += 2; else if (shine > .73) bright += .9;
            if (edge < .03) bright = 3.2;
            bright = Math.max(0, Math.min(SUIT.length - 1.001, bright));
            int low = SUIT[(int) bright], up2 = SUIT[(int) bright + 1];
            double k = bright - (int) bright;
            int colour = 0;
            for (int sh = 0; sh < 24; sh += 8) colour |= (int) ((low >> sh & 255) * (1 - k) + (up2 >> sh & 255) * k) << sh;
            d[i] = alpha << 24 | colour;
        }
    }

    static void draw(Graphics g, int left, int top) {
        int now = time;
        if (now < 0) return;
        double mx = x - left, feet = y - top, shakes = toBlack ? part(600, 900, now) * (1 - part(1300, COVERS, now)) : part(300, 480, now) * (1 - part(1200, 1330, now));
        double[] v = Puppet.at(toBlack ? CLIMBS : TEARS, now);
        v[Puppet.CHEST] += 5 * shakes * Math.sin(now / 21.0);
        v[Puppet.HEAD] += 9 * shakes * Math.sin(now / 27.0);
        v[Puppet.HAND_X] += 2 * shakes * Math.sin(now / 17.0);
        v[Puppet.HAND2_X] += 2 * shakes * Math.sin(now / 19.0);
        if (toBlack) puddle(g, mx - side * 74 * (1 - part(0, 360, now)), feet, 17 * (1 - part(420, 1250, now)), now, side);
        if (toBlack) dots(g, mx, feet, now, true);
        BufferedImage b = g.render(WIDE, HIGH, on -> Puppet.draw(on, v, WIDE / 2.0, FEET, side, 229, 116, true, true)), old = null;
        if (!toBlack && !below) worn = Webs.kept();
        else if (!toBlack && worn != null) {
            Webs.wears(worn);
            try { old = g.render(WIDE, HIGH, on -> Puppet.draw(on, v, WIDE / 2.0, FEET, side, 229, 116, true, true)); } finally { Webs.wears(null); }
        }
        if (toBlack || below) paint(b, old, now);
        g.hang(b, mx, feet - FEET, WIDE, HIGH, 0);
        if (toBlack) {
            dots(g, mx, feet, now, false);
            for (Goo t : goo) {                                                            // they feel their way in the air, and lie down on him again
                double p = (now - t.wait) / 430.0;
                if (p <= 0 || p >= 1) continue;
                double x0 = t.x, y0 = t.y, over = Math.max(0, -y0 - 27), lean = Math.toRadians(v[Puppet.CHEST] * .8);      // they stay on him when he bends
                t.x = x + x0 * .55 + side * (v[Puppet.HIPS_X] + Math.sin(lean) * over);
                t.y = y + (over > 0 ? v[Puppet.HIPS_Y] - Math.cos(lean) * over : y0);
                t.draw(g, left, top, Math.sin(Math.PI * p), now);
                t.x = x0;
                t.y = y0;
            }
            return;
        }
        // what he has in his hands is still on his chest: long strings, thinner and thinner, until they tear
        for (int pull = 0; pull < 2; pull++) {
            double p = pull == 0 ? (now - 270) / 290.0 : (now - 810) / 360.0;
            if (p <= 0 || p >= 1) continue;
            for (int i = 0; i <= 44; i++) {                                                 // a skin between his two hands and his chest: whole at first, then holes open in it and it hangs on in shreds
                double u = i / 44.0;
                double hx = mx + side * (v[Puppet.HAND2_X] + (v[Puppet.HAND_X] - v[Puppet.HAND2_X]) * u), hy = feet + v[Puppet.HAND2_Y] + (v[Puppet.HAND_Y] - v[Puppet.HAND2_Y]) * u + 5 * Math.sin(Math.PI * u);
                double bx = mx + side * (-7 + 15 * u), by = feet - (pull == 0 ? 32 : 42) - 3 * Math.sin(Math.PI * u);
                int n = (int) Math.max(1, Math.hypot(hx - bx, hy - by));
                for (int k = 0; k <= n; k++) {
                    double v2 = k / (double) n, whole = noise(u * 9 + pull * 20, v2 * 2.2 + 3) * .75 + Math.abs(v2 - .5) * .5, hole = (p - .22) * 1.35;
                    if (whole < hole) continue;
                    double lit = noise(u * 7 + 50, v2 * 5 + now / 260.0);
                    box(g, whole < hole + .05 ? Goo.BODY : lit > .84 ? Goo.RIM : lit > .62 ? Goo.BODY : Goo.DARK, bx + (hx - bx) * v2, by + (hy - by) * v2 + 5 * Math.sin(Math.PI * v2) * p, 1.6);
                }
            }
        }
        // what has come off hangs from his hands, and he throws it down
        if (now > 900 && now < 1470) {
            double held = part(900, 1200, now), off = part(1330, 1470, now), cx = v[Puppet.HAND_X] * .6 + v[Puppet.HAND2_X] * .4, cy = v[Puppet.HAND_Y] * .6 + v[Puppet.HAND2_Y] * .4;
            double lx = cx + (38 - cx) * off, ly = cy + 3 + (-4 - cy) * off * off;
            for (int pass = 0; pass < 2; pass++)                                            // one heap with one edge, ragged below
                for (int k = 0; k < 9; k++) blob(g, mx + side * (lx + (k % 3 - 1) * 4.5 * (1 + off * .5) + 1.6 * Math.sin(k * 2.3 + now / 90.0)), feet + ly + k / 3 * 5 * (1 - off * .6) + 2 * Math.sin(k * 4.1 + now / 110.0), (5.4 - k / 3 * 1.3) * held, k, pass);
        }
        // thrown to the ground, and away with it
        double gone = part(1480, TORN - 40, now);
        for (int i = 0; i < 13; i++) {
            double t = (now - 1330 - i * 7) / 1000.0, vx = 60 + i * 47 % 150, fy = -24 - 40 * t + 900 * t * t;
            if (t <= 0) continue;
            double px = mx + side * (20 + vx * Math.min(t, .19)), r = 3.2 - i % 3 * .7;
            if (fy >= 0) continue;
            for (int k = 0; k < 4; k++) {                                                  // a drop with a tail, drawn out by the throw
                double back = k * .011, qx = mx + side * (20 + vx * Math.max(0, Math.min(t, .19) - back)), qy = feet - 24 - 40 * (t - back) + 900 * (t - back) * Math.abs(t - back), q = Math.max(.6, r * (1 - k * .26)) * .62;
                if (k == 0) box(g, Goo.RIM, px - q - 1, qy - q - 1, 2 * q + 1);
                box(g, Goo.DARK, qx - q, qy - q, 2 * q);
            }
        }
        if (now > 1420) puddle(g, mx + side * (38 + 80 * gone), feet, 20 * part(1420, 1520, now) * (1 - part(1800, TORN - 30, now)), now, side);
    }

    /** Drops of it, large and small, that jump out of the ground, go round him and land on him, the higher the later. */
    private static void dots(Graphics g, double mx, double feet, int now, boolean behind) {
        for (int i = 0; i < 46; i++) {
            if (i % 3 == 0 != behind) continue;
            double h = hash(i, 3), k = hash(i, 9), high = 4 + 50 * (i / 46.0), from = 180 + 17 * i + 160 * h, lasts = 330 + 240 * k, p = (now - from) / lasts;
            if (p <= 0 || p >= 1) continue;
            int way = i % 2 == 0 ? 1 : -1;
            for (int t = 0; t < 4; t++) {                                                      // each with its tail
                double q = p - t * .035;
                if (q <= 0) break;
                double out = (18 + 34 * h) * way * (1 - q) * Math.cos(q * 2.6 * (k > .5 ? 1 : -.4)) + (3 * h - 1.5) * q * 2, up = high * q + (14 + 22 * k) * Math.sin(Math.PI * q) * (1 - q * .4), r = (.6 + 1.5 * h) * (1 - t * .24), dx = mx + out, dy = feet - up;
                if (t == 0 && r > 1.4) { g.setColor(Goo.RIM); g.fillRect((int) (dx - r), (int) (dy - r - 1), (int) (2 * r), (int) (2 * r + 2)); g.fillRect((int) (dx - r - 1), (int) (dy - r), (int) (2 * r + 2), (int) (2 * r)); }
                box(g, Goo.DARK, dx - r, dy - r, 2 * r);
                if (t == 0 && r > 1.5) box(g, Goo.SHINE, mx + out - r * .4, feet - up - r * .6, 1);
            }
        }
    }

    private static void box(Graphics g, int colour, double atX, double atY, double size) { g.setColor(colour); g.fillRect((int) atX, (int) atY, Math.max(1, (int) Math.round(size)), Math.max(1, (int) Math.round(size))); }

    /** A round drop of it, with the light on its upper edge. */
    private static void blob(Graphics g, double x, double y, double r, int n, int pass) {
        if (r < .8) return;
        double q = pass == 0 ? r + 1 : r;
        g.setColor(pass == 0 ? Goo.BODY : Goo.DARK);
        for (int dy = (int) -q; dy <= q; dy++) { int half = (int) Math.round(Math.sqrt(Math.max(0, q * q - dy * dy))); g.fillRect((int) x - half, (int) y + dy, half * 2 + 1, 1); }
        if (pass == 1 && n % 4 == 0) box(g, Goo.SHINE, x - r * .3, y - r * .5, 1.5);
    }

    /** It creeps: a low heap that runs ahead with thin fingers. */
    private static void puddle(Graphics g, double at, double feet, double half, int now, int way) {
        if (half < 2) return;
        for (int pass = 0; pass < 2; pass++) for (int i = (int) -half; i <= half; i++) {
            double p = i / half, high = (1 - p * p) * (4 + 1.6 * Math.sin(now / 70.0 + i * .5)) + 1;
            g.setColor(pass == 0 ? Goo.RIM : Goo.DARK);
            g.fillRect((int) at + i, (int) (feet - high) - (pass == 0 ? 1 : 0), 1, (int) high + 2);
            if (pass == 1 && (i * 7 + now / 90) % 9 == 0) { g.setColor(Goo.SHINE); g.fillRect((int) at + i, (int) (feet - high) + 1, 1, 1); }
        }
        for (int k = 0; k < 3; k++) {
            int far = (int) (6 + 4 * Math.sin(now / 80.0 + k * 2));
            g.setColor(Goo.DARK);
            g.fillRect((int) (way > 0 ? at + half - 2 : at - half - far + 2), (int) feet - 1 + k - 1, far, 1);
        }
    }

    static boolean says() { return System.currentTimeMillis() < noteUntil; }
    static void drawNote(Graphics g) {
        if (!says()) return;
        Game.lettering(16);
        int wide = Game.textWidth(note) + 14, x = (g.getClipWidth() - wide) / 2;
        g.setColor(0x10182C);
        g.fillRect(x, 44, wide, 18);
        Game.write(g, note, x + 7, 53 - Game.lineHeight() / 2, 20);
    }
}
