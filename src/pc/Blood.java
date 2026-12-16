package pc;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.microedition.lcdui.Graphics;

/**
 * The black suit is the brutal one. Its hard moves (see Moves) and its punches draw a little blood: some
 * drops, small stains where they land, and the more he hits with his own hands, the more of it
 * stays on him - on the pieces of his own picture, so it moves with his body. The suit soaks it up again, bit by bit. A new level starts clean.
 * The red suit never draws any. Settings > Display > Blood switches it off.
 */
public final class Blood {
    private Blood() { }

    private static final int MANY = 160, STAY = 14_000;
    private static final int[] COLOURS = {0x7A0A0E, 0x9C1216, 0x5A0508};
    private static final int[] HITS = {5, 12, 22};                                  // blows until it shows on him: a little, more, a lot

    private static final class Drop { double x, y, vx, vy; int floor, size, colour, age, drip; boolean landed, wall; }
    private static final List<Drop> drops = new ArrayList<>();
    private static final Random random = new Random();
    private static int hits, before = -1;
    private static short[] health;
    private static Object level;
    private static volatile int on;                                                 // 0 to 3: how much of it is on him

    private static boolean wanted() { return Options.blood && Options.moves && Moves.black(); }

    /** Drops fly off at x, y (the level's pixels); way = the side they fly to, 0 = all around. */
    static void splash(int x, int y, int way, int many, int floor) {
        if (!wanted()) return;
        for (int i = 0; i < many; i++) {
            Drop d = drop(x + random.nextInt(7) - 3, y + random.nextInt(7) - 3, i);
            d.vx = way == 0 ? (random.nextDouble() - .5) * 150 : way * (20 + random.nextDouble() * 110);
            d.vy = -30 - random.nextDouble() * 110;
            d.floor = floor + random.nextInt(4) - 1;
        }
    }

    /** A stain on a wall, or under a ceiling. */
    static void stain(int x, int y, int wide, int high) {
        if (!wanted()) return;
        for (int i = 0; i < 9; i++) {
            Drop d = drop(x + (int) (random.nextGaussian() * wide / 3), y + (int) (random.nextGaussian() * high / 3), i);
            d.landed = d.wall = true;
            d.drip = high > wide && i % 3 == 0 ? 3 + random.nextInt(6) : 0;
        }
    }

    private static Drop drop(int x, int y, int i) {
        if (drops.size() >= MANY) drops.remove(0);
        Drop d = new Drop();
        d.x = x;
        d.y = y;
        d.size = i % 3 == 0 ? 2 + random.nextInt(2) : 1 + random.nextInt(2);
        d.colour = COLOURS[random.nextInt(COLOURS.length)];
        drops.add(d);
        return d;
    }

    /** Some of it lands on him. */
    static void soak(int blows) {
        if (!wanted()) return;
        hits += blows;
        int now = 0;
        while (now < HITS.length && hits >= HITS[now]) now++;
        on = now;
    }

    private static final int SOAKS = 2600;                                           // one blow of it is gone after so long: the suit drinks it
    private static int dry;

    /** Once in every picture: the drops fall; an enemy right beside him who loses strength was hit by his hands. */
    static void step(int ms, Object map, short[] ex, short[] ey, short[] strength, int count, int first, boolean byHand) {
        if (map != level) {
            level = map;
            drops.clear();
            hits = on = 0;
            before = -1;
        }
        if (byHand && wanted() && count == before && health != null) {
            int x = Game.num("bb", 0), y = Game.num("bc", 0);
            for (int i = first; i < count && i < health.length; i++) {
                int lost = health[i] - strength[i];
                if (lost <= 0 || lost > 300 || Math.abs(ex[i] - x) > 75 || Math.abs(ey[i] - y) > 60) continue;
                splash(ex[i], ey[i] - 36, ex[i] >= x ? 1 : -1, 2 + random.nextInt(3), ey[i]);
                soak(1);
            }
        }
        if (hits > 0 && (dry += ms) >= SOAKS) {
            dry = 0;
            hits = Math.min(hits, HITS[2] + 4) - 1;
            int now = 0;
            while (now < HITS.length && hits >= HITS[now]) now++;
            on = now;
        }
        before = count;
        if (health == null || health.length != strength.length) health = new short[strength.length];
        System.arraycopy(strength, 0, health, 0, strength.length);
        for (int i = drops.size() - 1; i >= 0; i--) {
            Drop d = drops.get(i);
            d.age += ms;
            if (d.age > STAY) { drops.remove(i); continue; }
            if (d.landed) continue;
            d.vy += 520.0 * ms / 1000;
            d.x += d.vx * ms / 1000;
            d.y += d.vy * ms / 1000;
            if (d.vy > 0 && d.y >= d.floor) { d.landed = true; d.y = d.floor; }
        }
    }

    static boolean any() { return !drops.isEmpty(); }

    static void draw(Graphics g, int left, int top) {
        for (Drop d : drops) {
            int x = (int) d.x - left, y = (int) d.y - top;
            if (x < -10 || x > 1300) continue;
            g.setColor(d.colour);
            int size = d.age > STAY - 2000 ? Math.max(1, d.size - 1) : d.size;        // dries up at the end
            if (!d.landed) g.fillRect(x, y, size, size);
            else if (d.wall) {
                g.fillRect(x, y, size, size);
                if (d.drip > 0) g.fillRect(x, y, 1, 1 + Math.min(d.drip, d.age / 120));
            } else g.fillRect(x - size, y, size * 2 + 1, Math.max(1, size / 2));       // flat on the floor
        }
    }

    // ---- on his own picture ---------------------------------------------------------------------------

    // the colours of his gloves, boots, chest and mask in his three pictures, by their number (the same in both suits)
    private static final String ARMS_207 = ",1,4,5,7,9,11,13,14,15,16,17,22,26,28,30,31,40,44,50,52,53,54,58,60,63,",
            ARMS_81 = ",1,2,3,4,5,7,8,9,10,11,12,13,14,16,17,", ARMS_38 = ",2,3,4,9,12,14,";
    private static final double[] ARMS = {.72, .65, .57}, REST = {.86, .79, .72};

    /** How much is to be drawn on this picture: 0 when it is not Spider-Man's, or he is clean, or wears red. */
    public static int on(BufferedImage b) {
        if (on == 0) return 0;
        int w = b.getWidth(), h = b.getHeight();
        if (!(w == 207 && h == 143 || w == 81 && h == 118 || w == 38 && h == 38)) return 0;
        return wanted() ? on : 0;
    }

    /** A copy with blood on it; "in" is his picture, or its enhanced version "scale" times as large. */
    public static BufferedImage copy(BufferedImage own, BufferedImage in, int scale, int much) {
        int w = own.getWidth() * scale, h = own.getHeight() * scale;
        String arms = own.getWidth() == 207 ? ARMS_207 : own.getWidth() == 81 ? ARMS_81 : ARMS_38;
        boolean numbered = own.getColorModel() instanceof java.awt.image.IndexColorModel;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = in.getRGB(x, y);
            int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, light = (r * 3 + g * 5 + b * 2) / 10;
            boolean arm = numbered && arms.contains("," + own.getRaster().getSample(x / scale, y / scale, 0) + ",");
            double wet = cloud((double) x / scale, (double) y / scale) - (arm ? ARMS : REST)[much - 1];
            if (c >>> 24 > 40 && wet > 0 && light < 150 && r < 110) {                  // not his eyes, not the web
                int red = Math.min(128, 46 + light), low = light / 6 + (wet > .12 ? 0 : 6);       // dark, so it does not look like the red suit
                c = c & 0xFF000000 | red << 16 | low << 8 | low;
            }
            out.setRGB(x, y, c);
        }
        return out;
    }

    /** Soft blots, 0 to 1, always the same at the same place. */
    private static double cloud(double x, double y) { return .6 * blot(x / 3.4, y / 3.4, 7) + .4 * blot(x / 1.5, y / 1.5, 19); }

    private static double blot(double x, double y, int seed) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        double fx = x - x0, fy = y - y0;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = dot(x0, y0, seed) * (1 - fx) + dot(x0 + 1, y0, seed) * fx, b = dot(x0, y0 + 1, seed) * (1 - fx) + dot(x0 + 1, y0 + 1, seed) * fx;
        return a * (1 - fy) + b * fy;
    }

    private static double dot(int x, int y, int seed) {
        int n = x * 374761393 + y * 668265263 + seed * 974634777;
        n = (n ^ n >>> 13) * 1274126177;
        return ((n ^ n >>> 16) & 0xFFFF) / 65535.0;
    }
}
