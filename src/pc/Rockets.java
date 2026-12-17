package pc;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.microedition.lcdui.Graphics;

/**
 * What the men with the rocket launchers fire (who they are: see Troopers). A rocket is slower than a bullet,
 * steers a little and blows up where it hits. The web button catches it (see Sense) and sends it back to the
 * man who fired it.
 */
final class Rockets {
    private Rockets() { }

    static final class Rocket { double x, y, vx, vy, turn, smoke; int time, sender; boolean returned, held, lost; }          // lost = he leapt clear of it: it flies on, straight

    static final List<Rocket> all = new CopyOnWriteArrayList<>();
    private static final List<double[]> smoke = new CopyOnWriteArrayList<>();               // place, age, size
    private static Object level;
    private static final int SHOT = 1;

    static void clear() { all.clear(); smoke.clear(); }

    static boolean drawing() {
        return !all.isEmpty() || !smoke.isEmpty();
    }

    /** Where in the game's list the man who fired it is, or -1. */
    static int man(Rocket r) throws ReflectiveOperationException { return Troopers.find(r.sender); }

    static void step(int ms) throws ReflectiveOperationException {
        Object map = Moves.round();
        if (map != level) { level = map; clear(); }
        for (double[] s : smoke) { s[2] += ms; s[1] -= ms * .012; if (s[2] > 520) smoke.remove(s); }
        if (Game.num("U", 0) != 0) return;
        fired();
        for (Rocket r : all) if (!r.held) fly(r, ms);
    }

    /** A man with a launcher has just fired: the game's bullet is taken away and a rocket leaves the tube. */
    private static void fired() throws ReflectiveOperationException {
        short[] px = Moves.flyingX(), py = Moves.flyingY();
        short[][] speed = Moves.flyingSpeed();
        byte[] kind = Moves.flyingKind();
        if (px == null || py == null || speed == null || kind == null) return;
        for (int i = Math.min(Moves.flyingCount(), px.length) - 1; i >= 0; i--) {
            if (kind[i] != SHOT) continue;
            for (int n = 0; n < Moves.count(); n++) {
                if (!Troopers.is(n) || !Moves.alive(n) || !Moves.firing(n)) continue;
                int far = px[i] - Moves.placeX(n);
                if (Math.abs(far) > 50 || Math.abs(py[i] - Moves.placeY(n) + 25) > 30 || (speed[0][i] > 0) != Moves.looksRight(n)) continue;
                Rocket r = new Rocket();
                r.x = px[i];
                r.y = Moves.placeY(n) - (Moves.doing(n) >= 13 ? KNEELS : AIMS);
                r.vx = speed[0][i] > 0 ? 95 : -95;
                r.vy = 14;                                                                 // pushed out of the tube, it sinks a little; then the engine lights
                r.turn = r.vx > 0 ? 0 : Math.PI;
                r.sender = Moves.clockOf(n);
                all.add(r);
                Game.run("y", i);
                break;
            }
        }
    }

    private static void fly(Rocket r, int ms) throws ReflectiveOperationException {
        r.time += ms;
        int man = man(r);
        int way = r.vx >= 0 ? 1 : -1;
        boolean burns = r.returned || r.time > LIGHTS;
        double fast = Math.hypot(r.vx, r.vy), s = ms / 1000.0;
        fast = Math.min(r.returned ? 460 : 235, fast + (burns ? ms * (r.returned ? .5 : .2) : 0));
        int toX = r.returned ? man < 0 ? (int) r.x + way * 300 : Moves.placeX(man) : Game.num("bb", 0), toY = r.returned ? man < 0 ? (int) r.y : Moves.placeY(man) - 28 : Game.num("bf", 0) + Game.num("bh", 50) / 2;
        // it turns into the bend, never at once: how far up or down its nose points, and how quickly that changes
        double rest = way * (toX - r.x), pitch = Math.atan2(r.vy, Math.abs(r.vx)), most = r.returned ? .95 : .24;
        double want = rest > 12 && !r.lost ? Math.max(-most, Math.min(most, Math.atan2(toY - r.y, rest))) : pitch, quick = (r.returned ? 6 : burns ? 1.1 : 0) * s;
        pitch += Math.max(-quick, Math.min(quick, (want - pitch) * Math.min(1, ms / (r.returned ? 60.0 : 160.0))));
        r.vx = way * Math.cos(pitch) * fast;
        r.vy = Math.sin(pitch) * fast;
        r.turn += Math.IEEEremainder(Math.atan2(r.vy, r.vx) - r.turn, Math.PI * 2) * Math.min(1, ms / 45.0);
        double fromX = r.x, fromY = r.y;
        r.x += r.vx * s;
        r.y += r.vy * s;
        for (r.smoke += burns ? fast * s : 0; r.smoke >= GAP; r.smoke -= GAP) {               // the same distance between the puffs, however fast it is
            double p = fast * s <= 0 ? 1 : Math.max(0, 1 - r.smoke / (fast * s)), wave = Math.sin((r.time + p * ms) / 55.0) * 1.3;
            smoke.add(new double[] {fromX + (r.x - fromX) * p - Math.cos(r.turn) * 12 - Math.sin(r.turn) * wave, fromY + (r.y - fromY) * p - Math.sin(r.turn) * 12 + Math.cos(r.turn) * wave, (1 - p) * ms, 2.2 + (int) (r.time / 30 + p * 7) % 3 * .5});
        }
        if (r.time > 5000) { all.remove(r); return; }
        if (r.returned) {
            boolean there = man >= 0 && Moves.alive(man);                                          // past the others, to the man who fired it
            for (int i = 0; i < Moves.people(); i++) {
                if (!Moves.alive(i) || there && i != man || Math.abs(Moves.placeX(i) - r.x) > 20 || Math.abs(Moves.placeY(i) - 27 - r.y) > 34) continue;
                blast(r);
                return;
            }
        } else if (!r.lost && r.x > Game.num("be", 0) - 3 && r.x < Game.num("be", 0) + Game.num("bg", 0) + 3 && r.y > Game.num("bf", 0) - 2 && r.y < Game.num("bf", 0) + Game.num("bh", 0) + 2
                && !Game.ask("h", false) && !Game.ask("j", false)) {
            blast(r);
            Moves.hurt();
            return;
        }
        if (r.time > 60 && Moves.solid((int) r.x + way * 6, (int) r.y)) blast(r);
    }

    static void blast(Rocket r) throws ReflectiveOperationException {
        all.remove(r);
        int x = (int) r.x, y = (int) r.y;
        Moves.explosion(x, y);
        burst(x, y);
        Game.run("g", 4);
        Game.run("x", 280);
        if (!r.returned) return;
        for (int i = 0; i < Moves.people(); i++)                                             // whoever stands there
            if (Moves.alive(i) && Math.abs(Moves.placeX(i) - x) < 62 && Math.abs(Moves.placeY(i) - 25 - y) < 45) Moves.struck(i, r.vx >= 0 ? 1 : -1, true);
    }

    /** Fire and smoke, about as wide as it hurts. */
    static void burst(int x, int y) throws ReflectiveOperationException {
        Moves.explosion(x - 9, y - 10);
        Moves.explosion(x + 10, y - 5);
        for (int i = 0; i < 22; i++) { double a = i * 2.4, r = 5 + i * 1.9; smoke.add(new double[] {x + Math.cos(a) * r, y - 4 + Math.sin(a) * r * .75, -i * 11, 9 - i * .2, 1}); }
    }

    private static final int LIGHTS = 130;
    private static final double GAP = 4.5;

    // ---- what is seen -----------------------------------------------------------------------------

    static void draw(Graphics g, int left, int top) {
        try {
            for (double[] s : smoke) {
                if (s[2] < 0) continue;
                int size = (int) Math.round(s[3] * (1 + s[2] / 260) * Math.min(1, (560 - s[2]) / 200)), x = (int) s[0] - left - size / 2, y = (int) s[1] - top - size / 2;
                boolean fire = s.length > 4;
                g.setColor(fire && s[2] < 70 ? 0xFFFFE0 : fire && s[2] < 150 ? 0xFFC040 : fire && s[2] < 240 ? 0xF07020 : fire && s[2] < 310 ? 0xA83820 : s[2] < 90 ? 0xE8D8B0 : s[2] < 260 ? 0xA8A8B2 : 0x6E6E7C);
                if (size < 1) continue;
                int corner = Math.max(1, size / 4);
                g.fillRect(x + corner, y, Math.max(1, size - 2 * corner), size);
                g.fillRect(x, y + corner, size, Math.max(1, size - 2 * corner));
                if (corner > 1) g.fillRect(x + corner / 2, y + corner / 2, size - corner / 2 * 2, size - corner / 2 * 2);
            }
            for (Rocket r : all) {
                turned(g, r.x - left, r.y - top, r.turn, !r.held && (r.returned || r.time > LIGHTS) ? 1 + (int) Math.min(6, (r.time - (r.returned ? 0 : LIGHTS)) / 40) : 0);
            }
        } catch (RuntimeException e) { clear(); }
    }

    private static final int AIMS = 51, KNEELS = 40;                                        // how high the launcher lies on his shoulder

    /** The launcher, 52 wide and 18 high, its mouth to the right. */
    static java.awt.image.BufferedImage tube(Graphics g) {
        if (tube == null || tubeFor != g.detail()) { tubeFor = g.detail(); tube = g.render(52, 18, Rockets::paint); }
        return tube;
    }

    private static java.awt.image.BufferedImage tube;
    private static int tubeFor;

    /** The launcher, mouth to the right, its middle at 26, 9: dark steel, orange rings, the rocket's red nose looks out. */
    private static void paint(Graphics g) {
        for (int i = -23; i <= 22; i++) {
            int x = 26 + i, half = i < -20 ? 5 : i < -17 ? 4 : i > 16 ? 4 : 3;
            g.setColor(0x07090D);
            g.fillRect(x, 9 - half - 1, 1, half * 2 + 3);
            boolean ring = i >= -13 && i <= -12 || i >= 12 && i <= 13;
            g.setColor(ring ? 0xE07A18 : 0x2C3440);
            g.fillRect(x, 9 - half, 1, half * 2 + 1);
            g.setColor(ring ? 0xFFB050 : 0x66748A);
            g.fillRect(x, 9 - half, 1, 2);
            g.setColor(ring ? 0xA04A08 : 0x161B24);
            g.fillRect(x, 9 + half - 1, 1, 2);
        }
        g.setColor(0xC4342A);
        g.fillRect(49, 7, 2, 5);
        g.setColor(0xF07A5A);
        g.fillRect(49, 7, 2, 1);
        g.setColor(0x07090D);
        g.fillRect(31, 13, 3, 5);                                                          // the grip
        g.fillRect(22, 13, 3, 4);
        g.fillRect(29, 1, 8, 4);                                                           // the sight
        g.setColor(0xFF8A1C);
        g.fillRect(35, 2, 2, 2);
    }

    /** Its nose points the way it goes. turn 0 = to the right; the light stays on its upper side. fire: how long the flame is, 0 = none. */
    private static void turned(Graphics g, double x, double y, double turn, int fire) {
        int way = Math.cos(turn) < 0 ? -1 : 1;
        double t = way > 0 ? turn : turn - Math.PI;
        java.awt.image.BufferedImage p = g.render(60, 16, on -> rocket(on, 30, 8, way, fire));
        g.hang(p, x + Math.sin(t) * 8, y - Math.cos(t) * 8, 60, 16, t);
    }

    private static void rocket(Graphics g, int x, int y, int way, int fire) {
        for (int i = -8; i <= 9; i++) {
            int px = x + way * i, half = i > 7 ? 0 : i > 5 ? 1 : 2;
            g.setColor(0x1A1A24);
            g.fillRect(px, y - half - 1, 1, half * 2 + 3);
            g.setColor(i > 3 ? 0xC4342A : i == -2 ? 0xC4342A : 0x9C9CAA);
            g.fillRect(px, y - half, 1, half * 2 + 1);
            g.setColor(i > 3 ? 0xF07A5A : 0xECECF4);
            g.fillRect(px, y - half, 1, 1);
        }
        g.setColor(0x3A3A48);
        for (int i = 0; i < 4; i++) { g.fillRect(x - way * (8 - i), y - 5 + i, 1, 2); g.fillRect(x - way * (8 - i), y + 4 - i, 1, 2); }
        if (fire <= 0) return;
        double beat = System.currentTimeMillis() / 38.0;
        int flame = (int) Math.round(3 + fire * 1.6 + Math.sin(beat) * 1.6 + Math.sin(beat * 2.3));
        for (int i = 0; i < flame; i++) {
            int half = (flame - i) * 2 / flame;
            g.setColor(i < 3 ? 0xFFF2B0 : i < flame - 3 ? 0xFFB030 : 0xE85A20);
            g.fillRect(x - way * (9 + i), y - half, 1, half * 2 + 1);
        }
    }
}
