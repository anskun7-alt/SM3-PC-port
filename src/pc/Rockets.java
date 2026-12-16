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

    static final class Rocket { double x, y, vx, vy, turn; int time, sender, smoke; boolean returned, held; }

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
                r.vx = speed[0][i] > 0 ? 120 : -120;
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
        double fast = Math.min(r.returned ? 460 : 215, Math.abs(r.vx) + ms * (r.returned ? .5 : .11));
        int toX = r.returned ? man < 0 ? (int) r.x + way * 300 : Moves.placeX(man) : Game.num("bb", 0), toY = r.returned ? man < 0 ? (int) r.y : Moves.placeY(man) - 28 : Game.num("bf", 0) + Game.num("bh", 50) / 2;
        double rest = way * (toX - r.x), want = rest > 12 ? (toY - r.y) / rest * fast : r.vy, most = fast * (r.returned ? 1.2 : .22);
        want = Math.max(-most, Math.min(most, want));
        r.vy += (want - r.vy) * Math.min(1, ms * (r.returned ? .02 : .004));
        r.vx = way * fast;
        r.x += r.vx * ms / 1000;
        r.y += r.vy * ms / 1000;
        r.smoke += ms;
        if (r.smoke > 34) { r.smoke = 0; smoke.add(new double[] {r.x - way * 10, r.y, 0, 2 + r.time % 3}); }
        if (r.time > 5000) { all.remove(r); return; }
        if (r.returned) {
            boolean there = man >= 0 && Moves.alive(man);                                          // past the others, to the man who fired it
            for (int i = 0; i < Moves.people(); i++) {
                if (!Moves.alive(i) || there && i != man || Math.abs(Moves.placeX(i) - r.x) > 20 || Math.abs(Moves.placeY(i) - 27 - r.y) > 34) continue;
                blast(r);
                return;
            }
        } else if (r.x > Game.num("be", 0) - 3 && r.x < Game.num("be", 0) + Game.num("bg", 0) + 3 && r.y > Game.num("bf", 0) - 2 && r.y < Game.num("bf", 0) + Game.num("bh", 0) + 2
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
        Moves.explosion(x - 9, y - 10);
        Moves.explosion(x + 10, y - 5);
        for (int i = 0; i < 16; i++) smoke.add(new double[] {x + (i * 37 % 46) - 23, y - (i * 23 % 38) + 14, -i * 14, 5 + i * 5 % 6, 1});
        Game.run("g", 4);
        Game.run("x", 280);
        if (!r.returned) return;
        for (int i = 0; i < Moves.people(); i++)                                             // whoever stands there
            if (Moves.alive(i) && Math.abs(Moves.placeX(i) - x) < 62 && Math.abs(Moves.placeY(i) - 25 - y) < 45) Moves.struck(i, r.vx >= 0 ? 1 : -1, true);
    }

    // ---- what is seen -----------------------------------------------------------------------------

    static void draw(Graphics g, int left, int top) {
        try {
            for (double[] s : smoke) {
                if (s[2] < 0) continue;
                int size = (int) Math.round(s[3] * (1 + s[2] / 260)), x = (int) s[0] - left - size / 2, y = (int) s[1] - top - size / 2;
                boolean fire = s.length > 4;
                g.setColor(fire && s[2] < 70 ? 0xFFFFE0 : fire && s[2] < 150 ? 0xFFC040 : fire && s[2] < 240 ? 0xF07020 : fire && s[2] < 310 ? 0xA83820 : s[2] < 90 ? 0xE8D8B0 : s[2] < 260 ? 0xA8A8B2 : 0x6E6E7C);
                if (s[2] > 380) size = Math.max(1, size / 2);
                int corner = Math.max(1, size / 4);
                g.fillRect(x + corner, y, Math.max(1, size - 2 * corner), size);
                g.fillRect(x, y + corner, size, Math.max(1, size - 2 * corner));
                if (corner > 1) g.fillRect(x + corner / 2, y + corner / 2, size - corner / 2 * 2, size - corner / 2 * 2);
            }
            for (Rocket r : all) {
                if (r.held) turned(g, r.x - left, r.y - top, r.turn);
                else rocket(g, (int) Math.round(r.x) - left, (int) Math.round(r.y) - top, r.vx >= 0 ? 1 : -1, false);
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

    /** On the web: its nose points the way it goes. turn 0 = to the right. */
    private static void turned(Graphics g, double x, double y, double turn) {
        java.awt.image.BufferedImage p = g.render(28, 16, on -> rocket(on, 14, 8, 1, true));
        g.hang(p, x + Math.sin(turn) * 8, y - Math.cos(turn) * 8, 28, 16, turn);
    }

    private static void rocket(Graphics g, int x, int y, int way, boolean held) {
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
        if (held) return;
        int beat = (int) (System.currentTimeMillis() / 45 % 3), flame = 6 + beat * 2;
        for (int i = 0; i < flame; i++) {
            int half = (flame - i) * 2 / flame;
            g.setColor(i < 3 ? 0xFFF2B0 : i < flame - 3 ? 0xFFB030 : 0xE85A20);
            g.fillRect(x - way * (9 + i), y - half, 1, half * 2 + 1);
        }
    }
}
