package pc;

import javax.microedition.lcdui.Graphics;

/**
 * The metal rods of the last fight. A bundle of them lies in the street; Spider-Man picks it up and carries it under his
 * arm. Thrown metal that hits the street near Venom rings too (`Bosses.ring`), less often. Two of them struck together ring so loud that Venom cannot bear it; at the end they are driven into the ground
 * around him. When Venom slams Spider-Man down they fall, and have to be picked up again.
 */
final class Rods {
    private Rods() { }

    static final int MANY = 5;                                                                // four around him, and one to strike them with
    private static final int FIRST = 226, STREET = 792, NEAR = 30, QUIET = 11000, HEARS = 340;
    private static final int NONE = 0, TAKES = 1, CLASH = 2, DRIVES = 3, STRIKES = 4;
    private static final int[] LONG = {0, 300, 520, 330, 150};

    private static int place, many, quiet, pose, time, way, told;
    private static boolean mine;

    static void begin() { place = FIRST; many = MANY; mine = false; quiet = 0; pose = NONE; told = 0; }

    static boolean mine() { return mine; }
    static boolean busy() { return pose == TAKES || pose == CLASH; }
    static boolean posing() { return pose != NONE; }

    /** They lie on the street there again. */
    static void lie(int x) { place = Math.max(40, Math.min(550, x)); many = MANY; mine = false; pose = NONE; }
    static void drop() { if (mine) { int had = many; lie(Game.num("bb", 0)); many = had; } }

    /** The takedown button is for the rods here, not for a dustbin that happens to stand near. */
    static boolean wants() { return Game.num("ak", 0) == 14 && (Final.rods() || pose != NONE || !mine && many > 0 && Math.abs(Game.num("bb", 0) - place) <= NEAR && Math.abs(Game.num("bc", 0) - STREET) < 11); }

    static void step(int ms, boolean free, Symbiote him) throws ReflectiveOperationException {
        quiet = Math.max(0, quiet - ms);
        if (pose != NONE) { poses(ms, him); return; }
        int px = Game.num("bb", 0), py = Game.num("bc", 0);
        if (!free || !Venom.stands() || Math.abs(py - STREET) > 10) return;
        boolean plain = !Input.upHeld() && !Moves.downHeld();
        if (!mine) {
            if (many == 0 || Math.abs(px - place) > NEAR) return;
            Prompts.offer("Pick up the rods", Prompts.FINISH);
            if (!Buttons.finisher || !plain) return;
            Buttons.used();
            begins(TAKES, place >= px ? 1 : -1);
            Body.hold();
        } else if (!Final.rods() && quiet <= 0 && Math.abs(Bosses.x() - px) < HEARS && !Bosses.beaten()) {
            Prompts.offer("Strike the rods together", Prompts.SPECIAL);
            if (!Buttons.special) return;
            Buttons.used();
            begins(CLASH, Bosses.x() >= px ? 1 : -1);
            Body.hold();
        }
    }

    private static void begins(int what, int to) { pose = what; time = 0; way = to; Fury.face(to); }

    /** One of them goes into the ground there. */
    static void drive(int to) { many--; begins(DRIVES, to); }
    static void strike(int to) { begins(STRIKES, to); }

    private static void poses(int ms, Symbiote him) throws ReflectiveOperationException {
        int before = time;
        time += ms;
        if (busy()) {
            if (Game.num("aX", 0) != Venom.HELD) { pose = NONE; return; }                     // he was hit
            Body.hold();
            if (pose == TAKES && before < 150 && time >= 150) { mine = true; Game.run("g", 9); }
            if (pose == CLASH && before < 240 && time >= 240) { quiet = QUIET; him.sound(Game.num("bb", 0) + way * 16, HEARS); }
        } else if (Venom.stands()) { Art.hide(5); Moves.place(Game.num("bb", 0), STREET); }
        else { pose = NONE; return; }
        if (time < LONG[pose]) return;
        Game.run("l", 0);
        Fury.face(way);
        pose = NONE;
    }

    // ---- pictures ---------------------------------------------------------------------------------------------------

    private static void line(Graphics g, int colour, double x1, double y1, double x2, double y2, double off) {
        double far = Math.max(1, Math.hypot(x2 - x1, y2 - y1)), nx = -(y2 - y1) / far * off, ny = (x2 - x1) / far * off;
        g.setColor(colour);
        g.drawLine((int) Math.round(x1 + nx), (int) Math.round(y1 + ny), (int) Math.round(x2 + nx), (int) Math.round(y2 + ny));
    }

    /** One rod: dark edge, steel, and the light that lies on it. */
    static void rod(Graphics g, double x1, double y1, double x2, double y2) {
        line(g, 0x0C1016, x1, y1, x2, y2, 1);
        line(g, 0x0C1016, x1, y1, x2, y2, -2);
        line(g, 0x55626E, x1, y1, x2, y2, 0);
        line(g, 0x9FB0BE, x1, y1, x2, y2, -1);
    }

    static void under(Graphics g, int left, int top) {
        if (!mine && many > 0) {
            int x = place - left, y = STREET - top + 4;
            int[][] at = {{-30, -6, 30, 3}, {-27, 5, 33, -4}, {-34, 1, 27, 0}, {-29, -2, 34, 5}, {-32, 4, 26, -8}};
            for (int i = 0; i < many; i++) rod(g, x + at[i][0], y + at[i][1], x + at[i][2], y + at[i][3]);
            int up = (int) (2 * Math.sin(System.currentTimeMillis() / 160.0));
            g.setColor(0x20E020);                                                           // the game's own mark for what can be used
            for (int d = 0; d < 7; d++) g.fillRect(x - 6 + d, y - 34 + up + d, 13 - 2 * d, 1);
            return;
        }
        int state = Game.num("aX", 0);
        if (!mine || pose != NONE && pose != DRIVES && pose != STRIKES || state == Venom.HELD) return;
        int x = Game.num("bb", 0) - left, y = Game.num("bc", 0) - top, side = Game.flag("U", false) ? 1 : -1, n = many - (pose == STRIKES ? 1 : 0);
        if (Symbiote.lies() && state != 45 && state != 46) return;                          // down on the street: they lie under him, not seen
        // Under his arm at the hip, the way one carries pipes: tight together, the back ends a little lower. Not strapped
        // across his back (user: "the bars as a backpack" looked wrong), and no more than three are seen.
        double cy = y - (state == 7 || state == 40 ? 18 : 27), cx = x - side * 2;
        for (int i = 0, seen = Math.min(3, n); i < seen; i++)
            rod(g, cx - side * 24, cy + 4 + i * 1.6, cx + side * 17, cy - 2 + i * 1.6);
    }

    private static double to(double a, double b, double p) { p = Math.max(0, Math.min(1, p)); p = p * p * (3 - 2 * p); return a + (b - a) * p; }

    static void draw(Graphics g, int left, int top) {
        if (pose == NONE) return;
        int x = Game.num("bb", 0) - left, y = Game.num("bc", 0) - top;
        double hx, hy, h2x, h2y, lean = 4, hips = -27, t = time;
        if (pose == TAKES) {
            double p = t < 150 ? t / 150 : 1 - (t - 150) / 150;
            lean = to(6, 62, p); hips = to(-27, -19, p);
            hx = to(12, 20, p); hy = to(-28, -5, p); h2x = to(-8, 12, p); h2y = to(-28, -5, p);
            if (t > 150) for (int i = 0; i < 3; i++) rod(g, x + way * (hx - 30), y + hy + i * 3 - 3, x + way * (hx + 30), y + hy + i * 3 - 5);
        } else if (pose == CLASH) {                                                         // wide apart, then one against the other before his face
            double p = t < 160 ? 0 : (t - 160) / 80, apart = Math.min(1, t / 130);
            hx = to(to(12, 22, apart), 15, p); hy = to(to(-30, -52, apart), -46, p);
            h2x = to(to(-10, -18, apart), 4, p); h2y = to(to(-30, -52, apart), -44, p);
            double shake = t > 240 ? Math.sin(t / 9) * 3 * Math.max(0, 1 - (t - 240) / 280) : 0, a = to(.75, -.38, p) + shake * .02, b = to(-.75, .5, p) - shake * .02;
            rod(g, x + way * (h2x - Math.sin(b) * 8), y + h2y + Math.cos(b) * 8, x + way * (h2x + Math.sin(b) * 34), y + h2y - Math.cos(b) * 34);
            puppet(g, x, y, lean, hips, hx, hy, h2x, h2y);
            rod(g, x + way * (hx - Math.sin(a) * 8), y + hy + Math.cos(a) * 8, x + way * (hx + Math.sin(a) * 34), y + hy - Math.cos(a) * 34);
            if (t > 240 && t < 330) {                                                       // where they met
                int sx = x + way * 11, sy = y - 68, r = (int) (12 - (t - 240) / 10);
                g.setColor(0xFFFFFF); g.fillRect(sx - 2, sy - 2, 5, 5);
                g.setColor(0xFFE890); g.fillRect(sx - r, sy, 2 * r, 1); g.fillRect(sx, sy - r, 1, 2 * r);
                g.drawLine(sx - r * 2 / 3, sy - r * 2 / 3, sx + r * 2 / 3, sy + r * 2 / 3); g.drawLine(sx - r * 2 / 3, sy + r * 2 / 3, sx + r * 2 / 3, sy - r * 2 / 3);
            }
            return;
        } else if (pose == DRIVES) {                                                        // both hands above his head, then down with all his weight
            double p = t < 120 ? 0 : (t - 120) / 70;
            lean = to(-8, 34, p); hips = to(-27, -21, p);
            hx = to(6, 16, p); hy = to(-62, -26, p); h2x = to(0, 14, p); h2y = to(-58, -34, p);
            if (t < 190) rod(g, x + way * hx, y + hy - 34, x + way * hx, y + hy + 34);
        } else {
            double p = t < 70 ? 0 : (t - 70) / 60;
            lean = to(-10, 20, p);
            hx = to(-12, 22, p); hy = to(-56, -38, p); h2x = -12; h2y = -30;
            double a = to(-1.1, 1.35, p);
            puppet(g, x, y, lean, hips, hx, hy, h2x, h2y);
            rod(g, x + way * (hx - Math.sin(a) * 6), y + hy + Math.cos(a) * 6, x + way * (hx + Math.sin(a) * 34), y + hy - Math.cos(a) * 34);
            return;
        }
        puppet(g, x, y, lean, hips, hx, hy, h2x, h2y);
    }

    private static void puppet(Graphics g, int x, int y, double lean, double hips, double hx, double hy, double h2x, double h2y) {
        double[] v = {0, 0, hips,  lean * .5, lean * .8, lean, lean * .6,   hx, hy, h2x, h2y,   12, 2, -13, 2,   1, 1, 1, -1,   5, 3, .95};
        Puppet.draw(g, v, x, y, way, 223, 116, true, true);
    }
}
