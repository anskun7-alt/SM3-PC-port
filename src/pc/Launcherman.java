package pc;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.microedition.lcdui.Graphics;

/**
 * The man with the rocket launcher has joints, like Spider-Man in his new moves (see Puppet), so that he carries
 * it as one does: on the shoulder, one hand at the grip and one in front, down on one knee to fire it. He is put
 * together from the game's own small pieces of its big men. Lying or falling he is drawn by the game.
 */
final class Launcherman {
    private Launcherman() { }

    private static final int THIGH = 2, SHIN = 15, PELVIS = 27, SHOE = 41, UPPER = 49, FORE = 66, HAND = 75, BODY = 109, HEAD = 125;
    private static final Map<Integer, double[]> sizes = new HashMap<>();
    private static final Map<Integer, BufferedImage> pictures = new HashMap<>();
    private static int made;
    private static Object[] from;
    private static Graphics g;
    private static double ox, oy;
    private static int side;

    /** The game is about to draw him, showing this picture of its own. True: he is drawn already. */
    static boolean draw(Graphics on, int clock, int picture, int x, int feet, int way) throws ReflectiveOperationException {
        if ((way & 1) != 0 || picture >= 84) return false;
        if (made != on.detail() || from != Game.pictures("v")) { made = on.detail(); from = Game.pictures("v"); pictures.clear(); sizes.clear(); }
        g = on; ox = x; oy = feet; side = (way & 2) != 0 ? -1 : 1;
        int colour = g.getColor();
        boolean aims = picture >= 31 && picture <= 46, kneels = picture >= 47 && picture <= 63, blow = picture >= 64, walks = picture >= 8 && picture < 30;
        double phase = walks ? picture % 10 / 10.0 * Math.PI * 2 : 0, step = walks ? Math.sin(phase) : 0, breath = walks ? Math.abs(Math.cos(phase)) : 0;
        double swing = blow ? Math.min(1, (picture - 64) / 12.0) : 0, hips = kneels ? -22 : -33 - breath, lean = kneels ? 4 : aims ? 5 : blow ? -8 + 26 * swing : 2;
        double tilt = blow ? -1.1 + 1.5 * swing : aims || kneels ? 0 : -.42;               // carried with the mouth up
        double[] e = eased(clock, new double[] {hips, lean, tilt, -10 - step * 9, walks ? -5 * Math.max(0, -Math.cos(phase)) : 0, 10 + step * 9, walks ? -5 * Math.max(0, Math.cos(phase)) : 0, kneels ? 1 : 0, aims || kneels ? 2 : 0});
        hips = e[0]; lean = e[1]; tilt = e[2];
        double[] hip = {0, hips}, chest = go(hip, lean, 10), neck = go(hip, lean, 19), head = {neck[0] + e[8], neck[1] - 4}, shoulder = go(hip, lean, 15);
        double hx = shoulder[0] + 1, hy = shoulder[1] - 3, c = Math.cos(tilt), s = Math.sin(tilt);
        arm(new double[] {shoulder[0] + 2, shoulder[1] + 1}, hx + c * 19, hy + s * 19 + 3);                 // the far arm, in front
        if (e[7] > .5) { leg(hip, -13, -1, new double[] {-11, -9}); leg(hip, 13, 0, new double[] {14, -17}); }
        else { leg(hip, e[3], e[4], null); leg(hip, e[5], e[6], null); }
        middle(PELVIS, new double[] {hip[0], hip[1] - 1}, 0);
        middle(BODY, chest, lean);
        double t = side * tilt;
        g.hang(Rockets.tube(on), x + side * hx + Math.sin(t) * 9, feet + hy - Math.cos(t) * 9, side * 52, 18, t);
        middle(HEAD, head, 0);
        arm(new double[] {shoulder[0] - 2, shoulder[1] + 2}, hx + c * 7 + s * 3, hy + s * 7 + c * 5);         // the near one, at the grip
        g.setColor(colour);
        return true;
    }

    private static final Map<Integer, double[]> last = new HashMap<>();

    /** Not from one posture to the next in one go: he moves there (the last number: when that was). */
    private static double[] eased(int clock, double[] to) {
        double[] was = last.get(clock), v = java.util.Arrays.copyOf(to, to.length + 1);
        int now = Others.now();
        v[to.length] = now;
        if (was != null && now - was[to.length] >= 0 && now - was[to.length] < 400) {
            double part = 1 - Math.exp(-(now - was[to.length]) / 38.0);
            for (int i = 0; i < to.length; i++) v[i] = was[i] + (to[i] - was[i]) * part;
        }
        last.put(clock, v);
        return v;
    }

    private static double[] go(double[] from, double turn, double far) { double t = Math.toRadians(turn); return new double[] {from[0] + Math.sin(t) * far, from[1] - Math.cos(t) * far}; }

    private static void arm(double[] from, double x, double y) {
        double[] to = {x, y}, e = joint(from, to, 11, 11, 1);
        bone(UPPER, from, e, 2);
        bone(FORE, e, to, 2);
        middle(HAND, to, 0);
    }

    private static void leg(double[] hip, double x, double y, double[] knee) {
        double[] to = {x, y - 5}, k = knee != null ? knee : joint(hip, to, 15, 15, -1);
        bone(SHIN, k, to, 3);
        bone(THIGH, hip, k, 3);
        BufferedImage p = picture(SHOE);
        double[] s = sizes.get(SHOE);
        if (p != null) g.hang(p, ox + side * (x + 2), oy + y - s[1] + 1, side * s[0], s[1], 0);
    }

    /** The elbow (bent 1: down) or the knee (-1: forward). */
    private static double[] joint(double[] a, double[] b, double first, double second, double bent) {
        double dx = b[0] - a[0], dy = b[1] - a[1], far = Math.max(.1, Math.hypot(dx, dy)), along = Math.min(far, (first * first - second * second + far * far) / (2 * far));
        double out = Math.sqrt(Math.max(0, first * first - along * along)) * bent;
        return new double[] {a[0] + dx / far * along - dy / far * out, a[1] + dy / far * along + dx / far * out};
    }

    private static BufferedImage picture(int n) {
        BufferedImage p = pictures.get(n);
        if (p != null) return p;
        try {
            int[] r = Game.measure(from[n]);
            sizes.put(n, new double[] {r[2], r[3]});
            pictures.put(n, p = Troopers.piece(g, n, r[2], r[3], -r[0], -r[1]));
            return p;
        } catch (ReflectiveOperationException | RuntimeException e) { return null; }
    }

    private static void bone(int n, double[] a, double[] b, double over) {
        BufferedImage p = picture(n);
        if (p == null) return;
        double dx = b[0] - a[0], dy = b[1] - a[1], far = Math.hypot(dx, dy), turn = Math.atan2(-dx, dy), ux = far < .01 ? 0 : dx / far, uy = far < .01 ? 1 : dy / far;
        g.hang(p, ox + side * (a[0] - ux * over), oy + a[1] - uy * over, side * sizes.get(n)[0], far + 2 * over, side * turn);
    }

    private static void middle(int n, double[] at, double turn) {
        BufferedImage p = picture(n);
        if (p == null) return;
        double[] s = sizes.get(n), top = go(at, turn, s[1] / 2);
        g.hang(p, ox + side * top[0], oy + top[1], side * s[0], s[1], side * Math.toRadians(turn));
    }
}
