package pc;

/**
 * The right stick of a controller turned round and round (to struggle out of the Sandman's sand).
 * Pads tells it where the stick is, many times a second; whoever wants to know asks for the quarter turns finished since.
 * Only turning counts: pushing the stick to and fro goes through the middle, and that is no turn. Turning back starts anew.
 */
final class Spin {
    private Spin() { }

    private static double was, turned;
    private static boolean has;
    private static int way, done;

    /** Where the stick is now: -1 to 1 each way. */
    static synchronized void feed(double x, double y) {
        if (Math.hypot(x, y) < .55) { has = false; return; }                                // at rest, or on its way through the middle
        double a = Math.atan2(y, x);
        if (!has) { has = true; was = a; return; }
        double d = a - was;
        while (d > Math.PI) d -= 2 * Math.PI;
        while (d < -Math.PI) d += 2 * Math.PI;
        was = a;
        if (d == 0 || Math.abs(d) > 2.2) return;                                            // a leap across: not a turn
        int now = d > 0 ? 1 : -1;
        if (now != way) { way = now; turned = 0; }
        turned += Math.abs(d);
        while (turned >= Math.PI / 2) { turned -= Math.PI / 2; if (done < 40) done++; }
    }

    /** Quarter turns finished since the last asking. */
    static synchronized int take() { int n = done; done = 0; return n; }
}
