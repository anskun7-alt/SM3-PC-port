package pc;

import java.awt.image.BufferedImage;
import javax.microedition.lcdui.Graphics;

/**
 * The strip at the bottom. The phone's health bar went all the way across; here it is a shorter one (see
 * GameLoader.shortBar) in a slot of its own, with the game's own round end, and full when he is at full strength.
 * Beside it, straight on the honeycomb, are the score, the enemies beaten and the time: the game's own counts and letters.
 * With the black suit the meters for the rage and the spikes are in the corner at the top right.
 */
public final class Hud {
    private Hud() { }

    /** Where the health bar ends, in game pixels (it starts at 71). */
    static int barEnd(int width) { return width >= 560 ? 330 : 180; }

    private static final String[][] WORDS = {
        {"SCORE", "SCORE", "PUNTI", "PUNKTE", "PUNTOS", "PONTOS"},
        {"ENEMIES", "ENNEMIS", "NEMICI", "GEGNER", "ENEMIGOS", "INIMIGOS"},
        {"TIME", "TEMPS", "TEMPO", "ZEIT", "TIEMPO", "TEMPO"},
    };
    private static final int SLOT = 53, TOP = 20, HIGH = 12, CAP = 3, COMB = 12;               // the game's slot ends 53 before the right edge; its rows; its round end; the honeycomb repeats every 12
    private static double shown;
    private static int last = -1;
    private static long rose;

    public static boolean drawing() { return GameLoader.shortBar() && Game.playing() && Game.ready(); }

    /** The points the game itself gives for what was done so far (health, level and time are added at the end of the level). */
    private static int score() {
        return 80 * n("cr") + 120 * n("ct") + 200 * n("cv") + 500 * n("cx") + 30 * n("cB") + 40 * n("cz");
    }

    private static int n(String name) { return Game.num(name, 0); }

    public static void draw(Graphics g) {
        try {
            strip(g);
            Fury.bars(g);
            Blast.bar(g);
            Train.tells(g);
        } catch (RuntimeException e) {
            // the game's own strip is still there
        }
    }

    private static void strip(Graphics g) {
        int width = g.getClipWidth(), high = g.getClipHeight(), end = barEnd(width), over = width - SLOT;
        int now = score();
        if (now < last || last < 0) shown = now;              // a new level
        else if (now > last) rose = System.currentTimeMillis();
        last = now;
        shown = now - shown < 1 ? now : shown + Math.max(1, (now - shown) * .12);      // the number runs up to the new score
        int seconds = (int) ((long) n("cH") * 66 >> 16);
        String[] value = {String.format("%05d", (int) shown), String.valueOf(n("cr") + n("ct") + n("cv")), seconds / 60 + ":" + String.format("%02d", seconds % 60)};
        Game.lettering(16);
        int count = width >= 560 ? 3 : 1, language = GameLoader.language(), top = high - TOP;
        BufferedImage cap = g.take(over, top, CAP, HIGH), comb = g.take(over + CAP, top, COMB, HIGH);
        if (cap == null || comb == null) return;
        // the long slot is closed right behind the health bar, and the honeycomb goes on from there
        int from = end + 1;
        for (int x = over + CAP - (over + CAP - from + COMB - 1) / COMB * COMB; x < over + CAP; x += COMB) {
            int cut = Math.max(0, from - x);
            if (cut == 0) g.lay(comb, x, top, Math.min(COMB, over + CAP - x), false);
            else g.lay(comb, from, top, COMB - cut, false);
        }
        g.lay(cap, from, top, CAP, false);
        // the slots share what is left
        boolean black = Game.flag("ap", false), lit = System.currentTimeMillis() - rose < 500;
        int gap = 7, x = from + CAP + gap, text = 0, y = high - 14 - Game.lineHeight() / 2;
        int[] long_ = new int[count];
        for (int i = 0; i < count; i++) text += long_[i] = Game.textWidth(WORDS[i][language]) + 7 + Game.textWidth(i == 0 ? "00000" : i == 1 ? "00" : "00:00");
        int spare = Math.max(0, (over - x - (count - 1) * gap - text) / count);
        for (int i = 0; i < count; i++) {
            int wide = long_[i] + spare, at = x + spare / 2;
            String name = WORDS[i][language];
            Game.write(g, name, at, y, 20);
            at += Game.textWidth(name) + 7;
            Game.write(g, value[i], at, y, 20);
            if (i == 0 && lit) {                              // points just won: a line under the number
                g.setColor(black ? 0x66B4FF : 0xFF5030);
                g.fillRect(at, y + Game.lineHeight(), Game.textWidth(value[i]), 1);
            }
            x += wide + gap;
        }
    }
}
