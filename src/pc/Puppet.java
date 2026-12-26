package pc;

import java.awt.image.BufferedImage;
import javax.microedition.lcdui.Graphics;

/**
 * Spider-Man with joints. The game has one fixed picture for every pose; for the moves that need more than that
 * (the suplex, the dance) he is put together from the game's own small pieces - head, chest, belly, hips, arms,
 * legs, fists - and every joint turns freely, so that he glides from pose to pose. A pose says where his hips,
 * hands and feet are and how his back is bent; knees and elbows follow from that.
 */
final class Puppet {
    private Puppet() { }

    /** What a pose is made of, in this order; the first number is the time (thousandths of a second). From his feet, looking right, up is minus. */
    static final int TIME = 0, HIPS_X = 1, HIPS_Y = 2, BELLY = 3, WAIST = 4, CHEST = 5, HEAD = 6, HAND_X = 7, HAND_Y = 8, HAND2_X = 9, HAND2_Y = 10,
            FOOT_X = 11, FOOT_Y = 12, FOOT2_X = 13, FOOT2_Y = 14, ELBOW = 15, ELBOW2 = 16, KNEE = 17, KNEE2 = 18, SHOULDERS = 19, HIPS = 20, WIDE = 21, SIZE = 22;

    private static final int THIGH = 1, SHIN = 14, SHOE = 54, UPPER = 89, FORE = 100, FIST = 116, PELVIS = 139, BODY = 140, TOP = 141;
    private static final double LEG = 15.5, ARM = 11, FOREARM = 13;

    /** The pose at that time: an even curve through all of them. A pose whose number stands in hard is hit at full speed and he stops dead. */
    static double[] at(double[][] poses, double time, int... hard) {
        int n = 0;
        while (n < poses.length - 2 && poses[n + 1][TIME] <= time) n++;
        double[] a = poses[n], b = poses[n + 1], v = new double[SIZE];
        double long_ = b[TIME] - a[TIME], p = Math.max(0, Math.min(1, (time - a[TIME]) / long_)), q = p * p, r = q * p;
        for (int i = 1; i < SIZE; i++) {
            double out = slope(poses, n, i, hard, false) * long_, in = slope(poses, n + 1, i, hard, true) * long_;
            v[i] = (2 * r - 3 * q + 1) * a[i] + (r - 2 * q + p) * out + (3 * q - 2 * r) * b[i] + (r - q) * in;
        }
        v[TIME] = time;
        return v;
    }

    private static double slope(double[][] poses, int n, int i, int[] hard, boolean comes) {
        for (int h : hard) if (h == n) return comes ? 1.5 * (poses[n][i] - poses[n - 1][i]) / (poses[n][TIME] - poses[n - 1][TIME]) : 0;
        if (n == 0 || n == poses.length - 1) return 0;
        double before = (poses[n][i] - poses[n - 1][i]) / (poses[n][TIME] - poses[n - 1][TIME]), after = (poses[n + 1][i] - poses[n][i]) / (poses[n + 1][TIME] - poses[n][TIME]);
        if (before * after <= 0) return 0;                                                  // the far end of a swing
        return 2 * before * after / (before + after);
    }

    /** How often he was drawn with joints since the last picture, and how: for the checks. */
    static int drawn;
    static double[] pose;
    static double atX, atY;

    private static Graphics g;
    private static double ox, oy;
    private static int side;

    /** him: everything but the near arm; arm: the near arm (it lies over whoever he holds). head: which of the game's heads, hand: which hand. */
    static void draw(Graphics on, double[] v, double x, double feet, int way, int head, int hand, boolean him, boolean arm) { draw(on, v, x, feet, way, head, hand, hand, him, arm); }
    static void draw(Graphics on, double[] v, double x, double feet, int way, int head, int hand, int hand2, boolean him, boolean arm) {
        g = on; ox = x; oy = feet; side = way;
        if (him && arm && on.onScreen() && Glide.move(on, 2, 0, rig(on, v, way, head, hand, hand2), x, feet, 0)) return;      // he glides into it
        if (him) { drawn++; pose = v; atX = x; atY = feet; }
        double[] hips = {v[HIPS_X], v[HIPS_Y]}, low = go(hips, v[BELLY], 3.5), belly = go(low, v[WAIST], 3.5), high = go(belly, v[WAIST], 3.5),
                chest = go(high, v[CHEST], 6), neck = go(chest, v[CHEST], 5), face = go(neck, v[HEAD], 2.8);
        double[] shoulder = go(go(chest, v[CHEST], 1.5), v[CHEST] + 90, v[SHOULDERS]), shoulder2 = go(go(chest, v[CHEST], 1.5), v[CHEST] - 90, v[SHOULDERS]);
        double[] hip = go(go(hips, v[BELLY], -1), v[BELLY] + 90, v[HIPS]), hip2 = go(go(hips, v[BELLY], -1), v[BELLY] - 90, v[HIPS]);
        if (him) {
            arm(shoulder2, v[HAND2_X], v[HAND2_Y], v[ELBOW2], hand2);
            leg(hip2, v[FOOT2_X], v[FOOT2_Y], v[KNEE2], -1);
            leg(hip, v[FOOT_X], v[FOOT_Y], v[KNEE], 1);
            middle(PELVIS, hips, v[BELLY], v[WIDE]);
            middle(BODY, belly, v[WAIST], v[WIDE]);
            middle(TOP, chest, v[CHEST], v[WIDE]);
            middle(head, face, v[HEAD], 1);
        }
        if (arm) arm(shoulder, v[HAND_X], v[HAND_Y], v[ELBOW], hand);
    }

    /** The same figure as a skeleton (see Glide). */
    static Glide.Rig rig(Graphics on, double[] v, int way, int head, int hand, int hand2) {
        Graphics was = g;
        g = on;
        Glide.Rig r = Glide.figure();
        double[] hips = {v[HIPS_X], v[HIPS_Y]}, low = go(hips, v[BELLY], 3.5), belly = go(low, v[WAIST], 3.5), high = go(belly, v[WAIST], 3.5),
                chest = go(high, v[CHEST], 6), neck = go(chest, v[CHEST], 5), face = go(neck, v[HEAD], 2.8);
        double[] root = go(chest, v[CHEST], 1.5), foot = go(hips, v[BELLY], -1);
        limbArm(r, 1, go(root, v[CHEST] - 90, v[SHOULDERS]), v[HAND2_X], v[HAND2_Y], v[ELBOW2], hand2);
        limbLeg(r, 3, go(foot, v[BELLY] - 90, v[HIPS]), v[FOOT2_X], v[FOOT2_Y], v[KNEE2], -1);
        limbLeg(r, 2, go(foot, v[BELLY] + 90, v[HIPS]), v[FOOT_X], v[FOOT_Y], v[KNEE], 1);
        Glide.body(on, r, 0, PELVIS, hips[0], hips[1], Math.toRadians(v[BELLY]));
        Glide.body(on, r, 1, BODY, belly[0], belly[1], Math.toRadians(v[WAIST]));
        Glide.body(on, r, 2, TOP, chest[0], chest[1], Math.toRadians(v[CHEST]));
        Glide.body(on, r, 3, head, face[0], face[1], Math.toRadians(v[HEAD]));
        limbArm(r, 0, go(root, v[CHEST] + 90, v[SHOULDERS]), v[HAND_X], v[HAND_Y], v[ELBOW], hand);
        g = was;
        return way < 0 ? Glide.mirror(r) : r;
    }

    private static void limbArm(Glide.Rig r, int limb, double[] from, double x, double y, double bent, int hand) {
        double[] e = joint(from, x, y, ARM, FOREARM, bent), to = end(from, x, y, ARM + FOREARM);
        double along = Math.toDegrees(Math.atan2(to[0] - e[0], e[1] - to[1]));
        Glide.limb(g, r, limb, UPPER, FORE, hand, 0, from, e, to, go(to, along, hand == 121 ? 3 : 1), hand == 121 ? Math.toRadians(along - 90) : 0);
    }

    private static void limbLeg(Glide.Rig r, int limb, double[] from, double x, double y, double bent, int toe) {
        double[] k = joint(from, x, y, LEG, LEG, bent), to = end(from, x, y, 2 * LEG);
        BufferedImage p = Webs.picture(g, SHOE);
        Glide.limb(g, r, limb, THIGH, SHIN, SHOE, toe > 0 ? 2 : 0, from, k, to, new double[] {to[0] + toe * 1.5, to[1] - .5 + (p == null ? 2 : high(p) / 2)}, 0);
    }

    /** The near shoulder in that pose, in the numbers of the pose (he looks right). */
    static double[] shoulder(double[] v) {
        double[] hips = {v[HIPS_X], v[HIPS_Y]}, chest = go(go(go(go(hips, v[BELLY], 3.5), v[WAIST], 3.5), v[WAIST], 3.5), v[CHEST], 6);
        return go(go(chest, v[CHEST], 1.5), v[CHEST] + 90, v[SHOULDERS]);
    }

    /** Where the near hand really is in that pose (an arm is only so long), in the numbers of the pose. */
    static double[] hand(double[] v) { return end(shoulder(v), v[HAND_X], v[HAND_Y], ARM + FOREARM + 2); }

    private static double[] go(double[] from, double turn, double far) {
        double t = Math.toRadians(turn);
        return new double[] {from[0] + Math.sin(t) * far, from[1] - Math.cos(t) * far};
    }

    private static void arm(double[] from, double x, double y, double bent, int hand) {
        double[] e = joint(from, x, y, ARM, FOREARM, bent), to = end(from, x, y, ARM + FOREARM);
        bone(FORE, e, to, 1);
        bone(UPPER, from, e, 1.5);
        double along = Math.toDegrees(Math.atan2(to[0] - e[0], e[1] - to[1]));
        middle(hand, go(to, along, hand == 121 ? 3 : 1), hand == 121 ? along - 90 : 0, 1);
    }

    private static void leg(double[] from, double x, double y, double bent, int toe) {
        double[] k = joint(from, x, y, LEG, LEG, bent), to = end(from, x, y, 2 * LEG);
        bone(SHIN, k, to, 1.5);
        bone(THIGH, from, k, 1.5);
        BufferedImage p = Webs.picture(g, SHOE);
        if (p != null) g.hang(p, ox + side * (to[0] + toe * 1.5), oy + to[1] - .5, -side * toe * wide(p), high(p), 0);
    }

    private static double[] end(double[] from, double x, double y, double longest) {
        double far = Math.hypot(x - from[0], y - from[1]), part = far > longest ? longest / far : 1;
        return new double[] {from[0] + (x - from[0]) * part, from[1] + (y - from[1]) * part};
    }

    /** The knee or the elbow. bent: 1 or -1 = to which side, in between = partly towards us, the limb looks shorter. */
    private static double[] joint(double[] from, double x, double y, double a, double b, double bent) {
        double[] to = end(from, x, y, a + b);
        double dx = to[0] - from[0], dy = to[1] - from[1], far = Math.max(.1, Math.hypot(dx, dy)), along = Math.max(0, Math.min(far, (a * a - b * b + far * far) / (2 * far))), out = Math.sqrt(Math.max(0, a * a - along * along)) * bent;
        return new double[] {from[0] + dx / far * along + dy / far * out, from[1] + dy / far * along - dx / far * out};
    }

    private static double wide(BufferedImage p) { return p.getWidth() / (double) g.detail(); }
    private static double high(BufferedImage p) { return p.getHeight() / (double) g.detail(); }

    private static void bone(int piece, double[] from, double[] to, double over) {
        BufferedImage p = Webs.picture(g, piece);
        if (p == null) return;
        double dx = to[0] - from[0], dy = to[1] - from[1], far = Math.hypot(dx, dy), turn = Math.atan2(-dx, dy);
        double ux = far < .01 ? 0 : dx / far, uy = far < .01 ? 1 : dy / far;
        g.hang(p, ox + side * (from[0] - ux * over), oy + from[1] - uy * over, side * wide(p), far + 2 * over, side * turn);
    }

    private static void middle(int piece, double[] at, double turn, double wide) {
        BufferedImage p = Webs.picture(g, piece);
        if (p == null) return;
        double[] top = go(at, turn, high(p) / 2);
        g.hang(p, ox + side * top[0], oy + top[1], side * wide(p) * wide, high(p), side * Math.toRadians(turn));
    }
}
