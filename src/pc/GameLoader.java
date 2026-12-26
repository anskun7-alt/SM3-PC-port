package pc;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import javax.microedition.lcdui.Window;

/**
 * Loads the game's classes from game.jar and widens its screen while loading.
 *
 * The game was built for a 352 x 416 phone. It keeps that size in two variables and works most
 * of its layout out from them, so a wide screen only needs those numbers changed, plus the few
 * places where 352 (or its half, 176) was typed in directly, and one rule for levels that are
 * narrower than a wide screen. game.jar itself is never changed.
 *
 * Two more things are done here for the PC: the pauses of the game's loop go through
 * {@link #sleep} (smooth motion), and the buttons named in the game's texts become the player's own.
 */
public final class GameLoader extends ClassLoader {
    public static final int ORIGINAL_WIDTH = 352;

    private final int width;

    public GameLoader(ClassLoader parent, int width) {
        super(parent);
        this.width = width;
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        synchronized (getClassLoadingLock(name)) {
            Class<?> c = findLoadedClass(name);
            if (c == null && isGameClass(name)) {
                byte[] bytes = read(name);
                if (bytes != null) {
                    bytes = patch(name, bytes);
                    c = defineClass(name, bytes, 0, bytes.length);
                }
            }
            if (c == null) return super.loadClass(name, resolve);
            if (resolve) resolveClass(c);
            return c;
        }
    }

    /** The game's classes have no package (a, b, c, ... spiderman3MIDlet). */
    private static boolean isGameClass(String name) {
        return name.indexOf('.') < 0 && !name.startsWith("Launcher");
    }

    private byte[] read(String name) {
        try (InputStream in = getParent().getResourceAsStream(name + ".class")) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    // ---- the changes -----------------------------------------------------------------------

    private static final int FULL = 0, HALF = 1, MENU_EDGE = 2, SIGHT = 3;
    private static final int PUSH = 0x11, READ_FIELD = 0xB2;
    private static final int SCREEN_WIDTH_FIELD = 603, MENU_EDGE_FIELD = 641, HALF_SCREEN_FIELD = 669;   // in class e

    /** class, method, method type, position in the method, instruction, its number now, change. */
    private static final Object[][] PATCHES = {
        // the screen width the whole game reads
        {"c", "<clinit>", "()V", 0, PUSH, 352, FULL},
        // the level's background tiles were drawn 352 wide
        {"e", "k", "(I)V", 4424, PUSH, 352, FULL},
        // logo screens: black background and pictures placed at the middle (176)
        {"e", "B", "(Ljavax/microedition/lcdui/Graphics;)V", 8, PUSH, 352, FULL},
        {"e", "B", "(Ljavax/microedition/lcdui/Graphics;)V", 59, PUSH, 176, HALF},
        {"e", "B", "(Ljavax/microedition/lcdui/Graphics;)V", 83, PUSH, 176, HALF},
        // full-screen text pages
        {"e", "a", "()V", 195, PUSH, 352, FULL},
        {"e", "a", "(Ljavax/microedition/lcdui/Graphics;)V", 66, PUSH, 176, HALF},
        {"e", "a", "(Ljavax/microedition/lcdui/Graphics;)V", 1428, PUSH, 352, FULL},
        // enemies shoot from as far as on the phone (half its screen), not from half a wide screen
        {"e", "<clinit>", "()V", 253, READ_FIELD, HALF_SCREEN_FIELD, SIGHT},
        // menu words line up with the menu's own right edge (see menuEdge) instead of the screen's
        {"e", "c", "(Ljavax/microedition/lcdui/Graphics;III)V", 18, READ_FIELD, SCREEN_WIDTH_FIELD, MENU_EDGE},
    };

    private byte[] patch(String className, byte[] bytes) {
        if (width != ORIGINAL_WIDTH) bytes = widen(className, bytes);
        if (className.equals("a")) shortBar(bytes);
        if (className.equals("e")) bytes = patchCrowd(bytes);
        return className.equals("c") ? patchPeople(patchSleep(bytes)) : bytes;
    }

    /** The game's texts: the About page gets the PC port's special thanks (see Credits), and the
     *  buttons named in hints and on the Help page become the player's own (see HelpText). */
    @Override
    public InputStream getResourceAsStream(String name) {
        InputStream in = super.getResourceAsStream(name);
        if (in == null || !name.endsWith(".utf")) return in;
        try (InputStream s = in) {
            String buttons = Input.hintStamp();
            byte[] text = Credits.add(name, s.readAllBytes());         // the PC port's special thanks
            text = HelpText.rewrite(text);
            // The game turns these bytes into letters the way the phone did (one byte, one letter).
            // A PC's Java may read bytes differently (accents and the arrow pictures in hints would
            // be lost), so the text is handed over in the form this Java reads.
            byte[] here = new String(text, StandardCharsets.ISO_8859_1).getBytes(java.nio.charset.Charset.defaultCharset());
            if (here.length <= 21000) text = here;
            lastTexts = name.startsWith("/") ? name.substring(1) : name;
            textsFor = buttons;
            return new ByteArrayInputStream(text);
        } catch (IOException | RuntimeException e) {
            return super.getResourceAsStream(name);
        }
    }

    private static volatile String lastTexts = "EN.utf", textsFor;

    /** The language file the game read last (EN.utf, FR.utf ...). */
    public static String lastTexts() { return lastTexts; }

    /** The buttons (see Input.hintStamp) the game's texts were last written for; null before the first read. */
    public static String textsFor() { return textsFor; }

    static void textsDone(String buttons) { textsFor = buttons; }

    /** The language the game is set to: 0 English, 1 French, 2 Italian, 3 German, 4 Spanish, 5 Portuguese. */
    public static int language() {
        String[] all = {"EN", "FR", "IT", "DE", "ES", "PO"};
        for (int i = 0; i < all.length; i++) if (lastTexts.toUpperCase().startsWith(all[i])) return i;
        return 0;
    }

    /** The health bar ended 51 before the right edge ("screen width - 51"); now a fixed place, see Hud. */
    private void shortBar(byte[] b) {
        Integer start = codeOffsets(b).get("<clinit>()V");
        int at = start == null ? -1 : start + 127;
        if (at < 0 || at + 6 > b.length || (b[at] & 0xFF) != READ_FIELD || b[at + 3] != 0x10 || b[at + 4] != 51 || b[at + 5] != 0x64) {
            Home.log("health bar: not what was expected - left as it is");
            return;
        }
        int number = Hud.barEnd(width) + 51;
        b[at] = PUSH;
        b[at + 1] = (byte) (number >> 8);
        b[at + 2] = (byte) number;
        shortBar = true;
    }

    private static volatile boolean shortBar;

    /** Is the health bar short, with room beside it? */
    public static boolean shortBar() { return shortBar; }

    private byte[] widen(String className, byte[] bytes) {
        Map<String, Integer> code = null;
        for (Object[] p : PATCHES) {
            if (!p[0].equals(className)) continue;
            if (code == null) code = codeOffsets(bytes);
            Integer start = code.get(p[1] + (String) p[2]);
            int at = start == null ? -1 : start + (Integer) p[3];
            // only the expected instruction holding the expected number is ever changed
            if (at < 0 || at + 2 >= bytes.length || (bytes[at] & 0xFF) != (Integer) p[4]
                    || u2(bytes, at + 1) != (Integer) p[5]) {
                Home.log("wide screen: " + className + "." + p[1] + " @" + p[3]
                        + " is not what was expected - left as it is");
                continue;
            }
            int kind = (Integer) p[6];
            if (kind == SIGHT) bytes[at] = PUSH;          // a plain number in place of the screen's half
            int now = kind == SIGHT ? ORIGINAL_WIDTH / 2 : kind == HALF ? width / 2 : kind == MENU_EDGE ? MENU_EDGE_FIELD : width;
            bytes[at + 1] = (byte) (now >> 8);
            bytes[at + 2] = (byte) now;
        }
        return className.equals("e") ? patchCamera(bytes) : bytes;
    }

    /**
     * Where the menu's right edge is, in game pixels. Menus sit against the right edge of the
     * screen, except the main menu: its picture is 352 wide and stays in the middle, so its words
     * must stay on the picture.
     */
    public void menuEdge(int x) {
        try {
            if (menuEdgeField == null) {
                for (Field f : Class.forName("e", false, this).getDeclaredFields()) {
                    if (f.getName().equals("r") && f.getType() == int.class) menuEdgeField = f;
                }
            }
            if (menuEdgeField != null) menuEdgeField.setInt(null, x);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // the menu then keeps the edge it had
        }
    }

    private Field menuEdgeField;

    // ---- levels narrower than the screen ------------------------------------------------------

    /**
     * The game keeps the camera inside the level with "not past the right end, not below 0".
     * A level narrower than a wide screen then sticks to the left with an empty strip at the
     * right. This swaps that one sideways rule (in e.ab) for a call to {@link #cameraX}.
     *
     * Before:  if (target + view > level) target = level - view;  if (target < 0) target = 0;
     * After:   target = GameLoader.cameraX(target, view, level);
     */
    private static byte[] patchCamera(byte[] b) {
        Integer start = codeOffsets(b).get("ab()V");
        if (start == null || start + 33 > b.length) return cameraLeft(b);
        int s = start;
        int[] expected = {0xB2, -1, -1, 0xB2, -1, -1, 0x60, 0xB2, -1, -1, 0xA4, -1, -1, 0xB2, -1, -1,
                          0xB2, -1, -1, 0x64, 0xB3, -1, -1, 0xB2, -1, -1, 0x9C, -1, -1, 0x03, 0xB3};
        for (int i = 0; i < expected.length; i++) {
            if (expected[i] >= 0 && (b[s + i] & 0xFF) != expected[i]) return cameraLeft(b);
        }
        int target = u2(b, s + 1), view = u2(b, s + 4), level = u2(b, s + 8);
        if (u2(b, s + 21) != target || u2(b, s + 24) != target || u2(b, s + 31) != target
                || u2(b, s + 17) != view || u2(b, s + 14) != level) return cameraLeft(b);

        // six new entries at the end of the class's list of names: ... GameLoader.cameraX(III)I
        int count = u2(b, 8), end = poolEnd(b);
        if (count + 6 > 0xFFFF) return cameraLeft(b);
        ByteArrayOutputStream add = new ByteArrayOutputStream();
        text(add, "pc/GameLoader");                               // count
        add.write(7); two(add, count);                            // count + 1: the class
        text(add, "cameraX");                                     // count + 2
        text(add, "(III)I");                                      // count + 3
        add.write(12); two(add, count + 2); two(add, count + 3);  // count + 4: name and type
        add.write(10); two(add, count + 1); two(add, count + 4);  // count + 5: the method
        byte[] extra = add.toByteArray();

        byte[] out = new byte[b.length + extra.length];
        System.arraycopy(b, 0, out, 0, end);
        System.arraycopy(extra, 0, out, end, extra.length);
        System.arraycopy(b, end, out, end + extra.length, b.length - end);
        put2(out, 8, count + 6);

        int at = s + extra.length;                                // the same code, moved along
        int[] now = {0xB2, target >> 8, target, 0xB2, view >> 8, view, 0xB2, level >> 8, level,
                     0xB8, (count + 5) >> 8, count + 5, 0xB3, target >> 8, target};
        for (int i = 0; i < 33; i++) out[at + i] = (byte) (i < now.length ? now[i] : 0);   // 0 = do nothing
        if (u2(out, at - 8) < 3) put2(out, at - 8, 3);            // room for the three numbers
        return out;
    }

    private static byte[] cameraLeft(byte[] b) {
        Home.log("wide screen: the camera rule is not what was expected - left as it is"
                + " (narrow levels stay at the left)");
        return b;
    }

    /**
     * Called by the game for every camera move. Wide level: the same limits as before.
     * Level narrower than the screen: it sits in the middle, and the background is drawn only
     * as wide as the level really is.
     */
    public static int cameraX(int target, int view, int level) {
        if (level <= 0) { narrow = 0; return 0; }
        fitBackground(view);
        int most = level - view;
        narrow = most < 0 ? level : 0;
        if (most < 0) return most / 2;
        return Math.max(0, Math.min(target, most));
    }

    private static volatile int narrow;

    /**
     * The width, in game pixels, of the level being played when it is narrower than the screen
     * (it then sits in the middle and the strips beside it are filled in, see Graphics); else 0.
     */
    public static int narrowLevel() { return narrow; }

    private static Field tilesWide, tileWidth, drawnWidth;
    private static boolean noFields;

    /** The background is drawn "drawnWidth" wide; never wider than the level's own tiles. */
    private static void fitBackground(int view) {
        Object canvas = Window.canvas();
        if (canvas == null || noFields) return;
        try {
            if (drawnWidth == null) {
                Class<?> c = canvas.getClass();
                while (c != null && !c.getName().equals("c")) c = c.getSuperclass();
                if (c == null) { noFields = true; return; }
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType() != int.class || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    if (f.getName().equals("e")) tilesWide = f;
                    if (f.getName().equals("c")) tileWidth = f;
                    if (f.getName().equals("q")) { f.setAccessible(true); drawnWidth = f; }
                }
                if (tilesWide == null || tileWidth == null || drawnWidth == null) { noFields = true; return; }
            }
            int level = tilesWide.getInt(canvas) * tileWidth.getInt(canvas);
            if (level <= 0) return;
            int wanted = Math.min(view, level);
            if (drawnWidth.getInt(canvas) != wanted) drawnWidth.setInt(canvas, wanted);
        } catch (ReflectiveOperationException | RuntimeException e) {
            noFields = true;
        }
    }

    // ---- how fast the pictures come --------------------------------------------------------------

    /**
     * The game's loop pauses a fixed 20 thousandths of a second in every picture, which gives
     * about 30 to 45 pictures a second on a PC. Every pause the game's screen class (c) asks for
     * is sent to {@link #sleep} instead, which can keep an even 60 a second. The game measures
     * the real time between pictures itself, so it runs at the same speed either way.
     */
    private static byte[] patchSleep(byte[] b) {
        try {
            int count = u2(b, 8);
            String[] text = new String[count];
            int[] at = new int[count];
            int end = pool(b, text, at), found = -1;
            for (int i = 1; i < count; i++) {
                if (at[i] == 0 || (b[at[i]] & 0xFF) != 10) continue;            // 10 = a method of another class
                int cls = u2(b, at[i] + 1), nameType = u2(b, at[i] + 3);
                if ("java/lang/Thread".equals(text[u2(b, at[cls] + 1)]) && "sleep".equals(text[u2(b, at[nameType] + 1)])
                        && "(J)V".equals(text[u2(b, at[nameType] + 3)])) found = i;
            }
            if (found < 0 || count + 2 > 0xFFFF) throw new IllegalStateException("no pause found");
            ByteArrayOutputStream add = new ByteArrayOutputStream();
            text(add, "pc/GameLoader");                               // count
            add.write(7); two(add, count);                            // count + 1: the class
            byte[] extra = add.toByteArray();
            byte[] out = new byte[b.length + extra.length];
            System.arraycopy(b, 0, out, 0, end);
            System.arraycopy(extra, 0, out, end, extra.length);
            System.arraycopy(b, end, out, end + extra.length, b.length - end);
            put2(out, 8, count + 2);
            put2(out, at[found] + 1, count + 1);                      // Thread.sleep -> GameLoader.sleep
            return out;
        } catch (RuntimeException e) {
            Home.log("smooth motion: the game's loop is not what was expected - left as it is");
            return b;
        }
    }

    /**
     * Before the game puts a person together from his small pictures it calls {@link Troopers#next}, so that
     * one person can look different from the others of his kind. The call goes in front of the routine.
     */
    private static byte[] patchPeople(byte[] b) {
        try {
            Integer start = codeOffsets(b).get("a(Ljavax/microedition/lcdui/Graphics;[Lb;IIII)V");
            int count = u2(b, 8), end = poolEnd(b);
            if (start == null || count + 6 > 0xFFFF) throw new IllegalStateException("no such routine");
            ByteArrayOutputStream add = new ByteArrayOutputStream();
            text(add, "pc/Troopers");                                 // count
            add.write(7); two(add, count);                            // count + 1: the class
            text(add, "next");                                        // count + 2
            text(add, "(Ljavax/microedition/lcdui/Graphics;[Ljava/lang/Object;IIII)I");    // count + 3
            add.write(12); two(add, count + 2); two(add, count + 3);  // count + 4
            add.write(10); two(add, count + 1); two(add, count + 4);  // count + 5: the routine
            byte[] extra = add.toByteArray();
            int call = count + 5;
            int[] code = {0x2B, 0x2C, 0x1D, 0x15, 4, 0x15, 5, 0x15, 6, 0xB8, call >> 8, call, 0x36, 4};   // what the routine was given, the call, and its answer is the new x
            int s = start, attribute = s - 14, length = (u2(b, attribute + 2) << 16) | u2(b, attribute + 4), codeLength = (u2(b, s - 4) << 16) | u2(b, s - 2);
            if (u2(b, s + codeLength) != 0) throw new IllegalStateException("the routine has exceptions");
            byte[] out = new byte[b.length + extra.length + code.length];
            System.arraycopy(b, 0, out, 0, end);
            System.arraycopy(extra, 0, out, end, extra.length);
            System.arraycopy(b, end, out, end + extra.length, s - end);
            int at = s + extra.length;
            for (int i = 0; i < code.length; i++) out[at + i] = (byte) code[i];
            System.arraycopy(b, s, out, at + code.length, b.length - s);
            put2(out, 8, count + 6);
            length += code.length;
            codeLength += code.length;
            put2(out, at - 12, length >> 16); put2(out, at - 10, length);
            put2(out, at - 8, Math.max(6, u2(b, s - 8)));
            put2(out, at - 4, codeLength >> 16); put2(out, at - 2, codeLength);
            return out;
        } catch (RuntimeException e) {
            Home.log("people: their pictures are not put together as expected - left as it is", e);
            return b;
        }
    }

    /**
     * Two changes in the game's main class. It drew every enemy over Spider-Man, so a big one hid him completely:
     * where it draws him and where it draws the enemies it now asks {@link Troopers#hero} and {@link Troopers#crowd},
     * which put him in front. And in the black suit, with little strength left, nobody stayed in his web for even a
     * moment: that rule is gone.
     */
    private static byte[] patchCrowd(byte[] b) {
        try {
            int count = u2(b, 8);
            String[] text = new String[count];
            int[] at = new int[count];
            int end = pool(b, text, at), him = 0, them = 0;
            String type = "(Ljavax/microedition/lcdui/Graphics;)V";
            for (int i = 1; i < count; i++) {
                if (at[i] == 0 || (b[at[i]] & 0xFF) != 10) continue;
                int cls = u2(b, at[i] + 1), nameType = u2(b, at[i] + 3);
                if (!"e".equals(text[u2(b, at[cls] + 1)]) || !type.equals(text[u2(b, at[nameType] + 3)])) continue;
                String name = text[u2(b, at[nameType] + 1)];
                if (name.equals("q")) him = i; else if (name.equals("w")) them = i;
            }
            Map<String, Integer> code = codeOffsets(b);
            Integer draws = code.get("A" + type), lives = code.get("f(I)Z");
            if (him == 0 || them == 0 || draws == null || count + 9 > 0xFFFF) throw new IllegalStateException("no such routine");
            ByteArrayOutputStream add = new ByteArrayOutputStream();
            text(add, "pc/Troopers");                                                          // count
            add.write(7); two(add, count);                                                     // count + 1: the class
            text(add, "(Ljava/lang/Object;Ljavax/microedition/lcdui/Graphics;)V");              // count + 2
            text(add, "hero");                                                                 // count + 3
            add.write(12); two(add, count + 3); two(add, count + 2);                           // count + 4
            add.write(10); two(add, count + 1); two(add, count + 4);                           // count + 5: Troopers.hero
            text(add, "crowd");                                                                // count + 6
            add.write(12); two(add, count + 6); two(add, count + 2);                           // count + 7
            add.write(10); two(add, count + 1); two(add, count + 7);                           // count + 8: Troopers.crowd
            byte[] extra = add.toByteArray(), out = new byte[b.length + extra.length];
            System.arraycopy(b, 0, out, 0, end);
            System.arraycopy(extra, 0, out, end, extra.length);
            System.arraycopy(b, end, out, end + extra.length, b.length - end);
            put2(out, 8, count + 9);
            int from = draws + extra.length, length = (u2(b, draws - 4) << 16) | u2(b, draws - 2), changed = 0;
            for (int i = from; i + 4 < from + length; i++) {                                   // aload_0, aload_1, invokespecial
                if ((out[i] & 0xFF) != 0x2A || (out[i + 1] & 0xFF) != 0x2B || (out[i + 2] & 0xFF) != 0xB7) continue;
                int which = u2(out, i + 3);
                if (which != him && which != them) continue;
                out[i + 2] = (byte) 0xB8;
                put2(out, i + 3, which == him ? count + 5 : count + 8);
                changed++;
            }
            if (changed != 4) throw new IllegalStateException(changed + " places instead of 4");
            int weak = lives == null ? -1 : lives + extra.length + 3152;                       // "less than 256 of his own strength"
            if (weak > 0 && weak + 2 < out.length && (out[weak] & 0xFF) == PUSH && u2(out, weak + 1) == 256) put2(out, weak + 1, 0xFFFF);
            else Home.log("webs: the rule for a weak black suit was not found - left as it is");
            return out;
        } catch (RuntimeException e) {
            Home.log("people: they are not drawn one after the other as expected - left as it is", e);
            return b;
        }
    }

    private static final long FRAME = 1_000_000_000L / 60;
    private static long nextFrame;

    /** Every pause of the game's loop comes here (see patchSleep). */
    public static void sleep(long ms) throws InterruptedException {
        if (ms == 20) { Tester.step(); Prompts.giveBack(); Body.before(); Moves.step(); Body.after(); Prompts.step(); Fixes.step(); }   // once in every picture, after the game has moved everything
        Pace.at(1);
        boolean smooth = Options.smooth;
        shortestFrame(smooth ? 10 : 20);
        if (!smooth || ms != 20) {                 // 20 = the fixed pause in every picture
            Thread.sleep(ms);
            return;
        }
        Pace.at(2);
        if (beaten) beaten = false; else pause();  // the wait comes when the picture is done (beat); here only when none was drawn
    }

    private static boolean beaten;

    /** A picture is done: with smooth motion it waits here for its sixtieth of a second, so they come evenly, however long each took to draw. */
    public static void beat() {
        if (!Options.smooth) return;
        beaten = true;
        try { pause(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private static void pause() throws InterruptedException {
        long now = System.nanoTime();
        if (nextFrame > now + FRAME || nextFrame < now - 4 * FRAME) nextFrame = now;   // first one, or far behind
        nextFrame += FRAME;
        while (nextFrame - System.nanoTime() > 1_500_000L) Thread.sleep(1);
        while (nextFrame - System.nanoTime() > 0) Thread.onSpinWait();
    }

    private static Field frameFloor;
    private static boolean noFrameFloor;

    /**
     * The game treats a picture that took less than 20 thousandths as having taken 20, which
     * would make it run fast at 60 a second. Its own setting for that (c.k) is lowered to 10.
     */
    private static void shortestFrame(int ms) {
        Object canvas = Window.canvas();
        if (canvas == null || noFrameFloor) return;
        try {
            if (frameFloor == null) {
                Class<?> c = canvas.getClass();
                while (c != null && !c.getName().equals("c")) c = c.getSuperclass();
                if (c != null) for (Field f : c.getDeclaredFields()) {
                    if (f.getName().equals("k") && f.getType() == int.class) frameFloor = f;
                }
                if (frameFloor == null) { noFrameFloor = true; return; }
            }
            if (frameFloor.getInt(canvas) != ms) frameFloor.setInt(canvas, ms);
        } catch (ReflectiveOperationException | RuntimeException e) {
            noFrameFloor = true;
        }
    }

    // ---- reading a class file -----------------------------------------------------------------

    /** Reads a class file just far enough to find where each method's code starts. */
    private static Map<String, Integer> codeOffsets(byte[] b) {
        Map<String, Integer> out = new HashMap<>();
        String[] text = new String[u2(b, 8)];
        int p = pool(b, text, null);
        p += 6;                                   // access, this class, super class
        p += 2 + 2 * u2(b, p);                    // interfaces
        for (int kind = 0; kind < 2; kind++) {    // fields, then methods
            int count = u2(b, p);
            p += 2;
            for (int i = 0; i < count; i++) {
                String name = text[u2(b, p + 2)], type = text[u2(b, p + 4)];
                int attrs = u2(b, p + 6);
                p += 8;
                for (int a = 0; a < attrs; a++) {
                    String attr = text[u2(b, p)];
                    int len = (u2(b, p + 2) << 16) | u2(b, p + 4);
                    if (kind == 1 && "Code".equals(attr)) out.put(name + type, p + 6 + 8);
                    p += 6 + len;
                }
            }
        }
        return out;
    }

    private static int poolEnd(byte[] b) { return pool(b, new String[u2(b, 8)], null); }

    /** Walks the class's list of names and numbers; returns where it ends. */
    private static int pool(byte[] b, String[] text, int[] at) {
        int p = 10;
        for (int i = 1; i < text.length; i++) {
            int tag = b[p] & 0xFF;
            if (at != null) at[i] = p;
            switch (tag) {
                case 1: {
                    int len = u2(b, p + 1);
                    text[i] = new String(b, p + 3, len, StandardCharsets.UTF_8);
                    p += 3 + len;
                    break;
                }
                case 3: case 4: case 9: case 10: case 11: case 12: case 17: case 18: p += 5; break;
                case 5: case 6: p += 9; i++; break;
                case 7: case 8: case 16: case 19: case 20: p += 3; break;
                case 15: p += 4; break;
                default: throw new IllegalStateException("class file: unknown entry " + tag);
            }
        }
        return p;
    }

    private static int u2(byte[] b, int at) {
        return ((b[at] & 0xFF) << 8) | (b[at + 1] & 0xFF);
    }

    private static void put2(byte[] b, int at, int value) {
        b[at] = (byte) (value >> 8);
        b[at + 1] = (byte) value;
    }

    private static void two(ByteArrayOutputStream out, int value) {
        out.write(value >> 8);
        out.write(value);
    }

    private static void text(ByteArrayOutputStream out, String s) {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        out.write(1);
        two(out, bytes.length);
        out.write(bytes, 0, bytes.length);
    }
}
