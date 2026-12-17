package pc;

import java.io.ByteArrayInputStream;
import java.util.Random;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;

/** People who scream somewhere between the houses. Made here out of voices, nothing recorded: one hears them, one does not see them. */
final class Screams {
    private Screams() { }

    private static final int RATE = 22050, LONG = 7600;
    private static volatile byte[] wave;
    private static volatile boolean making;
    private static Player player;

    /** Makes the sound beforehand, beside the game, so that nothing halts when it is needed. */
    static void ready() {
        if (wave != null || making) return;
        making = true;
        Thread t = new Thread(() -> { try { wave = make(); } catch (RuntimeException e) { Home.log("screams", e); } }, "screams");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    static void start() {
        stop();
        byte[] w = wave;
        if (w == null) { ready(); return; }
        try {
            player = Manager.createPlayer(new ByteArrayInputStream(w), "audio/x-wav");
            player.start();
        } catch (Exception e) { Home.log("screams", e); player = null; }
    }

    static void stop() {
        Player p = player;
        player = null;
        if (p == null) return;
        try { p.stop(); p.close(); } catch (Exception e) { /* it had ended by itself */ }
    }

    static byte[] make() {
        int n = RATE * LONG / 1000;
        double[] all = new double[n];
        Random r = new Random(11);
        for (int v = 0; v < 24; v++) {
            boolean woman = v % 3 != 0;
            double at = v < 4 ? .1 + v * .16 : .4 + r.nextDouble() * 5.4, lasts = .55 + r.nextDouble() * 1.1, high = woman ? 620 + r.nextDouble() * 420 : 330 + r.nextDouble() * 190;
            double near = .16 + .5 * r.nextDouble() * r.nextDouble() + (v < 2 ? .25 : 0), rough = 48 + r.nextDouble() * 40, f1 = (woman ? 930 : 760) * (.92 + r.nextDouble() * .16), f2 = (woman ? 1480 : 1200) * (.92 + r.nextDouble() * .16), f3 = 2900, beat = r.nextDouble() * 6;
            double dull = 2200 + near * 4200, phase = 0, wander = 0;
            int from = (int) (at * RATE), len = (int) (lasts * RATE);
            for (int i = 0; i < len && from + i < n; i++) {
                double t = i / (double) RATE, p = i / (double) len;
                wander += (r.nextDouble() - .5) * .004 - wander * .002;
                double pitch = high * (p < .14 ? .68 + .32 * Math.sin(p / .14 * Math.PI / 2) : p > .7 ? 1 - .42 * Math.pow((p - .7) / .3, 1.4) : 1 + .03 * Math.sin(p * 9)) * (1 + .022 * Math.sin(t * 2 * Math.PI * 6.1 + beat) * Math.min(1, p * 3) + wander);
                phase += 2 * Math.PI * pitch / RATE;
                double s = 0;
                for (int k = 1; k * pitch < Math.min(dull, 5200) && k < 14; k++) {              // the overtones, as loud as an open mouth lets them through
                    double f = k * pitch, a = Math.exp(-sq((f - f1) / 260)) + .62 * Math.exp(-sq((f - f2) / 330)) + .3 * Math.exp(-sq((f - f3) / 620)) + .1 / k;
                    s += a * Math.sin(k * phase);
                }
                s *= 1 - .34 * (.5 + .5 * Math.sin(2 * Math.PI * rough * t));                    // a throat that is strained
                s += (r.nextDouble() - .5) * .12;
                all[from + i] += s * near * Math.min(1, p / .05) * Math.min(1, (1 - p) / .22);
            }
        }
        double low = 0, lower = 0;                                                          // and under it the houses come down
        for (int i = 0; i < n; i++) {
            double t = i / (double) RATE, loud = Math.min(1, t / .3) * Math.max(0, 1 - t / 4.2);
            low += (r.nextDouble() - .5 - low) * .05;
            lower += (low - lower) * .06;
            all[i] += lower * 5.5 * loud;
        }
        double[] echo = all.clone();                                                       // thrown back by the walls
        int[] late = {1700, 2900, 4700, 7300, 10100};
        double[] soft = {.34, .28, .22, .16, .11};
        for (int e = 0; e < late.length; e++) { double last = 0; for (int i = late[e]; i < n; i++) { last += (all[i - late[e]] - last) * .34; echo[i] += last * soft[e]; } }
        double most = .01;
        for (double d : echo) most = Math.max(most, Math.abs(d));
        byte[] w = new byte[44 + n * 2];
        head(w, n);
        for (int i = 0; i < n; i++) {
            double d = Math.tanh(echo[i] / most * 1.7) * .8 * Math.min(1, (n - i) / (RATE * .9));
            int q = (int) (d * 32000);
            w[44 + i * 2] = (byte) q;
            w[45 + i * 2] = (byte) (q >> 8);
        }
        return w;
    }

    private static double sq(double d) { return d * d; }

    private static void head(byte[] w, int n) {
        int[][] words = {{0, 0x46464952}, {4, 36 + n * 2}, {8, 0x45564157}, {12, 0x20746D66}, {16, 16}, {20, 1 | 1 << 16}, {24, RATE}, {28, RATE * 2}, {32, 2 | 16 << 16}, {36, 0x61746164}, {40, n * 2}};
        for (int[] a : words) for (int i = 0; i < 4; i++) w[a[0] + i] = (byte) (a[1] >> 8 * i);
    }
}
