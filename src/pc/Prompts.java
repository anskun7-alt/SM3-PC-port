package pc;

import java.util.ArrayList;
import java.util.List;
import javax.microedition.lcdui.Graphics;

/**
 * The buttons above Spider-Man. The game shows one button at a time, also when several would do
 * something. Here everything that can be pressed right now shows at once, with the game's own
 * button pictures and letters: "A / B" is one or the other, "A + B" is A held while B is pressed.
 * The new moves (pc.Moves) add their lines here.
 */
public final class Prompts {
    private Prompts() { }

    static final int ACTION = 0, UP = 1, RIGHT = 2, DOWN = 3, LEFT = 4, WEB = 5, FINISH = 10, SPECIAL = 15, DODGE = 20;      // 0 to 4: the game's own order of the pictures
    private static final int[] HINT = {5, 1, 4, 2, 3};                                     // where the game keeps each of them in its list h
    private static final int LINE = 14, MOST = 3;

    private static final class Row {
        final int[] buttons; final boolean together; final String text;
        Row(int[] buttons, boolean together, String text) { this.buttons = buttons; this.together = together; this.text = text; }
    }

    private static List<Row> offered = new ArrayList<>();                                  // lines of the new moves, for this picture
    private static volatile List<Row> rows = List.of();
    private static boolean[] hints, kept;
    private static volatile String special = "";
    private static volatile boolean kick;

    /** A new move that can be done now: its buttons, the last one pressed while the others are held. */
    static void offer(String text, int... buttons) { offered.add(new Row(buttons, true, text)); }

    /** Called once in every picture, after the new moves. */
    static void step() {
        giveBack();
        List<Row> mine = offered;
        offered = new ArrayList<>();
        List<Row> show = new ArrayList<>();
        kick = false;
        boolean[] h = Game.playing() && Game.num("U", 0) == 0 && !Game.flag("aP", false) ? Game.flags("h") : null;
        if (h == null || h.length < 6) { rows = List.of(); return; }
        boolean[] blows = Game.flags("i");                                                 // 4 down, 5 sideways, 6 up
        kick = h[1] && blows != null && blows.length > 6 && blows[6] && Game.flag("W", false) && !Game.flag("R", false);
        int n = 0;
        int[] own = new int[10];
        boolean twice = Game.flag("bd", false);                                            // the game asks for the same button twice
        for (int b : new int[] {LEFT, UP, DOWN, RIGHT, ACTION}) {
            if (!h[HINT[b]]) continue;
            int shown = b == ACTION && webMeant(twice) ? WEB : b;
            own[n++] = shown;
            if (twice) own[n++] = shown;
        }
        if (mine.isEmpty() && (n == 0 || Input.hintKind().equals("original") || Game.button(null, 0, true, 0, 0) == 0)) {
            rows = List.of();                                                              // the game shows its own
            scolds(false);
            return;
        }
        if (n > 0) show.add(new Row(java.util.Arrays.copyOf(own, n), false, twice ? "x2" : ""));
        for (Row r : mine) if (show.size() < MOST && !taken(show, r)) show.add(r);
        rows = show;
        hints = h;
        kept = h.clone();
        boolean more = false;
        if (Game.num("ak", 0) == 1) {                                                      // the first level listens only to buttons it shows
            for (Row r : mine) for (int b : r.buttons) if (!kept[HINT[b % 5]]) { kept[HINT[b % 5]] = true; more = true; }
        }
        scolds(more);
        java.util.Arrays.fill(h, false);                                                   // the game draws none itself
    }

    private static boolean scolding;

    /**
     * In its first level the game says once "You must successfully perform each move ..." when a button is pressed that it
     * does not show, and it counts on showing a single one: with the buttons of the new moves lit beside it every press
     * looked wrong, the right one too, and the talk box took that press away (the throw over the head, of all things).
     * While more buttons are lit than the game's own, it does not scold; afterwards it may again.
     */
    private static void scolds(boolean more) {
        if (more) {
            if (Game.flag("ay", false)) { scolding = true; Game.setFlag("ay", false); }
        } else if (scolding) {
            scolding = false;
            if (Game.num("ak", 0) == 1) Game.setFlag("ay", true);
        }
    }

    /** The same buttons do only one thing: the first move that was offered is the one that happens. */
    private static boolean taken(List<Row> show, Row r) {
        for (Row o : show) if (o.together && o.buttons.length == r.buttons.length && java.util.Arrays.equals(o.buttons, r.buttons)) return true;
        return false;
    }

    /** Where the lines were drawn last: left, top, right, bottom. A speech box keeps out of their way. */
    private static volatile int[] place = {0, 0, 0, 0};

    static int above(int left, int top, int right, int bottom) {
        int[] p = place;
        return rows.isEmpty() || right < p[0] || left > p[2] || bottom < p[1] || top > p[3] ? top : Math.max(2, p[1] - (bottom - top) - 3);
    }

    /** The game asks for its one round button. It means the web when he holds someone on it, or when it asks for it twice. */
    private static boolean webMeant(boolean twice) {
        int now = Game.num("aX", 0);
        return Input.ownWeb() && (twice || now == 23 || now == 24);
    }

    /** The picture is drawn: the game gets its list back. */
    public static void giveBack() {
        boolean[] h = hints, k = kept;
        hints = null;
        if (h != null && k != null) System.arraycopy(k, 0, h, 0, h.length);
    }

    /** A dazed enemy in front of him can be kicked up into the air: that is the Up button, not Jump. */
    static boolean kickUp() { return kick && Options.newKeys && !Input.hintKind().equals("original") && Game.playing(); }

    /** Which button the small picture stands for while it is drawn: "web", "takedown", "up" (really up, not jump) or "". */
    public static String buttonShown() { return special.isEmpty() && Input.climbs() ? "up" : special; }

    public static boolean drawing() { return !rows.isEmpty() && Game.playing() && Game.num("U", 0) == 0; }

    public static void draw(Graphics g) {
        try {
            lines(g);
        } catch (RuntimeException e) {
            rows = List.of();
        }
    }

    private static void lines(Graphics g) {
        List<Row> all = rows;
        int middle = Game.num("be", 0) + Game.num("bi", 0) - Game.num("ac", 0), y = Game.num("bf", 0) - Game.num("ad", 0) - 30;
        y = Math.max(y, 12 + (all.size() - 1) * LINE);
        boolean lit = (System.currentTimeMillis() / 220 & 1) == 0;
        g.setClip(0, 0, g.getClipWidth(), g.getClipHeight() - 26);
        Game.lettering(16);                                                                // the game's own small letters
        int high = Game.lineHeight();
        int[] box = {9999, y - (all.size() - 1) * LINE - 7, 0, y + 7};
        for (Row r : all) {
            int wide = width(r), x = Math.max(4, Math.min(middle - wide / 2, g.getClipWidth() - wide - 4));
            box[0] = Math.min(box[0], x);
            box[2] = Math.max(box[2], x + wide);
            for (int i = 0; i < r.buttons.length; i++) {
                if (i > 0) x = sign(g, r.together, r.text.equals("x2"), x, y);
                x += button(g, r.buttons[i], lit, x, y, r.together && r.buttons.length > 1);
            }
            if (!r.text.isEmpty() && !r.text.equals("x2")) Game.write(g, r.text, x + 5, y - high / 2, 20);
            y -= LINE;
        }
        place = box;
        special = "";
    }

    private static int width(Row r) {
        int w = r.text.isEmpty() || r.text.equals("x2") ? 0 : 5 + Game.textWidth(r.text);
        for (int i = 0; i < r.buttons.length; i++) w += (i > 0 ? r.text.equals("x2") ? 2 : 9 : 0) + Game.button(null, r.buttons[i] % 5, true, 0, 0);
        return w;
    }

    /** One button for a page of the menu; returns its width. */
    static int picture(Graphics g, int b, int x, int y) { return button(g, b, true, x, y, true); }

    private static int button(Graphics g, int b, boolean lit, int x, int y, boolean together) {
        special = b == WEB ? "web" : b == FINISH ? "takedown" : b == SPECIAL ? "special" : b == DODGE ? "dodge" : b == UP && (together || kickUp()) ? "up" : "";
        int w = Game.button(g, b % 5, lit, x, y);
        special = "";
        return w;
    }

    /** "+" between buttons pressed together, "/" between buttons that each do something. */
    private static int sign(Graphics g, boolean together, boolean twice, int x, int y) {
        if (twice) return x + 2;
        for (int edge = 1; edge >= 0; edge--) {
            g.setColor(edge == 1 ? 0x101030 : 0xFFFFFF);
            if (together) {
                g.fillRect(x + 2 - edge, y - edge, 5 + 2 * edge, 1 + 2 * edge);
                g.fillRect(x + 4 - edge, y - 2 - edge, 1 + 2 * edge, 5 + 2 * edge);
            } else {
                for (int i = 0; i < 4; i++) g.fillRect(x + 3 + i - edge, y + 2 - 2 * i - edge + 1, 1 + 2 * edge, 2 + 2 * edge);
            }
        }
        return x + 9;
    }
}
