package pc;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.microedition.lcdui.Graphics;

/**
 * Men with rocket launchers. From the second level on, some of the gunmen carry a launcher on the shoulder:
 * what they fire is a rocket and not a bullet. It is slower, steers a little and blows up where it hits.
 * The web button catches it (see Sense) and sends it back to the man who fired it.
 */
final class Rockets {
    private Rockets() { }

    static final class Rocket { double x, y, vx, vy; int time, sender, smoke; boolean returned, held; }

    static final List<Rocket> all = new CopyOnWriteArrayList<>();
    private static final List<double[]> smoke = new CopyOnWriteArrayList<>();               // place, age, size
    private static boolean[] launcher = new boolean[0];
    private static Object level;
    private static final int SHOT = 1, EVERY = 3;

    static void clear() { all.clear(); smoke.clear(); }

    static boolean drawing() {
        if (!all.isEmpty() || !smoke.isEmpty()) return true;
        for (boolean b : launcher) if (b) return true;
        return false;
    }

    static boolean has(int i) { return i >= 0 && i < launcher.length && launcher[i]; }

    /** Who carries one: every third of those who shoot at all, at least one in a level. */
    private static void hand(Object map) throws ReflectiveOperationException {
        level = map;
        clear();
        int count = Moves.count(), number = Game.num("ak", 0), shoots = 0;
        launcher = new boolean[count];
        if (number < 2 || Moves.boss()) return;
        for (int i = 0; i < count; i++) {
            if (number < 7 && Moves.kind(i) == 0 || number == 4 && i == 3) continue;
            launcher[i] = shoots++ % EVERY == 0;
        }
    }

    static void step(int ms) throws ReflectiveOperationException {
        Object map = Moves.map();
        if (map != level || Moves.count() != launcher.length) hand(map);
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
            for (int n = 0; n < launcher.length; n++) {
                if (!launcher[n] || !Moves.alive(n) || !Moves.firing(n)) continue;
                int far = px[i] - Moves.placeX(n);
                if (Math.abs(far) > 50 || Math.abs(py[i] - Moves.placeY(n) + 25) > 30 || (speed[0][i] > 0) != Moves.looksRight(n)) continue;
                Rocket r = new Rocket();
                r.x = px[i];
                r.y = py[i];
                r.vx = speed[0][i] > 0 ? 120 : -120;
                r.sender = n;
                all.add(r);
                Game.run("y", i);
                break;
            }
        }
    }

    private static void fly(Rocket r, int ms) throws ReflectiveOperationException {
        r.time += ms;
        int way = r.vx >= 0 ? 1 : -1;
        double fast = Math.min(r.returned ? 460 : 215, Math.abs(r.vx) + ms * (r.returned ? .5 : .11));
        int toX = r.returned ? Moves.placeX(r.sender) : Game.num("bb", 0), toY = r.returned ? Moves.placeY(r.sender) - 28 : Game.num("bf", 0) + Game.num("bh", 50) / 2;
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
            boolean there = Moves.alive(r.sender);                                          // past the others, to the man who fired it
            for (int i = 0; i < Moves.people(); i++) {
                if (!Moves.alive(i) || there && i != r.sender || Math.abs(Moves.placeX(i) - r.x) > 20 || Math.abs(Moves.placeY(i) - 27 - r.y) > 34) continue;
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

    private static void blast(Rocket r) throws ReflectiveOperationException {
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
            for (int i = 0; i < launcher.length && i < Moves.count(); i++)
                if (launcher[i] && Moves.alive(i) && Moves.upright(i)) tube(g, Moves.placeX(i) - left, Moves.placeY(i) - top, Moves.looksRight(i) ? 1 : -1, Moves.doing(i));
            for (Rocket r : all) rocket(g, (int) Math.round(r.x) - left, (int) Math.round(r.y) - top, r.vx >= 0 ? 1 : -1, r.held);
        } catch (ReflectiveOperationException | RuntimeException e) { clear(); launcher = new boolean[0]; }
    }

    /** The launcher on his shoulder; pointed at Spider-Man when he shoots, a little upwards otherwise. */
    private static void tube(Graphics g, int x, int feet, int way, int doing) {
        boolean kneels = doing == 13 || doing == 14, aims = kneels || doing == 11 || doing == 12;
        int y = feet - (kneels ? 25 : aims ? 39 : 42);
        for (int i = -13; i <= 15; i++) {
            int px = x + way * i, py = y - (aims ? 0 : i / 4), wide = i > 12 || i < -11 ? 7 : 5;
            g.setColor(0x14180E);
            g.fillRect(px, py - wide / 2 - 1, 1, wide + 2);
            g.setColor(i > 12 ? 0x2A3020 : i == 5 || i == -5 ? 0x2E3620 : 0x56643A);
            g.fillRect(px, py - wide / 2, 1, wide);
            g.setColor(i > 12 ? 0x46502E : 0x8C9C60);
            g.fillRect(px, py - wide / 2, 1, 1);
        }
        g.setColor(0x14180E);
        g.fillRect(x + way * 3 - 1, y + 3, 3, 5);                                           // the grip
        g.fillRect(x + way * 2 - 1, y - 6, 3, 3);                                           // the sight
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
