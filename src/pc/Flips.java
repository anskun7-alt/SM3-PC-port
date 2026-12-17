package pc;

import java.util.ArrayList;
import java.util.List;
import javax.microedition.lcdui.Graphics;

/**
 * The way he moves through the air, as in the films, with the game's own pictures of him. When he lets go of a swing the
 * red suit rolls forward, turns over backwards or dives with his arms out; the black one rolls twice and comes out of it
 * like an animal. From the swing he also strikes. Punch: red kicks with both feet and flips off his man again; black falls
 * on him with all his weight. Web: red webs one from up there, black tears him off his feet.
 *
 * The takedown button in the air or on a swing is the dodge: he spins sideways around himself, nothing touches him while he
 * does, and the swing goes on as if nothing had happened.
 *
 * When his web is cut he tumbles. Who does not shoot a new one before the ground comes lands on his back.
 */
final class Flips {
    private Flips() { }

    private static final int NONE = 0, FLIES = 1, OFF = 2, REACH = 210, DEEP = 170, SPINS = 430, RESTS = 620;

    // the game's own pictures, one after the other: picture, how long
    static final int[] BACK = {67, 45, 68, 45, 69, 50, 71, 50, 72, 50, 73, 50, 74, 50, 75, 55, 120, 120},           // over backwards, out of a handspring
            ROLL = {129, 55, 130, 60, 131, 42, 132, 42, 133, 42, 134, 42, 135, 42, 136, 45, 137, 50, 120, 140},     // forward, rolled up
            SWAN = {128, 130, 130, 120, 131, 42, 132, 42, 134, 42, 135, 42, 136, 45, 123, 120},                     // arms out, head first, and round at the last moment
            TWICE = {130, 50, 131, 28, 132, 28, 133, 28, 134, 28, 135, 28, 136, 28, 138, 28, 140, 28, 131, 28, 132, 28, 133, 28, 134, 28, 135, 30, 136, 34, 145, 170},
            CLAWS = {104, 90, 130, 80, 140, 34, 131, 34, 132, 34, 133, 34, 134, 34, 135, 34, 136, 36, 146, 180},
            TUMBLES = {213, 90, 212, 90};
    private static final int[][] RED = {ROLL, BACK, SWAN}, BLACK = {TWICE, CLAWS, BACK};

    private static int shown = -1, next, last, side = 1;
    private static int[] row;
    private static int move = NONE, time, target, webTime = -1, webTo, spins = -1, rest, fell = -1, fallY;
    private static double x, y, vx, vy;
    private static boolean hard;
    private static final List<int[]> passed = new ArrayList<>();

    static boolean busy() { return move != NONE; }
    static boolean drawing() { return move != NONE || shown >= 0 || webTime >= 0 || spins >= 0 || fell >= 0; }
    /** He spins out of the way: nothing hits him. */
    static boolean dodges() { return spins >= 0; }
    static void clear() { move = NONE; shown = webTime = spins = fell = -1; }

    private static boolean swings(int now) { return now == 15 || now == 17; }
    private static boolean air(int now) { return now == 8 || now == 10 || now == 11 || now == 16 || now == 19; }

    /** His web was cut: he falls, and has to help himself. */
    static void cut() throws ReflectiveOperationException {
        Moves.noWeb();
        shown = spins = -1;
        fell = 0;
        fallY = Game.num("bc", 0);
        side = Game.flag("U", false) ? 1 : -1;
        Game.run("l", 19);
        Game.setNum("bk", 19);
    }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        int now = Game.num("aX", 0), before = last;
        last = now;
        rest = Math.max(0, rest - ms);
        if (webTime >= 0 && (webTime += ms) > 260) webTime = -1;
        if (move != NONE) { fly(ms); return; }
        if (fell >= 0) { tumbles(ms, now); return; }
        if (free && now == 16 && swings(before) && spins < 0 && Art.ready() && Game.num("ak", 0) > 1) {
            int[][] all = Moves.black() ? BLACK : RED;
            row = all[next++ % all.length];
            shown = 0;
            side = Game.flag("U", false) ? 1 : -1;
        }
        if (shown >= 0) {
            shown += ms;
            if (!free || now != 16 && now != 19 || shown > Sprite.lasts(row)) {
                shown = -1;
            } else Art.blank(true);
        }
        if (dodge(ms, free, now)) return;
        if (!free || !swings(now) || !Input.ownWeb() || Game.num("ak", 0) < 2 || Moves.boss()) return;
        int i = one();
        if (i < 0) return;
        boolean black = Moves.black();
        Prompts.offer(black ? "Swing smash" : "Swing kick", Prompts.ACTION);
        Prompts.offer(black ? "Tear him down" : "Web him", Moves.webButton());
        if (Buttons.web && webTime < 0) {
            Buttons.used();
            webTime = 0;
            webTo = Moves.clockOf(i);
            Game.run("g", 7);
            if (black && !Moves.strong(i)) { Moves.look(i, Game.num("bb", 0) >= Moves.placeX(i) ? 1 : -1); Game.run("e", i, 38); Game.run("g", i, 35); }
            else Game.run("e", i, 17);
            return;
        }
        if (!Buttons.hands()) return;
        Buttons.handsUsed();
        target = Moves.clockOf(i);
        x = Game.num("bb", 0);
        y = Game.num("bc", 0);
        side = Moves.placeX(i) >= x ? 1 : -1;
        time = 0;
        move = FLIES;
        hard = black;
        Game.setFlag("X", false);
        Fury.face(side);
        Body.hold();
        Game.run("g", 8);
    }
    // ---- the dodge ---------------------------------------------------------------------------------------------

    /** Is something on its way to him? */
    private static boolean danger() {
        return Sense.danger() || Bosses.warns() || Chiefs.warns() || Foes.warns();
    }

    private static boolean dodge(int ms, boolean free, int now) throws ReflectiveOperationException {
        if (spins >= 0) {
            spins += ms;
            boolean on = swings(now) || air(now);
            through(on && spins < SPINS);
            if (on && spins < SPINS) { Art.blank(true); return true; }
            spins = -1;
            rest = RESTS;
            return false;
        }
        if (!free || rest > 0 || !Input.ownWeb() || !Art.ready() || Game.num("ak", 0) < 2 || !(swings(now) || air(now)) || Game.flag("R", false) || Moves.downHeld()) return false;
        if (danger()) Prompts.offer("Spin aside", Prompts.FINISH);
        if (!Buttons.finisher) return false;
        Buttons.used();
        spins = 0;
        shown = -1;
        side = Game.flag("U", false) ? 1 : -1;
        passed.clear();
        Game.run("g", 8);
        Art.blank(true);
        return true;
    }

    private static final int PAST = 98;

    /** What flies at him flies past him: until it is by, the game does not know what it is. */
    private static void through(boolean on) throws ReflectiveOperationException {
        short[] px = Moves.flyingX(), py = Moves.flyingY();
        short[][] speed = Moves.flyingSpeed();
        byte[] kind = Moves.flyingKind();
        if (px == null || py == null || kind == null || speed == null) return;
        int mx = Game.num("bb", 0), my = Game.num("bc", 0) - 26, count = Math.min(Moves.flyingCount(), px.length);
        for (int i = 0; i < count; i++) {
            boolean near = Math.abs(px[i] - mx) < 56 && Math.abs(py[i] - my) < 60;
            if (kind[i] != PAST && kind[i] != 99 && kind[i] != 4 && near && on) { passed.add(new int[] {speed[0][i], speed[1][i], kind[i]}); kind[i] = PAST; }
            else if (kind[i] == PAST && (!near || !on)) {
                byte was = 5;
                for (int[] p : passed) if (p[0] == speed[0][i] && p[1] == speed[1][i]) was = (byte) p[2];
                kind[i] = was;
            }
        }
    }

    // ---- the fall ----------------------------------------------------------------------------------------------

    private static void tumbles(int ms, int now) throws ReflectiveOperationException {
        int before = fell;
        fell += ms;
        int x = Game.num("bb", 0), y = Game.num("bc", 0), ground = Moves.floorBelow(x, y - 12), deep = y - fallY;
        if (swings(now) || now == 22 || now == 20 || Game.flag("R", false) || now >= 43 && now <= 49) { fell = -1; return; }      // he has caught himself, or something has caught him
        if (air(now) && (ground < 0 || ground - y > 10)) {
            Art.blank(true);
            if (ground < 0 || ground - y > 34) Prompts.offer("Catch yourself", Prompts.UP);
            if (before < 1 && fell > 0) Game.run("g", 10);
            return;
        }
        fell = -1;
        if (deep < 46 && before < 260) { if (air(now)) Game.run("l", 19); return; }            // he was hardly off the ground
        if (ground > 0) { Moves.place(x, ground); Moves.dust(x, ground); }
        Game.run("x", 380);
        Moves.knock(Math.min(130, 45 + deep / 3), x + side * 10);
    }

    /** The nearest one he can reach from the swing. */
    private static int one() throws ReflectiveOperationException {
        int px = Game.num("bb", 0), py = Game.num("bc", 0), best = -1, least = REACH;
        for (int i = 0; i < Moves.count(); i++) {
            int far = Math.abs(Moves.placeX(i) - px), low = Moves.placeY(i) - py;
            if (far >= least || low < -30 || low > DEEP || !Moves.canWeb(i) || !Moves.line(px, py, Moves.placeX(i), Moves.placeY(i))) continue;
            least = far;
            best = i;
        }
        return best;
    }

    private static void fly(int ms) throws ReflectiveOperationException {
        time += ms;
        if (Game.num("aX", 0) != Venom.HELD && Game.num("aX", 0) != 19) { move = NONE; return; }
        Body.hold();
        double s = ms / 1000.0;
        int i = Troopers.find(target);
        if (move == FLIES) {
            if (i < 0 || !Moves.alive(i) || time > 700) { falls(); return; }
            double tx = Moves.placeX(i) - side * (hard ? 6 : 30), ty = Moves.placeY(i) - (hard ? 22 : 14), dx = tx - x, dy = ty - y, d = Math.hypot(dx, dy), go = (hard ? 560 : 480) * s;
            vx = dx;
            vy = dy;
            if (d > go) { x += dx / d * go; y += dy / d * go; Moves.place((int) x, (int) y); return; }
            x = tx;
            y = ty;
            Game.run("g", 9);
            Game.run("x", hard ? 260 : 120);
            boolean strong = Moves.strong(i);
            int way = side, ex = Moves.placeX(i), floor = Moves.placeY(i);
            Moves.look(i, -way);
            Game.run("e", i, strong ? 22 : 38);
            Game.run("g", i, strong ? 40 : hard ? 80 : 65);
            Blood.splash(ex, floor - 30, way, 8, floor);
            if (hard) {                                                                   // into the ground with him, and who stands beside them falls too
                for (int n = 0; n < Moves.count(); n++) {
                    if (Moves.clockOf(n) == target || !Moves.canWeb(n) || Math.abs(Moves.placeX(n) - ex) > 46 || Math.abs(Moves.placeY(n) - floor) > 12) continue;
                    Game.run("e", n, Moves.strong(n) ? 22 : 38);
                    Game.run("g", n, 30);
                }
                Moves.dust(ex, floor);
                Moves.place((int) x, floor);
                move = NONE;
                Game.run("l", 6);
                Game.setNum("bk", 0);
                return;
            }
            move = OFF;
            time = 0;
            vx = -side * 130;
            vy = -300;
            return;
        }
        vy += 900 * s;                                                                     // he flips back off him
        x = Body.inside(x, y - 26, x + vx * s, 16);
        double to = y + vy * s;
        if (vy < 0 && Moves.solid((int) x, (int) to - 54)) { vy = 0; to = y; }
        int floor = vy > 0 ? Bodies.floor((int) x, (int) y - 8) : -1;
        if (floor > 0 && to >= floor) { Moves.place((int) x, floor); move = NONE; Game.run("l", 6); Game.setNum("bk", 0); return; }
        y = to;
        Moves.place((int) x, (int) y);
        if (time > 620) falls();
    }

    private static void falls() throws ReflectiveOperationException {
        move = NONE;
        Game.run("l", 19);
        Game.setNum("bk", 19);
    }

    static void draw(Graphics g, int left, int top) {
        int px = Game.num("bb", 0) - left, feet = Game.num("bc", 0) - top;
        try {
            if (webTime >= 0) {
                int i = Troopers.find(webTo);
                if (i >= 0) { Webs.shot(g, px + side * 8, feet - 40, Moves.placeX(i) - left, Moves.placeY(i) - 30 - top, webTime / 100.0); if (webTime > 100) Webs.wraps(g, Moves.placeX(i) - left, Moves.placeY(i) - top, (webTime - 100) / 160.0, false, 0); }
            }
            if (!Art.gone()) return;                                                        // the game shows him itself: never two of them
        } catch (ReflectiveOperationException | RuntimeException e) { webTime = -1; return; }
        if (move == FLIES) {
            double lean = Math.atan2(vy, Math.abs(vx) + 1) * side, turn = hard ? lean : lean * .5;
            for (int n = 2; n > 0; n--) { double d = Math.max(1, Math.hypot(vx, vy)); Sprite.ghost(g, Sprite.HIM, hard ? 130 : time < 90 ? 124 : 126, px - vx / d * n * 15, feet - 26 - vy / d * n * 15, side, turn); }
            Sprite.at(g, Sprite.HIM, hard ? 130 : time < 90 ? 124 : 126, px, feet - 26, side, turn);
        } else if (move == OFF) Sprite.at(g, Sprite.HIM, Sprite.of(BACK, time * .85), px, feet - 26, side, 0);
        else if (spins >= 0) spin(g, px, feet);
        else if (fell >= 0) Sprite.at(g, Sprite.HIM, Sprite.of(TUMBLES, fell % 180), px, feet - 26, side, -side * fell * .0075);
        else if (shown >= 0 && row != null) Sprite.at(g, Sprite.HIM, Sprite.of(row, shown), px, feet - 26, side, 0);
    }

    private static final int[] AROUND = {143, 60, 142, 60, 141, 60, 153, 70, 141, 60, 142, 60, 143, 60};

    /** Flat in the air, once around himself, a little out of the line he was in. */
    private static void spin(Graphics g, int px, int feet) {
        double p = Math.min(1, spins / (double) SPINS), soft = p * p * (3 - 2 * p), out = 16 * Math.sin(Math.PI * p);
        int picture = Sprite.of(AROUND, spins);
        if (swings(Game.num("aX", 0))) feet += 50;                                             // on the web he hangs below the place the game keeps for him
        for (int n = 2; n > 0; n--) {
            double q = Math.max(0, p - n * .07), old = q * q * (3 - 2 * q);
            Sprite.ghost(g, Sprite.HIM, Sprite.of(AROUND, Math.max(0, spins - n * 30)), px, feet - 28 - 16 * Math.sin(Math.PI * q), side, side * old * Math.PI * 2);
        }
        Sprite.at(g, Sprite.HIM, picture, px, feet - 28 - out, side, side * soft * Math.PI * 2);
    }
}
