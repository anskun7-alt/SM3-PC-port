package pc;

import javax.microedition.lcdui.Graphics;

/**
 * What somebody in the street calls out, in a box like the game's own: black, with the three blues of the frame
 * around the faces in its talk box, the honeycomb of the strip at the bottom behind the words, and its letters.
 */
final class Bubble {
    private Bubble() { }

    private static final int LIGHT = 4743323, MIDDLE = 2637947, DARK = 532571, BLACK = 0x04060C, HIGH = 17;      // the game's colours of that frame
    private static final int RED = 0xC83228, DARK_RED = 0x5A1010;

    /** Over somebody: x is his middle, y where the point of the box ends. age in ms: it opens quickly, then the words come letter by letter. */
    static void draw(Graphics g, String words, int x, int y, int age) {
        Game.lettering(16);
        int full = Game.textWidth(words) + 19, open = Math.min(full, 8 + age * full / 110), left = x - full / 2, screen = g.getClipWidth();
        left = Math.max(4, Math.min(screen - full - 4, left));                             // whole words, also at the edge of the screen
        int from = left + (full - open) / 2, top = Prompts.above(left, y - 8 - HIGH, left + full, y);
        g.setColor(BLACK);
        g.fillRect(from + 1, top, open - 2, HIGH);
        g.fillRect(from, top + 1, open, HIGH - 2);
        honeycomb(g, from + 2, top + HIGH - 10, open - 4);
        // the frame: light above, dark below, as if lit from the top
        g.setColor(LIGHT);
        g.fillRect(from + 2, top, open - 4, 1);
        g.setColor(MIDDLE);
        g.fillRect(from + 1, top + 1, 1, HIGH - 2);
        g.fillRect(from + open - 2, top + 1, 1, HIGH - 2);
        g.setColor(DARK);
        g.fillRect(from + 2, top + HIGH - 1, open - 4, 1);
        // the point, down to him
        int at = Math.max(left + 8, Math.min(left + full - 12, x - 3));
        for (int i = 0; i < 6; i++) {
            g.setColor(BLACK);
            g.fillRect(at + i / 2, top + HIGH - 1 + i, 7 - i, 1);
            g.setColor(MIDDLE);
            g.fillRect(at + i / 2 - 1, top + HIGH - 1 + i, 1, 1);
            g.setColor(DARK);
            g.fillRect(at + i / 2 + 7 - i, top + HIGH - 1 + i, 1, 1);
        }
        if (open < full) return;
        g.setColor(DARK_RED);                                                              // the mark of somebody who is wide awake
        g.fillRect(left + 3, top + 3, 5, HIGH - 6);
        g.setColor(RED);
        g.fillRect(left + 4, top + 3, 3, HIGH - 10);
        g.fillRect(left + 4, top + HIGH - 6, 3, 2);
        int letters = Math.min(words.length(), 1 + (age - 110) / 22);
        Game.write(g, words.substring(0, letters), left + 12, top + HIGH / 2 - Game.lineHeight() / 2, 20);
    }

    /** The strip's own honeycomb, dark, behind the words. */
    private static void honeycomb(Graphics g, int x, int y, int wide) {
        g.setColor(0x10141F);
        for (int row = 0; row < 2; row++) for (int i = row * 3; i < wide - 5; i += 6) {
            g.fillRect(x + i + 1, y + row * 4, 3, 1);
            g.fillRect(x + i, y + row * 4 + 1, 1, 2);
            g.fillRect(x + i + 4, y + row * 4 + 1, 1, 2);
        }
    }
}
