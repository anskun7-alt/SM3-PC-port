package pc;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.microedition.lcdui.Graphics;

/**
 * The enemies between two of their pictures, like Spider-Man (see Glide). The men in the street and Venom are skeletons as
 * he is one. The Goblin on his glider and Sandman are not: they are armour plates and lumps of sand, so there each piece
 * glides on its own to where its like is in the next picture. Only what is seen: where they are and what they do is the game's.
 */
final class Others {
    private Others() { }

    private static final int BLEND = 60, GOBLIN = 150, SANDMAN = 80, LIKE_HIM = 270, SMALL = 159, BIG = 147;

    /** What one of them showed last. */
    private static final class Shown {
        Glide.Rig look, before, goal;
        double[] v, start;
        List<Loose> now, from, to;
        double gone, takes;
        long key = -1;
        int elapsed, first, at;
        boolean next;
        void forget() { look = before = goal = null; v = start = null; now = from = to = null; next = false; key = -1; }
    }

    private static final Map<Integer, Shown> all = new HashMap<>();
    private static final Map<Object[], Glide.Layout> layouts = new java.util.IdentityHashMap<>();
    private static Object canvas;
    private static int stamp, time;
    static int drew;                                                                        // for the checks

    static void time(int ms) { time += ms; }
    static int now() { return time; }

    private static Glide.Layout layout(Object[] pieces) {
        if (canvas != Game.canvas() || stamp != Textures.stamp() || layouts.size() > 12) { canvas = Game.canvas(); stamp = Textures.stamp(); layouts.clear(); all.clear(); loose.clear(); }
        return layouts.computeIfAbsent(pieces, p -> new Glide.Layout(p, p.length == SMALL ? Glide.Layout.MAN : p.length == BIG ? Glide.Layout.BIG_MAN : Glide.Layout.HIM));
    }

    /** The game is about to draw somebody else with these small pictures. True = it is done here. */
    static boolean draws(Graphics g, Object[] pieces, int clock, int x, int y, int way) {
        if (pieces == null || clock == 5 || clock >= 905 && clock <= 906) return false;
        int n = pieces.length;
        boolean bones = n == SMALL || n == BIG || n == LIKE_HIM && pieces != Webs.his();
        if (!bones && n != GOBLIN && n != SANDMAN) return false;
        try {
            Glide.Layout lay = layout(pieces);
            Shown s = all.computeIfAbsent(clock, c -> new Shown());
            int ms = time - s.at;
            s.at = time;
            if (ms > 400 || ms < 0) s.forget();
            short[] c = Moves.clock();
            int at = clock * 8, set = c[at], step = c[at + 2], now = c[at + 4] & 0xFFFF, number = Art.frame(clock);
            long key = ((long) set << 40) | ((long) c[at + 1] << 28) | ((long) step << 16) | ((long) number << 4) | way;
            boolean held = key == s.key && now <= s.elapsed && ms > 0;
            s.elapsed = now;
            int left = Math.max(1, Art.lasts(clock, step) - now), next = held ? -1 : Art.after(clock);
            return bones ? skeleton(g, s, lay, set, number, next, key, held, ms, now, left, x, y, way) : pieces(g, s, lay, set, number, next, key, held, ms, now, left, x, y, way);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (faulty++ < 3) Home.log("glide: an enemy between two pictures was left out", e);
            all.remove(clock);
            return false;
        }
    }

    private static int faulty;

    private static boolean skeleton(Graphics g, Shown s, Glide.Layout lay, int set, int number, int next, long key, boolean held, int ms, int now, int left, int x, int y, int way) throws ReflectiveOperationException {
        Glide.Rig to = lay.rig(g, set, number, way);
        if (to == null || to.sparks) { s.forget(); return false; }                          // a shot: exactly the game's picture
        if (s.v == null || !Glide.near(s.v, to)) { s.forget(); s.v = to.v; s.look = to; s.key = key; return false; }
        if (held && s.next) { draw(g, s.v, Glide.pick(s.before, s.goal, .5, .5), x, y); return true; }       // he is stopped, webbed or stunned: just as he is
        if (key != s.key) {
            to = Glide.same(to, s.v, s.look);
            boolean far = Glide.apart(s.v, to) > 1.6;
            s.key = key;
            s.next = false;
            s.start = far ? s.v : null;
            s.gone = 0;
            s.takes = Math.max(1, Math.min(BLEND, (left + now) / 2));
            if (!far) s.look = to;
            s.goal = to;
        } else if (!s.next) to = s.goal != null ? s.goal : Glide.same(to, s.v, s.look);
        double part;
        Glide.Rig a, b;
        if (!s.next && s.start != null && (s.gone += ms) < s.takes) {
            part = s.gone / s.takes; a = s.look; b = s.goal;
        } else {
            if (!s.next) {                                                                  // he is in this picture; on to the next one
                Glide.Rig then = next < 0 || next == number ? null : lay.rig(g, set, next, way);
                s.v = to.v; s.look = to; s.start = null; s.goal = to;
                if (then == null || then.sparks || !Glide.near(to.v, then)) return false;
                s.before = to;
                s.start = to.v;
                s.goal = Glide.same(then, to.v, to);
                s.next = true;
                s.first = now;
            }
            part = Math.min(1, (now - s.first) / (double) Math.max(1, left + now - s.first)); a = s.before; b = s.goal;
        }
        s.v = Glide.between(s.start, b.v, part);
        Glide.Rig l = Glide.pick(a, b, part, .5);
        s.look = part > .5 ? b : a;
        draw(g, s.v, l, x, y);
        return true;
    }

    private static void draw(Graphics g, double[] v, Glide.Rig r, int x, int y) { drew++; Glide.draw(g, v, r, x, y); }

    // ---- plates and lumps --------------------------------------------------------------------------------------

    private static final class Loose {
        int id, flip, kind;
        double x, y, th, turn;                                                              // its middle from his feet, how it lies, and how far it is turned from that now
        boolean longer, mate;
    }

    private static final Map<Long, List<Loose>> loose = new HashMap<>();
    /** The last number of each family of pictures that show the same thing lying differently. */
    private static final int[] PLATES = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 32, 46, 58, 66, 80, 93, 109, 115, 127, 135, 149},
            LUMPS = {9, 11, 13, 17, 21, 22, 25, 31, 40, 43, 55, 68, 75, 77, 79};
    private static final int SMOKE = 27, DUST = 0, GRAINS = 4;

    private static List<Loose> of(Graphics g, Glide.Layout lay, int set, int number, int way) throws ReflectiveOperationException {
        long key = ((long) lay.all.length << 48) | ((long) set << 24) | ((long) number << 4) | way & 3;
        if (loose.containsKey(key)) return loose.get(key);
        int[][] pieces = Art.pieces(set, number);
        List<Loose> l = null;
        if (pieces != null) {
            l = new ArrayList<>();
            int[] last = lay.all.length == GOBLIN ? PLATES : LUMPS;
            for (int[] w : pieces) {
                if (w[0] >= lay.all.length || lay.all[w[0]] == null) { l = null; break; }
                int[] m = Game.measure(lay.all[w[0]]);
                if (m[2] <= 0 || m[3] <= 0) continue;
                Loose p = new Loose();
                p.id = w[0]; p.flip = w[3];
                p.x = w[1] + m[0] + m[2] / 2.0; p.y = w[2] + m[1] + m[3] / 2.0;
                if ((p.flip & 2) != 0) p.x = -p.x;
                if ((p.flip & 1) != 0) p.y = -p.y;
                if ((way & 2) != 0) { p.x = -p.x; p.flip ^= 2; }
                if ((way & 1) != 0) { p.y = -p.y; p.flip ^= 1; }
                double[] e = lay.ends(g, p.id);
                double dx = (e[2] - e[0]) * ((p.flip & 2) != 0 ? -1 : 1), dy = (e[3] - e[1]) * ((p.flip & 1) != 0 ? -1 : 1);
                p.th = Math.atan2(dy, dx);
                p.longer = Math.hypot(dx, dy) > 7;
                while (p.kind < last.length - 1 && p.id > last[p.kind]) p.kind++;
                l.add(p);
            }
        }
        loose.put(key, l);
        return l;
    }

    /** Is that smoke or dust? It stays as the game shows it. */
    private static boolean dust(Glide.Layout lay, Loose p) { return lay.all.length == GOBLIN ? p.kind == SMOKE : p.kind == DUST || p.kind == GRAINS; }

    /** Every piece of the one picture glides to its like in the other. The first half shows the small pictures of the one, then those of the other. */
    private static List<Loose> between(Glide.Layout lay, List<Loose> a, List<Loose> b, double part) {
        int[] mate = new int[a.size()], back = new int[b.size()];
        java.util.Arrays.fill(mate, -1);
        java.util.Arrays.fill(back, -1);
        for (int round = 0; round < 2; round++) while (true) {                              // first the very same picture, then one of its family, the nearest first
            double least = round == 0 ? 34 : 26;
            int i0 = -1, k0 = -1;
            for (int i = 0; i < mate.length; i++) if (mate[i] < 0 && !dust(lay, a.get(i))) for (int k = 0; k < back.length; k++) if (back[k] < 0) {
                Loose p = a.get(i), q = b.get(k);
                if (round == 0 ? p.id != q.id || p.flip != q.flip : p.kind != q.kind) continue;
                double d = Math.hypot(p.x - q.x, p.y - q.y);
                if (d < least) { least = d; i0 = i; k0 = k; }
            }
            if (i0 < 0) break;
            mate[i0] = k0;
            back[k0] = i0;
        }
        List<Loose> out = new ArrayList<>();
        boolean later = part > .5;
        for (int i = 0; i < (later ? back.length : mate.length); i++) {
            Loose own = later ? b.get(i) : a.get(i), p = new Loose();
            int m = later ? back[i] : mate[i];
            p.id = own.id; p.flip = own.flip; p.kind = own.kind; p.th = own.th; p.longer = own.longer;
            p.x = own.x; p.y = own.y; p.turn = later ? 0 : own.turn;
            if (m >= 0) {
                p.mate = true;
                Loose f = later ? a.get(m) : own, t = later ? own : b.get(m);
                p.x = f.x + (t.x - f.x) * part;
                p.y = f.y + (t.y - f.y) * part;
                double way = f.longer && t.longer ? half(t.th - f.th - f.turn) : f.id == t.id ? -f.turn : 0;
                if (Math.abs(way) > 1.1) way = 0;
                p.turn = later ? way * (part - 1) : f.turn + way * part;
            }
            out.add(p);
        }
        return out;
    }

    /** Would the armour hold together on the way? Else he is in the next picture at once, as in the phone game. Sand may flow. */
    private static boolean holds(Glide.Layout lay, List<Loose> a, List<Loose> b) {
        if (lay.all.length != GOBLIN) return true;
        List<Loose> l = between(lay, a, b, .499);
        double far = 0;
        int n = 0, lost = 0;
        for (int i = 0; i < a.size(); i++) {
            if (dust(lay, a.get(i))) continue;
            double d = 2 * Math.hypot(l.get(i).x - a.get(i).x, l.get(i).y - a.get(i).y);
            n++;
            if (l.get(i).mate) far = Math.max(far, d); else lost++;
        }
        return n == 0 || far < 17 && lost * 4 <= n;
    }

    /** A plate has no front end: turned by half a circle it lies the same. */
    private static double half(double a) { while (a > Math.PI / 2) a -= Math.PI; while (a < -Math.PI / 2) a += Math.PI; return a; }

    private static boolean pieces(Graphics g, Shown s, Glide.Layout lay, int set, int number, int next, long key, boolean held, int ms, int now, int left, int x, int y, int way) throws ReflectiveOperationException {
        List<Loose> to = of(g, lay, set, number, way);
        if (to == null) { s.forget(); return false; }
        if (s.now == null) { s.now = to; s.key = key; return false; }
        if (held && s.next) { draw(g, lay, s.now, x, y); return true; }
        if (key != s.key) { s.key = key; s.next = false; s.from = s.now == to || settled(s, to) || !holds(lay, s.now, to) ? null : s.now; s.gone = 0; s.takes = Math.max(1, Math.min(BLEND, (left + now) / 2)); }
        double part;
        if (!s.next && s.from != null && (s.gone += ms) < s.takes) { part = s.gone / s.takes; s.to = to; }
        else {
            if (!s.next) {
                List<Loose> then = next < 0 || next == number ? null : of(g, lay, set, next, way);
                s.now = to; s.from = null;
                if (then == null || !holds(lay, to, then)) return false;
                s.from = to; s.to = then; s.next = true; s.first = now;
            }
            part = Math.min(1, (now - s.first) / (double) Math.max(1, left + now - s.first));
        }
        s.now = between(lay, s.from, s.to, part);
        draw(g, lay, s.now, x, y);
        return true;
    }

    /** Has it come to that picture already? */
    private static boolean settled(Shown s, List<Loose> to) {
        if (s.now.size() != to.size()) return false;
        for (int i = 0; i < to.size(); i++) { Loose p = s.now.get(i), q = to.get(i); if (p.id != q.id || p.flip != q.flip || Math.hypot(p.x - q.x, p.y - q.y) > 1.6) return false; }
        return true;
    }

    private static void draw(Graphics g, Glide.Layout lay, List<Loose> l, double x, double y) {
        drew++;
        for (Loose p : l) Glide.piece(g, lay, p.id, p.flip, x + p.x, y + p.y, p.turn, 1);
    }

    // ---- the Goblin where our own fights draw him (see Sprite) -----------------------------------------------------

    private static List<Loose> was, goes, shows;
    private static int number = -1, side, began, seen;

    /** This picture of him, or what lies between the last one and it: put together with his feet there. False = just this picture. */
    static boolean goblin(int set, int picture, int facing, Graphics g) throws ReflectiveOperationException {
        Object[] pieces = Game.pictures("m");
        if (pieces == null || pieces.length != GOBLIN) return false;
        Glide.Layout lay = layout(pieces);
        if (time - seen > 400 || facing != side) { was = shows = null; number = -1; }
        seen = time;
        if (picture != number) {
            goes = of(g, lay, set, picture, facing > 0 ? 0 : 2);
            was = shows == null || goes == null || !holds(lay, shows, goes) ? null : shows;
            number = picture; side = facing; began = time;
            if (was == null) shows = goes;
        }
        if (was == null || goes == null || time - began >= 70) { shows = goes; return false; }
        shows = between(lay, was, goes, (time - began) / 70.0);
        return true;
    }

    static void goblin(Graphics g, double x, double y) { draw(g, layout(Game.picturesOf("m")), shows, x, y); }
}
