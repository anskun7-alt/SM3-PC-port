package pc;

import java.util.ArrayList;
import java.util.List;
import javax.microedition.lcdui.Graphics;

/**
 * Two more moves of the black suit, both on the takedown button.
 *
 * Rage: every blow with the hands fills a bar. When it is full, a direction and the takedown button let him
 * loose: a row of punches and kicks, so fast that nobody gets away, and each of them hits everyone within
 * reach of his arms and legs. The last one is a blow into the ground that throws them off.
 *
 * Spike burst: Up and the takedown button. A web catches everyone near, pulls them all to him, and black
 * spikes shoot out of his body, through them. When they stand around him already nobody is pulled: the spikes come at
 * once, out of his body and out of the ground under their feet, through all of them.
 */
final class Fury {
    private Fury() { }

    private static final int NONE = 0, RAGE = 1, BURST = 2;
    private static final int FULL = 100, BLOW = 8;
    private static int move = NONE, time, x, y;
    private static double rage;
    private static Object level;
    private static short[] health;
    private static int mine = -1;                                                           // his own strength in the picture before

    static boolean full() { return rage >= FULL; }
    static boolean busy() { return move != NONE; }
    static void clear() { move = NONE; caught.clear(); }
    static boolean drawing() { return Moves.black() && Input.ownWeb() && Game.num("ak", 0) != 1; }

    static void most() { rage = FULL; }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        Spikes.step(ms);
        fill();
        if (move == RAGE) { rage(ms); return; }
        if (move == BURST) { burst(ms); return; }
        if (!free || !Moves.black() || !Input.ownWeb() || !Venom.stands() || Venom.drawing()) return;
        x = Game.num("bb", 0);
        y = Game.num("bc", 0);
        boolean full = rage >= FULL && Skills.has(Skills.RAGE), bursts = Skills.has(Skills.BURST);
        if (full && within(150) > 0) Prompts.offer("Rage", Game.flag("U", false) ? Prompts.RIGHT : Prompts.LEFT, Prompts.SPECIAL);
        if (bursts && Spikes.ready() && targets().size() > 0) Prompts.offer(around().size() > 1 ? "Spikes all around" : "Spike burst", Prompts.SPECIAL);
        if (!Buttons.special || Combos.wants()) return;
        if (full && Moves.way() != 0) begin(RAGE);
        else if (bursts && Spikes.ready() && Moves.way() == 0 && !targets().isEmpty()) {
            List<Integer> close = around();
            begin(BURST);
            Spikes.used();
            Fair.cost(80);
            thorns = close.size() > 1;
            if (thorns) {                                                                  // they are here already
                for (int i : close) caught.add(new int[] {i, Moves.placeX(i), Moves.placeY(i), Moves.placeX(i)});
                time = PULLED - BENDS;
                grow();
                java.util.Random r = new java.util.Random();
                for (int at = -REACHES; at <= REACHES; at += 13 + r.nextInt(8)) {
                    if (Math.abs(at) < 16 || !Moves.ground(x + at, y) || !Moves.open(x, x + at, y)) continue;
                    Goo s = new Goo(x + at, y + 1, 90 - at * .12 + r.nextInt(17) - 8, 26 + r.nextInt(34), 7 + r.nextInt(5));
                    s.wait = Math.abs(at);                                                   // it runs outwards through the ground
                    spikes.add(s);
                }
                for (int[] c : caught) for (int n = -1; n <= 1; n += 2) {
                    Goo s = new Goo(c[1] + n * 7, y + 1, 90 - n * 9, 56 + r.nextInt(14), 10);
                    s.wait = Math.abs(c[1] - x) / 2;
                    spikes.add(s);
                }
                Game.run("g", 8);
                return;
            }
            for (int i : targets()) caught.add(new int[] {i, Moves.placeX(i), Moves.placeY(i), 0});
            int[] side = {0, 0};
            caught.sort((a, b) -> Math.abs(a[1] - x) - Math.abs(b[1] - x));
            for (int[] c : caught) {                                                        // one behind the other, on the side each comes from
                int s = c[1] >= x ? 1 : 0, way = s * 2 - 1;
                c[3] = x + way * (27 + 13 * side[s]++);
                while (c[3] != x && !Moves.open(x, c[3], y)) c[3] -= way;
            }
            grow();
            Game.run("g", 7);
        }
    }

    private static void begin(int what) throws ReflectiveOperationException {
        Buttons.used();
        move = what;
        time = 0;
        struck = -1;
        caught.clear();
        if (what == RAGE && Moves.way() != 0) face(Moves.way());
        Moves.noWeb();
        Game.run("l", Venom.HELD);
        Game.setNum("bk", 0);
    }

    static void face(int way) {
        Game.setFlag("U", way > 0);
        Game.setNum("bo", way > 0 ? 0 : 2);
    }

    /** The bar: enemies close to him who lose strength were hit by his hands. Being hit makes him angry too. */
    private static void fill() throws ReflectiveOperationException {
        short[] now = Moves.health();
        int own = Game.num("aY", 0), px = Game.num("bb", 0), py = Game.num("bc", 0);
        if (Moves.round() != level) { level = Moves.round(); rage = 0; Spikes.fresh(); health = null; mine = own; clear(); }
        if (Moves.black() && health != null && health.length == now.length && !busy() && !Venom.busy()) {
            for (int i = 0; i < Moves.people(); i++) {
                int lost = health[i] - now[i];
                if (lost > 0 && lost < 300 && Math.abs(Moves.placeX(i) - px) < 80 && Math.abs(Moves.placeY(i) - py) < 60) { rage = Math.min(FULL, rage + BLOW); Spikes.blow(); }
            }
            if (mine - own > 10) rage = Math.min(FULL, rage + 4);
        }
        mine = own;
        health = now.clone();
    }

    private static int within(int reach) throws ReflectiveOperationException {
        int n = 0;
        for (int i = 0; i < Moves.people(); i++) if (Venom.stabbed(i, y, 30) && Math.abs(Moves.placeX(i) - x) < reach) n++;
        return n;
    }

    // ---- rage -----------------------------------------------------------------------------------------

    /** Wind-up and blow: which animation and which step of it. Punches, high and low kicks, a flying kick. */
    private static final int[][] BLOWS = {{38, 2, 39, 0}, {36, 2, 36, 3}, {28, 0, 28, 1}, {30, 1, 31, 0}, {36, 2, 36, 3}, {38, 2, 39, 0}, {26, 2, 26, 3}, {28, 0, 28, 1},
                                          {36, 2, 36, 3}, {30, 1, 31, 0}, {38, 2, 39, 0}, {69, 0, 6, 1}};
    private static final int WIND = 55, ONE = 150, REACH = 78, END = 700;                              // at the end he kneels there, out of breath: that is the price
    private static int struck;
    private static final List<int[]> marks = new ArrayList<>();                             // where a blow landed, and when

    private static void rage(int ms) throws ReflectiveOperationException {
        time += ms;
        if (Game.num("aX", 0) != Venom.HELD) { move = NONE; return; }
        Moves.noWeb();
        int last = BLOWS.length - 1, n = Math.min(last, time / ONE), in = time - n * ONE, windUp = n == last ? 150 : WIND;
        int[] b = BLOWS[n];
        if (in < windUp && struck < n) {
            if (in <= ms) turn(n);
            follows(ms, windUp - in);
            Moves.pose(b[0], b[1]);
        } else {
            if (struck < n) { struck = n; blow(n == last); }
            if (n == last) Venom.fist(); else Moves.pose(b[2], b[3]);
        }
        Moves.place(x, y);
        for (int i = 0; i < Moves.people(); i++)                                             // nobody in reach gets to hit back
            if (n < last && i >= (Moves.boss() ? 1 : 0) && Venom.stabbed(i, y, 30) && Math.abs(Moves.placeX(i) - x) < REACH) Moves.stagger(i, x);
        rage = Math.max(0, FULL - FULL * time / (double) (last * ONE));
        if (n == last && in > END) {
            move = NONE;
            rage = 0;
            Fair.cost(120);
            Game.run("l", 0);
        }
    }

    /** They reel back from every blow, and he goes after them: the next one does not go into the air. left: until it lands. */
    private static void follows(int ms, int left) throws ReflectiveOperationException {
        int way = Game.flag("U", false) ? 1 : -1, least = 170;
        for (int i = 0; i < Moves.people(); i++) if (Venom.stabbed(i, y, 30) && way * (Moves.placeX(i) - x) > -6) least = Math.min(least, way * (Moves.placeX(i) - x));
        if (least >= 170 || least <= 44) return;
        int to = x + way * (int) Math.ceil((least - 44) * Math.min(1, ms / (double) Math.max(ms, left)));
        to = (int) Body.inside(x, y - 26, to, 16);
        if (Moves.ground(to, y)) x = to;
    }

    /** To the side where someone is; with enemies on both sides he goes from one to the other. */
    private static void turn(int n) throws ReflectiveOperationException {
        boolean[] there = new boolean[2];
        for (int i = 0; i < Moves.people(); i++)
            if (Venom.stabbed(i, y, 30) && Math.abs(Moves.placeX(i) - x) < REACH) there[Moves.placeX(i) >= x ? 1 : 0] = true;
        if (!there[0] && !there[1])                                                         // all out of reach: after the nearest one
            for (int i = 0, near = 170; i < Moves.people(); i++) { int far = Math.abs(Moves.placeX(i) - x); if (Venom.stabbed(i, y, 30) && far < near) { near = far; there[0] = Moves.placeX(i) < x; there[1] = !there[0]; } }
        if (there[0] && there[1]) face(n % 2 == 0 ? 1 : -1); else if (there[0]) face(-1); else if (there[1]) face(1);
    }

    private static void blow(boolean last) throws ReflectiveOperationException {
        Game.run("g", 9);
        if (last) Game.run("x", 280);
        for (int i = 0; i < Moves.people(); i++) {
            int ex = Moves.placeX(i), ey = Moves.placeY(i), way = ex >= x ? 1 : -1;
            if (!Venom.stabbed(i, y, 30) || Math.abs(ex - x) > (last ? REACH + 40 : REACH)) continue;
            marks.add(new int[] {ex - way * 6, ey - 24 - (struck * 13) % 22, time});
            Blood.splash(ex, ey - 34, way, last ? 10 : 3, ey);
            if (i == 0 && Moves.boss()) { if (last || struck % 4 == 2) Game.run("p", last ? 40 : 15); continue; }
            Moves.beat(i, way, last ? 50 : 10, last);                                       // 160 in all for everyone in reach (it was 334)
        }
    }

    // ---- the spikes out of his body --------------------------------------------------------------------

    private static final int OUT = 110, PULLED = 420, STAB = 60, HOLD = 800, FREE = 960, FAR = 290;
    private static final List<int[]> caught = new ArrayList<>();                            // number, where from (two), where to
    private static final List<Goo> spikes = new ArrayList<>();

    /** Thorns to all sides and a few tendrils between them, every time others. */
    private static void grow() {
        java.util.Random r = new java.util.Random();
        spikes.clear();
        int n = 0;
        for (double a = -20; a <= 200; a += 13.75, n++) {                                   // an even fan of straight thorns, long and short in turn, all at once
            double rad = Math.toRadians(a), from = 6;
            double px = x + Math.cos(rad) * from, py = y - 32 - Math.sin(rad) * from;
            Goo s = new Goo(px, py, a, (n % 2 == 0 ? 46 : 32) + r.nextInt(5), n % 2 == 0 ? 7 : 5);
            s.bend = 0;
            s.wait = n % 2 == 0 ? 0 : 40;
            spikes.add(s);
        }
    }

    private static final int REACHES = 104, BENDS = 190;
    private static boolean thorns;

    /** Those who stand so near that nobody has to be pulled. */
    private static List<Integer> around() throws ReflectiveOperationException {
        List<Integer> all = new ArrayList<>();
        for (int i = Moves.boss() ? 1 : 0; i < Moves.people() && all.size() < 8; i++)
            if (Moves.alive(i) && !Moves.thrown(i) && Moves.standing(i) && Math.abs(Moves.placeX(i) - x) < REACHES - 12 && Math.abs(Moves.placeY(i) - y) < 26 && Moves.open(x, Moves.placeX(i), y)) all.add(i);
        return all;
    }

    private static List<Integer> targets() throws ReflectiveOperationException {
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < Moves.people() && all.size() < 8; i++)
            if (Moves.canWeb(i) && Math.abs(Moves.placeX(i) - x) < FAR && Math.abs(Moves.placeY(i) - y) < 70 && Moves.line(x, y, Moves.placeX(i), Moves.placeY(i))) all.add(i);
        int from = x;
        while (all.size() > 3) {                                                             // the three nearest
            int far = all.get(0);
            for (int i : all) if (Math.abs(Moves.placeX(i) - from) > Math.abs(Moves.placeX(far) - from)) far = i;
            all.remove((Integer) far);
        }
        return all;
    }

    private static void burst(int ms) throws ReflectiveOperationException {
        int was = time;
        time += ms;
        boolean here = Game.num("aX", 0) == Venom.HELD;
        if (here) {
            Moves.noWeb();
            if (time < PULLED) { if (thorns) Moves.pose(40, 0); else Moves.pose(time < OUT ? 18 : 59, 0); } else Moves.pose(78, Math.min(3, (time - PULLED) / 90));
            Moves.place(x, y);
        }
        if (was < OUT && time >= OUT) for (int[] c : caught) if (Moves.alive(c[0])) Game.run("e", c[0], 17);
        if (was < PULLED && time >= PULLED) {
            Game.run("g", 9);
            Game.run("x", 280);
            for (int[] c : caught) {
                if (!Moves.alive(c[0])) continue;
                Moves.fall(c[0], c[3] >= x ? 1 : -1);
                Blood.splash(c[3], y - 40, 0, 12, y);
            }
            if (Moves.boss() && Math.abs(Moves.placeX(0) - x) < 70 && Venom.stabbed(0, y, 40)) Game.run("p", 40);
        }
        for (int[] c : caught) {
            if (time < OUT || time >= HOLD || thorns && time < PULLED) continue;
            double part = Math.min(1, (time - OUT) / (double) (PULLED - OUT));
            part *= part;
            int ex = (int) Math.round(c[1] + (c[3] - c[1]) * part), ey = (int) Math.round(c[2] + (y - c[2]) * part);
            if (time < PULLED) Moves.drag(c[0], ex, ey);
            else Moves.hold(c[0], c[3], y - Math.min(14, (time - PULLED) / 5));
        }
        if (was < HOLD && time >= HOLD || !here && time < HOLD) {
            for (int[] c : caught) Moves.pierced(c[0], c[3], y);
            caught.clear();
            time = Math.max(time, HOLD);
        }
        if (time < FREE) return;
        move = NONE;
        if (here) Game.run("l", 0);
    }

    // ---- what is seen -----------------------------------------------------------------------------

    static void draw(Graphics g, int left, int top) {
        if (move == RAGE) {
            for (int[] m : new ArrayList<>(marks)) {
                int t = time - m[2], px = m[0] - left, py = m[1] - top, from = 3 + t / 14, to = from + 5;
                if (t < 0 || t > 90) { if (t != 0) marks.remove(m); continue; }
                g.setColor(t < 45 ? 0xFFFFFF : 0x8FC6FF);
                for (int d = 0; d < 8; d++) {
                    double a = d * Math.PI / 4 + .3;
                    g.drawLine(px + (int) (Math.cos(a) * from), py + (int) (Math.sin(a) * from), px + (int) (Math.cos(a) * to), py + (int) (Math.sin(a) * to));
                }
            }
            return;
        }
        marks.clear();
        if (move != BURST) return;
        int hx = x - left, hy = y - top - 32;
        if (time < PULLED) {
            if (thorns) { double in = 1 - (PULLED - time) / (double) BENDS; for (int i = 0; i < 9; i++) { int at = (i - 4) * 9; g.setColor(i % 2 == 0 ? Goo.DARK : Goo.RIM); g.fillRect(x - left + (int) (at * in), y - top - 1 - i % 3, 6, 2 + i % 3); } return; }
            for (int[] c : new ArrayList<>(caught)) {
                try {
                    int way = c[1] >= x ? 1 : -1, sx = hx + way * 14, tx = Moves.placeX(c[0]) - left - way * 6, ty = Moves.placeY(c[0]) - top - 30, part = Math.min(OUT, time);
                    double reach = part / (double) OUT;                                       // the suit's own arm reaches for him: black, not a white web
                    int ex = (int) (sx + (tx - sx) * reach), ey = (int) (hy + (ty - hy) * reach);
                    for (int k = -1; k <= 1; k++) { g.setColor(k == 0 ? Goo.RIM : Goo.DARK); g.drawLine(sx, hy + k, ex, ey + k); g.drawLine(sx, hy + k * 2, ex, ey + k); }
                    g.setColor(Goo.DARK);
                    g.fillRect(ex - 3, ey - 3, 7, 7);
                    if (time > OUT) for (int k = 0; k < 4; k++) { g.setColor(k % 2 == 0 ? Goo.DARK : Goo.RIM); g.fillRect(tx - 8, ty - 6 + k * 9, 16 + k % 2 * 2, 3); }      // wound around his chest
                } catch (ReflectiveOperationException e) { return; }
            }
            return;
        }
        double sinks = time > HOLD ? Math.max(0, 1 - (time - HOLD) / 150.0) : 1;
        for (Goo s : new ArrayList<>(spikes)) s.draw(g, left, top, Math.max(0, Math.min(1, (time - PULLED - s.wait) / (double) (s.curl == 0 ? STAB : 260))) * sinks, time);
    }

    /** The two meters in the corner at the top right: the rage (his blows fill it) and the goo for the spikes (it comes back by itself). */
    static void bars(Graphics g) {
        if (!drawing()) return;
        Spikes.bar(g, 0, rage / FULL, "RAGE", 0x9A2430, 0xFF6A5A, move == RAGE);
        Spikes.draw(g, 1);
    }
}
