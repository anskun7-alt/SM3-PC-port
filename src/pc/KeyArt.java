package pc;

import java.awt.image.BufferedImage;

/**
 * The game shows the phone's middle button as "OK" in its texts and as a round button above
 * the player, and "up" as an arrow. This makes a second copy of those two small pictures for the
 * thing in the player's hands: the round button carries the name of its key or controller button
 * (a PlayStation controller's shapes are drawn), and the "up" arrow above the player, which asks
 * for a jump, becomes a key with the jump button's name. The other arrows stay arrows.
 */
public final class KeyArt {
    private KeyArt() { }

    /** The two small pictures of buttons are known by their size. */
    public static boolean showsButtons(BufferedImage in) {
        int w = in.getWidth(), h = in.getHeight();
        return (w == 34 && h == 34) || (w == 52 && h == 39);
    }

    /** The copy that shows the PC key, or null when this picture shows no buttons. */
    public static BufferedImage pcVersion(BufferedImage in) {
        try {
            int w = in.getWidth(), h = in.getHeight();
            if (w == 34 && h == 34) return okBoxes(in);
            if (w == 52 && h == 39) return roundButtons(in);
        } catch (RuntimeException e) {
            // the phone's own symbols stay
        }
        return null;
    }

    /** Two "OK" boxes at the top left, one above the other: 11 x 6 pixels of lettering each. */
    private static BufferedImage okBoxes(BufferedImage in) {
        BufferedImage out = copy(in);
        String label = shortName(Input.label("action"), 3);
        if (label.isEmpty()) return null;
        for (int top : new int[] {2, 12}) {
            int fill = most(out, 2, top, 11, 6), ink = other(out, 2, top, 11, 6, fill);
            for (int y = top; y < top + 6; y++) for (int x = 2; x < 13; x++) {
                if (out.getRGB(x, y) == ink) out.setRGB(x, y, fill);
            }
            write(out, label, 2, top, 11, 6, ink);
        }
        return out;
    }

    /**
     * Two round buttons at the right (lit and dark), 12 x 12 each; and two "up" arrows, 19 x 10
     * each: the lit one at 21, 19 and the dark one at 0, 29.
     */
    private static BufferedImage roundButtons(BufferedImage in) {
        BufferedImage out = copy(in);
        String special = Prompts.buttonShown();                                              // a new move asks for another button
        String label = shortName(Input.label(special.equals("web") ? "web" : special.equals("takedown") || special.equals("special") || special.equals("dodge") ? special : "action"), 2);
        if (!label.isEmpty()) {
            write(out, label, 42, 3, 8, 6, 0xFFFFFFFF);
            write(out, label, 42, 15, 8, 6, 0xFFB9C4D6);
        }
        String jump = Input.label("jump");
        if (!jump.isEmpty() && !jump.equalsIgnoreCase("UP") && !special.equals("up")) {
            String name = shortName(jump, 3);
            key(out, name, 21, 19, 0xFFFF4A45, 0xFF29539C, 0xFFFFFFFF);
            key(out, name, 0, 29, 0xFFBC2925, 0xFF05154D, 0xFFB9C4D6);
        }
        return out;
    }

    /** A key with a name on it, in the middle of the 19 x 10 place an arrow had. */
    private static void key(BufferedImage img, String name, int x, int y, int edge, int fill, int ink) {
        for (int yy = y; yy < y + 10; yy++) for (int xx = x; xx < x + 19; xx++) img.setRGB(xx, yy, 0);
        int letters = name.length() == 1 ? 5 : name.length() * 4 - 1;
        int w = Math.min(19, letters + 6), left = x + (19 - w) / 2;
        for (int yy = 0; yy < 10; yy++) for (int xx = 0; xx < w; xx++) {
            boolean corner = (xx == 0 || xx == w - 1) && (yy == 0 || yy == 9);
            if (corner) continue;
            boolean border = xx == 0 || xx == w - 1 || yy == 0 || yy == 9
                    || ((xx == 1 || xx == w - 2) && (yy == 1 || yy == 8));
            img.setRGB(left + xx, y + yy, border ? edge : fill);
        }
        write(img, name, left + 2, y + 2, w - 4, 6, ink);
    }

    // ---- small lettering ---------------------------------------------------------------------

    /** Letters 3 wide and 5 high, read row by row. */
    private static final String ABC = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789<>[]";   // < cross, > circle, [ square, ] triangle
    private static final String[] SHAPES = {
        ".#.#.#####.##.#", "##.#.###.#.###.", ".###..#..#...##", "##.#.##.##.###.", "####..##.#..###",   // A-E
        "####..##.#..#..", ".###..#.##.#.##", "#.##.#####.##.#", "###.#..#..#.###", "..#..#..##.#.#.",   // F-J
        "#.##.###.#.##.#", "#..#..#..#..###", "#.########.##.#", "##.#.##.##.##.#", ".#.#.##.##.#.#.",   // K-O
        "##.#.###.#..#..", ".#.#.##.####.##", "##.#.###.#.##.#", ".###...#...###.", "###.#..#..#..#.",   // P-T
        "#.##.##.##.####", "#.##.##.##.#.#.", "#.##.########.#", "#.##.#.#.#.##.#", "#.##.#.#..#..#.",   // U-Y
        "###..#.#.#..###",                                                                              // Z
        "####.##.##.####", ".#.##..#..#.###", "##...#.#.#..###", "##...#.#...###.", "#.##.####..#..#",   // 0-4
        "####..##...###.", ".###..####.####", "###..#.#..#..#.", "####.#####.####", "####.####..###.",   // 5-9
        "#.##.#.#.#.##.#", ".#.#.##.##.#.#.", "####.##.##.####", ".#..#.#.##.####",                      // the four shapes, small
    };
    /** A letter alone on a button: 5 wide and 6 high, read row by row (same order as ABC). */
    private static final String[] BIG = {
        "..#...#.#.#...#######...##...#",   // A
        "####.#...#####.#...##...#####.",   // B
        ".#####....#....#....#.....####",   // C
        "####.#...##...##...##...#####.",   // D
        "######....####.#....#....#####",   // E
        "######....####.#....#....#....",   // F
        ".#####....#..###...##...#.####",   // G
        "#...##...#######...##...##...#",   // H
        "#####..#....#....#....#..#####",   // I
        "..###....#....#....##...#.###.",   // J
        "#...##..#.###..#..#.#...##...#",   // K
        "#....#....#....#....#....#####",   // L
        "#...###.###.#.##...##...##...#",   // M
        "#...###..##.#.##..###...##...#",   // N
        ".###.#...##...##...##...#.###.",   // O
        "####.#...##...#####.#....#....",   // P
        ".###.#...##...##.#.##..#..##.#",   // Q
        "####.#...##...#####.#..#.#...#",   // R
        ".#####.....###.....#....#####.",   // S
        "#####..#....#....#....#....#..",   // T
        "#...##...##...##...##...#.###.",   // U
        "#...##...##...##...#.#.#...#..",   // V
        "#...##...##...##.#.###.###...#",   // W
        "#...#.#.#...#....#...#.#.#...#",   // X
        "#...#.#.#...#....#....#....#..",   // Y
        "#####...#...#...#...#....#####",   // Z
        ".###.#..###.#.###..##...#.###.",   // 0
        "..#...##....#....#....#...###.",   // 1
        ".###.#...#...#...#...#...#####",   // 2
        "####.....#.###.....#....#####.",   // 3
        "#..#.#..#.#..#.#####...#....#.",   // 4
        "######....####.....#....#####.",   // 5
        ".###.#....####.#...##...#.###.",   // 6
        "#####....#...#...#....#....#..",   // 7
        ".###.#...#.###.#...##...#.###.",   // 8
        ".###.#...##...#.####....#.###.",   // 9
        "#...#.#.#...#....#...#.#.#...#",   // cross
        ".###.#...##...##...##...#.###.",   // circle
        "######...##...##...##...######",   // square
        "..#....#...#.#..#.#.#...######",   // triangle
    };

    /** One letter is drawn large (5 x 6); two or three are small (3 x 5, stretched to 6 rows). */
    private static void write(BufferedImage img, String s, int x, int y, int w, int h, int ink) {
        boolean big = s.length() == 1;
        int lw = big ? 5 : 3, total = s.length() * lw + (s.length() - 1);
        int at = x + (w - total + 1) / 2;
        for (char ch : s.toCharArray()) {
            int i = ABC.indexOf(ch);
            for (int row = 0; row < 6 && row < h; row++) {
                int from = big || row < 3 ? row : row - 1;       // small letters: row 2 is used twice
                for (int col = 0; col < lw; col++) {
                    if (i < 0 || (big ? BIG[i] : SHAPES[i]).charAt(from * lw + col) != '#') continue;
                    int px = at + col, py = y + row;
                    if (px >= 0 && px < img.getWidth() && py >= 0 && py < img.getHeight()) img.setRGB(px, py, ink);
                }
            }
            at += lw + 1;
        }
    }
    /** "ENTER" does not fit on a button: ENT, SPC, ESC ... (at most max letters). */
    static String shortName(String key, int max) {
        String k = key == null ? "" : key.toUpperCase().replaceAll("[^A-Z0-9]", "");
        switch (k) {
            case "CROSS": return "<";
            case "CIRCLE": return ">";
            case "SQUARE": return "[";
            case "TRIANGLE": return "]";
            case "START": k = "STA"; break;
            case "OPTIONS": k = "OPT"; break;
            case "SHARE": k = "SHR"; break;
            case "BACK": k = "BK"; break;
            case "ENTER": k = "ENT"; break;
            case "SPACE": k = "SPC"; break;
            case "ESCAPE": k = "ESC"; break;
            case "SHIFT": k = "SHF"; break;
            case "CONTROL": case "CTRL": k = "CTL"; break;
            case "BACKSPACE": k = "BSP"; break;
            case "DOWN": k = "DN"; break;
            case "LEFT": k = "LT"; break;
            case "RIGHT": k = "RT"; break;
            default:
                if (k.matches("NUM(PAD)?\\d")) k = "N" + k.charAt(k.length() - 1);
        }
        return k.length() > max ? k.substring(0, max) : k;
    }

    private static int most(BufferedImage img, int x, int y, int w, int h) {
        return pick(img, x, y, w, h, 0, false);
    }

    private static int other(BufferedImage img, int x, int y, int w, int h, int not) {
        return pick(img, x, y, w, h, not, true);
    }

    /** The colour used most in a small area (optionally leaving one colour out). */
    private static int pick(BufferedImage img, int x, int y, int w, int h, int not, boolean skip) {
        java.util.Map<Integer, Integer> count = new java.util.HashMap<>();
        for (int yy = y; yy < y + h; yy++) for (int xx = x; xx < x + w; xx++) {
            int c = img.getRGB(xx, yy);
            if (skip && c == not) continue;
            count.merge(c, 1, Integer::sum);
        }
        int best = not, n = -1;
        for (java.util.Map.Entry<Integer, Integer> e : count.entrySet()) {
            if (e.getValue() > n) { n = e.getValue(); best = e.getKey(); }
        }
        return best;
    }

    private static BufferedImage copy(BufferedImage in) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = out.createGraphics();
        g.drawImage(in, 0, 0, null);
        g.dispose();
        return out;
    }
}
