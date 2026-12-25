package pc;

import java.util.ArrayList;
import java.util.List;
import javax.microedition.lcdui.Graphics;

/**
 * Rows of blows that end in something special, the best known ones from the films, the games and the comics. They work at
 * any time, also with nobody there to hit: he shows them, and whoever comes too near gets his share.
 *   A A  ^ + A      Spider Sting: an uppercut that carries him and his man off the ground
 *   A A  away + A   Flip kick: both feet at the chin while he turns over backwards
 *   A A A A  special Maximum Spider: two blows for each of them, along a web or over their heads to the next one, and a last
 *                   dive from above; in the black suit the Symbiote storm. After it, it does not work again for a while
 *   towards + E     Web strike: two webs, and he flies in feet first
 * Out of a strike he can swing away: jump, on the way there or after the kick.
 */
final class Combos {
    private Combos() { }

    private static final int NONE = 0, STING = 1, KICK = 2, STRIKE = 3, MOST = 4, AIR = 7, OFF = 8, TAKES = 9;
    private static final int REACHES = 240, ARCS = 540;                                   // the swing kick out of the Sting: to the man at most so long, and the swing with him on the feet
    private static double holdX, holdY, rope, from, to;                                     // where the web holds, its length, and the swing from where to where (turns about that point, 0 = straight below it)
    private static int swung, shoots;                                                      // shoots: he hangs in the air for that long and shoots the web that sticks someone to a wall or a ceiling

    static boolean shooting() { return move != NONE && shoots > 0; }
    /** The game's own pictures: the flight behind the web, the kick with both legs, the flip kick. */
    private static final int[] FLIGHT = {129, 70, 130, 100}, LEGS = {124, 60, 126, 100},
            KICKS = {190, 45, 189, 110, 68, 50, 69, 55, 71, 60, 72, 60, 73, 60, 74, 60, 75, 60, 80, 60};
    private static final int SHOOTS = 130, SWINGS = 110, STOPS = 80;
    private static final int BACK_AGAIN = 330;                                             // the flip kick: from then on he can do something else
    private static final int REST = 15000, STRIKES = 330, WIDE = 120;                         // WIDE: whom the last blow of the storm reaches

    private static int move = NONE, time, side = 1, rest, strikeRest, stingRest, target;
    private static final int STING_REST = 2500;                                            // not the same uppercut again and again; every other move goes on out of it
    private static double x, y, vy, fromX, fromY, toX, toY;
    private static int floor, middle;
    private static boolean black, hit;
    /** Spider Sting: the crouch before it, and the Spider Bite at the top of it (-1 = none; else its time). */
    private static final int COILS = 130, THRUST = 60, CARRY = 230, TURNS = 300, WINDS = 120;   // the crouch; the fist up to his chin; the man on the fist; the turn in the air; the Bite's wind-up
    private static int carried = -1, carriedFor, thrown = -1, thrownFor, manX, manY;         // who is on his fist, and who has just been thrown up by it (by their clocks)
    private static double stepTo, launchX;
    private static boolean spiked;
    private static int bite = -1;
    private static boolean deadly;
    private static Object round;

    static boolean busy() { return move != NONE; }
    /** Maximum Spider goes on: nobody begins a charge at him now. */
    static boolean storms() { return move == MOST; }
    static boolean drawing() { return move != NONE; }
    static void clear() { move = NONE; carried = thrown = -1; }

    /** The one the Sting has just thrown up, by his clock (-1 = nobody): a swing kick can still reach him. */
    static int launched() { return thrown; }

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
            COIL =  {0, -2, -11,   24, 34, 40, 14,     5, -13, -17, -17,   12, 3, -10, 3,   -1, -1, 1, 1,    4, 2.5, .9},
            RISE =  {0, 2, -27,    -4, -8, -12, -16,   9, -68,  -9, -22,   12, -16, -6, 6,   1, -1, 1, 1,    4, 2.4, .9},
            WIND =  {0, 0, -25,   -10, -14, -16, -8,  -6, -30,   6, -66,    8, -8, -6, 2,    1, -1, 1, 1,    4, 2.5, .92},
            SLAM =  {0, 2, -22,    30, 44, 54, 30,    -8, -34,  17, -8,    10, -10, -8, -2, -1, -1, 1, 1,    4, 2.5, .92},
            SWK_IN =  {0, -1, -25,  -10, -12, -14, -4,    4, -60,  -12, -32,   20, -18, 16, -10,  1, -1, 1, 1,     4, 2.4, .9},
            SWK_OUT = {0, -4, -23,  -38, -44, -48, -18,   4, -60,  -16, -26,   20, -33, 22, -25,  1, -1, 1, 1,     4, 2.4, .9},
            UC_COIL = {0, -3, -12,   26, 36, 42, 16,   12, -22, -14, -8,    13, 3, -11, 3,   -1, -1, 1, 1,    4, 2.5, .9},
            UC_HIT =  {0, 3, -21,     8, 10, 8, -8,    -8, -20,  17, -45,   13, 3, -10, 3,   -1, 1, 1, 1,     2, 2.2, .85},
            UC_RISE = {0, 2, -27,    -4, -8, -12, -16, -9, -24,   7, -70,   12, -16, -5, 6,  -1, 1, 1, 1,     3, 2.4, .9},
            UC_TOP =  {0, 0, -24,     4, 8, 10, 6,    -12, -30,  12, -56,    8, -2, -7, 2,   -1, 1, 1, 1,     4.5, 2.6, .92},
            UC_WIND = {0, 0, -25,   -10, -14, -16, -8,  6, -66,  -6, -30,    8, -8, -6, 2,    1, -1, 1, 1,    4, 2.5, .92},
            UC_SLAM = {0, 2, -22,    30, 44, 54, 30,   17, -8,   -8, -34,   10, -10, -8, -2, -1, -1, 1, 1,    4, 2.5, .92},
            TIRES = {0, -2, -15,   34, 48, 56, 40,    14, -4,   -9, -12,   10, 3, -13, 2,   -1, -1, 1, 1,    4.5, 3, 1};

    static double soft(double p) { p = Math.max(0, Math.min(1, p)); return p * p * (3 - 2 * p); }
    static double[] mix(double[] a, double[] b, double p) {
        double[] v = new double[Puppet.SIZE];
        for (int i = 0; i < v.length; i++) v[i] = a[i] + (b[i] - a[i]) * p;
        return v;
    }

    // ---- when ------------------------------------------------------------------------------------------------

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        if (round != Moves.round()) { round = Moves.round(); rest = strikeRest = stingRest = 0; }
        rest = Math.max(0, rest - ms);
        strikeRest = Math.max(0, strikeRest - ms);
        stingRest = Math.max(0, stingRest - ms);
        if (thrown >= 0 && (thrownFor += ms) > 1600) thrown = -1;
        if (move != NONE) { go(ms); return; }
        if (!free || !Input.ownWeb() || !Art.ready() || Game.num("ak", 0) < 2 || Game.flag("R", false) || Game.flag("al", false) || Game.flag("X", false)) return;
        int hits = Buttons.hits(), facing = Game.flag("U", false) ? 1 : -1, way = Moves.way();
        if (hits == 4 && rest <= 0 && !Moves.downHeld() && !Input.upHeld() && Skills.has(Skills.MAXIMUM)) {
            Prompts.offer(Moves.black() ? "Symbiote storm" : "Maximum Spider", Prompts.SPECIAL);
            if (Buttons.special && Buttons.landed()) { begin(MOST, facing); return; }
        }
        if (hits >= 2) {
            if (Buttons.hands() && Buttons.landed()) {
                if (Input.upHeld() && stingRest <= 0 && Skills.has(Skills.STING)) { begin(STING, facing); return; }
                if (way == -facing && Skills.has(Skills.FLIP_KICK)) { begin(KICK, facing); return; }
            }
            if (hits == 2 && stingRest <= 0 && Skills.has(Skills.STING)) Prompts.offer(Moves.black() && Skills.has(Skills.DEADLY_STING) ? "Deadly Sting" : "Spider Sting", Prompts.UP, Prompts.ACTION);
            if (hits == 2 && Skills.has(Skills.FLIP_KICK)) Prompts.offer("Flip kick", facing > 0 ? Prompts.LEFT : Prompts.RIGHT, Prompts.ACTION);
            return;
        }
        if (Game.num("aX", 0) > 5 || strikeRest > 0 || Moves.downHeld() || Input.upHeld()) return;
        if (Moves.boss() && Moves.mood(0) == 2) return;                                    // the Goblin in the air: see there
        if (!Skills.has(Skills.WEB_STRIKE)) return;
        int i = ahead(way != 0 ? way : facing, 70, 210);
        if (Hurl.beside() || ahead(1, 0, 60) >= 0 || ahead(-1, 0, 60) >= 0) return;             // the button has another meaning there
        if (i >= 0) Prompts.offer("Web strike", (way != 0 ? way : facing) > 0 ? Prompts.RIGHT : Prompts.LEFT, Prompts.FINISH);
        if (way != 0 && Buttons.finisher) begin(STRIKE, way);
    }

    /** After the fourth blow the special button means Maximum Spider or the Symbiote storm, which the screen offers then. The moves
     *  that use a bar are asked first in every picture, and took the press whenever it came in the short rest after the blow. */
    static boolean wants() throws ReflectiveOperationException {
        return move == NONE && Buttons.hits() == 4 && rest <= 0 && !Moves.downHeld() && !Input.upHeld() && Skills.has(Skills.MAXIMUM) && Input.ownWeb() && Game.num("ak", 0) >= 2;
    }

    /** Jump, in the middle of a strike or after it: a web up to the houses, and away. */
    private static boolean away() throws ReflectiveOperationException {
        boolean jump = Input.jumpPressed();
        boolean top = move == STING && bite < 0 && stop <= 0 && time > COILS + THRUST && vy > -260;   // near the top of the Sting: a web, and he swings on (and can kick out of the swing)
        boolean kick = move == KICK && stop <= 0 && time > BACK_AGAIN && y < floor - 12;       // over backwards after the flip kick
        if (!top && !kick && (move != STRIKE && move != AIR && move != OFF || move != OFF && time < SHOOTS)) return false;
        Prompts.offer(top ? (thrown >= 0 || carried >= 0 ? "Swing kick" : "Swing") : "Swing away", Prompts.UP);
        if (!jump) return false;
        if (top) {
            release();
            int man = thrown >= 0 ? Troopers.find(thrown) : -1;
            if (man >= 0 && Moves.alive(man) && Math.abs(Moves.placeX(man) - x) < 130 && Math.abs(Moves.placeY(man) - y) < 110 && Moves.placeY(man) < floor - 20) { carries(man); return true; }
        }
        int way = Moves.way() != 0 ? Moves.way() : side;
        move = NONE;
        Flow.swings((int) x, (int) y, way);
        return true;
    }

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
        bite = -1;
        black = Moves.black();
        x = fromX = Game.num("bb", 0);
        y = fromY = Game.num("bc", 0);
        floor = (int) y;
        target = -1;
        Fury.face(way);
        if (what == MOST) {
            rest = REST;
            gather(way);
            beat = -1;
            goesOver = false;
            who = NOBODY;
            next();
        } else if (what == STRIKE) {
            strikeRest = 1800;
            int i = ahead(way, 70, 210);
            toX = i >= 0 ? Moves.placeX(i) - way * 26 : Body.inside(x, y - 26, x + way * 150, 22);
            toY = y;
            target = i >= 0 && !(i == 0 && Moves.boss()) ? Moves.clockOf(i) : -1;
            Game.run("g", 7);
        } else if (what == STING) {
            stingRest = STING_REST;
            deadly = black && Skills.has(Skills.DEADLY_STING);
            vy = deadly ? -540 : -430;
            toX = x + way * 6;                                                              // deadly: the web goes straight up, to the ceiling or into the sky
            toY = y - 230;
            carried = thrown = -1;
            int near = -1;                                                                  // a short step under his chin while he coils; he may still reel from the blows before
            for (int i = Moves.boss() ? 1 : 0; i < Moves.people(); i++) {
                int far = (int) (way * (Moves.placeX(i) - x));
                if (far < 0 || far > 84 || !Moves.alive(i) || Math.abs(Moves.placeY(i) - y) > 26 || near >= 0 && far >= way * (Moves.placeX(near) - x)) continue;
                near = i;
            }
            stepTo = near >= 0 ? Body.inside(x, y - 26, Moves.placeX(near) - way * 30, 16) : x;
            if (Math.abs(stepTo - x) > 44) stepTo = x + Math.signum(stepTo - x) * 44;
            if (deadly) for (int up = 70; up <= 230; up += 10) if (Moves.solid((int) toX, (int) (y - up))) { toY = y - up + 4; break; }
        }
        Input.jumpPressed();                                                               // an older press does not count
        stop = shoots = 0;
        flown = 0;
        Body.hold();
    }

    /** The nearest one in front of him who is off his feet (the Sting has just thrown him up), by his clock; -1 = nobody. */
    private static int thrownUp() throws ReflectiveOperationException {
        int best = -1, nearest = 200;
        for (int i = Moves.boss() ? 1 : 0; i < Moves.people(); i++) {
            int far = (int) (side * (Moves.placeX(i) - x));
            if (far < -20 || far >= nearest || !Moves.alive(i) || Moves.canWeb(i) || Moves.health()[i] <= 0 || Math.abs(Moves.placeY(i) - floor) > 90) continue;
            nearest = far;
            best = i;
        }
        return best < 0 ? -1 : Moves.clockOf(best);
    }

    /** Out of the Sting: a web up ahead, and he swings feet first into the man who is still in the air, and takes him along on his feet. */
    private static void carries(int man) throws ReflectiveOperationException {
        move = TAKES;
        time = swung = 0;
        hit = false;
        stop = 0;
        target = Moves.clockOf(man);
        manX = Moves.placeX(man);
        manY = Moves.placeY(man);
        if (side * (manX - x) < 0) { side = -side; Fury.face(side); }
        holds();
        Game.run("g", 7);
    }

    /** Where the web holds: above and ahead of him, lower if something is in the way. */
    private static void holds() throws ReflectiveOperationException {
        holdX = x + side * 90;                                                              // far ahead: the swing goes down through the man first, and then up
        holdY = y - 100;
        for (int up = 40; up <= 100; up += 6) if (Moves.solid((int) holdX, (int) y - up)) { holdY = y - up + 4; break; }
        rope = Math.hypot(holdX - x, holdY - y);
        from = Math.atan2(side * (x - holdX), y - holdY);
        to = -from + .3;
    }

    private static void carry(int ms, double s) throws ReflectiveOperationException {
        int man = Troopers.find(target);
        boolean has = man >= 0 && Moves.alive(man);
        if (!hit) {                                                                         // feet first to where the man is; he hangs there for that moment
            if (!has) { Flips.calm(); falls(); return; }
            Moves.hold(man, manX, manY);
            double tx = manX - side * 34, ty = manY - 6, dx = tx - x, dy = ty - y, d = Math.hypot(dx, dy), step = 560 * s;
            if (d > step && time < REACHES) { x = Body.inside(x, y - 26, x + dx / d * step, 16); y += dy / d * step; return; }
            hit = true;
            stop = 90;
            Moves.hold(man, manX + side * 5, manY - 3, 2);                                   // he folds over the feet that hit him
            Air.mark(manX - side * 10, manY - 24);
            Game.run("g", 9);
            Game.run("x", 160);
            if (Moves.health()[man] > 0) { Moves.beat(man, side, 30, false); Moves.hold(man, manX + side * 5, manY - 3, 2); }
            holds();
            return;
        }
        swung += ms;
        double p = Math.min(1, swung / (double) ARCS), eased = p - Math.sin(2 * Math.PI * p) / (2 * Math.PI) * .6, turn = from + (to - from) * eased;
        double nx = holdX + side * Math.sin(turn) * rope, ny = holdY + Math.cos(turn) * rope, was = x;
        x = Body.inside(x, y - 26, nx, 16);
        boolean wall = Math.abs(x - nx) > 3;
        int ground = Bodies.floor((int) x, (int) y - 30);
        y = ground > 0 ? Math.min(ny, ground - 10) : ny;
        if (has) {
            // on the feet all the way: bent over them at first, thrown back and turned over as the swing comes up
            int ex = (int) Math.round(x + side * (36 - 6 * p)), ey = (int) Math.round(y + 8 - 20 * p);
            if (Moves.solid(ex, ey - 26) || Moves.solid(ex + side * 8, ey - 26)) { ex = Moves.placeX(man); wall = true; }
            Moves.hold(man, ex, ey, p < .3 ? 2 : p < .7 ? 3 : 4);
        }
        if (p < 1 && !wall && has) return;
        if (has) {                                                                          // he lets him go at the far end of the swing: the man flies on
            thrown = target;
            thrownFor = 0;
            Air.mark(Moves.placeX(man) - side * 8, Moves.placeY(man) - 24);
            Game.run("g", 9);
            Game.run("x", wall ? 240 : 140);
            if (Moves.health()[man] > 0) Moves.beat(man, side, wall ? 50 : 35, true); else Moves.fall(man, side);
        }
        move = OFF;                                                                         // and he turns over backwards off him
        time = 0;
        vy = -230;
    }

    /** The fist is at his chin. Whoever stands there gets it; the first one who is not too heavy goes up on the fist. */
    private static boolean contact() throws ReflectiveOperationException {
        int hard = deadly ? 95 : 55, reach = deadly ? 46 : 40;
        double atX = x + side * 18;
        boolean any = false;
        for (int i = 0; i < Moves.people(); i++) {
            boolean boss = i == 0 && Moves.boss();
            if (!Moves.alive(i) || Math.abs(Moves.placeX(i) - atX) > reach || Math.abs(Moves.placeY(i) - floor) > 46 || !boss && !Moves.canWeb(i) || boss && Game.ask("k", true)) continue;
            int ex = Moves.placeX(i), ey = Moves.placeY(i), way = ex >= x ? 1 : -1;
            any = true;
            Air.mark(ex - way * 4, ey - 42);                                                // the flash is at his chin
            Blood.splash(ex, ey - 40, way, 7, ey);
            if (boss) { Game.run("p", Math.min(45, hard)); continue; }
            boolean strong = Moves.strong(i);
            if (carried < 0 && !strong && way == side) { carried = Moves.clockOf(i); carriedFor = 0; Moves.look(i, -side); Moves.hold(i, ex, ey); continue; }
            Moves.beat(i, way, strong ? hard / 2 : hard, !strong);
        }
        if (!any) return false;
        Game.run("g", 9);
        Game.run("x", deadly ? 300 : 120);
        stop = 110;
        if (deadly) { Blood.splash((int) x + side * 22, (int) y - 40, side, 12, floor); Fair.cost(25); }
        return true;
    }

    /** The man leaves the fist: only now he loses his strength and flies on, so that he goes up with the blow and not away from it. */
    private static void release() throws ReflectiveOperationException {
        if (carried < 0) return;
        int i = Troopers.find(carried);
        thrown = carried;
        thrownFor = 0;
        carried = -1;
        if (i >= 0 && Moves.alive(i)) Moves.beat(i, side, deadly ? 95 : 55, true);
    }

    /** The Bite begins: whom it is for. A man still in the air is driven down under the fist; one who lies already is where the fist comes down. */
    private static void aims() throws ReflectiveOperationException {
        target = thrown >= 0 ? thrown : thrownUp();
        int man = target >= 0 ? Troopers.find(target) : -1;
        spiked = man >= 0 && Moves.alive(man) && Moves.health()[man] > 0 && Moves.placeY(man) < floor - 14;
        if (spiked) { manX = Moves.placeX(man); manY = Moves.placeY(man); }
    }

    /** Spider Bite: the other fist, straight down. True when he has landed. */
    private static boolean bites(int ms, double s) throws ReflectiveOperationException {
        int was = bite;
        bite += ms;
        int man = target >= 0 ? Troopers.find(target) : -1;
        boolean has = man >= 0 && Moves.alive(man);
        if (!has) spiked = false;
        if (has && !spiked) {                                                               // he lies there: the fist comes down on him, not on the empty ground
            double to = Moves.placeX(man) - side * 20, left = Math.max(ms, WINDS - bite) / 1000.0 + Math.max(0, floor - y) / 900, step = (to - x) * Math.min(1, s / Math.max(s, left));
            x = Body.inside(x, y - 26, x + step, 16);
        }
        int fistX = (int) Math.round(x + side * 20);
        if (bite < WINDS) {                                                                 // he hangs there and draws the fist back; the man hangs before him
            if (spiked) { double p = soft(bite / (double) WINDS); Moves.hold(man, (int) Math.round(manX + (fistX - manX) * p), (int) Math.round(manY + (Math.min(floor, y + 10) - manY) * p)); }
            return false;
        }
        if (was < WINDS) {
            Game.run("g", 9);
            if (hurts(x + side * 20, floor, 46, 60, 45, 38)) { Game.run("x", 200); Moves.dust((int) x + side * 22, floor); }
        }
        y = Math.min(floor, y + 900 * s);                                                   // he comes down behind his fist, and the man under it
        if (spiked) Moves.hold(man, Moves.solid(fistX, (int) y - 20) ? Moves.placeX(man) : fistX, (int) Math.min(floor, y + 12));
        if (y < floor) return false;
        if (hurts(x + side * 20, floor, 52, 30, 30, 38)) Game.run("x", 160);
        if (spiked) {                                                                       // into the ground with him
            Air.mark(Moves.placeX(man), floor - 12);
            Blood.splash(Moves.placeX(man), floor - 10, side, 7, floor);
            Moves.beat(man, side, 45, true);
            Game.run("x", 240);
        } else if (hurts(x + side * 20, floor, 44, 34, 45, 38, true)) Game.run("x", 160);
        Moves.dust((int) x + side * 18, floor);
        Game.run("g", 9);
        lands();
        return true;
    }

    /** Everybody around that point gets it. */
    private static boolean hurts(double atX, double atY, int reach, int high, int hard, int anim) throws ReflectiveOperationException {
        return hurts(atX, atY, reach, high, hard, anim, false);
    }

    /** down: only those who are off their feet already (thrown up, falling, lying), whom the others above leave out. */
    private static boolean hurts(double atX, double atY, int reach, int high, int hard, int anim, boolean down) throws ReflectiveOperationException {
        boolean any = false;
        for (int i = 0; i < Moves.people(); i++) {
            boolean boss = i == 0 && Moves.boss();
            if (!Moves.alive(i) || Math.abs(Moves.placeX(i) - atX) > reach || Math.abs(Moves.placeY(i) - atY) > high || boss && (down || Game.ask("k", true))) continue;
            if (!boss && (down ? Moves.canWeb(i) || Moves.health()[i] <= 0 || Game.num("ak", 0) == 4 && i == 3 : !Moves.canWeb(i))) continue;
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
        if (now != Venom.HELD && now != 19) { if (move == STING) release(); move = NONE; return; }
        Body.hold();
        if (away()) return;
        if (shoots > 0) { shoots -= ms; Moves.lifts(ms); Moves.place((int) Math.round(x), (int) Math.round(y)); if (shoots <= 0) { Flips.calm(); falls(); } return; }
        if (stop > 0) { stop -= ms; time = before; Moves.place((int) Math.round(x), (int) Math.round(y)); return; }       // the blow: for a moment everything stands still
        double s = ms / 1000.0;
        switch (move) {
            case STING: {
                if (time < COILS) { x += (stepTo - x) * Math.min(1, ms / (double) Math.max(ms, COILS - before)); break; }   // the coiled crouch, and the step under his chin
                if (bite >= 0) { if (bites(ms, s)) return; break; }
                if (time < COILS + THRUST) break;                                             // the fist comes up from his hip: his feet are still on the ground
                if (before < COILS + THRUST) { Game.run("g", 8); Moves.dust((int) x, floor); launchX = x; }
                if (!hit && time < COILS + THRUST + 160) { hit = contact(); if (stop > 0) break; }       // fist on chin: for a moment both stand still
                x = Body.inside(x, y - 26, x + side * 45 * s, 16);
                double to = y + vy * s;
                if (vy < 0 && Moves.solid((int) x, (int) to - 56)) { vy = 0; to = y; }
                y = to;
                vy += 950 * s;
                if (carried >= 0) {                                                         // the man goes up on the fist, a little ahead of it; then he flies on alone
                    carriedFor += ms;
                    int i = Troopers.find(carried);
                    if (carriedFor > CARRY || vy > -150 || i < 0 || !Moves.alive(i)) release();
                    else {
                        int ex = (int) Math.round(x + side * 21), ey = (int) Math.round(Math.min(floor, y - 22 * Math.min(1, carriedFor / 60.0)));
                        if (Moves.solid(ex, ey - 30)) ex = Moves.placeX(i);
                        Moves.hold(i, ex, ey);
                    }
                }
                if (carried < 0 && vy > -200 && vy <= 60 && Skills.has(Skills.BITE)) {       // near the top
                    Prompts.offer("Spider Bite", Prompts.ACTION);
                    if (Buttons.hands()) { Buttons.handsUsed(); bite = 0; vy = 0; aims(); break; }
                }
                if (carried < 0 && vy > -200 && Moves.sticks()) { shoots = 260; break; }   // the man he has thrown up has nothing left: webbed to what is nearest
                if (vy > 60) { release(); Flips.calm(); falls(); return; }
                break;
            }
            case TAKES: {
                carry(ms, s);
                if (move == NONE) return;
                break;
            }
            case KICK: {
                double p = time / 620.0;
                // both feet are at his chin first: only from there does he push himself off and away
                if (time > 150) x = Body.inside(x, floor - 26, x - side * 190 * s, 16);
                y = floor - (time < 150 ? 10 * time / 150.0 : 10 + 46 * Math.sin(Math.min(1, (time - 150) / 470.0) * Math.PI) - 10 * Math.min(1, (time - 150) / 470.0));
                if (!hit && time > 60 && time < 200) { hit = hurts(x + side * 30, floor, 42, 40, 50, 38); if (hit) { Game.run("x", 120); stop = 50; } }
                if (p >= 1) { lands(); return; }
                if (stop <= 0 && time > BACK_AGAIN && y < floor - 12 && Flow.asked()) { Flips.calm(); falls(); return; }      // he does not have to come down first
                break;
            }
            case STRIKE: {
                if (time < SHOOTS) break;
                if (before < SHOOTS) Game.run("g", 8);
                double p = flown = Math.min(1, (time - SHOOTS) / (double) STRIKES);
                if (target >= 0) { int i = Troopers.find(target); if (i >= 0 && Moves.standing(i)) { toX = Moves.placeX(i) - side * 26; Moves.waits(i, 300); } }
                x = fromX + (toX - fromX) * p * (.35 + .65 * p);                              // slowly off the ground, then the web tears him along
                y = floor - 22 * Math.sin(Math.min(1, p * 1.6) * Math.PI / 2) + 10 * p * p;
                if (p < 1) break;
                if (hurts(x + side * 26, floor, 34, 34, 50, 38)) { Game.run("x", 180); move = OFF; time = 0; stop = STOPS; vy = -270; hit = true; break; }   // off him again, over backwards
                lands();
                return;
            }
            case AIR: {
                if (time < SHOOTS) break;
                if (before < SHOOTS) Game.run("g", 8);
                toX = Moves.placeX(0) - side * 24;                                          // the web holds him: he pulls himself after it wherever the other one flies
                toY = Moves.placeY(0) - 4;
                double p = flown = Math.min(1, (time - SHOOTS) / (170 + Math.hypot(toX - fromX, toY - fromY) * 1.5));
                if (lost) { toX = x; toY = y; p = 1; }
                x = fromX + (toX - fromX) * p * (.35 + .65 * p);
                y = fromY + (toY - fromY) * p * (.35 + .65 * p);
                if (p < 1) break;
                if (lost) { falls(); return; }                                               // he was faster
                Air.mark((int) x + side * 20, (int) y - 26);
                Game.run("g", 9);
                Game.run("x", 180);
                Game.run("p", 45);
                move = OFF;
                time = 0;
                stop = STOPS;
                vy = -290;
                break;
            }
            case OFF: {
                if (stop <= 0 && Moves.sticks()) { shoots = 260; break; }        // the one he has just kicked off has nothing left: webbed to what is nearest
                x = Body.inside(x, y - 26, x - side * 120 * s, 16);
                double to = y + vy * s;
                if (vy < 0 && Moves.solid((int) x, (int) to - 54)) { vy = 0; to = y; }
                int ground = vy > 0 ? Bodies.floor((int) x, (int) y - 8) : -1;
                if (ground > 0 && to >= ground) { floor = ground; lands(); return; }
                y = to;
                vy += 900 * s;
                if (time > 640 || time > 110 && stop <= 0 && Flow.asked()) { Flips.calm(); falls(); return; }                // the next blow, web or turn comes right out of it
                break;
            }
            case MOST: { storm(ms, before); if (move == NONE) return; break; }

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

    // ---- Maximum Spider, the Symbiote storm: a row of blows from one to the next ----------------------------------------

    /** His blows, in the game's own pictures: two for the wind-up, the blow, and how far his fist or foot is in front of him then. */
    private static final int[][] BLOWS = {{201, 202, 196, 40}, {203, 203, 205, 56}, {186, 187, 188, 48}, {174, 174, 176, 40}, {203, 206, 198, 36}, {130, 124, 126, 30}};
    private static final int RIGHT = 0, HOOK = 1, SPIN = 2, STRAIGHT = 3, UP = 4, BOTH = 5, BEATS = 6, NOBODY = -2, LEADER = -1;
    private static final int[] SECOND = {SPIN, HOOK, UP};                                   // the second blow on the same one
    private static final int WEBS = 90, HOLDS = 135, RISES = 300, HANGS_THERE = 390, FALLS = 500, STANDS_UP = 300, AWAY = 200;
    /** Once over forwards, rolled up: a tenth of the way round from picture to picture. */
    static final int[] FORWARD = {129, 50, 130, 45, 131, 34, 132, 34, 133, 34, 134, 34, 135, 34, 136, 34, 137, 40, 120, 60};
    private static final List<Integer> crowd = new ArrayList<>();                          // by their clocks, the one before him first
    private static int beat, who, blow, since, goes, comes;                          // goes: how long he is on his way; comes: when the blow lands
    private static double spot;
    private static boolean zips, goesOver, landed;

    private static int at(int clock) throws ReflectiveOperationException { return clock == LEADER ? (Moves.boss() && Moves.alive(0) ? 0 : -1) : clock == NOBODY ? -1 : Troopers.find(clock); }

    /** Can he be hit now? One who still reels from the last blow can. */
    private static boolean there(int i) throws ReflectiveOperationException {
        if (i < 0 || !Moves.alive(i) || Game.num("ak", 0) == 4 && i == 3) return false;
        if (i == 0 && Moves.boss()) return !Game.ask("k", true);
        return (Moves.standing(i) || Moves.doing(i) == 22) && !Moves.thrown(i);
    }

    private static void gather(int way) throws ReflectiveOperationException {
        crowd.clear();
        List<int[]> all = new ArrayList<>();
        for (int i = 0; i < Moves.people(); i++) {
            int dx = (int) (Moves.placeX(i) - x), far = Math.abs(dx);
            if (far > AWAY || Math.abs(Moves.placeY(i) - floor) > 20 || !there(i) || !Moves.line((int) x, floor, Moves.placeX(i), Moves.placeY(i))) continue;
            all.add(new int[] {i == 0 && Moves.boss() ? LEADER : Moves.clockOf(i), dx * way > -8 ? far : far + AWAY});
        }
        all.sort((a, b) -> a[1] - b[1]);
        for (int[] a : all) if (crowd.size() < 3) crowd.add(a[0]);
    }

    /** The next blow: two for each of them, then on to the next one; with only one there he goes over his head and on from behind. */
    private static void next() throws ReflectiveOperationException {
        for (int c = crowd.size() - 1; c >= 0; c--) if (!there(at(crowd.get(c)))) crowd.remove(c);
        since = time;
        landed = false;
        fromX = x;
        beat++;
        if (beat >= BEATS || crowd.isEmpty()) {                                              // up, and down on all who are left
            beat = BEATS;
            double sum = 0;
            for (int c : crowd) sum += Moves.placeX(at(c));
            spot = crowd.isEmpty() ? x : Body.inside(x, y - 26, x + Math.max(-90, Math.min(90, sum / crowd.size() - x)), 16);
            middle = (int) spot;
            return;
        }
        int was = who;
        who = beat % 2 == 1 && crowd.contains(was) ? was : crowd.get(beat / 2 % crowd.size());
        double ex = Moves.placeX(at(who)), far = Math.abs(ex - x);
        int way = Math.abs(ex - x) < 1 ? side : ex > x ? 1 : -1;
        zips = far > 100;
        goesOver = false;
        blow = zips ? BOTH : beat == 0 ? RIGHT : beat % 2 == 1 ? SECOND[beat / 2] : STRAIGHT;
        if (!zips && beat % 2 == 0 && beat > 0 && who == was) {
            double past = ex + way * BLOWS[STRAIGHT][3];
            goesOver = Math.abs(Body.inside(x, y - 26, past, 16) - past) < 1 && Moves.ground((int) past, floor);
            if (goesOver) way = -way;
        }
        side = way;
        spot = Body.inside(x, y - 26, ex - side * BLOWS[blow][3], 16);
        if (!Moves.ground((int) spot, floor)) { crowd.remove((Integer) who); beat--; who = NOBODY; next(); return; }
        goes = zips ? (int) (110 + far * .8) : goesOver ? 330 : (int) Math.max(70, Math.min(150, 50 + Math.abs(spot - x) * 1.4));
        comes = zips ? WEBS + goes : goesOver ? goes + 60 : goes + 40;
        if (zips) Game.run("g", 7); else if (goesOver) Game.run("g", 8);
        Fury.face(side);
    }

    /** That blow on that one; whoever stands right behind him gets half of it. */
    private static void lands(int one, int hard, boolean last, int reach) throws ReflectiveOperationException {
        boolean any = false;
        for (int i = 0; i < Moves.people(); i++) {
            int ex = Moves.placeX(i), off = (int) (last ? Math.abs(ex - x) : side * (ex - x)), way = last ? (ex >= x ? 1 : -1) : side;
            if (!there(i) || off < -10 || off > reach || Math.abs(Moves.placeY(i) - floor) > 24) continue;
            boolean boss = i == 0 && Moves.boss(), his = last || i == one;
            any = true;
            Air.mark(ex - way * 8, (int) (blow == SPIN || blow == BOTH ? y - 26 : y - 38));
            Blood.splash(ex, Moves.placeY(i) - 34, way, last ? 7 : 3, Moves.placeY(i));
            if (boss) { if (last) Game.run("p", 45); continue; }
            int much = his ? hard : hard / 2;
            Moves.beat(i, way, Moves.strong(i) ? much / 2 : much, last && !Moves.strong(i));
        }
        if (any) Game.run("g", 9);
        if (any && !last) { Game.run("x", 70); stop = 45; }
    }

    private static void storm(int ms, int before) throws ReflectiveOperationException {
        for (int c : crowd) { int i = at(c); if (i >= 0 && c != LEADER && Moves.alive(i)) Moves.waits(i, 300); }      // they look on, but nobody shoots in the middle of it
        int t = time - since;
        if (beat < BEATS) {
            int i = at(who);
            if (!landed && t < comes && i >= 0 && Moves.alive(i)) spot = Body.inside(x, floor - 26, Moves.placeX(i) - side * BLOWS[blow][3], 16);
            double p = Math.max(0, Math.min(1, (t - (zips ? WEBS : 0)) / (double) goes));
            if (!landed) {
                x = fromX + (spot - fromX) * (zips ? p * (.35 + .65 * p) : soft(p));
                double high = 54;
                while (goesOver && high > 20 && Moves.solid((int) x, (int) (floor - high - 40))) high -= 8;
                y = floor - (zips ? 14 * Math.sin(Math.min(1, p * 1.6) * Math.PI / 2) : goesOver ? high * Math.sin(p * Math.PI) : 0);
                if (zips && before - since < WEBS && t >= WEBS) Game.run("g", 8);
                if (t >= comes) { landed = true; lands(i, crowd.size() > 1 ? 15 : 10, false, BLOWS[blow][3] + 26); }
                return;
            }
            y += (floor - y) * Math.min(1, ms / 60.0);
            if (t > comes + HOLDS) { y = floor; next(); }
            return;
        }
        double top = 92;
        while (top > 30 && Moves.solid((int) spot, (int) (floor - top - 54))) top -= 8;
        if (t < HANGS_THERE) { double p = Math.min(1, t / (double) RISES); x = fromX + (spot - fromX) * soft(p); y = floor - top * Math.sin(p * Math.PI / 2); if (before - since < RISES && t >= RISES) Game.run("g", black ? 8 : 7); return; }
        if (t < FALLS) { double p = (t - HANGS_THERE) / (double) (FALLS - HANGS_THERE); y = floor - top * (1 - p * p); return; }
        y = floor;
        if (!hit) {
            hit = true;
            blow = RIGHT;
            Game.run("x", 320);
            Game.run("g", 9);
            Moves.dust((int) x, floor);
            lands(-1, black ? 70 : 50, true, WIDE);
            if (black) Fair.cost(60); else ties();
        }
        if (t > FALLS + STANDS_UP) done();
    }

    /** The red suit: whoever has had enough lies there in a web. */
    private static void ties() throws ReflectiveOperationException {
        for (int i = Moves.boss() ? 1 : 0; i < Moves.people(); i++)
            if (Moves.alive(i) && !Moves.strong(i) && Fair.nearlyBeaten(i) && Moves.mood(i) != 9 && Math.abs(Moves.placeX(i) - x) < 64 && Math.abs(Moves.placeY(i) - floor) < 24) Moves.pin(i, 1, 0);
    }

    /** The storm on the screen. */
    private static void drawStorm(Graphics g, int left, int top, int px, int feet) {
        int t = time - since;
        if (beat >= BEATS) {
            if (t < RISES) Sprite.at(g, Sprite.HIM, Sprite.of(Flips.BACK, t * 1.35), px, feet - 26, side, 0);
            else if (t < FALLS) {
                double down = soft((t - RISES) / 120.0);
                if (!black) for (int n = -1; n <= 1; n += 2) Webs.shot(g, px + n * 9, feet - 22, px + n * 26, floor - top, (t - RISES) / 80.0);   // two webs into the ground, and down along them
                Sprite.at(g, Sprite.HIM, down < .4 ? 128 : 130, px, feet - 26, side, side * down * 1.75);
            } else { int up = t - FALLS; Sprite.stands(g, Sprite.HIM, up < 170 ? 242 : up < 235 ? 29 : 5, px, feet, side); }
            return;
        }
        int[] b = BLOWS[blow];
        if (landed) {
            int in = t - comes;
            if (blow == BOTH) Sprite.at(g, Sprite.HIM, in < 80 ? 126 : 121, px, feet - 26, side, 0);
            else Sprite.stands(g, Sprite.HIM, in < HOLDS - 35 ? b[2] : b[0], px, feet, side);
            return;
        }
        if (zips) {
            double tx = left, ty = floor - top - 34;
            try { int i = at(who); tx = (i >= 0 ? Moves.placeX(i) : spot + side * b[3]) - left; } catch (ReflectiveOperationException e) { return; }
            if (t < WEBS) { Sprite.stands(g, Sprite.HIM, t < 30 ? 106 : 107, px, feet, side); Webs.shot(g, px + side * 25, feet - (t < 30 ? 29 : 34), (int) tx, (int) ty, t / (double) WEBS); return; }
            double p = (t - WEBS) / (double) goes;
            if (p < .85) Webs.string(g, (int) (px + side * 20), feet - 32, (int) tx, (int) ty);
            Sprite.at(g, Sprite.HIM, p < .75 ? 130 : 124, px, feet - 26, side, p < .75 ? side * .34 : 0);
            return;
        }
        if (goesOver && t < goes) { Sprite.at(g, Sprite.HIM, Sprite.of(FORWARD, t * (double) Sprite.lasts(FORWARD) / goes), px, feet - 26, -side, 0); return; }
        Sprite.stands(g, Sprite.HIM, (goesOver ? t - goes : t) < (goesOver ? 60 : comes) / 2 ? b[0] : b[1], px, feet, side);
    }

    // ---- what is seen ------------------------------------------------------------------------------------------

    private static int stop;
    private static double flown;

    /** Behind the web that pulls him: first he pushes himself off, then he lies in the air, and at the end both legs come forward. */
    private static void flight(Graphics g, int px, int feet, double far, double high, double lean) {
        boolean legs = flown > .72;
        int picture = legs ? Sprite.of(LEGS, (flown - .72) * 400) : Sprite.of(FLIGHT, time - SHOOTS);
        double turn = side * (legs ? lean * .7 : picture == 130 ? lean + .34 : lean * .5), dx = Math.cos(lean) * side, dy = Math.sin(lean);
        for (int n = 1; n > 0; n--) { double back = n * 15 * Math.min(1, flown * 2.5); if (back > 4) Sprite.ghost(g, Sprite.HIM, picture, px - dx * back, feet - 26 - dy * back, side, turn); }
        double hx = (legs ? 4 : 24) * dx + (legs ? -10 * dy : 0), hy = (legs ? -30 : -28) + (legs ? 0 : 24 * dy);
        if (flown < .9) for (int i = 0; i < 2; i++) Webs.string(g, (int) (px + hx), (int) (feet + hy) + i * 4, (int) far, (int) high - 4 + i * 9);
        Sprite.at(g, Sprite.HIM, picture, px, feet - 26, side, turn);
    }

    /** Low on the ground, one hand after the other: two webs. */
    private static void throwsTwo(Graphics g, int px, int feet, double far, double high) {
        Sprite.stands(g, Sprite.HIM, time < 45 ? 105 : time < 90 ? 106 : 107, px, feet, side);
        if (time < 45) return;                                                              // his hands are still up
        Webs.shot(g, px + side * 25, feet - (time < 90 ? 29 : 34), (int) far, (int) high - 4, (time - 45) / 70.0);
        if (time > 65) Webs.shot(g, px + side * 23, feet - (time < 90 ? 27 : 31), (int) far, (int) high + 5, (time - 65) / 62.0);
    }

    /** A streak behind a fist: the last piece of the way it came, thick at the fist and thin at its end. Drawn in small squares, like the rest. */
    private static void tail(Graphics g, double[][] path, double longest) {
        double all = 0;
        for (int n = 1; n < path.length; n++) all += Math.hypot(path[n][0] - path[n - 1][0], path[n][1] - path[n - 1][1]);
        longest = Math.min(longest, all);
        for (double back = 0; back < longest; back += 2) {
            double at = all - back, sx = path[0][0], sy = path[0][1];
            for (int n = 1; n < path.length; n++) {
                double far = Math.hypot(path[n][0] - path[n - 1][0], path[n][1] - path[n - 1][1]);
                if (at <= far || n == path.length - 1) { double q = far < .01 ? 0 : Math.min(1, at / far); sx = path[n - 1][0] + (path[n][0] - path[n - 1][0]) * q; sy = path[n - 1][1] + (path[n][1] - path[n - 1][1]) * q; break; }
                at -= far;
            }
            int wide = 1 + (int) Math.round(3 * (1 - back / longest));
            g.setColor(black ? Goo.RIM : 0xFF6058);
            g.fillRect((int) sx - wide / 2 - 1, (int) sy, wide + 2, 2);
            if (wide > 1) { g.setColor(black ? Goo.SHINE : 0xFFFFFF); g.fillRect((int) sx - wide / 2, (int) sy, wide, 2); }
        }
    }

    /** The streak of the uppercut: from his hip up to the other one's chin where he stood, and from there up to where the fist is now. */
    private static void swoosh(Graphics g, int left, int top, int px, int feet, int t) {
        int lx = (int) launchX - left, ly = floor - top;
        double[][] path = {{lx - side * 14, ly - 8}, {lx + side * 4, ly - 14}, {lx + side * 15, ly - 28}, {lx + side * 18, ly - 45}, {(lx + px) / 2.0 + side * 17, (ly - 45 + Math.min(ly - 45, feet - 62)) / 2.0}, {px + side * 8, Math.min(ly - 45, feet - 62)}};
        if (t < THRUST) path = new double[][] {path[0], path[1], path[2], {path[2][0] + (path[3][0] - path[2][0]) * t / THRUST, path[2][1] + (path[3][1] - path[2][1]) * t / THRUST}};
        tail(g, path, 46 * (1 - Math.max(0, (t - THRUST - 120) / 80.0)));
    }

    /** Behind the fist that comes down. */
    private static void streaks(Graphics g, int px, int py) {
        tail(g, new double[][] {{px - side * 6, py - 46}, {px - side * 2, py - 24}, {px, py - 6}}, 36);
    }

    /** The near hand of that pose reaches for that point; where the hand then is, from his feet (on the screen). */
    private static int[] aims(double[] v, double toX, double toY) {
        double[] from = Puppet.shoulder(v);
        double dx = side * (toX - x) - from[0], dy = toY - y - from[1], d = Math.max(1, Math.hypot(dx, dy));
        v[Puppet.HAND_X] = from[0] + dx / d * 60;
        v[Puppet.HAND_Y] = from[1] + dy / d * 60;
        double[] hand = Puppet.hand(v);
        return new int[] {side * (int) Math.round(hand[0]), (int) Math.round(hand[1])};
    }

    static void draw(Graphics g, int left, int top) {
        int px = Game.num("bb", 0) - left, feet = Game.num("bc", 0) - top;
        try { if (!Art.gone()) return; } catch (ReflectiveOperationException | RuntimeException e) { return; }      // the game shows him itself: never two of them
        if (shoots > 0) {                                                                   // one hand out at the man, and the web from it to him
            int[] at = Moves.stuckAt();
            if (side * (at[0] - x) < -6) side = -side;
            double[] v = UC_TOP.clone();
            int[] hand = aims(v, at[0], at[1]);
            Webs.shot(g, px + hand[0], feet + hand[1], at[0] - left, at[1] - top, (260 - shoots) / 80.0);
            Puppet.draw(g, v, px, feet, side, 229, 116, true, true);
            return;
        }
        switch (move) {
            case STING: {
                double[] v;
                int t = time - COILS, way = side;
                if (bite >= 0) v = bite < WINDS ? mix(UC_TOP, UC_WIND, soft(bite / (double) WINDS)) : mix(UC_WIND, UC_SLAM, soft((bite - WINDS) / 70.0));
                else if (t < 0) v = mix(STANDS, UC_COIL, soft(time / 90.0));
                else if (t < THRUST) v = mix(UC_COIL, UC_HIT, t / (double) THRUST);
                else v = mix(mix(UC_HIT, UC_RISE, soft((t - THRUST) / 90.0)), UC_TOP, soft((t - THRUST - 330) / 160.0));
                if (bite < 0 && !deadly && t > THRUST + 50 && t < THRUST + 50 + TURNS) {       // once about himself on the way up
                    double c = Math.cos(2 * Math.PI * soft((t - THRUST - 50) / (double) TURNS)), k = Math.abs(c);
                    v = v.clone();
                    for (int n : new int[] {Puppet.HIPS_X, Puppet.BELLY, Puppet.WAIST, Puppet.CHEST, Puppet.HEAD, Puppet.HAND_X, Puppet.HAND2_X, Puppet.FOOT_X, Puppet.FOOT2_X, Puppet.SHOULDERS, Puppet.HIPS}) v[n] *= k;
                    v[Puppet.WIDE] *= .55 + .45 * k;
                    if (c < 0) way = -side;
                }
                if (bite < 0 && t > 0 && t < THRUST + 200) swoosh(g, left, top, px, feet, t);
                if (deadly && bite < 0 && time > COILS - 10 && time < COILS + THRUST + 380) {  // the other hand: a web straight up that tears him off the ground
                    v = v.clone();
                    v[Puppet.HAND_X] = -3; v[Puppet.HAND_Y] = -70; v[Puppet.HAND2_X] = 17; v[Puppet.HAND2_Y] = -52;
                    Webs.shot(g, px - side * 3, feet - 70, (int) (toX - left), (int) (toY - top), (time - COILS + 10) / 80.0);
                }
                if (bite >= WINDS) streaks(g, px + side * 17, feet - 14);
                Puppet.draw(g, v, px, feet, way, 229, 116, true, true);
                break;
            }
            case TAKES: {
                double p = hit ? Math.min(1, swung / (double) ARCS) : 0, in = Math.min(1, time / 110.0);
                double[] v = mix(mix(UC_TOP, SWK_IN, soft(in)), SWK_OUT, soft(p));
                v = v.clone();
                int[] hand = aims(v, holdX, holdY);                                           // the near hand has the web
                double ux = holdX - left - hand[0] - px, uy = holdY - top - hand[1] - feet, far = uy < -4 ? Math.max(1, (hand[1] + feet + 30) / -uy) : 1;   // it runs on past where it holds, up out of the picture, as his swing webs do
                Webs.shot(g, px + hand[0], feet + hand[1], (int) (px + hand[0] + ux * far), (int) (feet + hand[1] + uy * far), Math.min(1, time / 80.0));
                Puppet.draw(g, v, px, feet, side, 229, 116, true, true);
                break;
            }
            case AIR: {
                double far = 0, high = 0;
                try { far = Moves.placeX(0) - left; high = Moves.placeY(0) - 34 - top; } catch (ReflectiveOperationException e) { return; }
                if (time < SHOOTS) { throwsTwo(g, px, feet, far, high); break; }
                flight(g, px, feet, far, high, Math.atan2(toY - fromY, Math.abs(toX - fromX) + 1));
                break;
            }
            case OFF:
                if (stop > 0) Sprite.at(g, Sprite.HIM, 126, px, feet - 26, side, 0);
                else Sprite.at(g, Sprite.HIM, Sprite.of(Flips.BACK, time), px, feet - 26, side, 0);
                break;
            case KICK: {
                int picture = Sprite.of(KICKS, time);
                if (picture == 190 || picture == 189 || picture == 80) Sprite.stands(g, Sprite.HIM, picture, px, feet, side); else Sprite.at(g, Sprite.HIM, picture, px, feet - 26, side, 0);
                break;
            }
            case STRIKE:
                if (time < SHOOTS) throwsTwo(g, px, feet, toX - left + side * 20, floor - top - 30);
                else flight(g, px, feet, toX - left + side * 20, floor - top - 30, 0);
                break;
            case MOST: {
                drawStorm(g, left, top, px, feet);
                break;
            }
            default: break;
        }
    }
}
