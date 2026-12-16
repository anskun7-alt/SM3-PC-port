package pc;

import java.util.ArrayList;
import java.util.List;
import javax.microedition.lcdui.Graphics;

/**
 * A boss is beaten: before the story goes on, Spider-Man dances. He strokes his hair, struts down the street,
 * points to the right and the left, rolls his arms before his chest with his hips pushing to the front on every
 * beat, claps above his head, and with his hands apart up there goes on with his hips, as in the film; he turns
 * once around himself and ends with a look. He has joints for it (see Puppet): nothing jumps from picture to picture.
 * The boss stays on the ground until he is done; the takedown or the web button ends it sooner.
 */
final class Dance {
    private Dance() { }

    // A pose: how long it takes to get there; hips x, y; back (hips, belly, chest) and head; right hand x, y, elbow; left hand; right foot x, y, knee; left foot;
    // how far he is turned to the side (0 = he faces us, 1 = he looks to the right). All of it as Puppet wants it.
    private static final List<double[]> keys = new ArrayList<>();
    private static final List<int[]> marks = new ArrayList<>();                             // time, what, how long
    private static final int WALK = 0, ROLL = 1, SPIN = 2, TURN = 3, AIM = 4;
    private static final double[]
            STAND = {-1, -25, 0, 0, 0, 0, 15, -25, .8, -16, -25, -.8, 13, 3, .5, -14, 3, -.5, 0},
            HAIR_1 = {-3, -24.5, 5, 1, -5, -10, 5, -56, -.9, -10, -28, -1, 13, 3, .4, -14, 3, -.6, 0},
            HAIR_2 = {-4, -24, 7, 2, -8, -16, -3, -59, -.9, -10, -28, -1, 13, 3, .3, -14, 3, -.8, 0},
            HAIR_3 = {1, -25.5, -4, 0, 4, 8, 15, -50, -.5, -10, -28, -1, 13, 3, .6, -14, 3, -.4, 0},
            STEP_A = {0, -24.5, 2, -5, -9, 0, -5, -27, -1, 15, -31, -1, 9, 3, .4, -9, 2, .8, .85},
            PASS_A = {1, -27, 0, -3, -6, 6, 4, -25, -1, 7, -27, -1, 0, 3, .2, 3, -4, 1, .7},
            STEP_B = {0, -24.5, 2, -5, -9, 0, 15, -31, -1, -5, -27, -1, -9, 2, .8, 9, 3, .4, .85},
            PASS_B = {1, -27, 0, -3, -6, 6, 7, -27, -1, 4, -25, -1, 3, -4, 1, 0, 3, .2, .7},
            LOW = {0, -21, 0, 0, 0, 4, 8, -37, 1, -8, -37, -1, 13, 3, 1, -13, 3, -1, 0},
            AIM_R = {-5, -24, -10, 4, 13, 8, 31, -49, 0, -11, -28, -1, 13, 3, .2, -14, 3, -.9, 0},
            BACK = {-6, -22, 26, 14, 0, -4, 14, -38, -1, 14, -38, -1, 10, 3, .7, -9, 3, .9, .75},
            FRONT = {8, -23, -30, -20, -4, 6, 14, -38, -1, 14, -38, -1, 10, 3, 1, -9, 3, .6, .75},
            UP = {0, -25, 0, 0, 0, -2, 10, -67, -.5, -10, -67, .5, 12, 3, .5, -12, 3, -.5, .2},
            CLAP = {0, -22.5, 0, 0, 0, 3, 3, -64, -.9, -3, -64, .9, 12, 3, .9, -12, 3, -.9, .2},
            UP_BACK = {-6, -22, 26, 14, 0, -6, 14, -61, -.6, -13, -62, .6, 10, 3, .7, -9, 3, .9, .7},
            UP_FRONT = {8, -23, -30, -20, -4, 6, 12, -64, -.5, -15, -63, .5, 10, 3, 1, -9, 3, .6, .7},
            COOL = {-3, -24.5, 6, 2, -6, -10, 11, -28, 1, -11, -28, -1, 14, 3, .3, -12, 3, -.7, .1};
    private static int length;

    private static void key(int ms, double[] p) {
        length += ms;
        double turned = p[18];
        keys.add(new double[] {length, p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], p[9], p[10], p[12], p[13], p[15], p[16], p[8], p[11], p[14], p[17],
                6.6 - 2.6 * turned, 4 - 1.7 * turned, 1 - .14 * turned});
    }

    /** The same to his other side. */
    private static double[] other(double[] p) {
        return new double[] {-p[0], p[1], -p[2], -p[3], -p[4], -p[5], -p[9], p[10], -p[11], -p[6], p[7], -p[8], -p[15], p[16], -p[17], -p[12], p[13], -p[14], p[18]};
    }

    private static void mark(int what, int ms) { marks.add(new int[] {length, what, ms}); }
    private static void aim(double[] p, int ms, int holds) { mark(AIM, ms + holds + 60); key(ms, p); key(holds, p); }

    static {
        key(0, STAND);
        key(260, HAIR_1); key(330, HAIR_2); key(200, HAIR_3); key(180, STAND);                // the hair
        mark(WALK, 1240);                                                                  // down the street
        for (int i = 0; i < 2; i++) { key(160, STEP_A); key(150, PASS_A); key(160, STEP_B); key(150, PASS_B); }
        key(170, LOW); aim(AIM_R, 130, 330); key(150, LOW); aim(other(AIM_R), 130, 330);       // you, and you
        key(120, LOW); aim(AIM_R, 110, 130); key(110, LOW); aim(other(AIM_R), 110, 130); key(170, LOW);
        mark(ROLL, 8 * 235 + 60);                                                          // his arms roll before his chest, his hips push to the front on the beat
        for (int i = 0; i < 4; i++) { key(250, BACK); key(220, FRONT); }
        key(260, UP); key(130, CLAP); key(210, UP); key(130, CLAP); key(220, UP);               // the arms go up, he claps twice
        for (int i = 0; i < 4; i++) { key(i == 0 ? 220 : 250, UP_BACK); key(220, UP_FRONT); }      // the hands apart, and the hips again
        key(170, UP); mark(TURN, 0); key(130, CLAP); key(150, UP);
        for (int i = 0; i < 4; i++) { key(i % 2 == 0 ? 190 : 130, UP_BACK); key(130, UP_FRONT); }  // to the other side, twice as fast
        key(160, UP_FRONT);
        key(190, LOW); mark(TURN, 0); mark(SPIN, 460); key(120, STAND); key(340, STAND); key(130, LOW);       // once around himself
        aim(AIM_R, 120, 420); key(240, HAIR_1); key(300, HAIR_2); key(210, HAIR_3); key(260, COOL); key(520, COOL); key(220, STAND);      // and a look
    }
    private static final double[][] POSES = keys.toArray(new double[0][]);
    private static final int WAITS = 3500;
    private static int time = -1, waited, x, y, side, room;
    private static Object done;                                                            // the level it was already danced in
    private static short[] lies;

    static boolean busy() { return time >= 0; }
    static void clear() { time = -1; lies = null; }

    /** The boss lies there and the game would now go on. */
    private static boolean beaten() throws ReflectiveOperationException {
        if (!Moves.boss() || Moves.health()[0] > 0) return false;
        int kind = Game.num("aA", -1), doing = Moves.doing(0);
        return kind == 0 ? doing == 25 : kind == 1 ? doing == 9 : kind == 2 && doing == 48;
    }

    static void step(int ms) throws ReflectiveOperationException {
        if (done == Moves.map() || !Moves.black() || !beaten()) { if (time >= 0) end(); return; }
        short[] clock = Moves.clock();                                                     // his last animation does not come to its end
        int at = Moves.bossClock() * 8;
        if (lies == null) { lies = java.util.Arrays.copyOfRange(clock, at, at + 8); waited = 0; } else System.arraycopy(lies, 0, clock, at, 8);
        if (time < 0) {
            waited += ms;
            if (waited > WAITS) { end(); return; }
            if (waited < 350 || Venom.busy() || Fury.busy() || Sense.busy() || !Venom.stands() || !Art.ready()) return;
            x = Game.num("bb", 0);
            y = Game.num("bc", 0);
            if (!Moves.ground(x, y)) return;
            side = Game.flag("U", false) ? 1 : -1;
            Sense.clear();
            for (room = 0; room < 62 && Moves.ground(x + side * (room + 8), y) && Moves.open(x, x + side * (room + 8), y); ) room += 2;
            time = 0;
            turned = 1;
            Moves.noWeb();
            Game.run("l", Venom.HELD);
            Game.setNum("bk", 0);
        }
        time += ms;
        if (time >= length || time > 600 && Buttons.takedown() || Game.num("aX", 0) != Venom.HELD) { Buttons.used(); end(); return; }
        Moves.noWeb();
        int way = 1;
        double far = 0;
        for (int[] m : marks) {
            if (m[1] == TURN && time >= m[0]) way = -way;
            if (m[1] == WALK) far = Math.max(0, Math.min(1, (time - m[0]) / (double) m[2]));
        }
        turned = way;
        Fury.face(side * way);
        Art.pose(Art.NOBODY);
        Moves.place(x + (int) Math.round(side * far * room), y);
    }

    private static int turned = 1;

    /** He himself. */
    private static void him(Graphics g, int left, int top) {
        double[] v = Puppet.at(POSES, time);
        int head = v[Puppet.SHOULDERS] < 5 ? 229 : v[Puppet.SHOULDERS] < 6 ? 223 : 222, right = 116, other = 116;
        for (int[] m : marks) {
            double p = (time - m[0]) / (double) Math.max(1, m[2]);
            if (p < 0 || p >= 1) continue;
            if (m[1] == ROLL) {                                                            // one fist around the other
                double in = Math.min(1, Math.min(p, 1 - p) * 10), t = (time - m[0]) / 235.0 * Math.PI * 2;
                v[Puppet.HAND_X] += in * 5 * Math.cos(t); v[Puppet.HAND_Y] += in * 5 * Math.sin(t);
                v[Puppet.HAND2_X] -= in * 5 * Math.cos(t); v[Puppet.HAND2_Y] -= in * 5 * Math.sin(t);
            } else if (m[1] == AIM) { if (v[Puppet.HAND_X] > 20) right = 121; if (v[Puppet.HAND2_X] < -20) other = 121; } else if (m[1] == SPIN) {
                double c = Math.cos(2 * Math.PI * p);
                for (int i : new int[] {Puppet.HIPS_X, Puppet.HAND_X, Puppet.HAND2_X, Puppet.FOOT_X, Puppet.FOOT2_X, Puppet.ELBOW, Puppet.ELBOW2, Puppet.KNEE, Puppet.KNEE2, Puppet.SHOULDERS, Puppet.HIPS}) v[i] *= c;
                v[Puppet.WIDE] = .62 + .38 * Math.abs(c);
                head = c < -.4 ? 226 : Math.abs(c) < .4 ? 229 : 222;
            }
        }
        Puppet.draw(g, v, Game.num("bb", 0) - left, y - top, side * turned, head, right, other, true, true);
    }

    private static void end() {
        done = level();
        if (time >= 0 && Game.num("aX", 0) == Venom.HELD) { Fury.face(side); Game.run("l", 0); }
        clear();
    }

    private static Object level() { try { return Moves.map(); } catch (ReflectiveOperationException e) { return null; } }

    /** He, and music in the air. */
    static void draw(Graphics g, int left, int top) {
        if (time >= 0) him(g, left, top);
        if (time < 900) return;
        for (int i = 0; i < 4; i++) {
            int t = (time + i * 310) % 1240, from = i % 2 == 0 ? -1 : 1;
            if (time - t < 800) continue;
            int px = Game.num("bb", 0) - left + from * (20 + i * 5) + (int) (4 * Math.sin(t / 130.0)), py = y - top - 44 - t / 34;
            for (int pass = 0; pass < 2; pass++) {
                int o = pass == 0 ? 1 : 0;
                g.setColor(pass == 0 ? 0x101020 : t > 1000 ? 0x9AA0C0 : 0xFFFFFF);
                g.fillRect(px - o, py + 7 - o, 4 + 2 * o, 3 + 2 * o);
                g.fillRect(px + 3 - o, py - o, 1 + 2 * o, 9 + 2 * o);
                if (i % 2 == 0) g.fillRect(px + 4 - o, py - o, 3 + 2 * o, 2 + 2 * o);
                else { g.fillRect(px + 3 - o, py - o, 8 + 2 * o, 2 + 2 * o); g.fillRect(px + 10 - o, py - o, 1 + 2 * o, 9 + 2 * o); g.fillRect(px + 7 - o, py + 7 - o, 4 + 2 * o, 3 + 2 * o); }
            }
        }
    }
}
