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
    private static final int REACHES = 60, SWING = 380;                        // thousandths of a second

    private static int danger = -1;                                            // what flies at him, in the game's list
    private static boolean catching, flying;
    private static Rockets.Rocket rocket;                                      // the one on the web, or null for a bomb
    private static boolean near;
    private static int time, x, y, side, startX, startY, sender, speedX, speedY, gone, state;
    private static double from;

    static boolean busy() { return catching; }
    static boolean drawing() { return catching || near; }
    /** Something he can send back is on its way to him. */
    static boolean danger() { return near; }
    static void clear() { danger = -1; near = false; rocket = null; catching = flying = false; }

    static void step(int ms) throws ReflectiveOperationException {
        danger = -1;
        near = false;
        Rockets.Rocket nextRocket = null;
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
        Prompts.offer("Send it back", Moves.webButton());
        if (!Buttons.web && (Input.ownWeb() || !Moves.actionPressed())) return;
        Buttons.used();
        catching = true;
        time = 0;
        near = false;
        rocket = nextRocket;
        if (rocket != null) {
            rocket.held = true;
            x = startX = (int) rocket.x;
            y = startY = (int) rocket.y;
            sender = rocket.sender;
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
        state = -1;
        if (Game.flag("R", false)) return;                                     // on a wall he does it with one hand
        boolean ground = now <= 7 || now == 12 || now == 40;
        if (!ground && now != 8 && now != 10 && now != 11 && now != 19 && now != 20) return;
        Moves.noWeb();
        Game.setFlag("U", side > 0);
        Game.setNum("bo", side > 0 ? 0 : 2);
        state = ground ? 23 : 70;
        Game.run("l", state);
        Game.setNum("bk", ground ? 0 : 19);
    }

    private static int middle() { return Game.num("bf", 0) + Game.num("bh", 50) / 2; }

    /** Where it is in the game's list: things there change places when another one ends. */
    private static int find(short[] px, short[] py, byte[] kind, int count) {
        for (int i = 0; i < count; i++) if (kind[i] == ON_THE_WEB) return i;
        return -1;
    }

    private static void swing(int ms, short[] px, short[] py, short[][] speed, byte[] kind, int count) throws ReflectiveOperationException {
        int i = find(px, py, kind, count);
        time += ms;
        if (i < 0 && (rocket == null || !Rockets.all.contains(rocket))) { done(); return; }
        int now = Game.num("aX", 0), mx = Game.num("bb", 0), my = middle();
        boolean ground = state == 23;
        if (ground && now == 23) {
            Moves.noWeb();
            Moves.pose(23, time < 40 ? 0 : time < 90 ? 1 : 2);
        }
        if (time > REACHES) {
            // once around over his head, like a lasso, ending on the side of the one who sent it
            double part = Math.min(1, (time - REACHES) / (double) SWING), soft = part * part * (3 - 2 * part);
            double end = side > 0 ? 0 : Math.PI, turn = end - from;
            double full = side > 0 ? Math.PI * 2 : -Math.PI * 2;               // over the head towards him
            while (turn * full < 0 || Math.abs(turn) < Math.PI * 1.1) turn += full;
            double angle = from + turn * soft, in = Math.min(1, part * 2.5);
            x = (int) Math.round(startX + (mx + Math.cos(angle) * ROUND - startX) * in);
            y = (int) Math.round(startY + (my - 36 + Math.sin(angle) * 14 - startY) * in);
            if (rocket != null) {
                rocket.x = x;
                rocket.y = y;
                if (part < 1) return;
                rocket.held = false;
                rocket.returned = true;
                rocket.time = 0;
                rocket.vx = side * 260;
                rocket.vy = 0;
                Game.run("g", 7);
                done();
                return;
            }
            speed[0][i] = speed[1][i] = 0;
            px[i] = (short) x;
            py[i] = (short) y;
            if (part < 1) return;
            kind[i] = BOMB;
            let(px, py, speed, i);
            done();
        }
    }

    private static void done() {
        catching = false;
        rocket = null;
        if (state == 23 && Game.num("aX", 0) == 23) Game.run("l", 0);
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
        if (near || catching && time < 120) {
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
        if (!catching) return;
        int fromX = hx + side * 12, fromY = hy + 16, part = Math.min(time, REACHES);
        Moves.web(g, fromX, fromY, fromX + (x - left - fromX) * part / REACHES, fromY + (y - top - fromY) * part / REACHES);
        if (rocket == null) Moves.drawBomb(g, x - left, y - top);
    }
}
