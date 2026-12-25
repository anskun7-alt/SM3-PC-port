package pc;

import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Which keyboard key does what. The game knows the four directions and three buttons: action
 * (punch, OK), select (web while playing; the word at the bottom left: Select, Skip, Play) and back (the word
 * at the bottom right: Back, Exit, and the pause menu while playing). On the phone "up" was also
 * the jump; the new keys have a jump key of their own.
 *
 * There are two sets, chosen in Settings > Controls: the original set the game had from the start
 * (arrows or W A S D move and jump, Enter = action, Q and E = the two bottom words), and the new
 * set, kept in keys.txt beside the game (A = punch, D = web, S = jump, Esc = pause) and changed either in
 * the game (Settings > Controls > Change keys) or with Notepad.
 */
public final class Keys {
    private Keys() { }

    public static final int UP = -1, DOWN = -2, LEFT = -3, RIGHT = -4, ACTION = -5, SELECT = -6, BACK = -7;
    /** Not a phone key: the jump button of the new keys and of controllers (see Input). */
    public static final int JUMP = -101;
    /** Not a phone key: the takedown button. */
    public static final int TAKEDOWN = -105;
    /** Not a phone key: the other suit, once the story is done. */
    public static final int SUIT = -109;
    /** Not phone keys: getting out of the way (roll, flips, spins), and the strong moves that use a bar. Held for half a second, the special button changes the suit. */
    public static final int DODGE = -110, SPECIAL = -111;

    /** action name, what it stands for, the usual PC keys, a note for the file. */
    private static final String[][] ACTIONS = {
        {"up",     "-1",   "UP",       "menu up, swing higher, climb"},
        {"down",   "-2",   "DOWN",     "crouch, drop down, menu down"},
        {"left",   "-3",   "LEFT",     ""},
        {"right",  "-4",   "RIGHT",    ""},
        {"jump",   "-101", "S, SPACE", "jump, swing"},
        {"action", "-5",   "A, ENTER", "punch, kick, pick up, OK, close a talk box"},
        {"select", "-6",   "D",        "web and all web moves; in menus the word at the bottom left: Select, Skip, Play"},
        {"takedown", "-105", "E",      "finishing a dazed or worn-down enemy"},
        {"dodge",  "-110", "W",        "roll on the ground, flips and spins in the air"},
        {"special", "-111", "Q",       "the strong moves that use a bar; held for half a second: the other suit"},
        {"suit",   "-109", "",         "a key of its own for the other suit, if you want one (usually: hold the special key)"},
        {"back",   "-7",   "ESC",      "pause menu while playing; the word at the bottom right: Back, Exit"},
    };
    /** The actions the player can give another key in the game, in the order they are listed. */
    public static final String[] CHANGEABLE = {"jump", "action", "select", "takedown", "dodge", "special", "suit", "back", "up", "down", "left", "right"};

    private static Map<String, List<String>> chosen;          // action -> key names, new set
    private static Map<Integer, Integer> keys;                // PC key -> what it stands for, new set

    private static File file() { return Home.file("keys.txt", "sm3.keys"); }

    private static synchronized void ready() {
        if (keys == null) load();
    }

    /** The first key for an action in the set of keys in use ("A", "ENTER", "NUM5" ...). */
    public static synchronized String name(String action) {
        ready();
        if (!Options.newKeys) {
            switch (action) {
                case "action": return "ENTER";
                case "select": return "Q";
                case "back": return "ESC";
                case "jump": return "UP";
                default: return action.toUpperCase();
            }
        }
        List<String> names = chosen.get(action);
        if (action.equals("suit") && (names == null || names.isEmpty())) names = chosen.get("special");     // held
        return names == null || names.isEmpty() ? "" : names.get(0);
    }

    /** The first key chosen for an action in the new set, whichever set is in use. */
    public static synchronized String chosen(String action) {
        ready();
        List<String> names = chosen.get(action);
        return names == null || names.isEmpty() ? "-" : names.get(0);
    }

    /** PC key -> what it stands for: a phone key code, JUMP, or 0 (this key does nothing). */
    public static synchronized int meaning(int pcKey) {
        ready();
        if (!Options.newKeys) {
            switch (pcKey) {                              // the keys the game had from the start
                case KeyEvent.VK_UP:    case KeyEvent.VK_W: return JUMP;      // as on the phone: up is the jump
                case KeyEvent.VK_DOWN:  case KeyEvent.VK_S: return DOWN;
                case KeyEvent.VK_LEFT:  case KeyEvent.VK_A: return LEFT;
                case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: return RIGHT;
                case KeyEvent.VK_ENTER: case KeyEvent.VK_SPACE: return ACTION;
                case KeyEvent.VK_Q: case KeyEvent.VK_F1: return SELECT;
                case KeyEvent.VK_E:     case KeyEvent.VK_F2: case KeyEvent.VK_ESCAPE: return BACK;
                default: break;
            }
        } else {
            Integer k = keys.get(pcKey);
            if (k != null) return k;
            // menus can always be worked with the arrows, Enter and Esc, whatever was chosen
            switch (pcKey) {
                case KeyEvent.VK_UP: return UP;
                case KeyEvent.VK_DOWN: return DOWN;
                case KeyEvent.VK_LEFT: return LEFT;
                case KeyEvent.VK_RIGHT: return RIGHT;
                case KeyEvent.VK_ENTER: return ACTION;
                case KeyEvent.VK_ESCAPE: return BACK;
                default: break;
            }
        }
        switch (pcKey) {                                  // the phone's other keys
            case KeyEvent.VK_BACK_SPACE: return -8;
            case KeyEvent.VK_MINUS: case KeyEvent.VK_MULTIPLY: return '*';
            case KeyEvent.VK_EQUALS: case KeyEvent.VK_DIVIDE: return '#';
            default:
                if (pcKey >= KeyEvent.VK_0 && pcKey <= KeyEvent.VK_9) return '0' + pcKey - KeyEvent.VK_0;
                if (pcKey >= KeyEvent.VK_NUMPAD0 && pcKey <= KeyEvent.VK_NUMPAD9) return '0' + pcKey - KeyEvent.VK_NUMPAD0;
                return 0;
        }
    }

    /** Gives an action of the new set this one key (taking it away from any other action). */
    public static synchronized boolean set(String action, int pcKey) {
        ready();
        String name = keyName(pcKey);
        if (name.isEmpty() || !chosen.containsKey(action)) return false;
        for (List<String> names : chosen.values()) names.remove(name);
        List<String> mine = chosen.get(action);
        mine.clear();
        mine.add(name);
        index();
        write();
        return true;
    }

    /** The usual new keys again. */
    public static synchronized void usual() {
        chosen = new LinkedHashMap<>();
        for (String[] a : ACTIONS) chosen.put(a[0], names(a[2]));
        index();
        write();
    }

    private static List<String> names(String list) {
        List<String> out = new ArrayList<>();
        for (String n : list.split("[,\\s]+")) {
            n = n.trim().toUpperCase();
            if (n.isEmpty()) continue;
            if (pcKey(n) == 0) Home.log("keys.txt: there is no key called \"" + n + "\"");
            else if (!out.contains(n)) out.add(n);
        }
        return out;
    }

    /** Reads keys.txt; an action it does not mention keeps its usual keys. */
    private static void load() {
        File file = file();
        Map<String, String> read = new LinkedHashMap<>();
        boolean write = !file.isFile();
        if (!write) {
            try {
                for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                    int note = line.indexOf('#');
                    if (note >= 0) line = line.substring(0, note);
                    int eq = line.indexOf('=');
                    if (eq < 0) continue;
                    String action = line.substring(0, eq).trim().toLowerCase();
                    if (code(action) == 0) Home.log("keys.txt: there is no action called \"" + action + "\"");
                    else read.put(action, line.substring(eq + 1));
                }
            } catch (IOException | RuntimeException e) {
                Home.log("keys.txt could not be read, using the usual keys: " + e);
                read.clear();
            }
        }
        chosen = new LinkedHashMap<>();
        for (String[] a : ACTIONS) chosen.put(a[0], names(read.containsKey(a[0]) ? read.get(a[0]) : a[2]));
        if (!write && !read.containsKey("jump")) {
            // a file from before jump had its own key: "up = S, UP" meant S jumps
            List<String> up = chosen.get("up"), jump = new ArrayList<>();
            for (String n : new ArrayList<>(up)) if (!n.equals("UP") && !n.equals("W")) { jump.add(n); up.remove(n); }
            if (!jump.isEmpty()) chosen.put("jump", jump);
            if (up.isEmpty()) up.add("UP");
            write = true;
        }

        index();
        if (write) write();
    }

    private static void index() {
        keys = new LinkedHashMap<>();
        for (String[] a : ACTIONS) {
            for (String n : chosen.get(a[0])) keys.putIfAbsent(pcKey(n), Integer.parseInt(a[1]));
        }
    }

    private static int code(String action) {
        for (String[] a : ACTIONS) if (a[0].equals(action)) return Integer.parseInt(a[1]);
        return 0;
    }

    /** "A", "7", "UP", "ENTER", "ESC", "F5", "NUM4", "SHIFT" ... -> Java's number for that key. */
    static int pcKey(String name) {
        String n = name.trim().toUpperCase();
        switch (n) {
            case "ESC": n = "ESCAPE"; break;
            case "CTRL": n = "CONTROL"; break;
            case "BACKSPACE": n = "BACK_SPACE"; break;
            case "PAGEUP": n = "PAGE_UP"; break;
            case "PAGEDOWN": n = "PAGE_DOWN"; break;
            case "DEL": n = "DELETE"; break;
            case "INS": n = "INSERT"; break;
            default:
                if (n.matches("NUM\\d")) n = "NUMPAD" + n.charAt(3);
        }
        try {
            return KeyEvent.class.getField("VK_" + n).getInt(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0;
        }
    }

    /** Java's number for a key -> the name used in keys.txt ("" for a key that cannot be chosen). */
    public static String keyName(int pcKey) {
        if (pcKey == KeyEvent.VK_F11 || pcKey == KeyEvent.VK_F12 || pcKey == KeyEvent.VK_WINDOWS
                || pcKey == KeyEvent.VK_ALT || pcKey == KeyEvent.VK_UNDEFINED) return "";
        try {
            for (Field f : KeyEvent.class.getFields()) {
                if (!f.getName().startsWith("VK_") || !Modifier.isStatic(f.getModifiers()) || f.getType() != int.class) continue;
                if (f.getInt(null) != pcKey) continue;
                String n = f.getName().substring(3);
                switch (n) {
                    case "ESCAPE": return "ESC";
                    case "CONTROL": return "CTRL";
                    case "BACK_SPACE": return "BACKSPACE";
                    case "PAGE_UP": return "PAGEUP";
                    case "PAGE_DOWN": return "PAGEDOWN";
                    default:
                        if (n.matches("NUMPAD\\d")) return "NUM" + n.charAt(6);
                        return pcKey(n) == pcKey ? n : "";
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // no name then
        }
        return "";
    }

    private static void write() {
        List<String> lines = new ArrayList<>();
        lines.add("# SM3: the new keys. They are used when Controls is set to New (Settings > Controls).");
        lines.add("# Change them in the game (Settings > Controls > Change keys), or here: change the keys after");
        lines.add("# the = sign, save, and start the game again. Several keys for one action: commas between them.");
        lines.add("# Key names: A to Z, 0 to 9, UP DOWN LEFT RIGHT, ENTER SPACE ESC TAB SHIFT CTRL,");
        lines.add("#            F1 to F10 (F11 is full screen, F12 takes a picture), NUM0 to NUM9 (number pad).");
        lines.add("# Delete this file to get the usual keys back.");
        lines.add("");
        for (String[] a : ACTIONS) {
            String line = String.format("%-9s= %s", a[0], String.join(", ", chosen.get(a[0])));
            lines.add(a[3].isEmpty() ? line : String.format("%-28s# %s", line, a[3]));
        }
        try {
            Files.write(file().toPath(), lines, StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            // no file then; the keys still work until the game is closed
        }
    }
}
