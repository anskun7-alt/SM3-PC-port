package pc;

import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/**
 * The men with the rocket launchers: people of their own, in sand-coloured armour with a black helmet and an
 * orange visor. They are added to a level when it begins and stand where the phone game had nobody at all, far
 * from everyone else. The game's own gunmen keep their pistols.
 *
 * To the game they are more of its big men, so every blow, web and throw works on them. Only their pictures are
 * dyed while they are drawn (see GameLoader, which lets this class know whose picture comes next), and their
 * pistols and knives are left out.
 */
public final class Troopers {
    private Troopers() { }

    private static final int CLOCKS = 970, KIND = 2, MOST = 4;                              // animation clocks the game never uses
    private static final Map<Integer, Integer> dyed = new HashMap<>();                      // whose pictures: the numbers of their clocks; 0 = a rocket man, 1 ... = a gang leader (Chiefs)
    private static Object people;                                                          // the game's list of enemies they are in already
    private static Set<Image> sheets = new HashSet<>();
    private static Object sheetsOf, bigOnes;
    private static final List<int[]> weapons = new ArrayList<>(), coats = new ArrayList<>(), legs = new ArrayList<>(), heads = new ArrayList<>();
    private static boolean now, inside, blank;
    private static int look;

    /** The list of people of this round. */
    static Object people() { return people; }

    /** Is this enemy one of them? (The game changes the order of its list, the clock stays his.) */
    static boolean is(int i) throws ReflectiveOperationException { return i >= 0 && i < Moves.count() && dyed.getOrDefault(Moves.clockOf(i), -1) == 0; }

    /** Where in the list he is now, or -1. */
    static int find(int clock) throws ReflectiveOperationException {
        for (int i = 0; i < Moves.count(); i++) if (Moves.clockOf(i) == clock) return i;
        return -1;
    }

    // ---- who is drawn in front of whom (see GameLoader.patchCrowd) -----------------------------------------

    private static java.lang.reflect.Method drawsHim, drawsThem;
    private static Object drawnIn;
    private static boolean later, hero;
    static boolean shows;                                                                  // did the game itself draw him in this picture?

    private static void draw(Object canvas, Graphics g, boolean him) {
        try {
            if (drawnIn != canvas) {
                drawsHim = drawsThem = null;
                for (Class<?> k = canvas.getClass(); k != null; k = k.getSuperclass()) {
                    if (!k.getName().equals("e")) continue;
                    drawsHim = k.getDeclaredMethod("q", Graphics.class);
                    drawsThem = k.getDeclaredMethod("w", Graphics.class);
                    drawsHim.setAccessible(true);
                    drawsThem.setAccessible(true);
                }
                drawnIn = canvas;
            }
            if (him) shows = !Art.gone();
            hero = him;
            try { (him ? drawsHim : drawsThem).invoke(canvas, g); } finally { hero = false; }
        } catch (ReflectiveOperationException | RuntimeException e) { Home.log("people: one was not drawn", e); }
    }

    /** The game draws Spider-Man now: he waits until the others are there, so that nobody stands in front of him. */
    public static void hero(Object canvas, Graphics g) {
        int now = Game.num("aX", 0);
        later = now != 57 && now != 34;                                                    // on someone's shoulders, and while one flies over his head, it is right as it is
        if (!later) draw(canvas, g, true);
    }

    /** The game draws the enemies now. */
    public static void crowd(Object canvas, Graphics g) {
        draw(canvas, g, false);
        if (later) { later = false; draw(canvas, g, true); }
    }

    /** Someone hangs in a web with a clock of his own: he keeps his colours. */
    static void same(int clock, int as) { if (dyed.containsKey(as)) dyed.put(clock, dyed.get(as)); else dyed.remove(clock); }

    // ---- where nobody was ------------------------------------------------------------------------------

    static void step() throws ReflectiveOperationException {
        Object list = Moves.in("k", short[].class).get(null);
        if (list == null || list == people) return;
        people = list;
        dyed.clear();
        Chiefs.nobody();
        int level = Game.num("ak", 0), count = Moves.count();
        if (level < 2 || Moves.boss() || count < 3 || Game.pictures("v") == null) return;
        int strength = 0;
        for (int i = 0; i < count; i++) if (Moves.kind(i) == KIND) strength = Math.max(strength, Moves.health()[i]);
        if (strength == 0) strength = 150;
        longer(count + MOST + 1);
        people = Moves.in("k", short[].class).get(null);
        int[] chief = chief();
        if (chief != null) {
            int hard = strength * (level > 6 ? 9 : 8) / 5;                                 // nearly twice as strong as one of the big men, not three times
            stand(chief, Chiefs.CLOCK, hard);
            Chiefs.begins(hard, level);
            dyed.put(Chiefs.CLOCK, Chiefs.look());
        }
        if (level < 4) return;                                                             // the first missions have no rocket launchers
        int clock = CLOCKS;
        for (int[] p : places(Math.min(MOST, 2 + level / 3))) {
            dyed.put(clock, 0);
            stand(p, clock++, strength);
        }
    }

    /** One more of the big men, there. */
    private static void stand(int[] p, int clock, int strength) throws ReflectiveOperationException {
            int i = Moves.count(), towards = p[2];
            put("g", i, clock);
            bytes("e", i, KIND);
            for (String n : new String[] {"f", "h", "g", "k", "j"}) bytes(n, i, 0);
            bytes("i", i, 0);
            put("i", i, strength);
            put("j", i, strength);
            put("k", i, p[0]);
            put("l", i, p[1]);
            put("m", i, p[0] - 25);
            put("n", i, p[1] - 50);
            put("o", i, p[0] + 66);
            put("p", i, p[0] - 66);
            put("q", i, 14 * 22);
            put("r", i, towards);
            Game.setNum("bH", i + 1);
            Game.run("e", i, 0);
    }

    private static void put(String name, int i, int value) throws ReflectiveOperationException { ((short[]) Moves.in(name, short[].class).get(null))[i] = (short) value; }
    private static void bytes(String name, int i, int value) throws ReflectiveOperationException { ((byte[]) Moves.in(name, byte[].class).get(null))[i] = (byte) value; }

    /** All the game's lists about its enemies get more room at the end. */
    private static void longer(int wanted) throws ReflectiveOperationException {
        int have = ((short[]) Moves.in("k", short[].class).get(null)).length, room = Math.max(wanted, have);
        for (char n = 'f'; n <= 'r'; n++) { Field f = Moves.in("" + n, short[].class); f.set(null, java.util.Arrays.copyOf((short[]) f.get(null), room)); }
        for (char n = 'e'; n <= 'k'; n++) { Field f = Moves.in("" + n, byte[].class); f.set(null, java.util.Arrays.copyOf((byte[]) f.get(null), room)); }
        for (char n = 'a'; n <= 'b'; n++) { Field f = Moves.in("" + n, boolean[].class); f.set(null, java.util.Arrays.copyOf((boolean[]) f.get(null), room)); }
        Game.setNum("bG", room);
    }

    /** A long floor for the leader, well on the way to the end of the level, the others not too near. */
    private static int[] chief() throws ReflectiveOperationException {
        int px = Game.num("bb", 0), from = Game.num("au", 0), to = Game.num("av", 0), end = px - from < to - px ? to : from, goal = px + (end - px) * 2 / 3;
        int[] best = null;
        double least = 1 << 20;
        for (int[] p : floors(88, 176)) {
            double nearest = Math.hypot(p[0] - px, p[1] - Game.num("bc", 0)) - 260;
            for (int i = 0; i < Moves.count(); i++) nearest = Math.min(nearest, Math.hypot(p[0] - Moves.placeX(i), (p[1] - Moves.placeY(i)) * 1.7));
            double cost = Math.abs(p[0] - goal) + Math.max(0, 200 - nearest) * 6 - p[3] * .6;
            if (nearest > 70 && cost < least) { least = cost; best = p; }
        }
        return best;
    }

    /** Floors nobody stands near, where he could come, with room for a rocket to fly: the emptiest first. */
    private static List<int[]> places(int most) throws ReflectiveOperationException {
        List<int[]> found = floors(66, 154), taken = new ArrayList<>();
        int px = Game.num("bb", 0), py = Game.num("bc", 0);
        for (int i = 0; i < Moves.count(); i++) taken.add(new int[] {Moves.placeX(i), Moves.placeY(i)});
        taken.add(new int[] {px, py});
        return apart(found, taken, most);
    }

    /** Every floor with so much room to both sides and so much to one: x, y, where the room is, how much in all. */
    static List<int[]> floors(int both, int one) throws ReflectiveOperationException {
        List<int[]> found = new ArrayList<>();
        int px = Game.num("bb", 0), py = Game.num("bc", 0), from = Game.num("au", 0) + 70, to = Game.num("av", 0) - 70;
        boolean[] air = Moves.airFrom(px, py);
        int rows = Moves.rows();
        for (int row = 5; row < rows; row++) for (int x = from; x < to; x += 22) {
            int y = row * 22;
            if (!stands(x, y, air)) continue;
            int[] free = new int[2];                                                       // how far he can see to each side
            for (int s = 0; s < 2; s++) for (int at = 22; at <= 264 && stands(x + (s * 2 - 1) * at, y, air); at += 22) free[s] = at;
            if (Math.min(free[0], free[1]) < both || Math.max(free[0], free[1]) < one) continue;
            found.add(new int[] {x, y, free[0] > free[1] ? 2 : 0, free[0] + free[1]});
        }
        return found;
    }

    private static List<int[]> apart(List<int[]> found, List<int[]> taken, int most) {
        List<int[]> out = new ArrayList<>();
        for (double least = 300; out.size() < most; ) {
            int[] best = null;
            double far = least;
            for (int[] p : found) {
                double nearest = 1 << 20;
                for (int[] t : taken) nearest = Math.min(nearest, Math.hypot(p[0] - t[0], (p[1] - t[1]) * 1.7));
                for (int[] t : out) nearest = Math.min(nearest, Math.hypot(p[0] - t[0], (p[1] - t[1]) * 1.2) * .6);
                if (nearest > far) { far = nearest; best = p; }
            }
            if (best == null && least > 250 && out.size() < 2) { least = 210; continue; }     // a full level: a little nearer to the others
            if (best == null) break;
            out.add(best);
        }
        return out;
    }

    private static boolean stands(int x, int y, boolean[] air) throws ReflectiveOperationException {
        return Moves.ground(x, y) && Moves.free(x, y - 11, air) && Moves.free(x, y - 33, air) && Moves.free(x, y - 55, air);
    }

    // ---- what he looks like ------------------------------------------------------------------------------

    /** The game is about to draw this person (called by the changed routine of the game, see GameLoader). */
    /** The answer is where he is drawn from left to right (see Edge). */
    public static int next(Graphics g, Object[] pieces, int clock, int x, int y, int way) {
        if (inside) return Others.draws(g, pieces, clock, x, y, way) ? -9999 : x;
        Hurl.under(g);                                                                      // what lies in the street is drawn before everyone
        Integer his = dyed.get(clock);
        if (his == null) { int role = Roles.look(clock); if (role != 0) his = role; }
        now = his != null;
        blank = false;
        if (!now) {
            if (clock != 5) return Others.draws(g, pieces, clock, x, y, way) ? -9999 : x;
            x += Edge.shift();
            return hero && Glide.game(g, x, y, way) ? -9999 : x;                             // he is drawn already, between two of his pictures
        }
        look = his;
        try {
            sheets(pieces);
            if (look == 0) blank = Launcherman.draw(g, clock, Art.frame(clock), x, y, way);
            else if (look < BARE) large(g, clock, x, y, way);
            if (!blank && Others.draws(g, pieces, clock, x, y, way)) return -9999;
        } catch (ReflectiveOperationException | RuntimeException e) { now = blank = inside = false; }
        return x;
    }

    /** In whose colours the one is drawn whom the game draws now; -1 = in his own. */
    static int dye() { return now ? look : -1; }

    private static final double LARGE = 1.24;
    private static final int WIDE = 130, HIGH = 112;

    /** The leader is larger than all others: he is put together beside the screen and drawn once, large; what the game draws of him is then left out. */
    private static void large(Graphics g, int clock, int x, int y, int way) {
        boolean over = (way & 1) != 0;
        int feet = over ? 18 : HIGH - 18;
        inside = true;
        BufferedImage p = g.render(WIDE, HIGH, on -> Game.drawPerson(on, KIND, clock, WIDE / 2, feet, way, false));
        inside = false;
        g.hang(p, x, y - feet * LARGE - (over ? 0 : 1), WIDE * LARGE, HIGH * LARGE, 0);
        blank = true;
    }

    private static final int BARE = 4, BARE_ROCKETMAN = 5;

    /** His weapon is gone: from now on his pictures have none. */
    static void disarmed(int clock) { dyed.put(clock, dyed.getOrDefault(clock, -1) == 0 ? BARE_ROCKETMAN : BARE); }

    /** One of the big man's small pieces, in the rocket men's colours. */
    static BufferedImage piece(Graphics g, int n, int wide, int high, int x, int y) {
        boolean was = blank;
        blank = false;
        BufferedImage p = g.render(wide, high, on -> Game.piece(on, "v", n, x, y, 0));
        blank = was;
        return p;
    }

    private static void sheets(Object[] pieces) throws ReflectiveOperationException {
        if (sheetsOf == pieces) return;
        sheetsOf = pieces;
        sheets = new HashSet<>();
        weapons.clear(); coats.clear(); legs.clear(); heads.clear();
        boolean big = pieces == Game.pictures("v");
        if (big && bigOnes != pieces || copies.size() > 60) { if (big) bigOnes = pieces; copies.clear(); }
        for (int n = 0; n < pieces.length; n++) {
            if (pieces[n] == null) continue;
            for (Field f : pieces[n].getClass().getDeclaredFields()) if (f.getType() == Image.class) { f.setAccessible(true); sheets.add((Image) f.get(pieces[n])); }
            int[] r = Game.source(pieces[n]);
            if (!big) { if (n >= 94 && n <= 106) weapons.add(r); continue; }
            (n <= 27 ? legs : n >= 43 && n <= 71 || n >= 94 && n <= 122 ? coats : n >= 76 && n <= 93 ? weapons : n >= 123 && n <= 136 ? heads : new ArrayList<int[]>()).add(r);
        }
    }

    /** Must this picture be dyed right now? */
    public static boolean dyes(Image picture) { return now && sheets.contains(picture); }

    private static final Map<String, BufferedImage> copies = new HashMap<>();

    private static final int[][] COLOURS = {                                                  // legs, coat, head: dark and light
        {0x10141C, 0x7C8CA4, 0x2A1E10, 0xE2BE78, 0x0A0C12, 0x5A6478},                      // the rocket men
        {0x14100E, 0x6E6258, 0x2E0406, 0xF03A34, 0x180406, 0xB02020},                      // THE RAM
        {0x0C0E1A, 0x56648C, 0x1A0A34, 0xA868FF, 0x100820, 0x6A40B0},                      // QUAKE
        {0x1A1A1E, 0x62626C, 0x262C34, 0xF2F6FA, 0x2E0406, 0xE03030},                      // WARLORD
    };

    /** The dyed copy of the game's picture of the big men, or of its enhanced version "scale" times as large. */
    public static BufferedImage copy(BufferedImage own, BufferedImage in, int scale) {
        String key = System.identityHashCode(in) + ":" + scale + ":" + (blank ? -1 : look);
        BufferedImage out = copies.get(key);
        if (out != null) return out;
        int w = own.getWidth(), h = own.getHeight();
        if (blank) { copies.put(key, out = new BufferedImage(w * scale, h * scale, BufferedImage.TYPE_INT_ARGB)); return out; }
        if (look >= 6) {                                                                    // the bat man in green, the knife man in dark red: everything but his skin
            int dark = look == 6 ? 0x0C1E12 : 0x26080C, bright = look == 6 ? 0x5CC878 : 0xE0484C;
            out = new BufferedImage(w * scale, h * scale, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < h * scale; y++) for (int x = 0; x < w * scale; x++) {
                int c = in.getRGB(x, y), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
                if (c >>> 24 == 0) continue;
                boolean skin = r > 120 && r > b + 35 && r > g + 12;
                out.setRGB(x, y, skin ? c : between((r * 3 + g * 5 + b * 2) / 2550.0 * 1.5, dark, bright) | 0xFF000000);
            }
            copies.put(key, out);
            return out;
        }
        int[] colours = COLOURS[look >= BARE ? 0 : look];
        boolean plain = look == BARE, rocketMan = look == 0 || look == BARE_ROCKETMAN;
        byte[] what = new byte[w * h];
        mark(what, w, h, legs, 1);
        mark(what, w, h, coats, 2);
        mark(what, w, h, heads, 3);
        mark(what, w, h, weapons, 4);
        out = new BufferedImage(w * scale, h * scale, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h * scale; y++) for (int x = 0; x < w * scale; x++) {
            int c = in.getRGB(x, y), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, kind = what[y / scale * w + x / scale];
            if (c >>> 24 == 0) continue;
            double light = (r * 3 + g * 5 + b * 2) / 2550.0;
            boolean skin = r > 120 && r > b + 35;
            if (kind == 4 && (rocketMan || plain)) continue;
            if (plain) { out.setRGB(x, y, c); continue; }
            if (kind == 1) c = between(light * 2.1, colours[0], colours[1]);
            else if (kind == 2) c = skin ? c : between(light * 4.2, colours[2], colours[3]);
            else if (kind == 3) c = skin ? rocketMan ? between((light - .3) * 1.6, 0xA83A08, 0xFFC848) : c : between(light * 1.9, colours[4], colours[5]);
            else if (kind == 0 && skin && g > 110 && b > 70) c = between(light, 0x12141A, 0x3A404C);       // gloves
            out.setRGB(x, y, c | 0xFF000000);
        }
        copies.put(key, out);
        return out;
    }

    private static void mark(byte[] what, int w, int h, List<int[]> places, int kind) {
        for (int[] r : places) for (int y = Math.max(0, r[1]); y < Math.min(h, r[1] + r[3]); y++) for (int x = Math.max(0, r[0]); x < Math.min(w, r[0] + r[2]); x++) if (what[y * w + x] == 0) what[y * w + x] = (byte) kind;
    }

    private static int between(double part, int from, int to) {
        part = Math.max(0, Math.min(1, part));
        int out = 0;
        for (int s = 0; s <= 16; s += 8) out |= (int) ((from >> s & 255) + ((to >> s & 255) - (from >> s & 255)) * part) << s;
        return out;
    }
}
