package pc;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The player's choices. They are changed in the game's own Settings menu (and the pause menu) and
 * kept in options.txt beside the game. At the start the picture is wide, the keyboard has the PC
 * keys (A punch, S jump, Esc pause) and hints name your own buttons; everything else is as on the
 * phone, and each of these can be set back to the original.
 */
public final class Options {
    private Options() { }

    /** true = the picture is as wide as the monitor; false = the phone's own shape. Used at the start. */
    public static volatile boolean wide = true;
    /** true = the new keys (keys.txt: A punch, S jump ...); false = the keys the game had from the start. */
    public static volatile boolean newKeys = true;
    /** true = 60 pictures a second; false = the game's own pace. */
    public static volatile boolean smooth = true;
    /** true = the waits before an action (jump, web, a raised gun) are a little shorter; false = as on the phone. */
    public static volatile boolean quick = true;
    /** Our own new moves (the ground slam ...); false = only the moves the phone game had. */
    public static volatile boolean moves = true;
    /** A little blood when the black suit's hard moves and fists hit (see Blood). */
    public static volatile boolean blood = true;
    /** easy, normal or hard: how much a hit hurts him (see Difficulty). */
    public static volatile String difficulty = "normal";
    public static final String[] DIFFICULTIES = {"easy", "normal", "hard"};
    /** The new moves whose lesson has been shown ("slam hang wall"): each is taught once. (Above the reading of the file, or it is emptied again.) */
    private static String lessons = "";
    /** The skills he has bought (their numbers, see Skills), and the furthest level he has reached. */
    static String skills = "";
    static int reached = 1;
    /** The skills he has are shown small at the top of the picture while he plays. */
    static boolean skillsShown = true;
    /** Button hints: auto (what you are playing with), original (the phone's symbols), keyboard, xbox, playstation. */
    public static volatile String hints = "auto";
    public static volatile boolean fullScreen = false;
    /** Window size: fit (as large as fits), or 1280x720, 1600x900, 1920x1080, 2560x1440. */
    public static volatile String window = "fit";
    /** true = crisp pixels; false = softened when the picture is enlarged. */
    public static volatile boolean sharp = true;
    /** 0 (silent) to 10. */
    public static volatile int music = 10, effects = 10;
    /** true = the pictures in the textures folder are shown and the game is drawn in more detail. */
    public static volatile boolean enhanced = true;
    /** Detail of the enhanced picture: 0 = picked to fit the window, or 1 to 4. */
    public static volatile int detail = 0;
    /** The game file picked in the start window ("" = the game.jar beside the program). */
    public static volatile String gameFile = "";
    /** Controller shakes when you are hit. */
    public static volatile boolean rumble = true;
    /** Controller buttons (by place: A B X Y LB RB LT RT BACK START LS RS) for each thing to do. */
    public static final Map<String, String> pad = new LinkedHashMap<>();

    public static final String[] WINDOWS = {"fit", "1280x720", "1600x900", "1920x1080", "2560x1440"};
    public static final String[] HINTS = {"auto", "keyboard", "xbox", "playstation", "original"};
    public static final String[] PAD_ACTIONS = {"jump", "punch", "web", "finisher", "pause", "suit", "dodge", "special"};
    private static final String[] PAD_USUAL = {"A", "X", "B", "Y", "START", "LB", "RB", "RT"};

    private static File file() { return Home.file("options.txt", "sm3.options"); }

    static {
        usualPad();
        load();
    }

    public static void usualPad() {
        for (int i = 0; i < PAD_ACTIONS.length; i++) pad.put(PAD_ACTIONS[i], PAD_USUAL[i]);
    }


    static boolean taught(String move) { return (" " + lessons + " ").contains(" " + move + " "); }

    static void teach(String move) {
        if (taught(move)) return;
        lessons = (lessons + " " + move).trim();
        save();
    }

    static void teachAgain() { lessons = ""; }

    private static void load() {
        File f = file();
        if (!f.isFile()) return;
        try {
            for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                if (line.trim().toLowerCase().startsWith("game file") && line.indexOf('=') > 0) {
                    gameFile = line.substring(line.indexOf('=') + 1).trim();      // a path: kept as written
                    continue;
                }
                int note = line.indexOf('#');
                if (note >= 0) line = line.substring(0, note);
                int eq = line.indexOf('=');
                if (eq < 0) continue;
                String name = line.substring(0, eq).trim().toLowerCase();
                String value = line.substring(eq + 1).trim().toLowerCase();
                boolean on = value.equals("on") || value.equals("yes") || value.equals("wide");
                switch (name) {
                    case "screen": wide = !value.equals("original"); break;
                    case "controls": newKeys = value.equals("new"); break;
                    case "motion": smooth = !value.equals("original"); break;      // (an older file's "smooth = off" was only what every file said, nobody's choice)
                    case "new moves": moves = on; break;
                    case "blood": blood = on; break;
                    case "difficulty": if (has(DIFFICULTIES, value)) difficulty = value; break;
                    case "lessons seen": lessons = value; break;
                    case "skills": skills = value; break;
                    case "skills on screen": skillsShown = on; break;
                    case "level reached": try { reached = Integer.parseInt(value.trim()); } catch (NumberFormatException e) { reached = 1; } break;
                    case "actions": quick = !value.equals("original"); break;
                    case "pc keys": hints = on ? "auto" : "original"; break;          // the older name
                    case "button hints": if (has(HINTS, value)) hints = value; break;
                    case "full screen": fullScreen = on; break;
                    case "window": if (has(WINDOWS, value)) window = value; break;
                    case "picture": sharp = !value.equals("smooth"); break;
                    case "music": music = number(value, music, 0, 10); break;
                    case "effects": effects = number(value, effects, 0, 10); break;
                    case "graphics": enhanced = value.equals("enhanced"); break;
                    case "detail": detail = value.equals("auto") ? 0 : number(value, 0, 0, 4); break;
                    case "rumble": rumble = on; break;
                    default:
                        if (name.startsWith("pad ") && pad.containsKey(name.substring(4)) && !value.isEmpty()) {
                            pad.put(name.substring(4), value.toUpperCase());
                        }
                }
            }
        } catch (IOException | RuntimeException e) {
            // the usual choices then
        }
    }

    private static boolean has(String[] all, String v) {
        for (String s : all) if (s.equals(v)) return true;
        return false;
    }

    private static int number(String s, int usual, int low, int high) {
        try {
            return Math.max(low, Math.min(high, Integer.parseInt(s.trim())));
        } catch (NumberFormatException e) {
            return usual;
        }
    }

    /** Writes the choices as they are now. */
    public static synchronized void save() {
        List<String> lines = new ArrayList<>();
        lines.add("# SM3 options. Change them in the game (Settings, or the pause menu), or here.");
        lines.add(line("controls", newKeys ? "new" : "original", "original = arrows move and jump, Enter does the action; new = the keys in keys.txt (A punch, D web, S jump, Esc pause)"));
        lines.add(line("button hints", hints, "auto = shows the buttons of what you play with; keyboard, xbox, playstation; original = the phone's symbols"));
        lines.add(line("screen", wide ? "wide" : "original", "wide = as wide as your monitor, original = the phone's shape (from the next start)"));
        lines.add(line("window", window, "fit, 1280x720, 1600x900, 1920x1080 or 2560x1440"));
        lines.add(line("full screen", onOff(fullScreen), "F11 does the same"));
        lines.add(line("picture", sharp ? "sharp" : "smooth", "sharp = crisp pixels, smooth = softened"));
        lines.add(line("motion", smooth ? "60" : "original", "60 = 60 pictures a second, original = the phone game's own 35 or so"));
        lines.add(line("actions", quick ? "quick" : "original", "quick = jumps, webs and guns start a little sooner, original = as on the phone"));
        lines.add(line("new moves", onOff(moves), "on = the moves added on the PC (ground slam, wall web, ceiling takedown), off = only the game's own"));
        lines.add(line("blood", onOff(blood), "on = a little blood in the black suit, off = none"));
        lines.add(line("difficulty", difficulty, "easy, normal or hard: how much a hit hurts, how strong the enemies are, how many attack at once and how often"));
        lines.add(line("skills", skills, "the skills bought in the pause menu (numbers); empty = none"));
        lines.add(line("skills on screen", onOff(skillsShown), "on = the skills you have are shown small at the top of the picture"));
        lines.add(line("level reached", String.valueOf(reached), "the furthest level reached: it gives the skill points"));
        lines.add(line("lessons seen", lessons, "new moves already explained in the game; empty = explain them again"));
        lines.add(line("graphics", enhanced ? "enhanced" : "original", "enhanced = the pictures in the textures folder, drawn in more detail"));
        lines.add(line("detail", detail == 0 ? "auto" : String.valueOf(detail), "enhanced graphics: auto, or 1 to 4 times the original detail"));
        lines.add(line("music", String.valueOf(music), "0 to 10"));
        lines.add(line("effects", String.valueOf(effects), "0 to 10"));
        lines.add(line("rumble", onOff(rumble), "the controller shakes when you are hit"));
        lines.add("# Controller buttons, named by their place: A B X Y LB RB LT RT BACK START LS RS");
        lines.add("# (on a PlayStation controller A = Cross, B = Circle, X = Square, Y = Triangle)");
        for (String a : PAD_ACTIONS) lines.add(line("pad " + a, pad.get(a), ""));
        if (!gameFile.isEmpty()) {
            lines.add("# The game file chosen in the start window (take the line out to use game.jar beside the program)");
            lines.add("game file    = " + gameFile);
        }
        try {
            Files.write(file().toPath(), lines, StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            // the choices then last until the game is closed
        }
    }

    private static String onOff(boolean b) { return b ? "on" : "off"; }

    private static String line(String name, String value, String note) {
        String s = String.format("%-13s= %s", name, value);
        return note.isEmpty() ? s : String.format("%-28s# %s", s, note);
    }
}
