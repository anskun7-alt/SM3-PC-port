package pc;

import javax.microedition.lcdui.Graphics;

/**
 * The goo the two spike moves are made of. There is only so much of it: either move takes all of it, it comes back
 * slowly by itself and a little faster with every blow, and the purple bar under the rage bar shows how far it is.
 */
final class Spikes {
    private Spikes() { }

    private static final double FULL = 100, PER_SECOND = 3, BLOW = 4;                          // about half a minute, less in a good fight
    private static double goo = FULL;
    private static int lit;

    static boolean ready() { return goo >= FULL; }
    static void used() { goo = 0; }
    static void fresh() { goo = FULL; lit = 0; }
    static void blow() { if (goo < FULL) goo = Math.min(FULL, goo + BLOW); }

    static void fill() { goo = FULL; }

    static void step(int ms) {
        boolean before = ready();
        goo = Math.min(FULL, goo + PER_SECOND * ms / 1000);
        if (!before && ready()) lit = 900;
        else if (lit > 0) lit -= ms;
    }

    static void draw(Graphics g, int row) { bar(g, row, goo / FULL, "SPIKES", 0x7A3CC8, 0xC89CFF, lit > 0); }

    /** A small meter with its name before it, in the corner at the top right (row 0 is the upper one); it glows while the move is there to be used. */
    static void bar(Graphics g, int row, double part, String name, int dark, int light, boolean flash) {
        boolean small = g.getClipWidth() < 560;
        int wide = small ? 54 : 74, filled = (int) Math.round(wide * Math.max(0, Math.min(1, part))), x = g.getClipWidth() - wide - 12, y = 10 + row * 15;
        boolean full = part >= 1, up = full && (System.currentTimeMillis() / 260 & 1) == 0;
        g.setColor(flash ? 0xFFFFFF : up ? light : 0x05070E);
        g.fillRect(x - 1, y - 1, wide + 2, 8);
        g.setColor(0x1A1C28);
        g.fillRect(x, y, wide, 6);
        g.setColor(full ? light : dark);
        g.fillRect(x, y, filled, 6);
        g.setColor(dark);
        g.fillRect(x, y + 4, filled, 2);
        Game.lettering(16);
        String text = full && !small ? name + " READY" : name;
        Game.write(g, text, x - 7 - Game.textWidth(text), y + 3 - Game.lineHeight() / 2, 20);
    }
}
