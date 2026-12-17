package pc;

import javax.microedition.lcdui.Graphics;

/** One thorn or one tendril of the black suit: it grows along a line that bends, gets thinner and may curl up at its end. */
final class Goo {
    /** The colours of the suit itself, as it is in the game: its shadows, its dark blue, the blue of its edges, its light. */
    static final int DARK = 0x040C1C, BODY = 0x0C2034, RIM = 0x1A4B78, SHINE = 0x286DB6;

    double x, y, angle, length, wide, bend, curl, sway;                                    // angles in degrees: 0 = right, 90 = up
    int since = -1, wait, enemy = -1, beat;

    Goo(double x, double y, double angle, double length, double wide) {
        this.x = x;
        this.y = y;
        this.angle = angle;
        this.length = length;
        this.wide = wide;
    }

    /** up: how much of it is out, 0 to 1. t moves the ones that sway. */
    void draw(Graphics g, int left, int top, double up, int t) {
        int steps = (int) Math.round(length * Math.min(1.1, up));
        if (steps < 2) return;
        double waves = sway * Math.sin((t + beat) / 170.0);
        for (int pass = 0; pass < 2; pass++) {
            double a = Math.toRadians(angle), px = x - left, py = y - top;
            for (int s = 0; s < steps; s++) {
                double part = s / (double) steps, whole = s / length;
                a += Math.toRadians((bend + waves) / length + curl * whole * whole * 3 / length);
                px += Math.cos(a);
                py -= Math.sin(a);
                int size = Math.max(1, (int) Math.round(wide * (curl == 0 ? 1 - part : Math.pow(1 - part, .7)))), ix = (int) Math.round(px) - size / 2, iy = (int) Math.round(py) - size / 2;
                if (pass == 0) {
                    g.setColor(part > .8 ? SHINE : RIM);
                    g.fillRect(ix - 1, iy - 1, size + 1, size + 1);
                } else {
                    g.setColor(DARK);
                    g.fillRect(ix, iy, size, size);
                    if (size > 3 && (s + beat) % 13 < 6) {                                  // the light on something wet
                        g.setColor((s + beat) % 13 < 2 ? SHINE : RIM);
                        g.fillRect(ix + 1, iy + 1, 1, 1);
                    }
                }
            }
        }
    }
}
