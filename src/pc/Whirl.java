package pc;

import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import javax.microedition.lcdui.Graphics;

/**
 * The man on the web becomes the weapon: Down + the web button with a webbed enemy near. Spider-Man swings him around
 * himself, through everyone who stands there, and lets him go into the next one.
 */
final class Whirl {
    private Whirl() { }

    private static final int OUT = 110, IN = 190, AROUND = 820, SPARE = 966, WIDE = 120, HIGH = 92, FAR = 62, NEAR = 130;
    private static int time = -1, clock, kind, side, startX, x, y;
    private static double angle, px, py;
    private static final Set<Integer> down = new HashSet<>();

    static boolean busy() { return time >= 0; }
    static void clear() { time = -1; }

    /** Is there someone he would hit? */
    static boolean pays(int i) throws ReflectiveOperationException {
        for (int n = 0; n < Moves.people(); n++) if (n != i && target(n, NEAR * 2)) return true;
        return false;
    }

    private static boolean target(int n, int far) throws ReflectiveOperationException {
        return Moves.alive(n) && (Moves.standing(n) || n == 0 && Moves.boss()) && Moves.far(n) < far && Math.abs(Moves.placeY(n) - Game.num("bc", 0)) < 40;
    }

    static void begin(int i) throws ReflectiveOperationException {
        clock = Moves.clockOf(i);
        kind = Moves.kind(i);
        x = Game.num("bb", 0);
        y = Game.num("bc", 0);
        startX = Moves.placeX(i);
        px = startX;
        py = -30;
        side = startX >= x ? 1 : -1;
        time = 0;
        down.clear();
        Game.startClock(SPARE, ((int[]) Moves.in("a", int[].class).get(null))[kind], 22);
        Troopers.same(SPARE, clock);
        Game.run("e", i, 17);
        Game.run("g", 7);
        Fury.face(side);
        Body.hold();
    }

    static void step(int ms) throws ReflectiveOperationException {
        time += ms;
        int i = Troopers.find(clock);
        if (i < 0 || !Moves.alive(i) || Game.num("aX", 0) != Venom.HELD) {
            if (i >= 0 && Moves.alive(i)) Moves.drag(i, (int) px, y);
            time = -1;
            if (Game.num("aX", 0) == Venom.HELD) Game.run("l", 0);
            return;
        }
        Body.hold();
        Moves.place(x, y);
        Moves.waits(i, 3000);
        if (time < OUT) return;
        Art.hide(clock);
        Art.still(SPARE, kind == 2 ? 106 : 89);
        double turns = Math.max(0, time - OUT - IN) / (double) AROUND, in = Math.min(1, (time - OUT) / (double) IN);
        angle = (side > 0 ? 0 : Math.PI) - side * turns * turns * (3 - 2 * turns) * Math.PI * 4;        // twice around, the second time faster
        double tx = Math.cos(angle) * FAR, ty = -32 + Math.sin(angle) * 13;
        px = Body.inside(x, y - 34, startX + (x + tx - startX) * in, 24);
        py = -30 + (ty + 30) * in - Math.sin(in * Math.PI) * 10;
        Moves.drag(i, (int) Math.round(px), y);
        if (in >= 1) for (int n = 0; n < Moves.people(); n++) {
            boolean boss = n == 0 && Moves.boss();
            int who = boss ? -1 : Moves.clockOf(n);
            if (n == i || down.contains(who) || !target(n, NEAR) || Math.abs(Moves.placeX(n) - px) > 26) continue;
            down.add(who);
            int way = Moves.placeX(n) >= x ? 1 : -1;
            Game.run("g", 9);
            if (boss) { Game.run("p", 20); continue; }
            Moves.look(n, -way);
            Game.run("e", n, 38);
            Game.run("g", n, 40);
            Blood.splash(Moves.placeX(n), Moves.placeY(n) - 34, way, 4, Moves.placeY(n));
        }
        if (turns < 1) return;
        time = -1;
        int way = side, least = 340;
        for (int n = 0; n < Moves.people(); n++) if (n != i && target(n, least)) { least = Moves.far(n); way = Moves.placeX(n) >= x ? 1 : -1; }
        Game.run("g", 7);
        Body.follow(way);
        Moves.flyOn(i, way, (int) px);
    }

    static void draw(Graphics g, int left, int top) {
        if (time < 0) return;
        int mx = x - left, feet = y - top;
        double spin = Math.max(0, Math.min(1, (time - OUT - IN) / 200.0));
        double tx = px - x, ty = py;
        int[] hand = Body.swings(g, mx, feet, Math.signum(tx) * Math.min(60, Math.abs(tx)), ty, .3 + .7 * spin, false);
        if (time < OUT) { Webs.shot(g, hand[0], hand[1], (int) px - left, feet - 30, time / (double) OUT); return; }
        double c = Math.cos(angle), flat = Math.min(1, (time - OUT) / (double) IN), turn = -(tx >= 0 ? 1 : -1) * Math.PI / 2 * flat, big = .45 + .55 * Math.max(Math.abs(c), 1 - flat);
        BufferedImage p = g.render(WIDE, HIGH, on -> { Game.drawPerson(on, kind, SPARE, WIDE / 2, HIGH - 12, tx >= 0 ? 2 : 0, false); Webs.wraps(on, WIDE / 2.0, HIGH - 12, 1, false, 0); });
        double up = (HIGH - 12 - 26) * big, cx = px - left, cy = feet + py;
        g.hang(p, cx + Math.sin(turn) * up, cy - Math.cos(turn) * up, WIDE, HIGH * big, turn);
        Webs.string(g, hand[0], hand[1], (int) (cx - Math.signum(tx) * 14 * Math.abs(c) * flat), (int) cy);
    }
}
