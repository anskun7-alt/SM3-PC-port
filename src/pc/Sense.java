package pc;

import javax.microedition.lcdui.Graphics;

/**
 * The spider-sense. A rocket (see Rockets) or one of the bombs the goblin throws is flying at him. Bullets
 * do not count: lines light up around his head, and the web button catches it. He swings it once around
 * himself and lets it go at the one it came from, who is hurt by it instead.
 *
 * A bomb stays in the game's own list the whole time. While it is on the web it has a number the game
 * does not know, so nothing can stop it; it is drawn here with the game's own picture.
 */
final class Sense {
    private Sense() { }

    private static final int BOMB = 5, ON_THE_WEB = 99;                        // the game's number for it, and one it does not know
    private static final int WARNS = 210, CATCHES = 175, ROUND = 54;           // game pixels
    private static final int REACHES = 60, SWING = 640;                        // thousandths of a second

    private static int danger = -1;                                            // what flies at him, in the game's list
    private static boolean catching, flying;
    private static Rockets.Rocket nextRocket;
    private static Rockets.Rocket rocket;                                      // the one on the web, or null for a bomb
    private static boolean near;
    private static int time, x, y, side, startX, startY, sender, speedX, speedY, gone, state, meX, meY;
    private static boolean close;                                              // it is right in front of him: no time for a lasso
    private static final int CLOSE = 96, QUICK = 360;
    private static int swing() { return close ? QUICK : SWING; }
    private static final int STANDS = 0, FLIES = 1;
    private static double from;

    static boolean busy() { return catching || leaps >= 0; }
    static boolean drawing() { return catching || leaps >= 0 || near || (Chiefs.warns() || Foes.warns() || Bosses.warns()); }
    /** Something he can send back is on its way to him. */
    static boolean danger() { return near; }
    static void clear() { danger = -1; near = false; rocket = null; catching = flying = false; leaps = -1; }

    static void step(int ms) throws ReflectiveOperationException {
        danger = -1;
        near = false;
        nextRocket = null;
        if (leaps >= 0) { dodges(ms); return; }
        short[] px = Moves.flyingX(), py = Moves.flyingY();
        short[][] speed = Moves.flyingSpeed();
        byte[] kind = Moves.flyingKind();
        if (px == null || py == null || speed == null || kind == null) return;
        int count = Math.min(Moves.flyingCount(), px.length);
        if (flying) back(ms, px, py, speed, kind, count);
        if (catching) { swing(ms, px, py, speed, kind, count); return; }
        if (flying || Game.num("ak", 0) == 1 || Moves.busy()) return;
        int mx = Game.num("bb", 0), my = middle(), nearest = WARNS;
        for (int i = 0; i < count; i++) {
            if (kind[i] != BOMB) continue;
            int dx = mx - px[i], dy = my - py[i], far = (int) Math.hypot(dx, dy);
            if (far >= nearest || (long) dx * speed[0][i] + (long) dy * speed[1][i] <= 0) continue;        // it flies past or away
            nearest = far;
            danger = i;
        }
        for (Rockets.Rocket r : Rockets.all) {
            double dx = mx - r.x, dy = my - r.y;
            int far = (int) Math.hypot(dx, dy);
            if (r.returned || far >= nearest || dx * r.vx <= 0 || Math.abs(dy) > 70) continue;
            nearest = far;
            nextRocket = r;
            danger = -1;
        }
        near = danger >= 0 || nextRocket != null;
        if (!near) return;
        int now = Game.num("aX", 0);
        if (now >= 43 && now <= 49 || now == 66 || now == 67) return;          // he lies on the floor
        if (nearest > CATCHES) return;
        boolean hangs = Body.hangs();
        Prompts.offer(hangs ? "Leap clear" : "Send it back", Moves.webButton());
        if (!Buttons.web && (Input.ownWeb() || !Moves.actionPressed())) return;
        if (nearest < LATE) { late(px, py, speed, kind); return; }
        if (hangs) { away(nextRocket != null ? (int) nextRocket.y : py[danger]); return; }        // no room to swing it there: he gets out of its way
        Buttons.used();
        catching = true;
        time = 0;
        near = false;
        rocket = nextRocket;
        if (rocket != null) {
            rocket.held = true;
            rocket.turn = Math.atan2(rocket.vy, rocket.vx);
            x = startX = (int) rocket.x;
            y = startY = (int) rocket.y;
            sender = Rockets.man(rocket);
            side = rocket.vx < 0 ? 1 : -1;
        } else {
            x = startX = px[danger];
            y = startY = py[danger];
            sender = Moves.boss() ? 0 : -1;
            side = sender >= 0 ? (Moves.placeX(sender) >= mx ? 1 : -1) : speed[0][danger] < 0 ? 1 : -1;
            speed[0][danger] = speed[1][danger] = 0;
            kind[danger] = ON_THE_WEB;
        }
        from = Math.atan2(y - my, x - mx);
        danger = -1;
        Game.run("g", 7);
        meX = mx;
        meY = Game.num("bc", 0);

        state = now <= 7 || now == 12 || now == 40 ? STANDS : FLIES;
        close = Math.abs(x - mx) < CLOSE;
        Fury.face(side);
        Body.hold();
    }

    // ---- out of its way: from a wall or a ceiling ------------------------------------------------------------

    private static final int LEAP = 480;
    private static int leaps = -1, leapSide;
    private static boolean leapOver;
    private static double leapX, leapY, leapVX, leapVY;

    /** He pushes himself off and flies over it, or, when it comes in higher or there is no room above him, under it. */
    private static void away(int itsY) throws ReflectiveOperationException {
        boolean ceiling = Game.flag("S", false);
        int mx = Game.num("bb", 0), my = Game.num("bc", 0);
        leapSide = ceiling ? (Game.flag("U", false) ? 1 : -1) : Game.flag("T", false) ? 1 : -1;        // away from the wall
        if (Moves.solid(mx + leapSide * 60, my - 26)) leapSide = ceiling ? -leapSide : leapSide;
        leapOver = !ceiling && itsY >= my - 34 && !Moves.solid(mx + leapSide * 30, my - 110) && !Moves.solid(mx, my - 96);
        leapX = mx + (ceiling ? 0 : leapSide * 6);
        leapY = ceiling ? my + 50 : my;
        leapVX = leapSide * 210;
        leapVY = leapOver ? -330 : 150;
        Game.setFlag("R", false);
        Game.setFlag("S", false);
        near = false;
        danger = -1;
        if (nextRocket != null) nextRocket.lost = true;
        leaps = 0;
        Fury.face(leapSide);
        Body.hold();
        Moves.place((int) leapX, (int) leapY);
        Game.run("g", 8);
    }

    /** While he is rolled up nothing hits him; then he falls, and lands on his feet. */
    private static void dodges(int ms) throws ReflectiveOperationException {
        leaps += ms;
        if (Game.num("aX", 0) != Venom.HELD && Game.num("aX", 0) != 19) { leaps = -1; return; }
        double s = ms / 1000.0;
        leapVY += 900 * s;
        leapX = Body.inside(leapX, leapY - 26, leapX + leapVX * s, 16);
        double to = leapY + leapVY * s;
        if (leapVY < 0 && Moves.solid((int) leapX, (int) to - 54)) { to = leapY; leapVY = 0; }
        int ground = leapVY > 0 ? Bodies.floor((int) leapX, (int) leapY - 8) : -1;
        boolean lands = ground > 0 && to >= ground;
        leapY = lands ? ground : to;
        Body.hold();
        Moves.place((int) Math.round(leapX), (int) Math.round(leapY));
        if (leaps < LEAP && !lands) return;
        leaps = -1;
        if (lands) { Game.run("l", 6); Game.setNum("bk", 0); Moves.dust((int) leapX, ground); }
        else { Game.run("l", 19); Game.setNum("bk", 19); }
    }

    private static final int LATE = 40;

    /** Too late: it blows up in his hands. */
    private static void late(short[] px, short[] py, short[][] speed, byte[] kind) throws ReflectiveOperationException {
        Buttons.used();
        near = false;
        if (nextRocket != null) { Rockets.blast(nextRocket); Moves.hurt(); }
        else {
            speed[0][danger] = speed[1][danger] = 0;
            px[danger] = (short) Game.num("bb", 0);                           // the game's own explosion, on him
            py[danger] = (short) middle();
            Moves.flyingTime()[danger] = 0;
        }
        nextRocket = null;
        danger = -1;
    }

    private static int middle() { return Game.num("bf", 0) + Game.num("bh", 50) / 2; }

    /** Where it is in the game's list: things there change places when another one ends. */
    private static int find(short[] px, short[] py, byte[] kind, int count) {
        for (int i = 0; i < count; i++) if (kind[i] == ON_THE_WEB) return i;
        return -1;
    }

    private static double angle, part;                                         // where on its way around him it is

    private static void swing(int ms, short[] px, short[] py, short[][] speed, byte[] kind, int count) throws ReflectiveOperationException {
        int i = find(px, py, kind, count);
        time += ms;
        if (i < 0 && (rocket == null || !Rockets.all.contains(rocket))) { done(false); return; }

        if (Game.num("aX", 0) != Venom.HELD) Body.hold();
        Body.hold();
        part = Math.max(0, Math.min(1, (time - REACHES) / (double) swing()));
        int lift = state == FLIES ? (int) Math.round(14 * Math.sin(part * Math.PI * .8)) : 0;
        while (lift > 0 && Moves.solid(meX, meY - 54 - lift)) lift--;
        Moves.place(meX, meY - lift);
        if (time <= REACHES) return;
        // once around over his head, like a lasso, ending on the side of the one who sent it
        int my = middle();
        double soft = part * part * (3 - 2 * part), end = side > 0 ? 0 : Math.PI, turn = end - from;
        double full = side > 0 ? Math.PI * 2 : -Math.PI * 2;                   // over the head towards him
        while (turn * full < 0 || Math.abs(turn) < Math.PI * 1.1) turn += full;
        angle = from + turn * soft;
        double in = Math.min(1, part * 2.5);
        if (close) {                                                           // on the ground once around on his heel, with it in his hands; in the air his foot sends it back
            if (state == STANDS) angle = from + (side > 0 ? 1 : -1) * Math.PI * 2 * soft + (Math.cos(from) * side < 0 ? Math.PI * soft : 0);
            x = (int) Math.round(startX + (meX + (state == STANDS ? Math.cos(angle) * 27 : side * 30) - startX) * in);
            y = (int) Math.round(startY + (my - 8 + (state == STANDS ? Math.sin(angle) * 5 : 0) - startY) * in);
        } else {
        x = (int) Math.round(startX + (meX + Math.cos(angle) * ROUND - startX) * in);
        y = (int) Math.round(startY + (my - (state == FLIES ? 4 : 30) + Math.sin(angle) * (state == FLIES ? 44 : 16) - startY) * in);
        }
        x = (int) Math.round(Body.inside(meX, my - 8, x, 14));                  // not through a wall, and not through the ceiling
        y = (int) Math.round(Body.below(x, my, y, 8));
        if (rocket != null) {
            double goX = x - rocket.x, goY = y - rocket.y;
            if (Math.hypot(goX, goY) > 1.5) toward(part > .85 ? (side > 0 ? 0 : Math.PI) : Math.atan2(goY, goX), ms * .015);
            rocket.x = x;
            rocket.y = y;
            if (part < 1) return;
            rocket.held = false;
            rocket.returned = true;
            rocket.time = 0;
            rocket.vx = side * 260;
            rocket.vy = 0;
            Game.run("g", 7);
            done(true);
            return;
        }
        speed[0][i] = speed[1][i] = 0;
        px[i] = (short) x;
        py[i] = (short) y;
        if (part < 1) return;
        kind[i] = BOMB;
        let(px, py, speed, i);
        done(true);
    }

    /** Its nose turns that way, not all at once. */
    private static void toward(double turn, double most) {
        double off = Math.IEEEremainder(turn - rocket.turn, Math.PI * 2);
        rocket.turn += Math.max(-most, Math.min(most, off));
    }

    private static void done(boolean thrown) throws ReflectiveOperationException {
        catching = false;
        rocket = null;
        if (Game.num("aX", 0) != Venom.HELD) return;
        if (state == STANDS && thrown) Body.follow(side);
        else if (state == STANDS) Game.run("l", 0);
        else if (state == FLIES) { Game.run("l", 19); Game.setNum("bk", 19); }
    }

    /** Back to where it came from, faster than it came. */
    private static void let(short[] px, short[] py, short[][] speed, int i) throws ReflectiveOperationException {
        boolean known = sender >= 0 && Moves.alive(sender);
        int toX = known ? Moves.placeX(sender) : x + side * 300, toY = known ? Moves.placeY(sender) - 25 : y;
        int far = Math.max(40, (int) Math.hypot(toX - x, toY - y)), takes = Math.max(90, far * 1000 / 430);
        speedX = (toX - x) * 1024 / takes;
        speedY = (toY - y) * 1024 / takes;
        speed[0][i] = (short) Math.max(-30000, Math.min(30000, speedX));
        speed[1][i] = (short) Math.max(-30000, Math.min(30000, speedY));
        Moves.flyingTime()[i] = (short) (takes + 400);
        flying = true;
        gone = 0;
        Game.run("g", 7);
    }

    private static void back(int ms, short[] px, short[] py, short[][] speed, byte[] kind, int count) throws ReflectiveOperationException {
        gone += ms;
        int i = -1, nearest = 60;
        for (int n = 0; n < count; n++) {                                      // the game has moved it since
            if (kind[n] != BOMB || speed[0][n] != speedX || speed[1][n] != speedY) continue;
            i = n;
        }
        if (i < 0 || gone > 2500) { flying = false; return; }
        x = px[i];
        y = py[i];
        int hit = -1;
        for (int n = 0; n < Moves.people(); n++) {
            if (!Moves.alive(n)) continue;
            int far = Math.max(Math.abs(Moves.placeX(n) - x), Math.abs(Moves.placeY(n) - 25 - y));
            if (far < 30 && far < nearest) { nearest = far; hit = n; }
        }
        if (hit < 0) return;
        flying = false;
        Moves.struck(hit, speedX >= 0 ? 1 : -1, true);
        speed[0][i] = speed[1][i] = 0;
        Moves.flyingTime()[i] = 0;                                             // the game's own explosion, there
    }

    /** The lines around his head, and the web that holds the thing. */
    static void draw(Graphics g, int left, int top) {
        int hx = Game.num("bb", 0) - left, hy = Game.num("bf", 0) - top + 4;
        if (near || (Chiefs.warns() || Foes.warns() || Bosses.warns()) || catching && time < 120) {
            int beat = (int) (System.currentTimeMillis() / 70 % 3);
            int[][] lines = {{-17, -1, -1}, {-11, -9, -1}, {11, -9, 1}, {17, -1, 1}, {-4, -13, 0}, {4, -13, 0}};
            for (int[] l : lines) {
                int x = hx + l[0] + l[2] * beat, y = hy + l[1] - beat;
                int sx = l[2] == 0 ? 0 : l[2] * 3, sy = Math.abs(l[0]) > 14 ? 0 : -3;
                for (int pass = 0; pass < 2; pass++) {
                    g.setColor(pass == 0 ? 0x202040 : 0xFFFFFF);
                    int o = pass == 0 ? 1 : 0;
                    g.drawLine(x, y + o, x + sx + 1, y + sy - 1 + o);
                    g.drawLine(x + sx + 1, y + sy - 1 + o, x + sx - 1, y + sy * 2 - 2 + o);
                    g.drawLine(x + sx - 1, y + sy * 2 - 2 + o, x + sx * 2, y + sy * 2 - 4 + o);
                }
            }
        }
        if (leaps >= 0) {                                                                         // rolled up, over it or under it, and open again for the ground
            double p = Math.min(1, leaps / (double) LEAP), roll = p * p * (3 - 2 * p);
            Body.flips(g, Game.num("bb", 0) - left, Game.num("bc", 0) - top, leapSide, leapSide * (leapOver ? 1 : -1) * roll * Math.PI * 2, p > .75 ? (p - .75) / .25 : p < .15 ? 1 - p / .15 : 0, 0, 0, false);
        }
        if (!catching) return;
        double out = Math.min(1, time / (double) REACHES);
        int mx = Game.num("bb", 0) - left, feet = Game.num("bc", 0) - top, sx = x - left, sy = y - top;
        if (state == STANDS) {
            double tx = sx - mx, ty = sy - feet;
            if (Math.abs(tx) > 60) { ty += 42; ty = ty * 60 / Math.abs(tx) - 42; tx = Math.signum(tx) * 60; }
            int[] hand = Body.swings(g, mx, feet, tx, ty, part > 0 ? Math.min(1, .4 + part) : .2, false);
            if (!close || out < 1) Webs.shot(g, hand[0], hand[1], sx, sy, out);
        } else {
            // head over heels, once, with the thing on the other end
            double roll = part * part * (3 - 2 * part), open = part > .78 ? (part - .78) / .22 : 1 - Math.min(1, time / 110.0);
            if (close) { Body.kicks(g, mx, feet, side, time / (double) (REACHES + QUICK)); if (rocket == null) Moves.drawBomb(g, sx, sy); return; }
            Body.flips(g, mx, feet, side, side * roll * Math.PI * 2, open, sx, sy, out >= 1);
            if (out < 1) Webs.shot(g, mx + side * 16, feet - 36, sx, sy, out);
        }
        if (rocket == null) Moves.drawBomb(g, sx, sy);
    }
}
