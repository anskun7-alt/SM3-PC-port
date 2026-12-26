package pc;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Window;

/**
 * The PC port's way into the running game. The game's classes have short made-up names (its main
 * screen is class "e", built on class "c"); the few variables and routines the port needs are
 * looked up here by name and kind, so the rest of the port can speak plainly:
 * which screen is showing, write a line in the game's own lettering, and so on.
 * game.jar itself is never changed. Anything not found simply answers "not there".
 */
public final class Game {
    private Game() { }

    /** The game's screens (its variable S). */
    public static final int PLAYING = 17, PAUSE_MENU = 6, MAIN_MENU = 7, SETTINGS = 99;

    private static final Map<String, Field> fields = new HashMap<>();
    private static final Map<String, Method> methods = new HashMap<>();
    private static Class<?> classE, classC;
    private static Object canvas;

    /** The game's screen object, or null while the game has not shown one yet. */
    public static synchronized Object canvas() {
        Object c = Window.canvas();
        if (c != canvas) {
            canvas = c;
            classE = classC = null;
            fields.clear();
            methods.clear();
            for (Class<?> k = c == null ? null : c.getClass(); k != null; k = k.getSuperclass()) {
                if (k.getName().equals("e")) classE = k;
                if (k.getName().equals("c")) classC = k;
            }
        }
        return classE == null ? null : canvas;
    }

    public static boolean ready() { return canvas() != null; }

    private static synchronized Field field(Class<?> owner, String name, Class<?> type) {
        if (owner == null) return null;
        String key = owner.getName() + '.' + name + ':' + type.getName();
        if (fields.containsKey(key)) return fields.get(key);
        Field found = null;
        for (Field f : owner.getDeclaredFields()) {
            if (f.getName().equals(name) && f.getType() == type) { found = f; break; }
        }
        if (found != null) {
            try {
                found.setAccessible(true);
            } catch (RuntimeException e) {
                found = null;
            }
        } else {
            Home.log("game: variable " + key + " was not found");
        }
        fields.put(key, found);
        return found;
    }

    // ---- the game's own variables -----------------------------------------------------------

    /** A number the whole game shares (class e), for example "S" = the screen showing. */
    public static int num(String name, int otherwise) {
        try {
            if (canvas() == null) return otherwise;
            Field f = field(classE, name, int.class);
            return f == null ? otherwise : f.getInt(Modifier.isStatic(f.getModifiers()) ? null : canvas);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return otherwise;
        }
    }

    public static void setNum(String name, int value) {
        try {
            if (canvas() == null) return;
            Field f = field(classE, name, int.class);
            if (f != null) f.setInt(Modifier.isStatic(f.getModifiers()) ? null : canvas, value);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // left as it was
        }
    }

    public static boolean flag(String name, boolean otherwise) {
        try {
            if (canvas() == null) return otherwise;
            Field f = field(classE, name, boolean.class);
            return f == null ? otherwise : f.getBoolean(Modifier.isStatic(f.getModifiers()) ? null : canvas);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return otherwise;
        }
    }

    public static void setFlag(String name, boolean value) {
        try {
            if (canvas() == null) return;
            Field f = field(classE, name, boolean.class);
            if (f != null) f.setBoolean(Modifier.isStatic(f.getModifiers()) ? null : canvas, value);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // left as it was
        }
    }

    /** One of the game's lists of yes-or-no values (class e), for example "h" = the buttons shown above the player. */
    public static boolean[] flags(String name) {
        try {
            if (canvas() == null) return null;
            Field f = field(classE, name, boolean[].class);
            return f == null ? null : (boolean[]) f.get(Modifier.isStatic(f.getModifiers()) ? null : canvas);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** Starts an animation: which clock, which set of pictures, which animation in it. */
    static void startClock(int clock, int set, int animation) {
        if (canvas() != null) call(classC, canvas, "b", new Class<?>[] {int.class, int.class, int.class}, clock, set, animation);
    }

    /**
     * One of the game's own small pictures of buttons, its left edge at x and its middle at height y.
     * which: 0 = the round button, 1 up, 2 right, 3 down, 4 left. Returns its width (g null: draws nothing).
     */
    static int button(Graphics g, int which, boolean lit, int x, int y) {
        try {
            Object[] all = canvas() == null ? null : pictures("f");
            Object one = all == null || all.length < 10 ? null : all[lit ? which : which + 5];
            if (one == null) return 0;
            Class<?> k = one.getClass();
            int wide = field(k, "c", short.class).getShort(one), high = field(k, "d", short.class).getShort(one);
            if (g != null) {
                int dx = field(k, "a", short.class).getShort(one), dy = field(k, "b", short.class).getShort(one);
                call(k, one, "a", new Class<?>[] {Graphics.class, int.class, int.class, int.class}, g, x - dx, y - dy - high / 2, 0);
            }
            return wide;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0;
        }
    }

    /** How wide a line is in the lettering picked last. */
    static int textWidth(String text) {
        Object w = canvas() == null ? null : call(classC, canvas, "a", new Class<?>[] {String.class, int.class, int.class}, text, 0, text.length());       // (with the text alone it is another routine)
        return w instanceof Integer ? (Integer) w : text.length() * 7;
    }

    private static Method drawMethod;
    private static Object drawnBy;

    /** Draws an enemy of a kind (0, 1, 2) wrapped in web, as the game does. way: 1 = upside down, 2 = mirrored. */
    static void drawPerson(Graphics g, int kind, int clock, int x, int y, int way) { drawPerson(g, kind, clock, x, y, way, true); }

    static void drawPerson(Graphics g, int kind, int clock, int x, int y, int way, boolean webbed) {
        try {
            if (canvas() == null) return;
            Object[] pictures = pictures(kind == 0 ? "s" : kind == 1 ? "t" : "v"), webs = pictures("h");
            if (pictures == null) return;
            if (drawMethod == null || drawnBy != classC) {
                drawnBy = classC;
                drawMethod = null;
                for (Method m : classC.getDeclaredMethods()) {
                    Class<?>[] p = m.getParameterTypes();
                    if (m.getName().equals("a") && p.length == 6 && p[0] == Graphics.class && p[1].isArray()
                            && p[1].getComponentType().getName().equals("b")) { m.setAccessible(true); drawMethod = m; }
                }
            }
            if (drawMethod == null) return;
            drawMethod.invoke(canvas, g, pictures, clock, x, y, way);
            if (webbed && webs != null && webs.length > 245 && webs[245] != null) {
                call(webs[245].getClass(), webs[245], "a", new Class<?>[] {Graphics.class, int.class, int.class, int.class}, g, x, y, way);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // not drawn
        }
    }

    /** One of the things in the street (see Hurl): its set of pictures, its clock, its feet. */
    static void drawThing(Graphics g, String set, int clock, int x, int y) { drawThing(g, set, clock, x, y, 0); }

    static void drawThing(Graphics g, String set, int clock, int x, int y, int way) {
        try {
            Object[] all = pictures(set);
            if (all == null) return;
            if (drawMethod == null || drawnBy != classC) drawPerson(g, 0, clock, -999, -999, 0, false);      // finds the way to draw
            if (drawMethod != null) drawMethod.invoke(canvas, g, all, clock, x, y, way);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // not drawn
        }
    }

    /** Someone with pictures of his own (see Cast). */
    static void drawSet(Graphics g, Object[] all, int clock, int x, int y, int way) {
        try {
            if (drawMethod == null || drawnBy != classC) drawPerson(g, 0, clock, -999, -999, 0, false);
            if (drawMethod != null) drawMethod.invoke(canvas, g, all, clock, x, y, way);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // not drawn
        }
    }

    /** Where in its sheet a small picture is: left, top, width, height. */
    static int[] source(Object picture) throws ReflectiveOperationException {
        Class<?> k = picture.getClass();
        return new int[] {field(k, "i", short.class).getShort(picture), field(k, "j", short.class).getShort(picture), field(k, "c", short.class).getShort(picture), field(k, "d", short.class).getShort(picture)};
    }

    /** One of the game's small pictures, as the game draws it. way: 1 = upside down, 2 = mirrored. */
    static void piece(Graphics g, String list, int which, int x, int y, int way) {
        try {
            Object one = pictures(list)[which];
            call(one.getClass(), one, "a", new Class<?>[] {Graphics.class, int.class, int.class, int.class}, g, x, y, way);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // not drawn
        }
    }

    /** The same picture, given itself. */
    static void piece(Graphics g, Object one, int x, int y, int way) { call(one.getClass(), one, "a", new Class<?>[] {Graphics.class, int.class, int.class, int.class}, g, x, y, way); }

    static Object[] picturesOf(String name) { try { return pictures(name); } catch (ReflectiveOperationException e) { return null; } }

    /** Where a small picture lies from the point it is put at, and how wide and high it is. */
    static int[] measure(Object picture) throws ReflectiveOperationException {
        Class<?> k = picture.getClass();
        return new int[] {field(k, "a", short.class).getShort(picture), field(k, "b", short.class).getShort(picture), field(k, "c", short.class).getShort(picture), field(k, "d", short.class).getShort(picture)};
    }

    static Object[] pictures(String name) throws ReflectiveOperationException {
        for (Field f : classE.getDeclaredFields()) {
            if (f.getName().equals(name) && f.getType().isArray() && f.getType().getComponentType().getName().equals("b")) {
                f.setAccessible(true);
                return (Object[]) f.get(Modifier.isStatic(f.getModifiers()) ? null : canvas);
            }
        }
        return null;
    }

    /** One of the game's lists of menu words (its variables e, g, i ...). */
    public static String[] words(String name) {
        try {
            if (canvas() == null) return null;
            Field f = field(classE, name, String[].class);
            return f == null ? null : (String[]) f.get(Modifier.isStatic(f.getModifiers()) ? null : canvas);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** The screen the game is showing (its variable S), or -1000 before the game runs. */
    public static int screen() { return num("S", -1000); }

    public static boolean playing() { return screen() == PLAYING; }

    // ---- the game's own routines --------------------------------------------------------------

    private static synchronized Method method(Class<?> owner, String name, Class<?>... types) {
        if (owner == null) return null;
        StringBuilder key = new StringBuilder(owner.getName()).append('.').append(name);
        for (Class<?> t : types) key.append(',').append(t.getName());
        String k = key.toString();
        if (methods.containsKey(k)) return methods.get(k);
        // the game has routines that differ only in what they give back: the one that gives nothing is meant
        Method m = null;
        try {
            for (Method each : owner.getDeclaredMethods()) {
                if (!each.getName().equals(name) || !java.util.Arrays.equals(each.getParameterTypes(), types)) continue;
                if (m == null || each.getReturnType() == void.class) m = each;
            }
            if (m != null) m.setAccessible(true);
            else Home.log("game: routine " + k + " was not found");
        } catch (RuntimeException e) {
            m = null;
            Home.log("game: routine " + k + " could not be used");
        }
        methods.put(k, m);
        return m;
    }

    private static Object call(Class<?> owner, Object on, String name, Class<?>[] types, Object... args) {
        try {
            Method m = method(owner, name, types);
            return m == null ? null : m.invoke(on, args);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** Picks one of the game's letterings: 0 = the large menu letters, 16 = the small ones. */
    public static void lettering(int which) {
        if (canvas() != null) call(classE, canvas, "H", new Class<?>[] {int.class}, which);
    }

    /** The height of a line in the lettering picked last. */
    public static int lineHeight() {
        try {
            if (canvas() == null) return 22;
            synchronized (Game.class) {
                if (heightMethod == null) {
                    for (Class<?> k : new Class<?>[] {classE, classC}) {
                        if (k != null) for (Method m : k.getDeclaredMethods()) {
                            if (m.getName().equals("b") && m.getParameterCount() == 0 && m.getReturnType() == int.class
                                    && !Modifier.isStatic(m.getModifiers())) { m.setAccessible(true); heightMethod = m; }
                        }
                        if (heightMethod != null) break;
                    }
                }
            }
            Object h = heightMethod == null ? null : heightMethod.invoke(canvas);
            return h instanceof Integer ? (Integer) h : 22;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 22;
        }
    }

    private static Method heightMethod;

    /** Writes a line in the game's own lettering. anchor: 20 = from the left, 24 = up to the right, 17 = centred. */
    public static void write(Graphics g, String text, int x, int y, int anchor) {
        if (canvas() == null || text == null) return;
        call(classC, canvas, "a", new Class<?>[] {Graphics.class, String.class, int.class, int.class, int.class},
                g, text, x, y, anchor);
    }

    /** Tells the game its screen must be drawn afresh. */
    public static void redraw() {
        if (canvas() != null) call(classC, canvas, "e", new Class<?>[0]);
    }

    /** The slanted left end of the bar behind the chosen menu line; returns its width. */
    public static int barEnd(Graphics g, int x, int y) {
        try {
            if (canvas() == null) return 0;
            Field list = null;
            for (Field f : classE.getDeclaredFields()) {
                if (f.getName().equals("e") && f.getType().isArray() && f.getType().getComponentType().getName().equals("b")) list = f;
            }
            if (list == null) return 0;
            Object[] pieces = (Object[]) list.get(null);
            if (pieces == null || pieces.length <= 10 || pieces[10] == null) return 0;
            Object piece = pieces[10];
            call(piece.getClass(), piece, "a", new Class<?>[] {Graphics.class, int.class, int.class, int.class}, g, x, y, 0);
            Field w = field(piece.getClass(), "c", short.class);
            return w == null ? 0 : w.getShort(piece);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0;
        }
    }

    /** The width of the bar's slanted end, without drawing it. */
    public static int barEndWidth() {
        try {
            if (canvas() == null) return 0;
            for (Field f : classE.getDeclaredFields()) {
                if (f.getName().equals("e") && f.getType().isArray() && f.getType().getComponentType().getName().equals("b")) {
                    Object[] pieces = (Object[]) f.get(null);
                    if (pieces == null || pieces.length <= 10 || pieces[10] == null) return 0;
                    Field w = field(pieces[10].getClass(), "c", short.class);
                    return w == null ? 0 : w.getShort(pieces[10]);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // none
        }
        return 0;
    }

    /** One of the game's own routines that takes whole numbers (found by name), for example d(95, 99, 99). */
    public static void run(String name, int... numbers) {
        if (canvas() == null) return;
        Class<?>[] types = new Class<?>[numbers.length];
        Object[] args = new Object[numbers.length];
        for (int i = 0; i < numbers.length; i++) { types[i] = int.class; args[i] = numbers[i]; }
        Method m = method(classE, name, types);
        try {
            if (m != null) m.invoke(Modifier.isStatic(m.getModifiers()) ? null : canvas, args);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Home.log("game: " + name + " did not run", e);
        }
    }

    /** One of the game's own yes-or-no questions (a routine that takes nothing), for example k(). */
    public static boolean ask(String name, boolean otherwise) {
        try {
            if (canvas() == null) return otherwise;
            for (Method m : classE.getDeclaredMethods()) {
                if (!m.getName().equals(name) || m.getParameterCount() != 0 || m.getReturnType() != boolean.class) continue;
                m.setAccessible(true);
                return (Boolean) m.invoke(Modifier.isStatic(m.getModifiers()) ? null : canvas);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // not known
        }
        return otherwise;
    }

    /** Something flies from here to there: the game's own bomb (5) and the like. */
    static void launch(int x, int y, int toX, int toY, int kind) {
        if (canvas() != null) call(classE, canvas, "a", new Class<?>[] {int.class, int.class, int.class, int.class, byte.class}, x, y, toX, toY, (byte) kind);
    }

    /** One of the game's own routines that takes yes or no. */
    public static void run(String name, boolean flag) {
        if (canvas() != null) call(classE, canvas, name, new Class<?>[] {boolean.class}, flag);
    }

    private static Method textMethod;

    /** One of the game's own texts by its number, in the language chosen ("" when not found). */
    public static synchronized String text(int number) {
        try {
            if (canvas() == null) return "";
            if (textMethod == null) {
                for (Class<?> k : new Class<?>[] {classE, classC}) {
                    if (k == null) continue;
                    for (Method m : k.getDeclaredMethods()) {
                        Class<?>[] p = m.getParameterTypes();
                        if (m.getName().equals("a") && m.getReturnType() == String.class && p.length == 1 && p[0] == int.class
                                && !Modifier.isStatic(m.getModifiers())) { m.setAccessible(true); textMethod = m; }
                    }
                    if (textMethod != null) break;
                }
            }
            Object s = textMethod == null ? null : textMethod.invoke(canvas, number);
            return s == null ? "" : s.toString();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return "";
        }
    }

    /**
     * Shows a text in the game's own talk box, as its lessons do. The box reads from the game's list
     * of texts; number 251 is an empty one, and is empty again afterwards.
     */
    static boolean tell(String text) {
        try {
            if (canvas() == null) return false;
            Field list = field(classC, "a", String[].class), who = field(classE, "s", int[].class), what = field(classE, "t", int[].class);
            if (list == null || who == null || what == null) return false;
            String[] texts = (String[]) list.get(canvas);
            int[] speakers = (int[]) who.get(null), numbers = (int[]) what.get(null);
            if (texts == null || texts.length <= 251) return false;
            String before = texts[251];
            texts[251] = text;
            java.util.Arrays.fill(speakers, 0);
            java.util.Arrays.fill(numbers, 0);
            numbers[0] = 251;
            setFlag("aK", false);
            setNum("U", 1);
            setFlag("aD", true);
            setFlag("aX", true);
            call(classE, null, "a", new Class<?>[] {int[].class, int[].class}, speakers, numbers);
            setNum("dc", 0);
            setNum("db", 0);
            ask("g", false);                                              // reads the first page (the other g() saves the game)
            texts[251] = before;
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** Sound on or off, as the game's own Settings line does it. */
    public static void setSound(boolean on) {
        if (canvas() == null) return;
        setFlag("at", on);
        try {
            if (!on) {
                Class<?> b = Class.forName("b", false, classE.getClassLoader());
                Field player = null;
                for (Field f : classE.getDeclaredFields()) {
                    if (f.getName().equals("b") && Modifier.isStatic(f.getModifiers()) && !f.getType().isPrimitive()
                            && !f.getType().isArray() && f.getType() != String.class) player = f;
                }
                // the game's sound keeper: "b.b()" stops what is playing
                if (player != null) {
                    player.setAccessible(true);
                    Object keeper = player.get(null);
                    if (keeper != null) call(keeper.getClass(), keeper, "b", new Class<?>[0]);
                }
            } else {
                int s = screen();
                if (s == MAIN_MENU || s == SETTINGS) call(classE, null, "f", new Class<?>[0]);   // the menu tune again
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // the switch itself is set; the tune follows at the next screen
        }
        if (screen() == SETTINGS) setNum("cL", 2);          // the game saves its settings (as its own line does)
    }

    public static boolean soundOn() { return flag("at", true); }

    public static void setHints(boolean on) {
        setFlag("ar", on);
        if (screen() == SETTINGS) setNum("cL", 2);
        redraw();
    }

    public static boolean hintsOn() { return flag("ar", true); }

    /** Loads the game's texts again (after the buttons to name in them have changed). */
    public static void reloadTexts(String file) {
        if (canvas() == null || file == null) return;
        call(classE, canvas, "b", new Class<?>[] {String.class}, file);
        redraw();
    }
}
