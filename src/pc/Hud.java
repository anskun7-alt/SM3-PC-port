package pc;

import javax.microedition.lcdui.Graphics;

/**
 * The strip at the bottom: the health bar is short (see GameLoader.shortBar) and beside it are the
 * score, the enemies beaten and the time, all of them the game's own counts and letters.
 */
public final class Hud {
    private Hud() { }

    /** Where the health bar ends, in game pixels (it starts at 71). */
    static int barEnd(int width) { return width >= 560 ? 280 : 180; }

    private static final String[][] WORDS = {
        {"SCORE", "SCORE", "PUNTI", "PUNKTE", "PUNTOS", "PONTOS"},
        {"ENEMIES", "ENNEMIS", "NEMICI", "GEGNER", "ENEMIGOS", "INIMIGOS"},
        {"TIME", "TEMPS", "TEMPO", "ZEIT", "TIEMPO", "TEMPO"},
    };
    private static final int MENU = 56;                       // the game's menu button in the corner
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
        } catch (RuntimeException e) {
            // the game's own strip is still there
        }
    }

    private static void strip(Graphics g) {
        int width = g.getClipWidth(), high = g.getClipHeight(), from = barEnd(width) + 14, to = width - MENU;
        int now = score();
        if (now < last || last < 0) shown = now;              // a new level
        else if (now > last) rose = System.currentTimeMillis();
        last = now;
        shown = now - shown < 1 ? now : shown + Math.max(1, (now - shown) * .12);      // the number runs up to the new score
        int seconds = (int) ((long) n("cH") * 66 >> 16);
        String[] value = {String.format("%05d", (int) shown), String.valueOf(n("cr") + n("ct") + n("cv")), seconds / 60 + ":" + String.format("%02d", seconds % 60)};
        Game.lettering(16);
        int count = width >= 560 ? 3 : 1, wide = (to - from) / count, y = high - 14 - Game.lineHeight() / 2, language = GameLoader.language();
        boolean black = Game.flag("ap", false), lit = System.currentTimeMillis() - rose < 500;
        for (int i = 0; i < count; i++) {
            int x = from + i * wide;
            g.setColor(black ? 0x3A6EA8 : 0xA81C1C);          // a thin line in the colour of the suit between them
            g.fillRect(x, high - 21, 1, 14);
            g.setColor(0x05070E);
            g.fillRect(x + 1, high - 21, 1, 14);
            String name = WORDS[i][language];
            Game.write(g, name, x + 9, y, 20);
            int at = x + 9 + Game.textWidth(name) + 7;
            Game.write(g, value[i], at, y, 20);
            if (i == 0 && lit) {                              // points just won: a line under the number
                g.setColor(black ? 0x66B4FF : 0xFF5030);
                g.fillRect(at, y + Game.lineHeight(), Game.textWidth(value[i]), 1);
            }
        }
    }
}
