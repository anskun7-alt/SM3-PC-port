package pc;

import javax.microedition.lcdui.Graphics;

/**
 * The red suit, as in the films: he is never where the blow lands, he leaps over them, pulls them off their feet, and
 * leaves them in a web for the police. These moves take little strength; whoever has less than half of his left stays
 * where he is webbed, the others get loose after a while.
 *   E              Web yank: someone far away is pulled to him; he somersaults over him and webs him to the ground
 *   E              Two at once: one on each side: both are pulled together under him while he is in the air
 *   E              Spider-sense: at the moment of a blow he bends back under it, and one push sends the man down the street
 *   A A A  E       Over his back: he vaults over him and pulls his legs away from behind
 */
final class Gentle {
    private Gentle() { }

    private static final int NONE = 0, YANK = 1, TWO = 2, DODGE = 3, OVER = 4, KICKUP = 5, LIGHT = 30;
    /** The kick out of the yank: where he ends (0 the ground, 1 the ceiling, 2 a wall), and where that is. */
    private static int kickTo, kickAt;
    private static double kickFrom, kickHigh;
    private static final double[]
            BACK =  {0, 4, -20,   -22, -46, -68, -56,  -12, -12, -22, -14,  13, 3, -11, 3,   1, 1, 1, 1,      4.5, 2.8, .95},
            WINGS = {0, 0, -24,     2, 2, 2, 6,         23, -37, -22, -37,   8, -5,  -7, -1, 1, 1, 1, 1,      5.5, 3, 1};

    private static volatile int move = NONE;
    private static int time, side, floor, rest, health, until;
    private static double x, y, fromX, toX;
    private static final int[] who = {-1, -1};
    private static final double[] start = new double[2], end = new double[2], at = new double[2], up = new double[2];
    private static final boolean[] big = new boolean[2];
    private static double high;
    private static Object round;

    static boolean busy() { return move != NONE; }
    /** Are his feet webbed to the ground? */
    static boolean held(int clock) { return bound.containsKey(clock); }
    static void clear() { move = NONE; }
    static boolean drawing() { return move != NONE || !bound.isEmpty(); }
    static void afresh() { move = NONE; bound.clear(); }

    /** Webbed to the ground, but with too much strength left to stay: clock -> place, floor, time left, how long already. */
    private static final java.util.Map<Integer, int[]> bound = new java.util.HashMap<>();

    static void binds(int i, int hard) throws ReflectiveOperationException {
        if (Moves.doing(i) != 22) Game.run("e", i, 22);
        Game.run("g", i, hard);
        Art.still(Moves.clockOf(i), 105 + (Moves.kind(i) == 2 ? 17 : 0));
        bound.put(Moves.clockOf(i), new int[] {Moves.placeX(i), Moves.placeY(i), Alarm.tears(i) ? 2500 : 6500, 0});
    }

    /** He lies there and pulls at it. More blows, and he stays; left alone he is out of it in the end. */
    static void hold(int ms) throws ReflectiveOperationException {
        if (round != Moves.round()) { round = Moves.round(); rest = 0; bound.clear(); }
        for (var it = bound.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            int[] b = e.getValue();
            int i = Troopers.find(e.getKey());
            if (i < 0 || !Moves.alive(i)) { it.remove(); continue; }
            b[2] -= ms;
            b[3] += ms;
            int doing = Moves.doing(i);
            if (doing >= 24 && doing <= 43) { it.remove(); continue; }
            if (Moves.health()[i] * 2 <= Moves.full(i)) { it.remove(); Moves.drag(i, b[0], b[1]); Moves.tie(i); continue; }
            if (b[2] <= 0) { it.remove(); Alarm.torn(i); continue; }
            if (doing != 22) Game.run("e", i, 22);
            Moves.drag(i, b[0], b[1]);
            Art.still(e.getKey(), 105 + (Moves.kind(i) == 2 ? 17 : 0));
        }
    }

    /** The next one on that side, on the same floor and with nothing in between. */
    private static int next(int way, int from, int to) throws ReflectiveOperationException {
        int px = Game.num("bb", 0), py = Game.num("bc", 0), best = -1;
        for (int i = Moves.boss() ? 1 : 0; i < Moves.people(); i++) {
            int far = way * (Moves.placeX(i) - px);
            if (far < from || far > to || !Moves.canWeb(i) || Math.abs(Moves.placeY(i) - py) > 14 || !Moves.line(px, py, Moves.placeX(i), Moves.placeY(i))) continue;
            if (best < 0 || far < way * (Moves.placeX(best) - px)) best = i;
        }
        return best;
    }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        rest = Math.max(0, rest - ms);
        if (move != NONE) { go(ms); return; }
        if (!free || Moves.black() || !Input.ownWeb() || !Art.ready() || Game.num("ak", 0) < 2 || !Venom.stands() || Moves.downHeld()) return;
        boolean up = Input.upHeld();                                                       // Up + the special button: two at once. Nothing else here works with Up held
        int facing = Game.flag("U", false) ? 1 : -1, hits = Buttons.hits(), px = Game.num("bb", 0), py = Game.num("bc", 0);
        if (hits == 3) {
            if (up) return;
            int i = next(facing, 4, 62);
            if (i < 0 || Moves.strong(i) || !landing(Moves.placeX(i) + facing * 46, py) || !Skills.has(Skills.OVER_BACK)) return;
            Prompts.offer("Over his back", Prompts.FINISH);
            if (Buttons.finisher && Buttons.landed()) begin(OVER, facing, i, -1);
            return;
        }
        if (hits != 0) return;
        for (int way : new int[] {facing, -facing}) {
            if (up || !Skills.has(Skills.SENSE_DODGE)) break;
            int i = next(way, 0, 48);
            if (i < 0 || Moves.mood(i) != 5 || Moves.looksRight(i) == way > 0) continue;
            Prompts.offer("Spider-sense!", Prompts.DODGE);
            if (Buttons.dodge) { begin(DODGE, way, i, -1); return; }
        }
        if (Moves.boss() || rest > 0 || Moves.way() != 0 || Hurl.beside() || next(1, -10, 44) >= 0 || next(-1, -10, 44) >= 0) return;
        int right = next(1, 45, 190), left = next(-1, 45, 190);
        if (Skills.has(Skills.TWO) && right >= 0 && left >= 0 && !Moves.strong(right) && !Moves.strong(left) && !Moves.solid(px, py - 100)) {
            Prompts.offer("Two at once", Prompts.UP, Prompts.SPECIAL);
            if (up && Buttons.special) begin(TWO, facing, right, left);
            if (up) return;
        }
        if (up || !Skills.has(Skills.YANK)) return;
        int i = next(facing, 45, 185);
        if (i < 0) return;
        Prompts.offer("Web yank", Prompts.FINISH);
        if (Buttons.finisher && Roles.of(i) == Roles.BIG) {                                  // he does not come: he pulls, and hits
            Buttons.used();
            rest = 1500;
            Alarm.say(i, "Come here!");
            Moves.knock(50, Moves.placeX(i));
            return;
        }
        if (Buttons.finisher) begin(YANK, facing, i, -1);
    }

    private static boolean landing(int atX, int atY) throws ReflectiveOperationException {
        return Moves.ground(atX, atY) && !Moves.solid(atX, atY - 26) && Moves.open(Game.num("bb", 0), atX, atY);
    }

    private static void begin(int what, int way, int one, int two) throws ReflectiveOperationException {
        Buttons.used();
        Buttons.handsUsed();
        Game.setNum("bx", 0);
        move = what;
        side = way;
        time = 0;
        x = fromX = Game.num("bb", 0);
        y = floor = Game.num("bc", 0);
        health = Game.num("aY", 0);
        rest = what == TWO ? 3500 : 1500;
        Fury.face(way);
        int[] both = {one, two};
        for (int k = 0; k < 2; k++) {
            who[k] = both[k] < 0 ? -1 : Moves.clockOf(both[k]);
            if (both[k] < 0) continue;
            start[k] = at[k] = Moves.placeX(both[k]);
            up[k] = 0;
            big[k] = Moves.kind(both[k]) == 2;
        }
        boolean strong = Moves.strong(one);
        switch (what) {
            case YANK:
                end[0] = x - way * 50;
                if (strong) end[0] = start[0] - way * 34; else if (!landing((int) end[0], floor)) end[0] = x + way * 34;
                until = strong ? 760 : 1180;
                break;
            case TWO:
                end[0] = x + 13;
                end[1] = x - 13;
                high = 78;
                until = 1000;
                break;
            case DODGE:
                end[0] = Body.inside(start[0], floor - 26, start[0] + way * (strong ? 24 : 104), 14);
                until = 1000;
                break;
            default:
                toX = start[0] + way * 46;
                end[0] = start[0] + way * 12;
                Game.run("e", one, 22);
                until = 1060;
                break;
        }
        if (what != DODGE) Game.run("g", 7);
        Body.hold();
    }

    private static double part(int from, int to) { return Combos.soft((time - from) / (double) (to - from)); }

    private static void go(int ms) throws ReflectiveOperationException {
        int was = time;
        time += ms;
        if (move == DODGE && time < 420) Game.setNum("aY", Math.max(health, Game.num("aY", 0)));    // the blow goes over him
        else if (Game.num("aX", 0) != Venom.HELD && Game.num("aX", 0) != 19) { move = NONE; return; }
        Body.hold();
        boolean strong = false;
        for (int k = 0; k < 2; k++) { int i = who[k] < 0 ? -1 : Troopers.find(who[k]); if (i < 0 || !Moves.alive(i)) who[k] = -1; else strong |= Moves.strong(i); }
        switch (move) {
            case YANK:
                if (was < 160 && time >= 160) Game.run("g", 8);
                at[0] = start[0] + (end[0] - start[0]) * part(160, 620);
                up[0] = strong ? 0 : 15 * Math.sin(Math.PI * Math.max(0, Math.min(1, (time - 160) / 460.0)));
                lies(0, strong ? 0 : time < 160 ? 0 : time < 300 ? 1 : time < 620 ? 2 : 3);
                if (strong) { if (time >= 620 && was < 620) loose(0, side, 20, false); break; }
                if (time > 150 && time < 600 && who[0] >= 0 && Skills.has(Skills.YANK_KICK)) {      // hands, not web: he kicks him up as he comes
                    Prompts.offer("Kick him up", Prompts.ACTION);
                    if (Buttons.hands()) {
                        Buttons.handsUsed();
                        int ex = (int) at[0], way = at[0] >= x ? 1 : -1;
                        kickTo = 0;
                        if (Input.upHeld()) { for (int h = 70; h <= 130; h += 6) if (Moves.solid(ex, floor - h)) { kickTo = 1; kickAt = floor - h + 6; break; } }
                        else if (Moves.way() == way) for (int d = 24; d <= 120; d += 6) if (Moves.solid(ex + way * d, floor - 26)) { kickTo = 2; kickAt = ex + way * (d - 8); break; }
                        move = KICKUP;
                        side = way;
                        time = 0;
                        y = floor;
                        kickFrom = at[0];
                        kickHigh = up[0];
                        until = kickTo == 0 ? 780 : 600;
                        Fury.face(way);
                        Game.run("g", 9);
                        Game.run("x", 120);
                        break;
                    }
                }
                y = floor - 58 * Math.sin(Math.PI * Math.max(0, Math.min(1, (time - 310) / 400.0)));
                if (was < 620 && time >= 620) { Game.run("g", 9); Moves.dust((int) at[0], floor); }
                if (was < 720 && time >= 720) { Fury.face(end[0] < x ? -1 : 1); Game.run("g", 7); }
                if (was < 1060 && time >= 1060) loose(0, -side, LIGHT, true);
                break;
            case KICKUP: {
                y = floor;
                int i = who[0] < 0 ? -1 : Troopers.find(who[0]);
                if (i < 0) break;
                if (kickTo == 0) {                                                          // up and over backwards, down flat, and the web over him
                    double p = Math.min(1, time / 430.0);
                    at[0] = kickFrom + side * 26 * p;
                    up[0] = kickHigh * (1 - p) + 52 * Math.sin(Math.PI * p);
                    lies(0, p < .25 ? 1 : p < .7 ? 2 : 3);
                    if (was < 430 && time >= 430) { Game.run("g", 9); Moves.dust((int) at[0], floor); }
                    if (was < 480 && time >= 480) Game.run("g", 7);
                    if (was < 660 && time >= 660) loose(0, side, LIGHT + 10, true);
                    break;
                }
                double p = Combos.soft(Math.min(1, time / 300.0));
                if (kickTo == 1) { up[0] = kickHigh + (floor - kickAt - 50 - kickHigh) * p; at[0] = kickFrom + side * 10 * p; }
                else { at[0] = kickFrom + (kickAt - kickFrom) * p; up[0] = kickHigh * (1 - p) + 22 * Math.sin(Math.PI * p * .6); }
                lies(0, kickTo == 1 ? 2 : 1);
                if (time >= 300) {
                    who[0] = -1;
                    Game.run("x", 140);
                    if (kickTo == 1) Moves.hangUp(i, kickAt, (int) at[0]); else Moves.webToWall(i, (int) at[0], floor, kickAt + side * 8, side);
                }
                break;
            }
            case TWO: {
                y = floor - high * Math.sin(Math.PI * Math.max(0, Math.min(1, (time - 100) / 820.0)));
                if (was < 260 && time >= 260) Game.run("g", 8);
                double in = part(260, 520), out = part(520, 680);
                for (int k = 0; k < 2; k++) {
                    at[k] = start[k] + (end[k] - start[k]) * in + (k == 0 ? 20 : -20) * out;
                    up[k] = 10 * Math.sin(Math.PI * in) + 9 * Math.sin(Math.PI * out);
                    lies(k, time < 260 ? 0 : time < 520 ? 4 : time < 610 ? 2 : 3);
                }
                if (was < 520 && time >= 520) { Game.run("g", 9); Game.run("x", 180); Air.mark((int) x, floor - 38); }
                if (was < 660 && time >= 660) Game.run("g", 7);
                if (was < 860 && time >= 860) { loose(0, 1, LIGHT, true); loose(1, -1, LIGHT, true); }
                break;
            }
            case DODGE:
                if (time < 400) { if (who[0] >= 0) Moves.waitsAtLeast(Troopers.find(who[0]), 200); break; }
                if (was < 400) { Game.run("g", 9); Game.run("x", 110); Air.mark((int) start[0] - side * 6, floor - 34); }
                at[0] = start[0] + (end[0] - start[0]) * (1 - Math.pow(1 - Math.min(1, (time - 400) / 420.0), 2));
                up[0] = 8 * Math.sin(Math.PI * Math.min(1, (time - 400) / 260.0));
                lies(0, strong ? 4 : time < 480 ? 1 : time < 620 ? 2 : 3);
                if (was < 640 && time >= 640) Game.run("g", 7);
                if (was < 900 && time >= 900) loose(0, side, LIGHT, !strong);
                break;
            default:
                x = fromX + (toX - fromX) * Math.min(1, time / 440.0);
                y = floor - 60 * Math.sin(Math.PI * Math.min(1, time / 440.0));
                if (was < 440 && time >= 440) { Fury.face(-side); Game.run("g", 7); }
                if (was < 560 && time >= 560) Game.run("g", 8);
                at[0] = start[0] + (end[0] - start[0]) * part(560, 760);
                up[0] = 12 * Math.sin(Math.PI * part(560, 740));
                lies(0, time < 560 ? 4 : time < 630 ? 1 : time < 740 ? 2 : 3);
                if (was < 740 && time >= 740) { Game.run("g", 9); Moves.dust((int) at[0], floor); }
                if (was < 960 && time >= 960) loose(0, -side, LIGHT, true);
                break;
        }
        Moves.place((int) Math.round(x), (int) Math.round(y));
        if (time < until) return;
        boolean turns = move == OVER || move == YANK && end[0] < x == side > 0;
        Moves.place((int) Math.round(x), floor);
        move = NONE;
        Fury.face(turns ? -side : side);
        Game.run("l", 0);
    }

    /** What is seen of him: 0 as he is, 1 to 3 off his feet and down on his back, 4 he struggles against the web. */
    private static void lies(int k, int how) throws ReflectiveOperationException {
        int i = who[k] < 0 ? -1 : Troopers.find(who[k]);
        if (i < 0) return;
        Moves.drag(i, (int) Math.round(at[k]), (int) Math.round(floor - up[k]));
        if (how == 0) return;
        if (Moves.doing(i) != 22) Game.run("e", i, 22);                                     // the one of his movements that has these pictures
        if (how == 4) Art.still(who[k], (time / 60 % 2 == 0 ? 88 : 89) + (big[k] ? 18 : 0));
        else Art.still(who[k], (how == 1 ? 99 : how == 2 ? 102 : 105) + (big[k] ? 17 : 0));
    }

    /** The end of it: in his web for good, or only for a moment. */
    private static void loose(int k, int way, int hard, boolean ties) throws ReflectiveOperationException {
        int i = who[k] < 0 ? -1 : Troopers.find(who[k]);
        who[k] = -1;
        if (i < 0) return;
        Moves.drag(i, (int) Math.round(at[k]), floor);
        Moves.waits(i, 400);
        if (ties) Moves.pin(i, way, hard); else Moves.beat(i, way, hard, false);
    }

    // ---- what is seen ------------------------------------------------------------------------------------------

    private static void web(Graphics g, double hx, double hy, int k, int left, int top, double out) {
        if (who[k] < 0) return;
        Webs.shot(g, (int) hx, (int) hy, (int) at[k] - left, (int) (floor - up[k]) - 30 - top, Math.min(1, out));
    }

    /** The webs over the one on the ground, as far as they have grown. */
    private static void covers(Graphics g, int k, int left, int top, double grown) {
        if (who[k] >= 0 && grown > 0) Moves.down(g, (int) at[k] - left, floor - top, grown);
    }

    static void draw(Graphics g, int left, int top) {
        for (int[] b : bound.values()) {
            int shake = b[2] < 1200 || b[3] % 1500 < 260 ? b[3] / 45 % 2 * 2 - 1 : 0;       // he pulls at it
            Moves.down(g, b[0] - left + shake, b[1] - top, 1);
        }
        double px = x - left, feet = y - top, ground = floor - top, ex = at[0] - left;
        switch (move) {
            case YANK: {
                if (time < 160) { Body.shoots(g, px, feet, side, time, ex, ground - 30, time / 160.0); break; }
                double far = Math.abs(ex - px), low = far > 60 ? 60 / far : 1;
                if (time < 310 || end[0] == start[0] - side * 34) {
                    int[] hand = Body.swings(g, px, feet, (ex - px) * low, -32, part(160, 300), false);
                    if (who[0] >= 0) web(g, hand[0], hand[1], 0, left, top, 1);
                    break;
                }
                if (time < 710) {                                                          // over him, while he is pulled through under him
                    double p = (time - 310) / 400.0;
                    Body.flips(g, px, feet, side, side * Combos.soft(p) * Math.PI * 2, p > .82 ? (p - .82) / .18 : p < .12 ? 1 - p / .12 : 0, ex, ground - up[0] - 20, p < .5);
                    break;
                }
                int way = end[0] < x ? -1 : 1;
                covers(g, 0, left, top, Body.grown(time - 720, 90, 90, 3));
                Body.balls(g, px, feet, way, Math.max(0, time - 720), ex, ground - 10, 90, 90, 3);
                break;
            }
            case KICKUP: {
                // the foot goes up under him; then, one knee down, the web after him
                if (time < 200) Sprite.stands(g, Sprite.HIM, time < 80 ? 190 : 189, px, feet, side);
                else Sprite.stands(g, Sprite.HIM, time < 250 ? 105 : time < 300 ? 106 : 107, px, feet, side);
                double tx = ex, ty = ground - up[0] - 24;
                if (time > 220 && time < until - 80 && (who[0] >= 0 || kickTo != 0)) Webs.shot(g, (int) px + side * 26, (int) feet - 22, (int) tx, (int) ty, (time - 220) / 120.0);
                if (kickTo == 0) covers(g, 0, left, top, Math.max(0, (time - 480) / 180.0));
                break;
            }
            case TWO: {
                double out = Math.max(0, Math.min(1, (time - 60) / 100.0)), ends = part(860, 960);
                double[] v = time < 100 ? Combos.mix(Combos.STANDS, Combos.LOW, time / 100.0) : Combos.mix(Combos.mix(Combos.LOW, WINGS, out), Combos.STANDS, ends);
                double pull = part(260, 420) * (1 - part(600, 680));
                v[Puppet.HAND_X] -= 14 * pull;
                v[Puppet.HAND_Y] -= 10 * pull;
                v[Puppet.HAND2_X] += 14 * pull;
                v[Puppet.HAND2_Y] -= 10 * pull;
                for (int k = 0; k < 2; k++) covers(g, k, left, top, part(700, 850));
                Puppet.draw(g, v, px, feet, side, 222, 116, true, true);
                if (time < 120 || time > 560 && time < 660 || time > 850) break;
                for (int k = 0; k < 2; k++) {
                    int h = (k == 0) == side > 0 ? 0 : 2;
                    double hx = px + side * v[Puppet.HAND_X + h], hy = feet + v[Puppet.HAND_Y + h];
                    if (time < 600) web(g, hx, hy, k, left, top, (time - 120) / 140.0);
                    else if (who[k] >= 0) Webs.shot(g, (int) hx, (int) hy, (int) at[k] - left, (int) ground - 8, Math.min(1, (time - 660) / 90.0));
                }
                break;
            }
            case DODGE: {
                double bend = part(0, 110) * (1 - part(300, 390)), push = part(310, 400) * (1 - part(560, 640));
                if (time < 640) {
                    if (time > 40 && time < 330) {                                         // the spider-sense, as the game draws it
                        g.setColor(0xFFFFFF);
                        for (int k = -2; k <= 2; k++) { double a = k * .5 - side * bend * .9, r = 13 + time / 50 % 3 * 2, hx = px - side * 26 * bend, hy = feet - 52 + 22 * bend; g.drawLine((int) (hx + Math.sin(a) * r), (int) (hy - Math.cos(a) * r), (int) (hx + Math.sin(a) * (r + 6)), (int) (hy - Math.cos(a) * (r + 6))); }
                    }
                    Puppet.draw(g, Combos.mix(Combos.mix(Combos.STANDS, BACK, bend), Combos.FIST, push), px, feet, side, 229, 116, true, true);
                    break;
                }
                if (end[0] != start[0] + side * 24) covers(g, 0, left, top, Body.grown(time - 640, 80, 90, 3));
                Body.balls(g, px, feet, side, time - 640, ex, ground - 10, 80, 90, 3);
                break;
            }
            case OVER: {
                if (time < 440) {
                    double p = time / 440.0;
                    Body.flips(g, px, feet, side, side * Combos.soft(p) * Math.PI * 2, p > .8 ? (p - .8) / .2 : 0, 0, 0, false);
                    break;
                }
                if (time < 560) { Body.shoots(g, px, feet, -side, time - 440, ex, ground - 14, (time - 440) / 120.0); break; }
                if (time < 740) {
                    int[] hand = Body.swings(g, px, feet, ex - px, -14, part(560, 660), false);
                    if (who[0] >= 0) Webs.shot(g, hand[0], hand[1], (int) ex, (int) (ground - up[0]) - 8, 1);
                    break;
                }
                covers(g, 0, left, top, Body.grown(time - 740, 70, 80, 3));
                Body.balls(g, px, feet, -side, time - 740, ex, ground - 10, 70, 80, 3);
                break;
            }
            default: break;
        }
    }
}
