package pc;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.microedition.lcdui.Graphics;

/**
 * The venom spikes: only in the black suit, in the air, with the web button and the takedown button together.
 * A web from one hand pulls him down while the other is a fist already; he punches the floor, black goo runs
 * over all of it to both sides and drips from its edge, and spikes and tendrils shoot up out of it, never the
 * same twice, through everyone who stands there. They hang on them for a moment, then the goo runs back to him.
 * Four at most, and it takes more than half of their strength: who was hurt before does not get up again. The suit
 * needs twelve seconds before it can do it once more.
 */
final class Venom {
    private Venom() { }

    private static final int REACH = 140, MOST = 4, AIM = 190, WIND_UP = 70, SPREAD = 380, STAB = 90, HOLD = 1500, FREE = 1720, GONE = 2100;
    private static final int LIFT = 24, LOW = 1, BACK = 13, FRONT = 15;      // the floor is seen from a little above: so far behind and before the feet
    /** What he is doing for the game meanwhile: one of its own moves in which nobody can hit him. */
    static final int HELD = 32;

    private static final List<Goo> spikes = new ArrayList<>(), arms = new ArrayList<>();
    private static final List<int[]> caught = new ArrayList<>();                           // who hangs on them: number, place, time
    private static final List<double[]> drops = new ArrayList<>();                         // place, speed
    private static final Random random = new Random();
    private static volatile int time = -1;
    private static int air = -1, lift, fromY, x, y, side, left, right, seed;
    private static boolean doing, bossHit;

    /** Is he doing it right now? (The goo may still be there when he is not.) */
    static boolean busy() { return doing; }
    static boolean drawing() { return time >= 0 || air >= 0; }
    static void clear() { time = air = -1; doing = false; caught.clear(); spikes.clear(); arms.clear(); drops.clear(); }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        if (air >= 0) { down(ms); return; }
        if (time >= 0) { go(ms); return; }
        if (!free || !Spikes.ready() || !Moves.black() || !Input.ownWeb() || !Skills.has(Skills.SPIKES)) return;
        if (!Moves.air(Game.num("aX", 0)) || Game.flag("R", false) || Game.flag("al", false)) return;
        x = Game.num("bb", 0);
        fromY = Game.num("bc", 0);
        y = Moves.floorBelow(x, fromY);
        if (y < 0 || y - fromY < LOW) return;
        if (near()) Prompts.offer("Venom spikes", Prompts.SPECIAL);
        if (!Buttons.special || Combos.wants()) return;
        Buttons.used();
        Spikes.used();
        Fair.cost(50);
        side = Game.flag("U", false) ? 1 : -1;
        lift = Math.max(7, 58 - (y - fromY));                                              // out of a low jump he rises first
        while (lift > 7 && (Moves.solid(x, fromY - lift - 50) || Moves.solid(x, fromY - lift - 28))) lift -= 3;
        air = 0;
        doing = true;
        hold();
        Game.run("g", 7);
    }

    private static void hold() throws ReflectiveOperationException {
        Moves.noWeb();
        if (Game.num("aX", 0) != HELD) { Game.run("l", HELD); Game.setNum("bk", 0); }
    }

    /** In the air: the web flies to the floor, then it pulls him down, the fist above his head. */
    private static void down(int ms) throws ReflectiveOperationException {
        air += ms;
        if (Game.ask("h", false)) { clear(); return; }                        // he was hit
        hold();
        if (air < AIM) {
            Moves.pose(22, 1);
            Moves.place(x, fromY - (int) Math.round(lift * Math.sin(Math.min(1, air / (double) AIM) * Math.PI / 2)));
            return;
        }
        double fall = (air - AIM) / 1000.0;
        int at = fromY - lift + (int) Math.round(500 * fall + 3400 * fall * fall);
        if (at < y) {
            Moves.pose(69, 0);
            Moves.place(x, at);
            return;
        }
        air = -1;
        fist();
        Moves.place(x, y);
        open();
    }

    /** Down on one knee, the fist in the floor. */
    static void fist() throws ReflectiveOperationException { if (Art.ready()) Art.pose(Art.FIST); else Moves.pose(72, 3); }

    /** On the ground, with nothing else going on. */
    static boolean stands() {
        int now = Game.num("aX", 0);
        return (now <= 5 || now == 12 || now == 40) && !Game.flag("R", false) && !Game.flag("X", false) && !Game.flag("al", false) && !Game.flag("Z", false);
    }

    private static double between(double from, double to) { return from + random.nextDouble() * (to - from); }

    /** The floor he has come down on, and everything that will grow out of it. */
    private static void open() throws ReflectiveOperationException {
        left = end(-1);
        right = end(1);
        time = 0;
        bossHit = false;
        seed = random.nextInt(1000);
        spikes.clear();
        caught.clear();
        arms.clear();
        drops.clear();
        for (double at = left + between(3, 16); at < right - 4; at += between(5, 21)) {    // all over the floor, nothing in a row
            if (Math.abs(at - x) < 20) continue;
            double depth = between(-BACK + 3, FRONT - 3), kind = random.nextDouble(), outwards = at > x ? -between(0, 26) : between(0, 26);
            Goo s;
            if (kind < .6) {
                s = new Goo(at, y + depth, 90 + outwards + between(-12, 12), between(11, 34), between(4, 7));
                s.bend = between(-22, 22);
            } else if (kind < .75) {
                s = new Goo(at, y + depth, 90 + outwards / 2 + between(-9, 9), between(42, 70), between(6, 10));
                s.bend = between(-14, 14);
            } else {
                s = tendril(at, y + depth, 90 + outwards + between(-25, 25), between(34, 72), between(4, 7));
            }
            s.wait = random.nextInt(330);
            spikes.add(s);
        }
        spikes.sort((a, b) -> Double.compare(a.y, b.y));
        for (int i = 0; i < 6; i++) {                                                      // and out of his back
            Goo a = tendril(x - side * between(2, 10), y - between(24, 34), 90 + side * between(8, 88), between(34, 78), between(4, 7));
            a.wait = 60 + random.nextInt(260);
            arms.add(a);
        }
        for (int i = 0; i < 16; i++) drops.add(new double[] {x + side * 10, y - 3, between(-170, 170), -between(60, 260)});
    }

    static Goo tendril(double x, double y, double angle, double length, double wide) {
        Goo t = new Goo(x, y, angle, length, wide);
        int way = random.nextBoolean() ? 1 : -1;
        t.bend = -way * between(10, 70);
        t.curl = way * between(260, 560);
        t.sway = between(12, 34);
        t.beat = random.nextInt(1000);
        return t;
    }

    /** How far the goo can run to that side: to the next wall, or the end of the floor. */
    private static int end(int way) throws ReflectiveOperationException {
        int at = x;
        while (Math.abs(at - x) < REACH && Moves.ground(at + way * 3, y) && Moves.open(at, at + way * 3, y)) at += way * 3;
        return at;
    }

    private static boolean near() throws ReflectiveOperationException {
        for (int i = 0; i < Moves.people(); i++)
            if (stabbed(i) && Math.abs(Moves.placeX(i) - x) < REACH - 10 && Moves.open(x, Moves.placeX(i), y)) return true;
        return false;
    }

    /** Someone who stands on this floor, and whom the story does not need. */
    private static boolean stabbed(int i) throws ReflectiveOperationException { return stabbed(i, y, 30); }

    static boolean stabbed(int i, int y, int high) throws ReflectiveOperationException {
        if (!Moves.alive(i) || Math.abs(Moves.placeY(i) - y) > high || Game.num("ak", 0) == 4 && i == 3) return false;
        return i == 0 && Moves.boss() ? !Game.ask("k", true) : !Moves.thrown(i);
    }

    /** How far the goo has run; at the end it runs back to him. */
    private static int reach(int t) {
        double part = Math.max(0, Math.min(1, (t - WIND_UP) / (double) SPREAD)), back = t < HOLD ? 0 : Math.min(1, (t - HOLD) / (double) (GONE - HOLD));
        return (int) (REACH * (1 - (1 - part) * (1 - part)) * (1 - back * back));
    }

    private static void go(int ms) throws ReflectiveOperationException {
        int was = time;
        time += ms;
        if (doing) {
            if (Game.num("aX", 0) != HELD) {                                               // he was hit: the spikes sink at once
                let();
                doing = false;
                time = Math.max(time, HOLD);
            } else {
                Moves.noWeb();
                if (time < HOLD + 60) fist(); else if (time < HOLD + 150) Art.picture(52); else Art.picture(53);
                Moves.place(x + (time > WIND_UP && time < WIND_UP + 260 ? time / 35 % 2 : 0), y);
            }
        }
        if (was < WIND_UP && time >= WIND_UP) {                                            // the fist
            Game.run("g", 9);
            Game.run("x", 400);
            Moves.dust(x + side * 10, y);
        }
        if (time > WIND_UP) for (double[] d : drops) { d[0] += d[2] * ms / 1000; d[1] += d[3] * ms / 1000; d[3] += ms * .75; }
        int wide = reach(time);
        if (time < HOLD) {
            for (Goo s : spikes) if (s.since < 0 && Math.abs(s.x - x) + 10 < wide) s.since = time + s.wait;
            for (int i = 0; i < Moves.people(); i++) {
                int ex = Moves.placeX(i);
                if (ex < left - 4 || ex > right + 4 || Math.abs(ex - x) + 8 > wide || hangs(i) || !stabbed(i) || caught.size() >= MOST) continue;
                stab(i, ex);
            }
        }
        for (int[] c : caught) {
            double up = Math.min(1, (time - c[2]) / (double) STAB);
            Moves.hold(c[0], c[1], y - (int) Math.round(LIFT * up) - (time - c[2] < 500 ? (time - c[2]) / 45 % 2 : 0));
        }
        if (was < HOLD && time >= HOLD && doing) let();
        if (doing && time >= FREE) {
            doing = false;
            if (Game.num("aX", 0) == HELD) Game.run("l", 0);
        }
        if (time >= GONE) clear();
    }

    private static boolean hangs(int i) {
        for (int[] c : caught) if (c[0] == i) return true;
        return false;
    }

    private static void stab(int i, int ex) throws ReflectiveOperationException {
        boolean boss = i == 0 && Moves.boss();
        if (boss && bossHit) return;
        int way = ex >= x ? 1 : -1, many = 3 + random.nextInt(4);
        for (int n = 0; n < many; n++) {
            double off = n == 0 ? between(-3, 3) : between(-24, 24);
            Goo s = new Goo(ex + off, y + between(-4, 9), 90 + (n == 0 ? between(-5, 5) : off * .8 + between(-8, 8)), n == 0 ? between(72, 88) : between(40, 74), n == 0 ? between(8, 11) : between(5, 9));
            s.bend = between(-16, 16);
            s.since = time + (n == 0 ? 0 : random.nextInt(140));
            s.enemy = i;
            spikes.add(s);
        }
        Game.run("g", 9);
        Blood.splash(ex, y - 40, 0, 16, y);
        Blood.splash(ex, y - 46, way, 6, y);
        if (boss) { bossHit = true; Game.run("p", 40); return; }
        Moves.fall(i, way);
        caught.add(new int[] {i, ex, time});
    }

    /** The spikes let go of them. */
    private static void let() throws ReflectiveOperationException {
        for (int[] c : caught) Moves.pierced(c[0], c[1], y);
        caught.clear();
    }

    // ---- what is seen -----------------------------------------------------------------------------

    static void draw(Graphics g, int viewX, int viewY) {
        int in = air;
        if (in >= 0) {                                                                     // the web that pulls him
            int hx = x - viewX + side * (in < AIM ? 14 : 9), hy = Game.num("bc", 0) - viewY - (in < AIM ? 31 : 30), far = y + 4 - viewY - hy, to = in < 110 ? far * in / 110 : far;
            if (in < 110) Webs.shot(g, hx, hy, hx + side * (in < AIM ? 4 : 2), hy + far, in / 110.0);
            else { Webs.string(g, hx, hy, hx + side * (in < AIM ? 4 : 2), hy + far); Webs.net(g, hx + side * 2, hy + far - 2, 0, (in - 110) / 90.0); }
            return;
        }
        int t = time;
        if (t < WIND_UP) return;
        int wide = reach(t), from = Math.max(left, x - wide), to = Math.min(right, x + wide);
        puddle(g, viewX, viewY, from, to, t);
        double sinks = t < HOLD ? 1 : Math.max(0, 1 - (t - HOLD) / 260.0);
        for (Goo a : new ArrayList<>(arms)) a.draw(g, viewX, viewY, out(t - WIND_UP - a.wait, 240) * sinks, t);
        for (Goo s : new ArrayList<>(spikes))
            if (s.since >= 0 && t > s.since) s.draw(g, viewX, viewY, out(t - s.since, s.curl == 0 ? STAB : 260) * sinks, t);
        for (double[] d : new ArrayList<>(drops)) {
            if (d[1] > y + 10) continue;
            g.setColor(Goo.RIM);
            g.fillRect((int) d[0] - viewX - 1, (int) d[1] - viewY - 1, 4, 4);
            g.setColor(Goo.DARK);
            g.fillRect((int) d[0] - viewX, (int) d[1] - viewY, 3, 3);
        }
    }

    /** Fast out, a little too far, and back. */
    private static double out(int t, int takes) {
        if (t <= 0) return 0;
        double up = Math.min(1, t / (double) takes);
        return up < 1 ? 1 - (1 - up) * (1 - up) : 1 + .07 * Math.exp(-(t - takes) / 90.0) * Math.sin((t - takes) / 18.0);
    }

    private static double noise(int at, double size) { return Math.sin((at + seed) / size) * .6 + Math.sin((at + seed * 3) / (size * .41)) * .4; }

    /** The goo: it covers the floor from its back edge to its front edge, and hangs over that in drops. */
    private static void puddle(Graphics g, int viewX, int viewY, int from, int to, int t) {
        int floor = y - viewY;
        int[] people = around();
        for (int at = from; at <= to; at++) {
            int px = at - viewX, away = Math.min(at - from, to - at);
            double tip = Math.min(1, Math.sqrt(Math.max(0, away) / 24.0)), feet = 1;
            for (int p : people) feet = Math.min(feet, Math.max(0, (Math.abs(p - at) - 15) / 12.0));    // legs stand in it: there it stays low
            double creeps = 1.2 * Math.sin((at + seed) / 6.0 + t / 170.0);
            int back = (int) Math.round(tip * (2 + (BACK - 2) * feet + 2 * noise(at, 9) * feet + creeps)), front = (int) Math.round(tip * (FRONT - 1 + 2 * noise(at + 400, 12)));
            if (back + front < 1) continue;
            g.setColor(Goo.BODY);
            g.fillRect(px, floor - back, 1, back + front);
            g.setColor(Goo.DARK);
            g.fillRect(px, floor + front / 3, 1, front - front / 3);
            g.setColor(noise(at, 5) > .55 ? Goo.SHINE : Goo.RIM);
            g.fillRect(px, floor - back, 1, 1);
            for (int band = 0; band < 3; band++) {                                          // light that moves over the wet skin
                double shine = noise(at * 2 + band * 170 + t / 26 * (band == 1 ? -1 : 1), 17 + band * 5);
                int row = (band * 9 - 5) + (int) Math.round(1.5 * noise(at + band * 60, 8));
                if (shine < .5 || row <= -back + 1 || row >= front - 1) continue;
                g.setColor(shine > .86 ? Goo.SHINE : Goo.RIM);
                g.fillRect(px, floor + row, 1, 1);
            }
        }
        for (int at = left + 4 + seed % 9, n = 0; at < right - 3; at += 9 + (seed * 7 + n * 31) % 23, n++) {     // drops over the edge
            if (at < from + 8 || at > to - 8) continue;
            int most = 6 + (seed + n * 37) % 22, long_ = (int) Math.min(most, Math.max(0, (reach(t) - Math.abs(at - x)) * .25)), half = 1 + (seed + n * 13) % 2, px = at - viewX, top = floor + FRONT - 3;
            g.setColor(Goo.DARK);
            g.fillRect(px - half - 1, top, half * 2 + 3, 4);
            g.fillRect(px - half, top, half * 2 + 1, long_ + 3);
            g.fillRect(px - half - 1, top + long_, half * 2 + 3, 3);
            g.setColor(Goo.RIM);
            g.fillRect(px - half, top + 3, 1, long_);
        }
    }

    private static int[] around() {
        try {
            int[] p = new int[Moves.people() + 1];
            int n = 0;
            p[n++] = x;
            for (int i = 0; i < p.length - 1; i++) p[n++] = Math.abs(Moves.placeY(i) - y) < 50 && Moves.alive(i) ? Moves.placeX(i) : -9999;
            return p;
        } catch (ReflectiveOperationException e) { return new int[] {x}; }
    }
}
