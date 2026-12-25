package pc;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.microedition.lcdui.Graphics;

/**
 * What the enemies do about Spider-Man's favourite tricks, and one way out for him:
 *   - the big men lower their heads and run at him like a bull. Nothing stops that: one has to jump over them,
 *   - whoever he sits on does not put up with it: the armed ones strike upwards and shake him off, and it hurts them less,
 *   - with Down and the takedown button he slides between the legs of the one before him and is behind him.
 */
final class Foes {
    private Foes() { }

    private static final int NONE = 0, WARNS = 1, RUNS = 2, RESTS = 3, WAIT = 620, SPEED = 330, SITS = 57;
    private static int bull = -1, act, time, way, from, floor, pause = 3000;
    private static boolean hit;
    private static Object round;
    private static final List<double[]> grit = new CopyOnWriteArrayList<>();

    private static int slid = -1, slideWay, slideFrom, slideTo, slideY, slideWho, rest;
    private static final int SLIDE = 430;
    /** The black suit: on the way through he webs the man's legs, and pulls them from under him. Since when the pull is on (-1 = not). */
    private static int pulls = -1, pullX, pullY;
    private static boolean snare;

    private static int sits = -1, sat;
    private static boolean gave;

    static boolean busy() { return slid >= 0; }
    static boolean warns() { return act == WARNS; }
    static boolean drawing() { return busy() || act != NONE || !grit.isEmpty() || pulls >= 0; }
    static void clear() { slid = -1; pulls = -1; snare = false; act = NONE; bull = -1; sits = -1; grit.clear(); }

    /** Runs in every picture, also during Spider-Man's own moves. */
    static void step(int ms) throws ReflectiveOperationException {
        if (round != Moves.round()) { round = Moves.round(); clear(); pause = 4000; }
        if (pulls >= 0 && (pulls += ms) > 220) pulls = -1;
        for (double[] s : grit) { s[4] += ms; s[3] += ms * .9; s[0] += s[2] * ms / 1000; s[1] += s[3] * ms / 1000; if (s[4] > 420) grit.remove(s); }
        rides(ms);
        if (Moves.boss() || Game.num("ak", 0) < 2) return;
        if (Combos.storms() && act != RUNS && act != RESTS) { if (act == WARNS) act = NONE; pause = Math.max(pause, 900); return; }
        if (act != NONE) { charge(ms); return; }
        if ((pause -= ms) > 0 || Game.num("aY", 1) <= 0) return;
        int px = Game.num("bb", 0), py = Game.num("bc", 0);
        for (int i = 0; i < Moves.count(); i++) {
            if (!Moves.alive(i) || Moves.kind(i) != 2 || Troopers.is(i) || Chiefs.is(i) || !Moves.upright(i) || Moves.mood(i) < 3 && !Alarm.alerted(i)) continue;
            int x = Moves.placeX(i), y = Moves.placeY(i), far = px - x;
            if (Math.abs(far) < 80 || Math.abs(far) > 300 || Math.abs(py - y) > 24 || !Chiefs.way(x, px, y)) continue;
            bull = Moves.clockOf(i);
            act = WARNS;
            time = 0;
            hit = false;
            way = far > 0 ? 1 : -1;
            from = x;
            floor = y;
            Alarm.say(i, "RAAAH!");
            return;
        }
        pause = 400;
    }

    private static void charge(int ms) throws ReflectiveOperationException {
        time += ms;
        int i = Troopers.find(bull);
        if (i < 0 || !Moves.alive(i) || Moves.doing(i) >= 17 && Moves.doing(i) != 22 || Moves.thrown(i)) { act = NONE; pause = 3500; return; }
        if (act == RESTS) {                                                                // out of breath: that is the moment
            Moves.drag(i, Moves.placeX(i), floor);
            Art.still(bull, 109 + time / 170 % 3);
            if (time > 950) { act = NONE; Moves.again(i); pause = 5200 + (from & 1023); }
            return;
        }
        if (Moves.doing(i) != 0) Game.run("e", i, 0);                                      // no blow stops him
        Moves.look(i, way);
        int x = Moves.placeX(i);
        if (act == WARNS) {                                                                // his foot scrapes the ground
            Moves.drag(i, from - way * Math.min(10, time / 40), floor);
            Art.still(bull, time / 150 % 2 == 0 ? 100 : 99);
            if (time % 150 < ms) stone(from - way * 18, -way * 80);
            if (time < WAIT) return;
            act = RUNS;
            time = 0;
            Game.run("g", 7);
            return;
        }
        int ahead = x + way * (int) Math.round(SPEED * Math.min(1, .5 + time / 350.0) * ms / 1000), px = Game.num("bb", 0), py = Game.num("bc", 0);
        Art.still(bull, 20 + time / 42 % 10);
        if (time % 70 < ms) stone(x - way * 12, -way * 70);
        if (!hit && Math.abs(px - ahead) < 25 && py > floor - 44 && py < floor + 30 && slid < 0 && !Moves.safe()) {
            hit = true;
            Air.mark(px, py - 34);
            Game.run("g", 9);
            Game.run("x", 260);
            Moves.knock(130, x);
        }
        if (!Moves.open(ahead, ahead + way * 14, floor)) {                                 // into the wall: he sees stars
            Moves.dust(x + way * 12, floor);
            Game.run("x", 300);
            Game.run("g", 9);
            Game.run("g", i, 25);
            if (Moves.alive(i)) { Game.run("e", i, 18); Game.run("j", i, 8); }
            act = NONE;
            pause = 6000;
            return;
        }
        if (!Moves.ground(ahead + way * 12, floor) || time > 1500 || hit && time > 300 || way * (x - px) > 130) { act = RESTS; time = 0; return; }
        Moves.drag(i, ahead, floor);
    }

    private static void stone(double x, double fast) { if (grit.size() < 40) grit.add(new double[] {x, floor - 3, fast, -90 - Math.abs(x * 7 % 80), 0, 2 + Math.abs(x % 3)}); }

    // ---- on someone's shoulders ----------------------------------------------------------------------------

    private static final int SPARED = 28, PUTS_UP = 560;

    private static void rides(int ms) throws ReflectiveOperationException {
        int now = Game.num("aX", 0), i = Game.num("br", -1);
        if (now != SITS || i < 0 || i >= Moves.count()) { sits = -1; return; }
        if (sits != Moves.clockOf(i)) { sits = Moves.clockOf(i); sat = 0; gave = false; }
        sat += ms;
        if (!gave) {                                                                       // the kick from up there takes 60: less of it is left
            gave = true;
            Moves.health()[i] += (short) Math.max(0, Math.min(SPARED, Moves.full(i) + SPARED - Moves.health()[i]));
        }
        boolean armed = !Disarm.bare(sits) && (Moves.kind(i) == 2 || Math.floorMod(sits * 7 + 3, 3) != 0);
        if (!armed) return;
        if (sat >= 180 && sat - ms < 180) Alarm.say(i, "GET OFF!");
        if (sat < (Moves.kind(i) == 2 ? PUTS_UP : PUTS_UP + 350)) return;
        int x = Moves.placeX(i), y = Moves.placeY(i);
        sits = -1;
        Air.mark(x, y - 60);
        Game.run("g", 9);
        Game.run("e", i, 0);
        Moves.again(i);
        Moves.reel(70);
    }

    // ---- between his legs ------------------------------------------------------------------------------------

    /** Is someone right beside him, with the floor free behind? Then this is the way out. */
    static void slides(int ms, boolean free) throws ReflectiveOperationException {
        rest = Math.max(0, rest - ms);
        if (slid >= 0) { glide(ms); return; }
        int now = Game.num("aX", 0);
        if (!free || rest > 0 || !Input.ownWeb() || Moves.boss() || Game.num("ak", 0) < 2 || !Venom.stands() && now != 7 && now != 40) return;
        int px = Game.num("bb", 0), py = Game.num("bc", 0), best = -1, right = 0, left = 0, want = Moves.way();
        boolean danger = false;
        for (int i = 0; i < Moves.count(); i++) {
            int dx = Moves.placeX(i) - px;
            if (!Moves.alive(i) || !Moves.standing(i) || Moves.doing(i) == 19 || Math.abs(Moves.placeY(i) - py) > 8 || Math.abs(dx) > 66) continue;
            if (dx > 0) right++; else left++;
            danger |= Moves.doing(i) >= 3 && Moves.doing(i) <= 10;
            if (want != 0 && want * dx < 0 || act != NONE && Moves.clockOf(i) == bull || best >= 0 && Math.abs(dx) > Moves.far(best)) continue;
            best = i;
        }
        if (best < 0) return;
        int ex = Moves.placeX(best), w = ex >= px ? 1 : -1, to = ex + w * 62;
        while (w * (to - ex) > 34 && (!Moves.open(px, to, py) || !Moves.ground(to, py))) to -= w * 6;
        if (w * (to - ex) <= 34) return;
        if (Skills.has(Skills.SLIDE) && (danger || right > 0 && left > 0)) Prompts.offer("Slide through", Prompts.DOWN, Prompts.DODGE);
        if (!Skills.has(Skills.SLIDE) || !Buttons.dodge || !Moves.downHeld()) return;
        Buttons.used();
        slid = 0;
        slideWay = w;
        slideFrom = px;
        slideTo = to;
        slideY = py;
        slideWho = Moves.clockOf(best);
        snare = Moves.black() && !Moves.strong(best) && !Moves.boss() && Skills.has(Skills.SNARE);
        pulls = -1;
        Fury.face(w);
        Body.hold();
        Game.run("g", 7);
    }

    private static void glide(int ms) throws ReflectiveOperationException {
        slid += ms;
        if (Game.num("aX", 0) != Venom.HELD) { slid = -1; return; }
        Body.hold();
        double p = Math.min(1, slid / (double) SLIDE), soft = 1 - (1 - p) * (1 - p);
        int x = (int) Math.round(slideFrom + (slideTo - slideFrom) * soft);
        Moves.place(x, slideY);
        if (act == NONE) floor = slideY;
        if (slid % 50 < ms) stone(x + slideWay * 14, slideWay * 40);
        int i = Troopers.find(slideWho);
        if (i >= 0 && Moves.alive(i) && Moves.standing(i)) {                              // he looks for him where he was
            Moves.look(i, -slideWay);
            if (Moves.doing(i) > 0 && Moves.doing(i) <= 16) Game.run("e", i, 0);
            Moves.waits(i, 900);
        }
        if (snare && i >= 0 && Moves.alive(i)) { pullX = Moves.placeX(i); pullY = Moves.placeY(i); }
        if (slid < SLIDE) return;
        if (snare && i >= 0 && Moves.alive(i) && Moves.standing(i)) {                       // his legs go after the web, and he lies there
            Moves.beat(i, slideWay, 30, true);
            Moves.dust(pullX, pullY);
            Game.run("g", 9);
            pulls = 0;
        }
        snare = false;
        slid = -1;
        rest = 900;
        Game.run("l", 0);
        Fury.face(-slideWay);
    }

    /** Drawn before the people, so that he passes behind the legs. */
    static void under(Graphics g, int left, int top) {
        if (slid < 0) return;
        double p = slid / (double) SLIDE, up = Math.max(0, p - .72) / .28, low = Math.min(Math.min(1, p / .16), 1 - up);
        double[] v = {0, -2 * low, -24 + 17 * low, -62 * low, -56 * low, -48 * low, -14 * low,   12 + 2 * low, -26 + 6 * low, -12 - 16 * low, -26 + 23 * low,
                12 + 18 * low, -1, -10 + 30 * low, -1 - 3 * low,   -.8, 1, .6, 1,   4, 2.6, .92};
        Puppet.draw(g, v, Game.num("bb", 0) - left, slideY - top, slideWay, 229, 116, true, true);
    }

    static void draw(Graphics g, int left, int top) {
        boolean pulled = pulls >= 0 && pulls < 220;
        if (snare && slid > SLIDE / 2 || pulled) {                                          // the web from his hand to the ankles
            int hx = Game.num("bb", 0) - left - slideWay * 8, hy = slideY - top - 14;
            Webs.string(g, hx, hy, pullX - left, pullY - top - 4);
            Webs.string(g, hx, hy + 3, pullX - left, pullY - top - 1);
        }
        for (double[] s : grit) {
            int size = s[4] < 200 && s[5] > 3 ? 2 : 1;
            g.setColor(s[4] < 160 ? 0xD8C0A8 : 0x8E7688);
            g.fillRect((int) s[0] - left, (int) s[1] - top, size, size);
        }
        if (act != WARNS || time / 90 % 2 != 0) return;
        try {                                                                              // steam from his nose
            int i = Troopers.find(bull);
            if (i < 0) return;
            int x = Moves.placeX(i) - left + way * 18, y = floor - top - 44;
            g.setColor(0xF4F0FF);
            for (int n = 0; n < 4; n++) g.fillRect(x + way * n * 4, y + n - n % 2 * 3, 4 - n / 2, 3);
        } catch (ReflectiveOperationException e) { act = NONE; }
    }
}
