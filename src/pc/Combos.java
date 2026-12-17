package pc;

import javax.microedition.lcdui.Graphics;

/**
 * Rows of blows that end in something special, the best known ones from the films, the games and the comics. They work at
 * any time, also with nobody there to hit: he shows them, and whoever comes too near gets his share.
 *   A A  ^ + A      Spider Sting: an uppercut that carries him and his man off the ground
 *   A A  away + A   Flip kick: both feet at the chin while he turns over backwards
 *   A A A A  E      Maximum Spider: from one side to the other, faster than one can look, and a last kick from above;
 *                   in the black suit the same with claws. He has to get his breath back after it, and for a while it does not work again
 *   towards + E     Web strike: two webs, and he flies in feet first
 * The rows with a web at the end (see Moves.combo) do something without anybody too: balls of web, and the web whip.
 */
final class Combos {
    private Combos() { }

    private static final int NONE = 0, STING = 1, KICK = 2, STRIKE = 3, MOST = 4, SPRAY = 5, WHIP = 6, AIR = 7, OFF = 8;
    private static final int PASS = 170, PASSES = 8, REST = 11000, TIRED = 620, STRIKES = 330, NEAR = 92;

    private static int move = NONE, time, side = 1, rest, passes, strikeRest, target;
    private static double x, y, vy, fromX, fromY, toX, toY;
    private static int floor, middle;
    private static boolean black, hit;
    private static Object round;

    static boolean busy() { return move != NONE; }
    static boolean drawing() { return move != NONE; }
    static void clear() { move = NONE; }

    // ---- his poses (see Puppet) ----------------------------------------------------------------------------
    static final double[]
            LOW =   {0, -2, -15,   16, 26, 34, 8,     6, -14,  -14, -22,   11, 3,  -9, 3,   -1, -1, 1, 1,    4, 2.5, .9},
            UPPER = {0, 2, -26,    -2, -6, -10, -14,  10, -66,  -6, -26,    6, 4,  -5, -8,   1, -1, 1, 1,    4, 2.4, .9},
            HANGS = {0, 0, -24,    4, 8, 10, 6,       16, -50, -14, -30,    8, -2, -7, 2,    1, -1, 1, 1,    4.5, 2.6, .92},
            HEELS = {0, -2, -24,  -50, -62, -70, -40, -18, -50, -26, -40,  24, -34, 23, -26, 1, 1, 1, 1,     4, 2.4, .95},
            BALL =  {0, 0, -20,    28, 52, 78, 58,    12, -14,  10, -12,    8, -6,   5, -5,  -1, -1, 1, 1,   3.5, 2.3, .9},
            STANDS = {0, -1, -23,   6, 10, 14, 4,     19, -24, -15, -22,   13, 3, -12, 3,   -1, 1, 1, -.6,   6, 3.2, 1},
            FIST =  {0, 6, -22,    26, 36, 42, 12,    32, -36, -10, -30,   14, 0, -18, -2,  -1, -1, 1, 1,    4, 2.6, .9},
            KNEES = {0, 4, -24,   -8, -2, 8, 4,       14, -36, -14, -32,   22, -22, -12, -4, -1, -1, 1, 1,   4, 2.6, .9},
            FEET =  {0, -2, -24,  -34, -46, -52, -14, -20, -48, -26, -38,  27, -26, 26, -20,  1, 1, 1, 1,    4, 2.4, .95},
            RIDES = {0, -4, -22,  -22, -18, -10, 8,    22, -42,  18, -46,  27, -24,  24, -15, -1, -1, 1, 1,  4, 2.4, .92},
            CLAWS = {0, 2, -21,    24, 36, 46, 4,     27, -44,  24, -28,   12, -2, -18, -4, -.8, -1, 1, 1,   5, 3, 1},
            DROP =  {0, 0, -26,   -10, -14, -18, 4,  -12, -54,  14, -50,    3, 8,   6, -8,    1, -1, 1, 1,   4.5, 2.6, .95},
            TIRES = {0, -2, -15,   34, 48, 56, 40,    14, -4,   -9, -12,   10, 3, -13, 2,   -1, -1, 1, 1,    4.5, 3, 1};

    static double soft(double p) { p = Math.max(0, Math.min(1, p)); return p * p * (3 - 2 * p); }
    static double[] mix(double[] a, double[] b, double p) {
        double[] v = new double[Puppet.SIZE];
        for (int i = 0; i < v.length; i++) v[i] = a[i] + (b[i] - a[i]) * p;
        return v;
    }

    // ---- when ------------------------------------------------------------------------------------------------

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        if (round != Moves.round()) { round = Moves.round(); rest = strikeRest = 0; }
        rest = Math.max(0, rest - ms);
        strikeRest = Math.max(0, strikeRest - ms);
        if (move != NONE) { go(ms); return; }
        if (!free || !Input.ownWeb() || !Art.ready() || Game.num("ak", 0) < 2 || Game.flag("R", false) || Game.flag("al", false) || Game.flag("X", false)) return;
        int hits = Buttons.hits(), facing = Game.flag("U", false) ? 1 : -1, way = Moves.way();
        if (hits == 4 && rest <= 0 && !Moves.downHeld() && !Input.upHeld()) {
            Prompts.offer(Moves.black() ? "Symbiote storm" : "Maximum Spider", Prompts.FINISH);
            if (Buttons.finisher && Buttons.landed()) { begin(MOST, facing); return; }
        }
        if (hits >= 2) {
            if (Buttons.hands() && Buttons.landed()) {
                if (Input.upHeld()) { begin(STING, facing); return; }
                if (way == -facing) { begin(KICK, facing); return; }
            }
            if (hits == 2) { Prompts.offer("Spider Sting", Prompts.UP, Prompts.ACTION); Prompts.offer("Flip kick", facing > 0 ? Prompts.LEFT : Prompts.RIGHT, Prompts.ACTION); }
            return;
        }
        if (Game.num("aX", 0) > 5 || strikeRest > 0 || Moves.downHeld() || Input.upHeld()) return;
        if (Moves.boss() && Moves.mood(0) == 2) return;                                    // the Goblin in the air: see there
        int i = ahead(way != 0 ? way : facing, 70, 210);
        if (Hurl.beside() || ahead(1, 0, 60) >= 0 || ahead(-1, 0, 60) >= 0) return;             // the button has another meaning there
        if (i >= 0) Prompts.offer("Web strike", (way != 0 ? way : facing) > 0 ? Prompts.RIGHT : Prompts.LEFT, Prompts.FINISH);
        if (way != 0 && Buttons.finisher) begin(STRIKE, way);
    }

    /** A row that ends with the web button, and nobody there (see Moves.combo). */
    static void alone(int hits) throws ReflectiveOperationException { begin(hits == 3 ? SPRAY : WHIP, Game.flag("U", false) ? 1 : -1); }

    /** At a boss who is up in the air: two webs at him, and after them feet first. */
    static void strikesUp() throws ReflectiveOperationException {
        lost = false;
        begin(AIR, Moves.placeX(0) >= Game.num("bb", 0) ? 1 : -1);
        Game.run("g", 7);
    }
    private static boolean lost;
    /** He has got out of the way. */
    static void misses() { lost = true; }
    static boolean strikes() { return move == AIR; }
    static int since() { return time; }

    private static int ahead(int way, int from, int to) throws ReflectiveOperationException {
        int px = Game.num("bb", 0), py = Game.num("bc", 0), best = -1;
        for (int i = 0; i < Moves.people(); i++) {
            int far = way * (Moves.placeX(i) - px);
            if (far < from || far > to || !(i == 0 && Moves.boss() ? Moves.alive(0) : Moves.canWeb(i)) || Math.abs(Moves.placeY(i) - py) > 26 || !Moves.line(px, py, Moves.placeX(i), Moves.placeY(i))) continue;
            if (best < 0 || far < way * (Moves.placeX(best) - px)) best = i;
        }
        return best;
    }

    private static void begin(int what, int way) throws ReflectiveOperationException {
        Buttons.used();
        Buttons.handsUsed();
        Game.setNum("bx", 0);
        move = what;
        side = way;
        time = 0;
        hit = false;
        black = Moves.black();
        x = fromX = Game.num("bb", 0);
        y = fromY = Game.num("bc", 0);
        floor = (int) y;
        target = -1;
        Fury.face(way);
        if (what == MOST) {
            rest = REST;
            passes = -1;
            int i = ahead(way, -20, 120);
            middle = i >= 0 ? Moves.placeX(i) : (int) Body.inside(x, y - 26, x + way * 56, 20);
        } else if (what == STRIKE) {
            strikeRest = 1800;
            int i = ahead(way, 70, 210);
            toX = i >= 0 ? Moves.placeX(i) - way * 26 : Body.inside(x, y - 26, x + way * 150, 22);
            toY = y;
            target = i >= 0 && !(i == 0 && Moves.boss()) ? Moves.clockOf(i) : -1;
            Game.run("g", 7);
        } else if (what == STING) { vy = -430; toX = 0; } else if (what == SPRAY || what == WHIP) Game.run("g", 7);
        Body.hold();
    }

    /** Everybody around that point gets it. */
    private static boolean hurts(double atX, double atY, int reach, int high, int hard, int anim) throws ReflectiveOperationException {
        boolean any = false;
        for (int i = 0; i < Moves.people(); i++) {
            boolean boss = i == 0 && Moves.boss();
            if (!Moves.alive(i) || Math.abs(Moves.placeX(i) - atX) > reach || Math.abs(Moves.placeY(i) - atY) > high || !boss && !Moves.canWeb(i) || boss && Game.ask("k", true)) continue;
            int ex = Moves.placeX(i), ey = Moves.placeY(i), way = ex >= x ? 1 : -1;
            any = true;
            Air.mark(ex - way * 6, ey - 34);
            Blood.splash(ex, ey - 34, way, anim == 38 ? 7 : 3, ey);
            if (boss) { if (anim == 38) Game.run("p", Math.min(45, hard)); continue; }
            boolean strong = Moves.strong(i);
            Moves.beat(i, way, strong ? hard / 2 : hard, anim == 38 && !strong);
        }
        if (any) Game.run("g", 9);
        return any;
    }

    private static void go(int ms) throws ReflectiveOperationException {
        int before = time;
        time += ms;
        int now = Game.num("aX", 0);
        if (now != Venom.HELD && now != 19) { move = NONE; return; }
        Body.hold();
        double s = ms / 1000.0;
        switch (move) {
            case STING: {
                if (time < 110) break;
                if (before < 110) Game.run("g", 8);
                x = Body.inside(x, y - 26, x + side * 95 * s, 16);
                double to = y + vy * s;
                if (vy < 0 && Moves.solid((int) x, (int) to - 56)) { vy = 0; to = y; }
                y = to;
                vy += 950 * s;
                if (!hit && time < 330) { hit = hurts(x + side * 18, floor, 40, 46, 55, 38); if (hit) { Game.run("x", 120); } }
                if (vy > 60) { falls(); return; }
                break;
            }
            case KICK: {
                double p = time / 620.0;
                x = Body.inside(x, floor - 26, x - side * 135 * s, 16);
                y = floor - 44 * Math.sin(Math.min(1, p) * Math.PI);
                if (!hit && time > 60 && time < 240) { hit = hurts(x + side * 34, floor, 40, 40, 50, 38); if (hit) Game.run("x", 120); }
                if (p >= 1) { lands(); return; }
                break;
            }
            case STRIKE: {
                if (time < 130) break;
                if (before < 130) Game.run("g", 8);
                double p = Math.min(1, (time - 130) / (double) STRIKES);
                if (target >= 0) { int i = Troopers.find(target); if (i >= 0 && Moves.standing(i)) { toX = Moves.placeX(i) - side * 26; Moves.waits(i, 300); } }
                x = fromX + (toX - fromX) * p * (.4 + .6 * p);
                y = floor - 26 * Math.sin(p * Math.PI * .8);
                if (p < 1) break;
                if (hurts(x + side * 26, floor, 34, 34, 50, 38)) { Game.run("x", 160); fromX = x; move = KICK; time = 240; hit = true; return; }   // off him again, turning over
                lands();
                return;
            }
            case AIR: {
                if (time < 130) break;
                if (before < 130) Game.run("g", 8);
                toX = Moves.placeX(0) - side * 24;                                          // the web holds him: he pulls himself after it wherever the other one flies
                toY = Moves.placeY(0) - 4;
                double p = Math.min(1, (time - 130) / (150 + Math.hypot(toX - fromX, toY - fromY) * 1.5));
                if (lost) { toX = x; toY = y; p = 1; }
                x = fromX + (toX - fromX) * p * (.5 + .5 * p);
                y = fromY + (toY - fromY) * p * (.5 + .5 * p);
                if (p < 1) break;
                if (lost) { falls(); return; }                                               // he was faster
                Air.mark((int) x + side * 20, (int) y - 26);
                Game.run("g", 9);
                Game.run("x", 180);
                Game.run("p", 45);
                move = OFF;
                time = 0;
                vy = -250;
                break;
            }
            case OFF: {
                x = Body.inside(x, y - 26, x - side * 120 * s, 16);
                double to = y + vy * s;
                if (vy < 0 && Moves.solid((int) x, (int) to - 54)) { vy = 0; to = y; }
                int ground = vy > 0 ? Bodies.floor((int) x, (int) y - 8) : -1;
                if (ground > 0 && to >= ground) { floor = ground; lands(); return; }
                y = to;
                vy += 900 * s;
                if (time > 620) { falls(); return; }
                break;
            }
            case MOST: { storm(ms, before); if (move == NONE) return; break; }
            case SPRAY: if (time > 760) { done(); return; } break;
            case WHIP:
                if (before < 640 && time >= 640) { int at = (int) fromX - side * 92; if (Moves.ground(at, floor)) Moves.dust(at, floor); Game.run("g", 9); Game.run("x", 160); hurts(at, floor, 34, 20, 40, 38); Fury.face(-side); }
                if (time > 860) { side = -side; done(); return; }
                break;
            default: break;
        }
        Moves.place((int) Math.round(x), (int) Math.round(y));
    }

    private static void done() throws ReflectiveOperationException { move = NONE; Fury.face(side); Moves.place((int) x, floor); Game.run("l", 0); }

    private static void lands() throws ReflectiveOperationException {
        int ground = Bodies.floor((int) x, floor - 30);
        if (ground < 0 || ground > floor + 6) { y = floor - 6; falls(); return; }
        Moves.place((int) x, ground);
        move = NONE;
        Game.run("l", 6);
        Game.setNum("bk", 0);
    }

    private static void falls() throws ReflectiveOperationException {
        Moves.place((int) x, (int) y);
        move = NONE;
        Game.run("l", 19);
        Game.setNum("bk", 19);
    }

    private static double passFrom(int n) { return middle - side * (n % 2 == 0 ? NEAR : -NEAR) * (n == 0 ? 0 : 1); }

    /** From one side to the other, at another height each time; then up, and down on them with both feet. */
    private static void storm(int ms, int before) throws ReflectiveOperationException {
        int n = Math.min(PASSES, time / PASS);
        for (int i = Moves.boss() ? 1 : 0; i < Moves.people(); i++)                              // who is in it does not get out, unless he is one of the big ones
            if (n < PASSES && Moves.canWeb(i) && !Moves.strong(i) && Math.abs(Moves.placeX(i) - middle) < 60 && Math.abs(Moves.placeY(i) - floor) < 20) { if (Moves.doing(i) != 22) Game.run("e", i, 22); Moves.waits(i, 600); }
        if (n < PASSES) {
            double p = time % PASS / (double) PASS, a = n == 0 ? fromX : passFrom(n), b = passFrom(n + 1);
            a = n == 0 ? fromX : Body.inside(middle, floor - 26, a, 16);
            b = Body.inside(middle, floor - 26, b, 16);
            side = b >= a ? 1 : -1;
            x = a + (b - a) * soft(p);
            y = floor - new int[] {0, 24, 6, 40, 0, 30, 12, 46}[n] - 8 * Math.sin(p * Math.PI);
            if (passes < n && p > .45) { passes = n; hurts(middle, floor, 58, 24, 9, 22); if (n % 2 == 0) Game.run("g", 8); }
            if (n % 2 == 1) side = b >= a ? 1 : -1;
            return;
        }
        int t = time - PASSES * PASS;
        double top = Math.max(0, 92);
        while (top > 30 && Moves.solid(middle, (int) (floor - top - 54))) top -= 8;
        if (t < 260) { x += (middle - x) * Math.min(1, ms / 60.0); y = floor - top * Math.sin(Math.min(1, t / 240.0) * Math.PI / 2); return; }
        if (t < 400) { double p = (t - 260) / 140.0; y = floor - top * (1 - p * p); return; }
        y = floor;
        if (!hit) { hit = true; Game.run("x", 320); Game.run("g", 9); Moves.dust(middle, floor); hurts(middle, floor, 64, 24, black ? 60 : 40, 38); if (black) Fair.cost(60); else ties(); }
        if (t > 400 + TIRED) { done(); }
    }

    /** The red suit: whoever has had enough lies there in a web. */
    private static void ties() throws ReflectiveOperationException {
        for (int i = Moves.boss() ? 1 : 0; i < Moves.people(); i++)
            if (Moves.alive(i) && !Moves.strong(i) && Fair.low(i) && Moves.mood(i) != 9 && Math.abs(Moves.placeX(i) - middle) < 64 && Math.abs(Moves.placeY(i) - floor) < 24) Moves.pin(i, 1, 0);
    }

    // ---- what is seen ------------------------------------------------------------------------------------------

    private static void lines(Graphics g, int px, int py, double dx, double dy, int colour) {
        g.setColor(colour);
        for (int i = -2; i <= 2; i++) { int off = i * 9 + (time / 30 + i * 5) % 4; g.drawLine((int) (px - dx * .35), (int) (py + off - dy * .35), (int) (px - dx * (.75 + (i & 1) * .3)), (int) (py + off - dy * (.75 + (i & 1) * .3))); }
    }

    static void draw(Graphics g, int left, int top) {
        int px = Game.num("bb", 0) - left, feet = Game.num("bc", 0) - top;
        switch (move) {
            case STING: {
                double in = time < 110 ? time / 110.0 : 1, up = time < 110 ? 0 : Math.min(1, (time - 110) / 70.0), open = Math.max(0, Math.min(1, (time - 380) / 160.0));
                double[] v = time < 110 ? mix(STANDS, LOW, soft(in)) : mix(mix(LOW, UPPER, soft(up)), HANGS, soft(open));
                if (time > 110 && time < 380) lines(g, px, feet - 26, 0, -60, black ? Goo.SHINE : 0xE8F0FF);
                Puppet.draw(g, v, px, feet, side, 229, 116, true, true);
                break;
            }
            case AIR: {
                double far = 0, high = 0;
                try { far = Moves.placeX(0) - left; high = Moves.placeY(0) - 34 - top; } catch (ReflectiveOperationException e) { return; }
                if (time < 130) { Body.shoots(g, px, feet, side, time, far, high, time / 130.0); break; }
                double lean = Math.atan2(toY - fromY, Math.abs(toX - fromX) + 1);
                double turn = side * lean * .6, hx = side * RIDES[Puppet.HAND_X], hy = RIDES[Puppet.HAND_Y] + 24;
                Webs.string(g, (int) (px + hx * Math.cos(turn) - hy * Math.sin(turn)), (int) (feet - 24 + hx * Math.sin(turn) + hy * Math.cos(turn)), (int) far, (int) high);
                Body.turned(g, RIDES, px, feet - 24, 0, -24, side, turn, 229, 116);
                break;
            }
            case OFF:
            case KICK: {
                double p = Math.min(1, time / 620.0), open = p < .16 ? soft(p / .16) : p < .4 ? 1 : 1 - soft((p - .4) / .15), end = Math.max(0, (p - .8) / .2);
                Body.turned(g, p < .8 ? mix(BALL, HEELS, open) : mix(BALL, STANDS, soft(end)), px, feet - 24, 0, -24, side, -side * soft(p) * Math.PI * 2, 229, 116);
                break;
            }
            case STRIKE: {
                double out = Math.min(1, time / 130.0);
                if (time < 130) {
                    double sx = toX - left + side * 20, sy = floor - top - 30;
                    Body.shoots(g, px, feet, side, time, sx, sy, out);
                } else {
                    lines(g, px, feet - 26, side * 70, 0, black ? Goo.SHINE : 0xE8F0FF);
                    Body.turned(g, mix(BALL, FEET, soft((time - 130) / 120.0)), px, feet - 24, 0, -24, side, side * .12, 229, 116);
                }
                break;
            }
            case MOST: {
                int n = time / PASS, t = time - PASSES * PASS;
                if (n < PASSES) {
                    double p = time % PASS / (double) PASS;
                    double[][] red = {FIST, FEET, KNEES, BALL}, dark = {CLAWS, FEET, CLAWS, BALL};
                    double[] v = (black ? dark : red)[n % 4];
                    lines(g, px, feet - 26, side * 90, 0, black ? Goo.RIM : n % 2 == 0 ? 0xFF6058 : 0x78A8FF);
                    Body.turned(g, v, px, feet - 24, 0, -24, side, n % 4 == 3 ? side * p * Math.PI * 2 : side * .1, 229, 116);
                } else if (t < 260) Body.turned(g, mix(BALL, DROP, soft((t - 150) / 110.0)), px, feet - 24, 0, -24, side, -side * soft(Math.min(1, t / 230.0)) * Math.PI * 2, 229, 116);
                else if (t < 400) { lines(g, px, feet - 20, 0, 80, black ? Goo.SHINE : 0xFFFFFF); Puppet.draw(g, DROP, px, feet, side, 229, 116, true, true); }
                else { double w = Math.sin(t / 110.0) * 1.4; double[] v = mix(TIRES, STANDS, soft((t - 400 - TIRED + 160) / 160.0)); v[Puppet.CHEST] += w; v[Puppet.HIPS_Y] += w * .4; Puppet.draw(g, v, px, feet, side, 229, 116, true, true); }
                break;
            }
            case SPRAY: {
                double end = side * 170;
                try { end = Body.inside(fromX, floor - 26, fromX + side * 170, 6) - fromX; } catch (ReflectiveOperationException e) { /* as far as it goes */ }
                Body.balls(g, px, feet, side, time, px + end, feet - 34, 110, 160, 5);
                break;
            }
            case WHIP: {                                                                       // a long web, over his head, and down behind him
                double p = soft((time - 130) / 510.0), a = p * Math.PI, far = 92;
                double tx = px + side * Math.cos(a) * far, ty = feet - 24 - Math.sin(a) * 74 + (p >= 1 ? 20 : 0);
                int[] hand = Body.swings(g, px, feet, tx - px, Math.min(-18, ty - feet), Math.min(1, Math.max(0, time - 100) / 200.0), false);
                if (time < 130) { Webs.shot(g, hand[0], hand[1], (int) tx, (int) ty, time / 130.0); break; }
                Webs.string(g, hand[0], hand[1], (int) tx, (int) ty);
                Webs.put(g, Webs.BALL, tx, ty, p >= 1 ? 1.2 : 1.7, a);
                if (p >= 1) Webs.put(g, Webs.NET, tx, feet - 3, 1.2, .95, 0);
                break;
            }
            default: break;
        }
    }
}
