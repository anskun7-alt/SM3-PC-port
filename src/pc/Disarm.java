package pc;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.microedition.lcdui.Graphics;

/**
 * A web takes the weapon out of a man's hand, and it stays glued to the ceiling, the wall or the ground. It only
 * works on someone who does not know yet that Spider-Man is there or has only just seen him, and it is loud:
 * everyone around is awake then.
 * Not on the gang leaders, and not on a boss.
 */
final class Disarm {
    private Disarm() { }

    private static final int SHOT = 110, PULLS = 220, FLIES = 260, NEAR = 46, FAR = 320, STARTLED = 1100;
    private static final java.util.Map<Integer, Integer> seen = new java.util.HashMap<>();          // how long he has known of Spider-Man
    private static final Set<Integer> bare = new HashSet<>();
    private static final int HIGH = 92;                                                         // over his head, where one sees it
    private static final double STUCK = 1.7;                                              // a pistol is a few dots: a little larger one sees what it is
    private record Stuck(double x, double y, double turn, int way, BufferedImage what) { }
    private static final List<Stuck> stuck = new ArrayList<>();
    private static Object round;
    private static int time = -1, side, who, mx, my, fromX, fromY, toX, toY, toWay;
    private static double x, y, turn, end;
    private static BufferedImage what;
    private static int kind;
    private static boolean tube;

    static boolean busy() { return time >= 0; }
    static boolean bare(int clock) { return bare.contains(clock); }
    static boolean drawing() { return busy() || !stuck.isEmpty(); }
    static void afresh() { time = -1; bare.clear(); stuck.clear(); seen.clear(); }
    static void clear() { time = -1; }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        if (round != Moves.round()) { round = Moves.round(); bare.clear(); stuck.clear(); seen.clear(); time = -1; }
        if (!bare.isEmpty()) for (int i = 0; i < Moves.count(); i++)                        // nothing in his hand: he cannot shoot any more
            if (bare(Moves.clockOf(i))) fists(i, ms);
        for (int i = 0; i < Moves.count(); i++) {
            int mood = Moves.mood(i);
            if (mood >= 3 && mood <= 7) seen.merge(Moves.clockOf(i), ms, Integer::sum); else seen.remove(Moves.clockOf(i));
        }
        if (time >= 0) { go(ms); return; }
        if (!free || Moves.boss() || Game.num("ak", 0) < 2 || !Input.ownWeb() || !Venom.stands()) return;
        int px = Game.num("bb", 0), py = Game.num("bc", 0), want = Moves.way(), best = -1;
        for (int i = 0; i < Moves.count(); i++) {
            int dx = Math.abs(Moves.placeX(i) - px);
            if (want * (Moves.placeX(i) - px) < 0 || dx < NEAR || dx > FAR || Math.abs(Moves.placeY(i) - py) > 40 || !Moves.alive(i) || !Moves.upright(i) || !Moves.standing(i)
                    || Chiefs.is(i) || Alarm.called(i) || seen.getOrDefault(Moves.clockOf(i), 0) > STARTLED || bare(Moves.clockOf(i)) || !Moves.canWeb(i)) continue;
            if (!Moves.line(px, py - 34, Moves.placeX(i), Moves.placeY(i) - 34) || best >= 0 && dx > Moves.far(best)) continue;
            best = i;
        }
        if (best < 0) return;
        Prompts.offer("Take his weapon", Prompts.UP, Moves.webButton());
        if (!Buttons.web || !Input.upHeld()) return;
        Buttons.used();
        time = 0;
        side = Moves.placeX(best) > px ? 1 : -1;
        Fury.face(side);
        who = Moves.clockOf(best);
        kind = Moves.kind(best);
        tube = Troopers.is(best);
        mx = px;
        my = py;
        x = fromX = Moves.placeX(best) - side * 12;
        y = fromY = Moves.placeY(best) - (tube ? 46 : 36);
        turn = side > 0 ? Math.PI : 0;
        what = null;
        place();
        Body.hold();
    }

    /**
     * Without his weapon he fights with his hands. The game only lets him stand and shoot from where he is, so he is walked up
     * to Spider-Man here; once he stands before him the game's own blows follow.
     */
    private static void fists(int i, int ms) throws ReflectiveOperationException {
        int mood = Moves.mood(i), doing = Moves.doing(i);
        if (!Moves.alive(i) || mood != 3 && mood != 4 && mood != 6 || doing > 4 && !Moves.firing(i)) return;
        int px = Game.num("bb", 0), x = Moves.placeX(i), y = Moves.placeY(i), dx = px - x, way = dx > 0 ? 1 : -1;
        if (mood != 6) Game.run("j", i, 6);
        if (Moves.firing(i)) Game.run("e", i, 0);
        Moves.look(i, way);
        boolean on = Math.abs(dx) > 34 && Math.abs(Game.num("bc", 0) - y) < 60 && !Moves.solid(x + way * 18, y - 20) && Bodies.stands(x + way * 14, y) && Moves.solid(x + way * 18, y + 6) | Moves.ground(x + way * 18, y);
        if (!on) {
            if (doing == 2) { Game.run("e", i, 0); Moves.waits(i, 260); }                      // there he is: a breath, and he hits
            else if (Math.abs(dx) > 40) Moves.waits(i, 400);
            return;
        }
        if (Moves.doing(i) != 2) Game.run("e", i, 2);
        Moves.waits(i, 400);
        rest += ms * .085;
        int go = (int) rest;
        rest -= go;
        ((short[]) Moves.in("k", short[].class).get(null))[i] = (short) (x + way * Math.min(go, Math.abs(dx) - 30));
    }

    private static double rest;

    /** Where it will stick: the ceiling, the wall behind him, the ground. */
    private static void place() throws ReflectiveOperationException {
        int at = (mx + fromX) / 2;
        for (int up = 66; up <= 176; up += 4) if (Moves.solid(at, my - up)) { toX = at; toY = (my - up) / 22 * 22 + 22; toWay = 0; end = .5; return; }
        for (int s : new int[] {-side, side}) for (int far = 24; far <= 190; far += 4) if (Moves.solid(mx + s * far, my - HIGH)) {
            int wall = (mx + s * far) / 22 * 22 + (s < 0 ? 22 : 0);
            toX = Edge.front(wall, my - HIGH, -s);
            toY = my - HIGH;
            toWay = s;
            end = s < 0 ? -.35 : .35;
            return;
        }
        toX = mx - side * 44;
        toY = my - 1;
        toWay = 2;
        end = .12;
    }

    private static void go(int ms) throws ReflectiveOperationException {
        int before = time;
        time += ms;
        if (Game.num("aX", 0) != Venom.HELD) { time = -1; return; }
        Body.hold();
        Moves.place(mx, my);
        int i = Troopers.find(who);
        if (time < SHOT) return;
        if (before < SHOT) {                                                               // it is out of his hand
            if (i < 0 || !Moves.alive(i)) { time = -1; Game.run("l", 0); return; }
            bare.add(who);
            Troopers.disarmed(who);
            Game.run("g", 9);
            Game.run("e", i, 22);
            Moves.waits(i, 500);
        }
        double a = Math.min(1, (time - SHOT) / (double) PULLS), b = Math.max(0, Math.min(1, (time - SHOT - PULLS) / (double) FLIES));
        double hx = mx + side * 22, hy = my - 46;
        if (b <= 0) { x = fromX + (hx - fromX) * a * a; y = fromY + (hy - fromY) * a * a - 18 * Math.sin(a * Math.PI); turn += ms * .014; }
        else { x = hx + (toX - hx) * b; y = hy + (toY - hy) * b - (toWay == 2 ? 46 * Math.sin(b * Math.PI) : 0); turn += ms * .02; }
        if (b < 1) return;
        time = -1;
        stuck.add(new Stuck(toX, toY, end, toWay, what));
        Game.run("g", 9);
        Body.follow(toWay == 0 || toWay == 2 ? side : toWay);
        if (i >= 0 && Moves.alive(i)) Alarm.all(i, tube ? "MY BAZOOKA!" : "MY GUN!");
    }

    private static BufferedImage picture(Graphics g) {
        if (tube) return Rockets.tube(g);
        String list = "stv".substring(kind, kind + 1);
        int n = kind == 2 ? 87 : 94;
        return g.render(26, 10, on -> {
            try {
                int[] r = Game.measure(Game.pictures(list)[n]);
                Game.piece(on, list, n, 13 - r[2] / 2 - r[0], 5 - r[3] / 2 - r[1], 0);
            } catch (ReflectiveOperationException | RuntimeException e) {
                // no picture
            }
        });
    }

    private static void weapon(Graphics g, BufferedImage p, double x, double y, double turn, int left, int top, double size) {
        double wide = size * p.getWidth() / g.detail(), high = size * p.getHeight() / g.detail();
        g.hang(p, x - left + Math.sin(turn) * high / 2, y - top - Math.cos(turn) * high / 2, wide, high, turn);
    }

    static void draw(Graphics g, int left, int top) {
        for (Stuck s : stuck) {
            if (s.what == null || s.x < left - 60 || s.x > left + g.getClipWidth() + 60) continue;
            boolean wall = s.way == 1 || s.way == -1;
            double in = s.way == 0 ? 7 : s.way == 2 ? -6 : 0, off = wall ? -s.way * 7 : 0;
            double big = s.what.getWidth() / (double) g.detail() > 30 ? 1 : .62;
            Webs.put(g, Webs.NET, s.x - left, s.y - top, 1.3 * big, .9 * big, s.way == 0 ? Math.PI : s.way == 2 ? 0 : -s.way * Math.PI / 2);
            weapon(g, s.what, s.x + off, s.y + in, s.turn, left, top, big == 1 ? 1.15 : STUCK);
            for (int n = -1; n <= 1; n += 2) {                                               // two threads over it, so that it is clear what holds it
                double ax = wall ? s.x : s.x + n * 15, ay = wall ? s.y + n * 15 : s.y, bx = s.x + off * 1.7 - (wall ? 0 : n * 9), by = s.y + in * 1.7 - (wall ? n * 9 : 0);
                Webs.string(g, (int) ax - left, (int) ay - top, (int) bx - left, (int) by - top);
            }
        }
        if (time < 0) return;
        if (what == null) what = picture(g);
        int hx = mx - left, feet = my - top;
        double tx = side * Math.max(10, Math.min(60, side * (x - mx))), ty = Math.max(-64, Math.min(-18, y - my));
        int[] hand = Body.swings(g, hx, feet, tx, ty, Math.min(1, Math.max(0, time - SHOT) / 200.0), false);
        if (time >= SHOT) weapon(g, what, x, y, turn, left, top, tube ? 1 : 1 + (STUCK - 1) * Math.min(1, (time - SHOT) / 300.0));
        Webs.shot(g, hand[0], hand[1], (int) x - left, (int) y - top, time / (double) SHOT);
    }
}
