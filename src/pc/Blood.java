package pc;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.microedition.lcdui.Graphics;

/**
 * The black suit is the brutal one. Its hard moves (see Moves) and its punches draw a little blood: some
 * drops, and small stains where they land. Nothing of it stays on him. A new level starts clean.
 * The red suit never draws any. Settings > Display > Blood switches it off.
 */
public final class Blood {
    private Blood() { }

    private static final int MANY = 160, STAY = 14_000;
    private static final int[] COLOURS = {0x7A0A0E, 0x9C1216, 0x5A0508};

    private static final class Drop { double x, y, vx, vy; int floor, size, colour, age, drip; boolean landed, wall; }
    private static final List<Drop> drops = new ArrayList<>();
    private static final Random random = new Random();
    private static int before = -1;
    private static short[] health;
    private static Object level;

    static void afresh() { drops.clear(); health = null; level = null; before = -1; }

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

    /** Once in every picture: the drops fall; an enemy right beside him who loses strength was hit by his hands. */
    static void step(int ms, Object map, short[] ex, short[] ey, short[] strength, int count, int first, boolean byHand) {
        if (map != level) {
            level = map;
            drops.clear();

            before = -1;
        }
        if (byHand && wanted() && count == before && health != null) {
            int x = Game.num("bb", 0), y = Game.num("bc", 0);
            for (int i = first; i < count && i < health.length; i++) {
                int lost = health[i] - strength[i];
                if (lost <= 0 || lost > 300 || Math.abs(ex[i] - x) > 75 || Math.abs(ey[i] - y) > 60) continue;
                splash(ex[i], ey[i] - 36, ex[i] >= x ? 1 : -1, 2 + random.nextInt(3), ey[i]);
            }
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

}
