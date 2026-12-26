package pc;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.microedition.lcdui.Graphics;

/**
 * The web of the new moves is the web of the game: its own way of drawing a string, its web ball with the tail
 * that flies at the end of it, the threads it winds around an enemy, and its net where a web sticks to something.
 */
final class Webs {
    private Webs() { }

    static final int BALL = 243, DROP = 244, WRAP = 245, NET = 267;                          // the game's numbers for these pictures
    private static final Map<Integer, BufferedImage> pictures = new HashMap<>();
    private static Object from;
    private static int stamp, scale;
    private static boolean suit;

    /** One string, exactly as the game draws Spider-Man's. */
    static void string(Graphics g, int x1, int y1, int x2, int y2) {
        g.setColor(14211288);
        g.drawLine(x1, y1, x2, y2);
        g.setColor(12632256);
        if (Math.abs(y2 - y1) > Math.abs(x2 - x1)) {
            g.drawLine(x1, y1, x2 - 1, y2);
            g.drawLine(x1, y1, x2 + 2, y2);
        } else {
            g.drawLine(x1, y1, x2, y2 - 1);
            g.drawLine(x1, y1, x2, y2 + 2);
        }
    }

    /** A web on its way: the string as far as it has come (part 0 to 1), the ball in front of it, drops along it. */
    static void shot(Graphics g, int x1, int y1, int x2, int y2, double part) {
        part = Math.max(0, Math.min(1, part));
        int x = (int) Math.round(x1 + (x2 - x1) * part), y = (int) Math.round(y1 + (y2 - y1) * part);
        string(g, x1, y1, x, y);
        if (part >= 1) return;
        double turn = Math.atan2(y2 - y1, x2 - x1);
        for (int i = 1; i <= 3 && Math.hypot(x - x1, y - y1) > i * 13 + 4; i++) put(g, DROP, x - (int) (Math.cos(turn) * i * 13), y - (int) (Math.sin(turn) * i * 13) + (i % 2 == 0 ? 3 : -3), 1, 0);
        put(g, BALL, x, y, 1, turn);
    }

    /** One of these pictures with its middle there, so large, turned. */
    static void put(Graphics g, int which, double x, double y, double size, double turn) { put(g, which, x, y, size, size, turn); }

    static void put(Graphics g, int which, double x, double y, double wide, double high, double turn) {
        BufferedImage p = picture(g, which);
        if (p == null) return;
        double w = p.getWidth() / (double) scale * wide, h = p.getHeight() / (double) scale * high;
        g.hang(p, x + Math.sin(turn) * h / 2, y - Math.cos(turn) * h / 2, w, h, turn);
    }

    /** The net, spread on what is there: way 0 = floor, 2 = ceiling, 1 = a wall to the right, -1 = to the left. grown 0 to 1. */
    static void net(Graphics g, int x, int y, int way, double grown) {
        if (grown <= 0) return;
        double size = grown >= 1 ? 1 : .4 + .6 * grown + .15 * Math.sin(grown * Math.PI);
        double big = way == 0 ? 1.45 : way == 2 ? .95 : 1.5;                                  // as it is in the game: wide open, one can see every thread
        put(g, NET, x, y, big * size, (way == 0 ? 1 : way == 2 ? .7 : 1.25) * size, way == 0 ? 0 : way == 2 ? Math.PI : way > 0 ? -Math.PI / 2 : Math.PI / 2);
    }

    /** The threads around someone, one round after the other from his knees to his shoulders. grown 0 to 1. */
    static void wraps(Graphics g, double x, double feet, double grown, boolean upsideDown, double turn) {
        if (grown <= 0) return;
        int rounds = 6, shown = (int) Math.ceil(Math.min(1, grown) * rounds);
        double[] wide = {.6, .68, .76, .84, .9, .95};
        for (int i = 0; i < shown; i++) {
            double up = (9 + i * 5.6) * (upsideDown ? -1 : 1);
            put(g, WRAP, x + Math.sin(turn) * up, feet - Math.cos(turn) * up, i % 2 == 0 ? wide[i] : -wide[i], .6, turn);
        }
    }

    /** The pieces of him in the suit he wears now, to draw him in it when he already wears the other one (see Suit); null = no longer. */
    private static Map<Integer, BufferedImage> lent;
    static synchronized Map<Integer, BufferedImage> kept() { return new HashMap<>(pictures); }
    static synchronized void wears(Map<Integer, BufferedImage> other) { lent = other; }

    /** One of the game's pictures of its web, in the detail the screen is drawn in; null = not there. */
    /** All his small pictures. */
    static Object[] his() { return Game.picturesOf("h"); }

    static synchronized BufferedImage picture(Graphics g, int which) {
        if (from != Game.canvas() || stamp != Textures.stamp() || scale != g.detail() || suit != Moves.black()) { pictures.clear(); suit = Moves.black(); from = Game.canvas(); stamp = Textures.stamp(); scale = g.detail(); }
        if (lent != null && lent.get(which) != null) return lent.get(which);
        if (pictures.containsKey(which)) return pictures.get(which);
        BufferedImage p = null;
        try {
            Object[] all = Game.pictures("h");
            if (all == null || all.length <= which || all[which] == null) return null;
            int[] m = Game.measure(all[which]);
            p = g.render(m[2], m[3], on -> Game.piece(on, "h", which, -m[0], -m[1], 0));
        } catch (ReflectiveOperationException | RuntimeException e) { Home.log("web: a picture was not there", e); }
        pictures.put(which, p);
        return p;
    }
}
