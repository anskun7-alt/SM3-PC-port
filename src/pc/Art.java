package pc;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * New pictures out of the game's own. Every picture of Spider-Man is put together from small pieces: thighs,
 * shins, arms and fists at many angles, bodies, heads. Here they are put together in new ways (a bridge for the
 * suplex, a punch in the air, the dance), and added behind the pictures and animations the game has loaded.
 * Nothing is written down anywhere: the lists exist only while the game runs, and the game file stays as it is.
 *
 * A new picture is a line of words: "#69" takes over a whole picture of the game, "#69-6,25" without those
 * pieces, "#84:109,116" only those, each with ">x,y" moved; "15@17,-5" puts one piece with its middle there
 * (from his feet, up is minus), "f1" upside down, "f2" mirrored. Later ones lie over earlier ones.
 */
final class Art {
    private Art() { }

    // the new pictures, in the order of LINES
    static final int BRIDGE = 0, ARCH = 1, LEAN = 2, AIR_WIND = 3, AIR_PUNCH = 4, FIST = 5, HIPS_LEFT = 6, HIPS_RIGHT = 7, ARMS_UP = 8,
            POINT = 9, POINT_DOWN = 10, STRUT = 11, STRUT_2 = 12, HAIR = 13, CHEST = 14, CHEST_BACK = 15, CLASP = 16, CLAP = 17, UP_BACK = 18, UP_FRONT = 19, ROLL_BACK = 20, ROLL_FRONT = 21, NOBODY = 22;

    private static final String BODY = "15@-14,-5 11@3.5,-20 15@9,-5f2 54@-17,4.5 54@13,4.5f2 2@-9.5,-20.5 139@-3.5,-27.5 140@-3.5,-34.5 141@-3.5,-44.5 ";
    private static final String[] LINES = {
        // the suplex: on his head and both feet, back bent, hands locked around the other one
        "10@8,-18 14@13,-4 54@17,4.5f2 #71:186,187,233 9@12,-19 15@18,-4f2 54@22,4.5f2 86@-9,-11 115@-17,-18 116@-22,-24",
        "8@9,-20 15@18,-5f2 54@22,4.5f2 #69-6,25,27,29,15,9,249,251,255 9@8,-16.5 15@13,-5f2 54@17,4.5f2",
        "12@8,-17 15@11,-4f2 54@15,4.5f2 #67:192,237,193,79,114,116 11@4,-18 15@5,-4f2 54@9,4.5f2",
        // in the air: the fist back, the fist out
        "#121-94,115,120 96@7,-31 104@12,-29 116@18,-33",
        "#121-94,115,120 99@10,-34.5 113@20,-35 116@28,-34.5",
        // down on one fist
        "#52-101,123,78 78@5.5,-12.5 101@3,-1.5 116@1,4.5",
        // the dance
        "15@-14,-5 11@-.5,-20 15@8,-5f2 54@-17,4.5 54@12,4.5f2 2@-11.5,-20.5 139@-7,-27.5 140@-5.5,-34.5 141@-3.5,-44.5 222@-1.5,-52 109@-14.5,-58.5 109@7.5,-59.5f2 87@-14.5,-48 90@6.5,-48 116@-8.5,-66.5 116@2.5,-66.5",
        "15@-13,-5 11@5.5,-20 15@10,-5f2 54@-16,4.5 54@14,4.5f2 2@-6.5,-20.5 139@-.5,-27.5 140@-1.5,-34.5 141@-3.5,-44.5 222@-4.5,-52 109@-14.5,-58.5 109@7.5,-59.5f2 87@-14.5,-48 90@6.5,-48 116@-8.5,-66.5 116@2.5,-66.5",
        BODY + "222@-2.5,-52 109@-14.5,-58.5 109@7.5,-59.5f2 87@-14.5,-48 90@6.5,-48 116@-8.5,-66.5 116@2.5,-66.5",
        "80@-11.5,-41.5 115@-11,-33 116@-7,-28 " + BODY + "223@-.5,-51.5 99@8,-44 113@18,-44.5 121@28,-44.5",
        "80@-11.5,-41.5 115@-11,-33 116@-7,-28 " + BODY + "223@-.5,-51 97@5,-41 115@12,-33 121@20,-27",
        "#170:15,1,54,61 #3:80,102,117,97,115,118,139,140,141>6,0 223@5,-51.5",
        "#172:15,0,13,14,54,61 #3:80,102,117,97,115,118,139,140,141>7,1 224@6,-50.5",
        "80@-11.5,-41.5 115@-11,-33 116@-7,-28 " + BODY + "223@-1.5,-52 91@6,-47 105@6,-54 116@0,-56",
        "#165", "#166", "#163",
        // his hands meet above his head; then they are apart, and only his hips go back and to the front; the same with his arms before his chest
        BODY + "222@-2.5,-52 109@-12,-58.5 109@5,-59.5f2 87@-12.5,-48 90@4.5,-48 116@-6,-66.5 116@0,-66.5",
        "#166:12,54,15,26 #163:142,143,147>-15,-2 222@-2,-44 109@-14.5,-51 109@8,-52f2 87@-14,-40.5 90@7,-40.5 116@-8.5,-59 116@3,-59",
        "#163:26,11,15,54,3 #166:136,137,138>14,2 222@2.5,-42 109@-9.5,-49 109@13,-50f2 87@-9,-38.5 90@12,-38.5 116@-3.5,-57 116@8,-57",
        "#166:12,54,15,26 #163:142,103,80,143,147,223,113,116,81>-15,-2",
        "#163:26,11,15,54,3 #166:74,97,136,137,138,116,75,114,224>14,2",
        "",                                                                                  // nothing at all: a move draws him itself, with joints (see Puppet)
    };

    private static final int MOVE = 8, CROUCH = 7, LAND = 6;
    private static final int[][] JUMP = {                                                  // picture, how long, how far, how high: one even arc up and over
        {53, 24, 0, 0}, {128, 40, 4, -12}, {128, 40, 12, -30}, {120, 40, 20, -45}, {120, 40, 28, -57}, {121, 40, 36, -67}, {121, 40, 44, -75}, {121, 40, 52, -81},
        {64, 40, 60, -85}, {65, 40, 68, -87}, {65, 40, 76, -88}, {65, 40, 84, -88}, {64, 40, 92, -86}, {63, 36, 100, -83}, {63, 1, 109, -80}};
    private static final int[][] CROUCHED = {{52, 70, 0, 0}, {53, 70, 0, 0}};
    private static final int[][] LANDED = {{64, 45, 0, 0}, {52, 90, 0, 0}, {53, 80, 0, 0}, {29, 70, 0, 0}};

    private static Object canvas;
    private static Field fA, fB, fC, fD, fK, fT, fIds;
    private static boolean missing;
    private static int[] mine;                                                             // the list as it is when everything of ours is in it
    private static int show = -1, base;
    private static int[] oldMoves, newMoves;
    private static boolean jumpOn;

    private static Field in(String name, Class<?> type) { Field f = Fixes.look(canvas, "c", name, type); if (f == null) missing = true; return f; }

    /** Once in every picture: after the game has loaded its lists again, ours are added again. */
    static void step(boolean on) throws ReflectiveOperationException {
        if (canvas != Game.canvas()) {
            canvas = Game.canvas();
            missing = false;
            fA = in("a", int[][].class); fB = in("b", int[][].class); fC = in("c", int[][].class); fD = in("d", int[][].class);
            fK = in("a", byte[][].class); fT = in("c", char[][].class); fIds = in("b", char[].class);
            mine = null;
        }
        if (missing) return;
        int s = set(13312);
        int[][] a = (int[][]) fA.get(canvas);
        if (s < 0) { show = -1; return; }
        if (a[s] != mine) {
            show = -1;
            try { add(s); } catch (RuntimeException e) { missing = true; Home.log("new pictures: the game's lists are not what was expected", e); return; }
            mine = a[s];
            jumpOn = false;
        }
        if (on != jumpOn && oldMoves != null) {
            jumpOn = on;
            int[] v = on ? newMoves : oldMoves;
            mine[MOVE] = v[0];
            mine[LAND] = v[1];
            mine[CROUCH] = v[2];
        }
    }

    /** Are the new pictures there? */
    static boolean ready() { return show >= 0 && !missing; }

    /** Is his jump the new one? */
    static boolean jump() { return ready() && jumpOn; }

    private static int set(int id) throws ReflectiveOperationException {
        char[] ids = (char[]) fIds.get(canvas);
        int[][] a = (int[][]) fA.get(canvas);
        if (ids == null || a == null) return -1;
        for (int i = 0; i < ids.length && i < a.length; i++) if (ids[i] == id && a[i] != null) return i;
        return -1;
    }

    /** One of the new pictures, until the next picture. */
    static void pose(int which) throws ReflectiveOperationException { if (ready()) Moves.pose(5, show, base + which, 0); }

    /** Any picture of the game's own, by its number. */
    static void picture(int number) throws ReflectiveOperationException { if (ready()) Moves.pose(5, show, number, 0); }

    /** The number of the picture someone shows now; who = his clock. */
    static int frame(int who) throws ReflectiveOperationException {
        short[] clock = Moves.clock();
        int at = who * 8, s = clock[at];
        if (fA == null || fB == null) return 0;
        return ((int[][]) fB.get(canvas))[s][(((int[][]) fA.get(canvas))[s][clock[at + 1]] >>> 16) + clock[at + 7]] >>> 22;
    }

    /** For the pictures in between (see Glide). His list of pictures. */
    static int his() throws ReflectiveOperationException { return set(13312); }

    /** Is that the animation in which any picture can be held? Then nothing follows. */
    static boolean shows(int animation) { return animation == show; }

    /** What one picture of a list is made of; null = nothing. */
    static int[][] pieces(int s, int n) throws ReflectiveOperationException {
        if (fC == null || canvas == null) return null;
        int[][] all = (int[][]) fC.get(canvas), places = (int[][]) fD.get(canvas);
        if (s < 0 || s >= all.length || all[s] == null) return null;
        int[] list = all[s] == empty ? whole : all[s];
        if (n < 0 || n >= list.length || (list[n] & 255) == 0) return null;
        int[][] out = new int[list[n] & 255][];
        for (int i = 0; i < out.length; i++) { int w = places[s][(list[n] >>> 16) + i]; out[i] = new int[] {w >>> 22, w << 10 >> 22, w << 20 >> 22, w & 3}; }
        return out;
    }

    /** How long that step of his animation lasts. */
    static int lasts(int who, int step) throws ReflectiveOperationException {
        short[] c = Moves.clock();
        int at = who * 8, s = c[at], first = ((int[][]) fA.get(canvas))[s][c[at + 1]] >>> 16;
        return ((char[][]) fT.get(canvas))[s][((byte[][]) fK.get(canvas))[s][first + step] & 63];
    }

    /** The number of the picture that comes after this one, -1 = none is known. */
    static int after(int who) throws ReflectiveOperationException {
        short[] c = Moves.clock();
        int at = who * 8, s = c[at], a = ((int[][]) fA.get(canvas))[s][c[at + 1]], many = a & 1023, step = c[at + 2] + 1;
        if (c[at + 2] != c[at + 7] || c[at + 3] == 0) return -1;
        if (step >= many) { if (c[at + 3] == 1) return -1; step = 0; }
        return ((int[][]) fB.get(canvas))[s][(a >>> 16) + step] >>> 22;
    }

    /** What the picture someone shows now is made of: the small pictures, where each is put from his feet, and how it is turned over. */
    static int[][] parts(int who) throws ReflectiveOperationException {
        int s = Moves.clock()[who * 8], n = frame(who), v = ((int[][]) fC.get(canvas))[s][n];
        int[] places = ((int[][]) fD.get(canvas))[s];
        int[][] out = new int[v & 255][];
        for (int i = 0; i < out.length; i++) { int w = places[(v >>> 16) + i]; out[i] = new int[] {w >>> 22, w << 10 >> 22, w << 20 >> 22, w & 3}; }
        return out;
    }

    private static int[] whole, empty;                                                       // what his pictures are made of, and the same with nothing in them
    private static int blanked = -1;

    /** The game goes on with everything he does (its pictures also carry him along), but nothing of him is seen: a move draws him. */
    static void blank(boolean on) throws ReflectiveOperationException {
        if (fC == null || canvas == null) return;
        int[][] all = (int[][]) fC.get(canvas);
        if (blanked >= 0 && blanked < all.length && all[blanked] == empty) all[blanked] = whole;
        blanked = -1;
        if (!on) return;
        int s = Moves.clock()[40];
        if (s < 0 || s >= all.length || all[s] == null) return;
        whole = all[s];
        empty = new int[whole.length];
        all[s] = empty;
        blanked = s;
    }

    static boolean blank() { return blanked >= 0; }

    /** Does the game draw nobody now where Spider-Man is? Only then a move may draw him itself. */
    static boolean gone() throws ReflectiveOperationException {
        int s = Moves.clock()[40];
        if (fC == null || canvas == null) return false;
        int[] frames = ((int[][]) fC.get(canvas))[s];
        int n = frame(5);
        return n >= 0 && n < frames.length && (frames[n] & 255) == 0;
    }

    /** Someone is not drawn by the game until the next picture (a move draws him itself). */
    static void hide(int who) throws ReflectiveOperationException {
        if (who == 5 && Moves.clock()[who * 8] == set(13312)) { pose(NOBODY); return; }                                             // on his feet he has an empty picture of his own; on walls the game uses another list
        int s = Moves.clock()[who * 8];
        int[][] a = (int[][]) fA.get(canvas), frames = (int[][]) fC.get(canvas);
        if (hidden.get(a[s]) == null) {
            frames[s] = Arrays.copyOf(frames[s], frames[s].length + 1);                       // a picture of no pieces at all
            int entry = steps(s, new int[][] {{frames[s].length - 1, 100, 0, 0}}, 1);
            a[s] = Arrays.copyOf(a[s], a[s].length + 1);
            a[s][a[s].length - 1] = entry;
            if (hidden.size() > 20) hidden.clear();
            hidden.put(a[s], a[s].length - 1);
        }
        Moves.pose(who, hidden.get(a[s]), 0, 0);
    }

    private static final java.util.Map<int[], Integer> hidden = new java.util.IdentityHashMap<>();

    /** The same, and the game moves him down so far. */
    static void down(int number, int far) throws ReflectiveOperationException { Moves.pose(5, show, number, far); }

    private static void add(int s) throws ReflectiveOperationException {
        int[][] frames = (int[][]) fC.get(canvas), places = (int[][]) fD.get(canvas);
        Object[] pieces = Game.pictures("h");
        if (pieces == null || pieces.length < 246 || frames[s].length < 230) throw new IllegalStateException("pictures " + (pieces == null ? -1 : pieces.length));
        int[] c = frames[s], d = places[s];
        List<Integer> more = new ArrayList<>();
        int[] firsts = new int[LINES.length];
        for (int n = 0; n < LINES.length; n++) {
            List<Integer> one = line(LINES[n], c, d, pieces);
            firsts[n] = d.length + more.size() << 16 | one.size();
            more.addAll(one);
        }
        base = c.length;
        int[] nd = Arrays.copyOf(d, d.length + more.size()), nc = Arrays.copyOf(c, c.length + firsts.length);
        for (int i = 0; i < more.size(); i++) nd[d.length + i] = more.get(i);
        System.arraycopy(firsts, 0, nc, c.length, firsts.length);
        places[s] = nd;
        frames[s] = nc;
        oldMoves = new int[] {((int[][]) fA.get(canvas))[s][MOVE], ((int[][]) fA.get(canvas))[s][LAND], ((int[][]) fA.get(canvas))[s][CROUCH]};
        newMoves = new int[] {steps(s, JUMP, 1), steps(s, LANDED, 1), steps(s, CROUCHED, 1)};
        show = showAll(s, nc.length);
    }

    /** An animation in which every picture is one step, so that any of them can be held. */
    private static int showAll(int s, int many) throws ReflectiveOperationException {
        int[][] all = new int[many][];
        for (int i = 0; i < many; i++) all[i] = new int[] {i, 100, 0, 0};
        int entry = steps(s, all, 1);
        int[][] a = (int[][]) fA.get(canvas);
        a[s] = Arrays.copyOf(a[s], a[s].length + 1);
        a[s][a[s].length - 1] = entry;
        return a[s].length - 1;
    }

    /** Adds the steps of an animation behind the others; the answer is what its place in the list of animations needs. */
    private static int steps(int s, int[][] steps, int rounds) throws ReflectiveOperationException {
        int[][] b = (int[][]) fB.get(canvas);
        byte[][] k = (byte[][]) fK.get(canvas);
        int first = b[s].length;
        b[s] = Arrays.copyOf(b[s], first + steps.length);
        k[s] = Arrays.copyOf(k[s], first + steps.length);
        for (int i = 0; i < steps.length; i++) {
            int[] one = steps[i];
            boolean moves = i + 1 < steps.length && (steps[i + 1][2] != one[2] || steps[i + 1][3] != one[3]);
            b[s][first + i] = one[0] << 22 | (one[2] & 1023) << 12 | (one[3] & 1023) << 2 | (moves ? 1 : 0);
            k[s][first + i] = (byte) time(s, one[1]);
        }
        return first << 16 | (rounds & 63) << 10 | steps.length;
    }

    /** The place of a length of time in the game's list; a new one is added while there is room (64). */
    private static int time(int s, int ms) throws ReflectiveOperationException {
        char[][] t = (char[][]) fT.get(canvas);
        int best = 0;
        for (int i = 0; i < t[s].length; i++) {
            if (t[s][i] == ms) return i;
            if (Math.abs(t[s][i] - ms) < Math.abs(t[s][best] - ms)) best = i;
        }
        if (t[s].length >= 64) return best;
        t[s] = Arrays.copyOf(t[s], t[s].length + 1);
        t[s][t[s].length - 1] = (char) ms;
        return t[s].length - 1;
    }

    private static List<Integer> line(String line, int[] c, int[] d, Object[] pieces) throws ReflectiveOperationException {
        List<Integer> out = new ArrayList<>();
        for (String word : line.trim().split("\\s+")) {
            if (word.isEmpty()) continue;
            if (!word.startsWith("#")) {
                String[] p = word.split("@"), at = p[1].split("f")[0].split(",");
                int flip = p[1].contains("f") ? Integer.parseInt(p[1].substring(p[1].indexOf('f') + 1)) : 0, piece = Integer.parseInt(p[0]);
                int[] m = Game.measure(pieces[piece]);                                      // its own place, width and height
                double x = Double.parseDouble(at[0]), y = Double.parseDouble(at[1]);
                if ((flip & 2) != 0) x = -x;
                if ((flip & 1) != 0) y = -y;
                out.add(place(piece, (int) Math.round(x - m[2] / 2.0 - m[0]), (int) Math.round(y - m[3] / 2.0 - m[1]), flip));
                continue;
            }
            String[] moved = word.substring(1).split(">");
            int dx = 0, dy = 0;
            if (moved.length > 1) { String[] q = moved[1].split(","); dx = Integer.parseInt(q[0]); dy = Integer.parseInt(q[1]); }
            boolean only = moved[0].contains(":");
            String[] q = moved[0].split("[:-]");
            List<String> named = q.length > 1 ? Arrays.asList(q[1].split(",")) : new ArrayList<>();
            int v = c[Integer.parseInt(q[0])], first = v >>> 16;
            for (int i = first; i < first + (v & 255); i++) {
                int w = d[i], piece = w >>> 22, flip = w & 3;
                if (named.contains("" + piece) != only && (only || !named.isEmpty())) continue;
                out.add(place(piece, (w << 10 >> 22) + ((flip & 2) != 0 ? -dx : dx), (w << 20 >> 22) + ((flip & 1) != 0 ? -dy : dy), flip));
            }
        }
        return out;
    }

    private static int place(int piece, int dx, int dy, int flip) { return piece << 22 | (dx & 1023) << 12 | (dy & 1023) << 2 | flip; }

    /** Anyone's clock stops at one picture of his own set. */
    static void still(int who, int picture) throws ReflectiveOperationException {
        short[] clock = Moves.clock();
        int s = clock[who * 8], at = 0;
        int[] steps = Moves.steps(s);
        while (at < steps.length && steps[at] >>> 22 != picture) at++;
        if (at < steps.length) Moves.pose(who, 0, at, 0);
    }
}
