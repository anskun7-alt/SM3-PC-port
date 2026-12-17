package pc;

import java.awt.image.BufferedImage;
import javax.microedition.lcdui.Graphics;

/**
 * The suplex: the takedown button beside an enemy on his feet. He slips behind him, locks his hands around his
 * waist, goes down, throws his hips up and bends over backwards until he stands on his feet and his head: the enemy
 * flies over him and lands on his own head. All of it is one movement (see Puppet). With no room for that behind the enemy he stays in front of him
 * and throws him the other way.
 * It only works on someone he can get hold of: dazed, worn down a little, in the middle of a row of blows, or from behind
 * while nobody looks out for him (see Fair.open). Anyone else pushes him away, and the big ones stand like a rock until they
 * are half beaten. Whoever stands where the head comes down goes over too.
 */
final class Suplex {
    private Suplex() { }

    private static final int SLIP = 170, LIFT = 330, DOWN = 720, HOLD = 1150, RISE = 1170, STAND = 1700;
    private static final int REACH = 52, ROOM = 74, SPARE = 965, WIDE = 120, HIGH = 92, WAIST = 25;
    private static volatile int time = -1;
    private static int enemy, x, from, to, y, side, kind;                                   // enemy: the number of his animation clock
    private static boolean passes, there, mirrored;
    private static double px, py, turn;                                                    // his waist, and how far he is turned

    static boolean busy() { return time >= 0; }
    static void clear() { time = -1; }

    /** The one beside him, or -1. */
    private static int near() throws ReflectiveOperationException {
        int best = -1, facing = Game.flag("U", false) ? 1 : -1, px = Game.num("bb", 0), py = Game.num("bc", 0);
        for (int i = Moves.boss() ? 1 : 0; i < Moves.count(); i++) {
            int ahead = facing * (Moves.placeX(i) - px);
            if (ahead < -6 || ahead > REACH || Math.abs(Moves.placeY(i) - py) > 8 || !Moves.canWeb(i)) continue;
            if (best < 0 || ahead < facing * (Moves.placeX(best) - px)) best = i;
        }
        return best;
    }

    /** Floor, and nothing in the way of the two, so far to that side. */
    private static boolean room(int at, int way, int y) throws ReflectiveOperationException {
        return Moves.open(at, at + way * ROOM, y) && Moves.ground(at + way * (ROOM - 30), y) && !Moves.solid(at, y - 60) && !Moves.solid(at + way * 22, y - 60);
    }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        if (time >= 0) { go(ms); return; }
        if (!free || !Input.ownWeb() || !Art.ready() || Game.num("ak", 0) == 1 || !Venom.stands()) return;
        int i = near();
        if (i < 0 || Alarm.says(i)) return;                                                // he has just blocked it
        int facing = Game.flag("U", false) ? 1 : -1, at = Game.num("bb", 0), ex = Moves.placeX(i), floor = Moves.placeY(i);
        boolean behind = room(ex + facing * 18, facing, floor), here = room(at, -facing, floor);
        if (!behind && !here) return;
        boolean strong = Moves.strong(i), open = !strong && Fair.open(i);
        if (open) Prompts.offer("Suplex", Prompts.FINISH);
        if (!Buttons.finisher || Input.upHeld() || Moves.downHeld()) return;
        Buttons.used();
        if (!open) {                                                                       // he tries, and is pushed away
            Moves.look(i, at >= ex ? 1 : -1);
            Alarm.say(i, strong ? "TOO HEAVY?" : "NICE TRY!");
            if (!Roots.holds(i)) Game.run("j", i, 5);
            return;
        }
        if (Fair.blocked(Fair.SUPLEX, i)) return;
        enemy = Moves.clockOf(i);
        kind = Moves.kind(i);
        passes = behind;
        from = at;
        y = floor;
        side = passes ? -facing : facing;                                                  // where he looks while he throws
        to = passes ? ex + facing * 20 : ex - facing * 22;
        mirrored = passes ? side < 0 : side > 0;                                           // the enemy's back or his face towards him
        time = 0;
        there = false;
        px = ex;
        py = y - WAIST;
        turn = 0;
        Moves.noWeb();
        Game.run("l", Venom.HELD);
        Game.setNum("bk", 0);
        Game.run("e", i, 22);
        Game.startClock(SPARE, ((int[]) Moves.in("a", int[].class).get(null))[kind], 22);
        Troopers.same(SPARE, enemy);
    }

    private static double soft(double part) { part = Math.max(0, Math.min(1, part)); return part * part * (3 - 2 * part); }
    private static double part(int from, int to) { return Math.max(0, Math.min(1, (time - from) / (double) (to - from))); }

    // Spider-Man's poses (see Puppet): behind him, down, up with the hips, over, the bridge, and up again
    private static final double[][] HIM = {
        // time   hips      back and head            hands             feet              elbows knees   width of shoulders, hips, body
        {170,  -4, -21,   10, 25, 40, 12,    14, -26,  14, -26,    9, 3, -11, 3,   -1, -1, 1, 1,   3.5, 2, .85},
        {300,  -2, -16,    6, 18, 26, 20,    17, -24,  17, -24,    9, 3,  -9, 3,   -1, -1, 1, 1,   3.5, 2, .85},
        {400,   3, -29,   -8, -14, -20, -12,  15, -36,  15, -36,   10, 3,  -5, 3,   -1, -1, 1, 1,   3.5, 2, .85},
        {520,   6, -30,  -32, -52, -72, -80,   0, -56,   0, -56,   10, 3,   2, 3,   -1, -1, 1, 1,   3.5, 2, .85},
        {630,   3, -26,  -58, -92, -116, -135, -20, -44, -20, -44,  10, 3,   4, 3,   -1, -1, 1, 1,   3.5, 2, .85},
        {720,  -3, -18,  -80, -125, -150, -168, -36, -18, -36, -18, 10, 3,   4, 3,   -1, -1, 1, 1,   3.5, 2, .85},
        {800,  -3, -21,  -76, -122, -152, -168, -36, -19, -36, -19, 10, 3,   4, 3,   -1, -1, 1, 1,   3.5, 2, .85},
        {1120, -3, -19,  -79, -124, -151, -168, -36, -18, -36, -18, 10, 3,   4, 3,   -1, -1, 1, 1,   3.5, 2, .85},
        {1220, -2, -18,  -80, -120, -145, -158, -20, 0,   -15, 0,  10, 3,   4, 3,   -1, -1, 1, 1,   3.5, 2, .85},
        {1340,  6, -27,  -42, -70, -92, -100,  -8, -44,  -14, -38, 10, 3,   4, 3,   -1, -1, 1, 1,   3.5, 2, .85},
        {1440,  6, -27,   -2, 4, 10, 4,       22, -38,   18, -32, 10, 3,   2, 2,   -1, -1, 1, 1,   3.5, 2.5, .9},
        {1540,  0, -20,   10, 18, 24, 8,      18, -22,  -10, -20, 11, 3,  -8, 1,   -1, -1, 1, 1,   5, 3, .95},
        {1700, -1, -25,    2, 4, 6, 4,        17, -22,  -16, -23, 12, 3, -12, 3,   -1, 1, 1, -.6,  6.5, 3.5, 1}};
    // the other one: time, where his waist is, how far he is turned
    private static final double[][] CARRIED = {{170, 20, -25, 0}, {300, 18, -23, 4}, {400, 14, -37, -14}, {520, -3, -59, -62}, {630, -25, -46, -118}, {720, -36, -19, -180}};

    private static double[] carried(double time) {
        double[][] k = new double[CARRIED.length][Puppet.SIZE];
        for (int i = 0; i < k.length; i++) System.arraycopy(CARRIED[i], 0, k[i], 0, 4);
        return Puppet.at(k, Math.min(time, DOWN), k.length - 1);
    }

    private static void go(int ms) throws ReflectiveOperationException {
        int was = time, i = Troopers.find(enemy);
        time += ms;
        boolean here = Game.num("aX", 0) == Venom.HELD, his = i >= 0 && Moves.alive(i);
        if (!here || !his && !there) { if (his && !there) Moves.drop(i, (int) px, y); time = -1; return; }
        Moves.noWeb();
        x = to;
        int more = kind == 2 ? 17 : 0;                                                     // the big man's pictures are numbered differently
        if (time < SLIP) {                                                                 // low and fast around him
            double p = part(0, SLIP);
            x = (int) Math.round(from + (to - from) * soft(p));
            Fury.face(passes ? (time < SLIP * 3 / 4 ? -side : side) : side);
            if (passes) Art.picture(13 + (int) (p * 6)); else Art.pose(Art.CLASP);
            px += (to + side * 20 - px) * Math.min(1, ms / 60.0);
            turn = 0;
            Art.still(SPARE, 80 + more);
        } else {
            if (was < SLIP) { Game.run("g", 9); Fury.face(side); }
            Art.pose(Art.NOBODY);
            double[] c = carried(time);
            px = x + side * c[1];
            py = y + c[2];
            turn = Math.toRadians(c[3]) * side;
            Art.still(SPARE, time < LIFT ? (time / 60 % 2 == 0 ? 88 : 89) + (more == 0 ? 0 : 18)        // he struggles, his feet leave the floor, his legs fly over
                    : time < LIFT + 70 ? 79 + more : time < DOWN ? (time < 560 ? 99 : 101) + more : (time < DOWN + 190 ? 114 : 115) + (more == 0 ? 0 : 18));
        }
        Moves.place(x, y);
        if (his && time < RISE) {
            Moves.drag(i, (int) Math.round(px), y);
            Art.hide(enemy);
        }
        if (was < DOWN && time >= DOWN) {
            there = true;
            int head = x - side * 30;
            Game.run("g", 9);
            Game.run("x", 340);
            Moves.dust(head, y);
            Air.mark(head, y - 4);
            Blood.splash(head, y - 6, -side, 12, y);
            for (int n = Moves.boss() ? 1 : 0; n < Moves.count(); n++) {
                if (n == i || !Moves.canWeb(n) || Math.abs(Moves.placeX(n) - head) > 40 || Math.abs(Moves.placeY(n) - y) > 12) continue;
                Moves.look(n, Moves.placeX(n) >= head ? -1 : 1);
                Game.run("e", n, Moves.strong(n) ? 22 : 38);
                Game.run("g", n, 25);
            }
        }
        if (was < RISE && time >= RISE && his) {
            ((short[]) Moves.in("r", short[].class).get(null))[i] = (short) (side > 0 ? 0 : 2);
            if (Moves.black() || Moves.strong(i)) Moves.drop(i, x - side * 46, y);
            else { Moves.drag(i, x - side * 46, y); Moves.waits(i, 400); Moves.tie(i); Game.run("g", 7); }       // the red suit leaves him in a web
        }
        if (time < STAND) return;
        time = -1;
        Game.run("l", 0);
    }

    static void draw(Graphics g, int left, int top) {
        if (time < 0) return;
        double[] v = null;
        if (time >= SLIP) {
            v = Puppet.at(HIM, time, 5);
            double tight = soft(part(SLIP, SLIP + 80)) * (1 - soft(part(HOLD - 60, HOLD)));        // his hands are locked around the other one's belly
            double hx = (px - x) * side + Math.cos(turn * side) * 4, hy = py - y + Math.sin(turn * side) * 4;
            for (int h = Puppet.HAND_X; h <= Puppet.HAND2_X; h += 2) { v[h] += (hx - v[h]) * tight; v[h + 1] += (hy - v[h + 1]) * tight; }
            Puppet.draw(g, v, x - left, y - top, side, 229, 116, true, time >= RISE);
        }
        if (time >= RISE) return;
        boolean head = time >= DOWN;                                                       // on his head: the game has pictures of that
        double after = time - DOWN, squash = head ? 1 - .22 * Math.exp(-after / 45) * Math.cos(after / 30) : 1, hop = head && after < 170 ? 5 * Math.sin(after / 170 * Math.PI) : 0;
        int way = (mirrored ? 2 : 0) ^ (head ? 2 : 0);
        BufferedImage p = g.render(WIDE, HIGH, on -> Game.drawPerson(on, kind, SPARE, WIDE / 2, HIGH - 12, way, false));
        double up = HIGH - 12 - (head ? 0 : WAIST), wx = head ? x - side * 30 - left : px - left, wy = head ? y - top - hop : py - top, t = head ? 0 : turn;
        g.hang(p, wx + Math.sin(t) * up * squash, wy - Math.cos(t) * up * squash, WIDE, HIGH * squash, t);
        if (v != null) Puppet.draw(g, v, x - left, y - top, side, 229, 116, false, true);
    }
}
