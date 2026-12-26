package pc;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.microedition.lcdui.Graphics;

/**
 * One of the game's own whole pictures of somebody, put anywhere, mirrored and turned. The game has far more pictures of
 * Spider-Man in the air than it ever shows one after the other: somersaults, a back handspring, a cartwheel, kicks with
 * both legs out. The flips, the strikes and the dodges are made of them, so that he looks the same in every move.
 */
final class Sprite {
    private Sprite() { }

    static final int HIM = 13312, GOBLIN = 12288;                                            // the game's numbers of their lists
    private static final int BOX = 190, CLOCK = 905;

    static int drawn, last;                                                                  // the same for his whole pictures: for the checks
    static double atX, atY, turned;

    private static final class One { BufferedImage p, pale; double w, h, midX, midY; }         // the middle of it, from his feet

    private static final Map<Integer, One> all = new HashMap<>();
    private static Object from;
    private static int stamp, scale;
    private static boolean suit;

    private static One one(Graphics g, int set, int number, int side) {
        if (from != Game.canvas() || stamp != Textures.stamp() || scale != g.detail() || suit != Moves.black()) { all.clear(); from = Game.canvas(); stamp = Textures.stamp(); scale = g.detail(); suit = Moves.black(); }
        int key = (set == HIM ? 0 : 1 << 20) + number * 2 + (side > 0 ? 1 : 0);
        One o = all.get(key);
        if (o != null) return o;
        o = new One();
        boolean hidden = Art.blank();
        try {
            if (hidden) Art.blank(false);
            int clock = CLOCK + (set == HIM ? 0 : 1);
            Game.startClock(clock, set, 0);
            Art.still(clock, number);
            BufferedImage b = g.render(BOX, BOX, on -> Game.drawThing(on, set == HIM ? "h" : "m", clock, BOX / 2, BOX * 2 / 3, side > 0 ? 0 : 2));
            int l = b.getWidth(), t = b.getHeight(), r = -1, d = -1;
            for (int y = 0; y < b.getHeight(); y++) for (int x = 0; x < b.getWidth(); x++) if (b.getRGB(x, y) >>> 24 != 0) { l = Math.min(l, x); r = Math.max(r, x); t = Math.min(t, y); d = Math.max(d, y); }
            if (r >= 0) {
                l -= l % scale; t -= t % scale; r += scale - 1 - r % scale; d += scale - 1 - d % scale;      // whole game pixels
                o.p = b.getSubimage(l, t, r - l + 1, d - t + 1);
                o.w = (r - l + 1) / (double) scale;
                o.h = (d - t + 1) / (double) scale;
                o.midX = l / (double) scale + o.w / 2 - BOX / 2;
                o.midY = t / (double) scale + o.h / 2 - BOX * 2 / 3;
            }
            if (hidden) Art.blank(true);
        } catch (ReflectiveOperationException | RuntimeException e) { Home.log("sprite: a picture was not there", e); }
        all.put(key, o);
        return o;
    }

    /** With his middle there, turned around it. */
    static void at(Graphics g, int set, int number, double x, double y, int side, double turn) {
        if (set == HIM && g.onScreen()) { One o = one(g, set, number, side); if (Glide.whole(g, number, o.midX, o.midY, x, y, side, turn)) return; }
        if (set == HIM) { drawn++; last = number; atX = x; atY = y; turned = turn; }
        One o = one(g, set, number, side), b = set == GOBLIN ? between(g, number, side) : null;
        if (b != null) { double mx = b.midX - o.midX, my = b.midY - o.midY, c = Math.cos(turn), s = Math.sin(turn); put(g, b, x + mx * c - my * s, y + mx * s + my * c, turn, false); }
        else put(g, o, x, y, turn, false);
    }

    /** The Goblin on the way from his last picture to this one; null = he is there. */
    private static One between(Graphics g, int number, int side) {
        if (number == GLIDER) return null;
        try {
            if (!Others.goblin(set(GOBLIN), number, side, g)) return null;
            One o = new One();
            o.p = g.render(BOX, BOX, on -> Others.goblin(on, BOX / 2, BOX * 2 / 3));
            o.w = o.h = BOX;
            o.midY = BOX / 2 - BOX * 2 / 3;
            return o;
        } catch (ReflectiveOperationException | RuntimeException e) { return null; }
    }
    private static final int GLIDER = 45;                                                  // alone, without him

    private static int set(int which) throws ReflectiveOperationException { return Moves.clock()[(CLOCK + (which == HIM ? 0 : 1)) * 8]; }

    /** The same, pale: where he was a moment ago. */
    static void ghost(Graphics g, int set, int number, double x, double y, int side, double turn) {
        if (set == HIM) return;                                                            // not of him: it looked as if there were two of him
        put(g, one(g, set, number, side), x, y, turn, true);
    }

    /** On his feet there, as the game itself would show him. */
    static void stands(Graphics g, int set, int number, double x, double feet, int side) {
        One o = one(g, set, number, side);
        if (set == HIM && Glide.whole(g, number, o.midX, o.midY, x + o.midX, feet + o.midY, side, 0)) return;
        if (set == HIM) { drawn++; last = number; atX = x; atY = feet; }
        One b = set == GOBLIN ? between(g, number, side) : null;
        if (b != null) o = b;
        put(g, o, x + o.midX, feet + o.midY, 0, false); }

    /** On his feet there, and then turned around a place so far from his feet: a glider that tips under him. */
    static void about(Graphics g, int set, int number, double x, double feet, int side, double turn, double fromX, double fromY) {
        One o = one(g, set, number, side), b = set == GOBLIN ? between(g, number, side) : null;
        if (b != null) o = b;
        double mx = o.midX - fromX, my = o.midY - fromY, c = Math.cos(turn), s = Math.sin(turn);
        put(g, o, x + fromX + mx * c - my * s, feet + fromY + mx * s + my * c, turn, false);
    }

    /** How high the middle of him is above his feet in that picture (minus = above). */
    static double middle(Graphics g, int set, int number, int side) { return one(g, set, number, side).midY; }

    private static void put(Graphics g, One o, double x, double y, double turn, boolean pale) {
        if (o.p == null) return;
        if (pale && o.pale == null) {
            BufferedImage b = new BufferedImage(o.p.getWidth(), o.p.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int i = 0; i < b.getHeight(); i++) for (int n = 0; n < b.getWidth(); n++) { int c = o.p.getRGB(n, i); if (c >>> 24 != 0) b.setRGB(n, i, 0x55000000 | c & 0xFFFFFF); }
            o.pale = b;
        }
        if (turn == 0) { x = Math.round(x - o.w / 2) + o.w / 2; y = Math.round(y - o.h / 2) + o.h / 2; }      // sharp: on whole pixels
        g.hang(pale ? o.pale : o.p, x + Math.sin(turn) * o.h / 2, y - Math.cos(turn) * o.h / 2, o.w, o.h, turn);
    }

    /** Which picture of a row it is now; a row is picture, how long, picture, how long ... The last one stays. */
    static int of(int[] row, double time) {
        int i = 0;
        while (i + 2 < row.length && time >= row[i + 1]) { time -= row[i + 1]; i += 2; }
        return row[i];
    }

    static int lasts(int[] row) { int n = 0; for (int i = 1; i < row.length; i += 2) n += row[i]; return n; }
}
