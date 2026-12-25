package pc;

import javax.microedition.lcdui.Graphics;

/**
 * The flamethrower under the Goblin's glider. It hisses and glows for half a second, then a stream of fire comes out, not
 * further than REACH. It turns after Spider-Man, but slowly: jump over it, get behind him or stay away. Walls stop it.
 */
final class Flame {
    static final int REACH = 168, NEAR = 52;
    private static final int GLOWS = 520, BURNS = 1150, OUT = 190, PUFFS = 34;

    private double x, y, angle, length;
    private int age = -1, hurtIn;
    private double swing;                                                                  // not aimed: it sweeps to and fro below him
    private boolean wild;
    boolean wild() { return wild; }

    /** While he flies: at Spider-Man, with a shorter warning than on the ground, and not quite as well aimed. */
    void sweeps(int px, int py, double atX, double atY, java.util.Random random) {
        age = GLOWS / 3;
        hurtIn = 0;
        length = 0;
        wild = true;
        x = atX;
        y = atY;
        double off = (random.nextBoolean() ? 1 : -1) * (.2 + random.nextInt(25) / 100.0);       // it starts beside him and comes over to him
        angle = Math.atan2(py - 26 - atY, px - atX) + off;
        swing = -off / 700;
        Game.run("g", 8);
    }

    boolean on() { return age >= 0; }
    /** The fire itself is out, not only the pilot flame. */
    boolean burns() { return age >= GLOWS; }
    /** Where it points (0 = to the right, a quarter turn = straight down). */
    double angle() { return angle; }
    boolean warns() { return age >= 0 && age < GLOWS + OUT; }
    void stop() { age = -1; }

    /** Is he at the right distance for it? */
    static boolean fits(int x, int y, int px, int py) {
        double far = Math.hypot(px - x, py - 26 - y);
        return (Math.abs(px - x) > 24 || py - y > 70) && far > NEAR && far < REACH - 8;
    }

    void start(int px, int py, double atX, double atY) throws ReflectiveOperationException {
        age = 0;
        hurtIn = 0;
        length = 0;
        wild = false;
        x = atX;
        y = atY;
        angle = Math.atan2(py - 26 - atY, px - atX);
        Game.run("g", 8);
    }

    /** atX, atY: the front of the glider. */
    void step(int ms, double atX, double atY, int px, int py, boolean safe) throws ReflectiveOperationException {
        if (age < 0) return;
        int before = age;
        age += ms;
        x = atX;
        y = atY;
        double off = Math.atan2(py - 26 - y, px - x) - angle;
        while (off > Math.PI) off -= 2 * Math.PI;
        while (off < -Math.PI) off += 2 * Math.PI;
        double turns = ms * (age < GLOWS ? .004 : .0007);
        if (wild && age < GLOWS + 700) { if (age > GLOWS) angle += swing * ms; } else angle += Math.max(-turns, Math.min(turns, off));
        if (age < GLOWS) return;
        if (before < GLOWS) { Game.run("g", 7); Game.run("x", 90); }
        if (age > GLOWS + BURNS) { age = -1; return; }
        double wanted = REACH * Math.min(1, (age - GLOWS) / (double) OUT), c = Math.cos(angle), s = Math.sin(angle);
        length = wanted;
        for (double at = 14; at < wanted; at += 8) if (Moves.solid((int) (x + c * at), (int) (y + s * at))) { length = at; break; }
        hurtIn -= ms;
        if (safe || hurtIn > 0 || age > GLOWS + BURNS - 160) return;
        for (int up = 12; up <= 44; up += 16) {
            double dx = px - x, dy = py - up - y, along = dx * c + dy * s, across = Math.abs(dy * c - dx * s);
            if (along < 4 || along > length + 6 || across > 9 + along * .07) continue;
            hurtIn = 520;
            Game.run("g", 9);
            Moves.reel(100);
            return;
        }
    }

    private static void blob(Graphics g, int colour, double x, double y, double r) {
        g.setColor(colour);
        for (int row = (int) -r; row <= r; row += 2) {                                       // in double rows, like the game's own fire
            int w = (int) Math.sqrt(Math.max(0, r * r - row * row));
            if (w > 0) g.fillRect((int) x - w, (int) y + row, 2 * w, 2);
        }
    }

    void draw(Graphics g, int left, int top) {
        if (age < 0) return;
        double c = Math.cos(angle), s = Math.sin(angle), ox = x - left, oy = y - top;
        if (age < GLOWS) {                                                                 // the pilot flame
            double r = 2 + 4.0 * age / GLOWS + (age / 60 & 1);
            blob(g, 0xC83A08, ox + c * 5, oy + s * 5, r + 2);
            blob(g, 0xFFB030, ox + c * 5, oy + s * 5, r);
            blob(g, 0xFFF4C0, ox + c * 4, oy + s * 4, r / 2);
            return;
        }
        int burns = age - GLOWS;
        double ends = burns > BURNS - 200 ? (BURNS - burns) / 200.0 : 1;                      // it goes out from the nozzle on
        for (int layer = 0; layer < 3; layer++) for (int i = PUFFS - 1; i >= 0; i--) {
            double p = (i + burns % 60 / 60.0) / PUFFS;
            if (p < 1 - ends || p * REACH > length) continue;
            double wave = Math.sin(burns / 55.0 + i * 1.9) * (1 + 7 * p), at = p * REACH, r = (4.5 + 10 * p) * (i % 3 == 0 ? 1.15 : .9) * (p > .85 ? 1 - (p - .85) * 3 : 1);
            double bx = ox + c * at - s * wave, by = oy + s * at + c * wave - 5 * p * p;
            if (layer == 0) blob(g, p > .8 ? 0x5A1A0A : 0xA82408, bx, by, r + 2);
            else if (layer == 1) blob(g, p > .75 ? 0xE04A10 : 0xFF8A18, bx, by, r * .78);
            else if (p < .72) blob(g, p < .4 ? 0xFFFBD8 : 0xFFD850, bx, by, r * .42);
        }
        if (length < REACH - 10) blob(g, (burns / 50 & 1) == 0 ? 0xFF9A20 : 0xFFD850, ox + c * length, oy + s * length, 9 + burns % 3);   // splashes against a wall
    }
}
