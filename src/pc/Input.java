package pc;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import javax.microedition.lcdui.Window;

/**
 * Everything the player presses, keyboard or controller, comes through here and is passed on to
 * the game as the phone buttons it knows.
 *
 * Jump and Up are two buttons here. On the phone "up" did both. Now:
 *   Jump  jumps, swings and pulls up. On a wall it jumps off the wall, under a ceiling it lets go.
 *         It never climbs.
 *   Up    moves up in menus and talk boxes, climbs when the player is on a wall and swings higher
 *         when he is swinging. It never makes him jump.
 * (The original keyboard keys keep the phone's way: the up arrow does both.)
 *
 * It also knows what the player touched last, keyboard or controller, so the hints on screen can
 * show the buttons of the thing in the player's hands.
 */
public final class Input {
    private Input() { }

    /** A controller's "jump" button: jump while playing, OK everywhere else. */
    static final int PAD_JUMP = -102;
    /** A controller's "back" button: back in menus, nothing while playing. */
    static final int PAD_BACK = -103;
    /** While playing: the hands, the web and the takedowns, each a button of its own. None is told to the game from here (see Buttons). */
    private static final int HANDS = -106, WEB = -107, FINISH = -108;
    /** A key the settings pages took: it does nothing more until it is let go. */
    private static final int TAKEN = -999;
    /** The phone's own "up", which jumps and climbs (the original keyboard keys). */
    private static final int BOTH = -104;

    private static final Object lock = new Object();
    private static final Map<String, int[]> held = new LinkedHashMap<>();   // what is down -> {what it means, what the game was told}
    private static final Set<Integer> told = new HashSet<>();               // phone buttons the game believes are down
    private static volatile String last = "keyboard";                       // keyboard, xbox or playstation
    private static volatile String stamp;
    private static boolean started;

    /** Starts looking for controllers (once). */
    public static synchronized void start() {
        if (started) return;
        started = true;
        if (!Boolean.getBoolean("sm3.nopads")) Pads.start();
    }

    // ---- what comes in ---------------------------------------------------------------------------

    /** Ctrl + Shift + T: the hidden subway scene (see Train). */
    public static void secret() { if (Game.playing()) Train.secret(); }

    /** A keyboard key went down or up. */
    public static void key(int pcKey, boolean down) {
        if (down) used("keyboard");
        press("k" + pcKey, Keys.meaning(pcKey), down, pcKey, null);
    }

    /** A controller button went down or up. kind: xbox or playstation; button: A B X Y ... UP DOWN LEFT RIGHT. */
    public static void pad(String device, String kind, String button, boolean down) {
        if (down) used(kind);
        press(device + button, padMeaning(button), down, 0, button);
    }

    private static int padMeaning(String button) {
        switch (button) {
            case "UP": return Keys.UP;
            case "DOWN": return Keys.DOWN;
            case "LEFT": return Keys.LEFT;
            case "RIGHT": return Keys.RIGHT;
            default: break;
        }
        Map<String, String> p = Options.pad;
        if (button.equals(p.get("jump"))) return PAD_JUMP;
        if (button.equals(p.get("punch"))) return Keys.ACTION;
        boolean play = freePlay() && !PcMenu.active();
        if (button.equals(p.get("web"))) return play ? Keys.SELECT : PAD_BACK;             // the right one: web, and back in menus
        if (button.equals(p.get("finisher"))) return play ? Keys.TAKEDOWN : Keys.SELECT;   // the top one: takedown, and skip in menus
        if (button.equals(p.get("pause"))) return Keys.BACK;
        if (button.equals(p.get("suit"))) return Keys.SUIT;
        if (button.equals(p.get("dodge"))) return Keys.DODGE;
        if (button.equals(p.get("special"))) return Keys.SPECIAL;
        return 0;
    }

    private static void press(String id, int meaning, boolean down, int pcKey, String padButton) {
        synchronized (lock) {
            if (!down) {
                int[] was = held.remove(id);
                if (was != null && was[0] == Keys.SPECIAL && specialSince != 0) {            // a short press: the special move (a long one was the suit)
                    if (System.nanoTime() - specialSince < 450_000_000L) specialAsked = true;
                    specialSince = 0;
                }
            } else if (PcMenu.active()) {
                // the settings pages take every press while they show. A key held down since before
                // they opened does nothing until it is let go; a held direction key repeats.
                int[] h = held.get(id);
                if (h == null || (h[0] == TAKEN && direction(meaning))) PcMenu.key(meaning, pcKey, padButton);
                if (h == null) held.put(id, new int[] {TAKEN, 0});
            } else if (!held.containsKey(id)) {
                if (meaning == Keys.JUMP && padButton == null && !Options.newKeys) meaning = BOTH;
                if ((meaning == Keys.ACTION || meaning == Keys.SELECT) && ownWeb() && freePlay() && !Game.flag("aP", false) && Moves.working()) {
                    meaning = meaning == Keys.ACTION ? HANDS : WEB;
                }
                if (meaning == Keys.SUIT) { if (freePlay()) Suit.ask(); meaning = 0; }
                if (meaning == Keys.DODGE || meaning == Keys.SPECIAL) {
                    boolean plays = ownWeb() && freePlay() && !Game.flag("aP", false) && Moves.working();
                    if (!plays) meaning = 0;
                    else if (meaning == Keys.DODGE) dodgeAsked = true;
                    else if (padButton != null && Options.pad.get("suit") != null || !Suit.earned()) specialAsked = true;   // nothing to wait for: at once
                    else specialSince = System.nanoTime();
                }
                if (meaning == Keys.TAKEDOWN) meaning = ownWeb() && freePlay() && !Game.flag("aP", false) && Moves.working() ? FINISH : padButton != null ? Keys.SELECT : 0;
                held.put(id, new int[] {meaning, meaning == 0 ? 0 : button(meaning)});
                if (meaning == FINISH) { finishAsked = true; later = 0; }
                if (meaning == HANDS) punchAsked = true;
                if (meaning == Keys.JUMP || meaning == PAD_JUMP || meaning == BOTH) jumpAsked = System.nanoTime();
                if (meaning == WEB) { webAsked = true; later = 0; }
                if ((meaning == Keys.JUMP || meaning == PAD_JUMP) && clinging()) letGoSince = System.nanoTime();
            }
            tell();
        }
    }

    private static boolean direction(int meaning) {
        return meaning == Keys.UP || meaning == Keys.DOWN || meaning == Keys.LEFT || meaning == Keys.RIGHT || meaning == Keys.JUMP;
    }

    /** Everything is let go (the window lost the keyboard). */
    public static void releaseAll() {
        synchronized (lock) {
            held.clear();
            tell();
        }
    }

    /** Called for every picture the game draws: what "up" may do changes while a key is held. */
    public static void frame() {
        synchronized (lock) {
            held.keySet().removeIf(id -> id.charAt(0) == 'k' && Held.lost(Integer.parseInt(id.substring(1))));
            if (specialSince != 0 && System.nanoTime() - specialSince >= 500_000_000L) {       // held: the other suit
                specialSince = 0;
                if (freePlay()) Suit.ask();
            }
            if (!held.isEmpty() || !told.isEmpty()) tell();
        }
        // the hints follow the thing in the player's hands: the game's texts are read again for it
        String now = hintStamp();
        String loaded = GameLoader.textsFor();
        if (loaded != null && !loaded.equals(now) && Game.ready()) {
            Game.reloadTexts(GameLoader.lastTexts());
            if (GameLoader.textsFor() == null || GameLoader.textsFor().equals(loaded)) GameLoader.textsDone(now);   // do not try for ever
        }
    }

    // ---- what the game is told -----------------------------------------------------------------

    /** The phone button a meaning stands for right now (0 = none). */
    private static int button(int meaning) {
        switch (meaning) {
            case BOTH: return Keys.UP;
            case Keys.JUMP: return clinging() || swinging() ? 0 : Keys.UP;
            case Keys.UP: return upWorks() ? Keys.UP : 0;
            case PAD_JUMP: return !freePlay() ? Keys.ACTION : clinging() || swinging() ? 0 : Keys.UP;
            case PAD_BACK: return freePlay() ? 0 : Keys.BACK;
            case TAKEN: case HANDS: case WEB: case FINISH: case Keys.DODGE: case Keys.SPECIAL: return 0;
            default: return meaning;
        }
    }

    /** the player is being steered (no menu, no talk box). */
    private static boolean freePlay() {
        return Game.playing() && Game.num("U", 0) == 0;
    }

    /** On a wall or swinging, "up" climbs and swings higher; standing or in the air it would jump. */
    private static boolean upWorks() {
        if (!freePlay()) return true;
        return Game.flag("R", false) || swinging() || Prompts.kickUp();   // on a wall or ceiling, swinging, or kicking an enemy up
    }

    /** Is an "up" key or button down right now, whether or not the game is told? */
    static boolean upHeld() {
        synchronized (lock) {
            for (int[] h : held.values()) if (h[0] == Keys.UP || h[0] == BOTH) return true;
            return false;
        }
    }

    private static boolean webAsked, punchAsked, finishAsked, dodgeAsked, specialAsked;
    private static long specialSince;                                                     // the special key is down since then, and is not used yet

    /** Was the dodge button pressed since the last picture? (Told once.) */
    static boolean dodgePressed() {
        synchronized (lock) { boolean now = dodgeAsked; dodgeAsked = false; return now; }
    }

    /** Was the special button pressed (and let go again soon) since the last picture? (Told once.) */
    static boolean specialPressed() {
        synchronized (lock) { boolean now = specialAsked; specialAsked = false; return now; }
    }

    private static long jumpAsked;
    /** Was jump pressed just now? (Told once; the game hears of it too.) */
    static boolean jumpPressed() {
        synchronized (lock) { boolean now = jumpAsked != 0 && System.nanoTime() - jumpAsked < 160_000_000L; jumpAsked = 0; return now; }
    }

    /** The same, without using it up. */
    static boolean jumpWaits() { synchronized (lock) { return jumpAsked != 0 && System.nanoTime() - jumpAsked < 160_000_000L; } }

    /** Was the takedown button pressed since the last picture? (Told once.) */
    static boolean finishPressed() {
        synchronized (lock) { boolean now = finishAsked; finishAsked = false; return now; }
    }

    /** Are a controller's buttons the ones to show? Its takedowns are on the top button; on the keyboard they are web moves too. */
    static boolean padShown() {
        String kind = hintKind();
        return kind.equals("original") ? !last.equals("keyboard") : !kind.equals("keyboard");
    }

    /** Was the web button pressed since the last picture? (Told once.) */
    static boolean webPressed() {
        synchronized (lock) { boolean now = webAsked; webAsked = false; return now; }
    }

    /** Was the punch button pressed since the last picture? (Told once.) */
    static boolean punchPressed() {
        synchronized (lock) { boolean now = punchAsked; punchAsked = false; return now; }
    }

    /** Is there a web button of its own? The original keyboard keys have the phone's one button for punch and web. */
    static boolean ownWeb() { return Options.newKeys || !last.equals("keyboard"); }

    private static boolean swinging() {
        int state = Game.num("aX", 0);
        return freePlay() && (state == 15 || state == 17);
    }

    /** On the side of a building or under a ceiling (not crouched on the ground, which the game counts the same). */
    private static boolean clinging() {
        if (!freePlay() || !Game.flag("R", false)) return false;
        int state = Game.num("aX", 0);
        return state == 1 || state == 3 || Game.flag("S", false) && (state == 0 || state == 2);
    }

    // Jump was pressed on a wall: the game jumps off when "away from the wall" is pressed while he
    // holds still (down, under a ceiling), so climbing stops for a moment and then that is pressed.
    private static long letGoSince;

    /** The button that takes him off the wall or ceiling, or 0 while he has not come to rest yet. */
    private static int wayOff() {
        int state = Game.num("aX", 0);
        if (state == 3) return Game.flag("T", false) ? Keys.RIGHT : Keys.LEFT;        // T = the wall is at the left
        return state == 2 ? Keys.DOWN : 0;
    }

    private static void tell() {
        if (Window.canvas() == null) return;                     // the game is not there yet: told later (see frame)
        Set<Integer> want = new HashSet<>();
        if (!PcMenu.active()) {
            for (int[] h : held.values()) {
                if (h[0] == Keys.UP) h[1] = button(Keys.UP);     // what "up" may do changes while it is held
                // a jump held until he meets a wall or swings does not climb or swing higher
                if ((h[0] == Keys.JUMP || h[0] == PAD_JUMP) && h[1] == Keys.UP && (clinging() || swinging())) h[1] = 0;
                if (h[1] != 0) want.add(h[1]);
            }
            if (letGoSince != 0 && (!clinging() || System.nanoTime() - letGoSince > 500_000_000L)) letGoSince = 0;
            if (letGoSince != 0) {                               // hands still for a moment, then off
                for (int b : new int[] {Keys.UP, Keys.DOWN, Keys.LEFT, Keys.RIGHT}) want.remove(b);
                if (wayOff() != 0) want.add(wayOff());
            }
        }
        int side = Moves.throwSide, way = side > 0 ? Keys.RIGHT : side < 0 ? Keys.LEFT : 0;
        if (later != 0 && !Moves.busy() && ((later == Keys.DOWN ? !Moves.holdDown && !Perch.above : way != later) || System.nanoTime() - laterSince > (Perch.above ? 450_000_000L : 170_000_000L))) {
            if (later == Keys.DOWN) downs++;
            Window.key(later, true);                             // the action button did not follow: the direction alone
            later = 0;
        }
        for (Integer b : new HashSet<>(told)) {
            if (want.contains(b)) continue;
            told.remove(b);
            if (b == later) {
                later = 0;
                if (!Moves.busy()) { if (b == Keys.DOWN) downs++; Window.key(b, true); }          // a short press
            }
            Window.key(b, false);
        }
        for (Integer b : want) {
            if (!told.add(b)) continue;
            // towards a dazed enemy + the action button throws him at the others (see Moves). The direction
            // alone is a blow of the game's own, so it waits a moment for the second button.
            if (way != 0 && b == Keys.ACTION && want.contains(way) && !ownWeb()) { Moves.throwAsked = true; continue; }
            if (way != 0 && b == way && Moves.blowSideways() || b == Keys.DOWN && (Moves.holdDown || Perch.above && letGoSince == 0)) { later = b; laterSince = System.nanoTime(); continue; }
            if (b == Keys.DOWN) downs++;
            Window.key(b, true);
        }
    }

    private static int later;
    private static long laterSince;
    private static volatile int downs;

    /** How often Down has been pressed so far, as the game was told it (see Fixes.crouch). */
    static int downs() { return downs; }

    /** The directions the player holds down right now, as the game counts them. */
    static int heldBits() {
        synchronized (lock) {
            int b = 0;
            if (told.contains(Keys.UP) || told.contains((int) '2')) b |= 262146;
            if (told.contains(Keys.DOWN) || told.contains((int) '8')) b |= 16777280;
            if (told.contains(Keys.LEFT) || told.contains((int) '4')) b |= 1048580;
            if (told.contains(Keys.RIGHT) || told.contains((int) '6')) b |= 4194336;
            return b;
        }
    }

    /** Would "up" climb or swing higher now, and not jump? */
    static boolean climbs() { return Options.newKeys && (Game.flag("R", false) || swinging()); }

    // ---- the buttons to show in hints ------------------------------------------------------------

    private static void used(String kind) {
        if (!kind.equals(last)) { last = kind; stamp = null; }
    }

    /** Keys, buttons or options were changed: pictures and texts that show buttons are made again. */
    public static void changed() { stamp = null; }

    /** What the hints show: original (the phone's symbols), keyboard, xbox or playstation. */
    public static String hintKind() {
        String h = Options.hints;
        return h.equals("auto") ? last : h;
    }

    /** The last thing pressed was on a controller. */
    public static boolean padInUse() { return last.equals("xbox") || last.equals("playstation"); }

    /** The controller that is plugged in ("" = none): xbox or playstation. */
    public static String controller() { return Pads.connected(); }

    /** Changes whenever the buttons to show change. */
    public static String hintStamp() {
        String s = stamp;
        if (s == null) {
            String kind = hintKind();
            StringBuilder b = new StringBuilder(kind);
            if (!kind.equals("original")) {
                for (String a : new String[] {"jump", "action", "web", "select", "takedown", "dodge", "special", "suit", "back", "up", "down", "left", "right"}) b.append('|').append(label(a));
            }
            stamp = s = b.toString();
        }
        return s;
    }

    /** The name of the button for an action, as written in the game's texts: S, ENTER, A, CROSS ... */
    public static String label(String action) {
        String kind = hintKind();
        if (kind.equals("xbox") || kind.equals("playstation")) {
            switch (action) {
                case "jump": return padName(kind, Options.pad.get("jump"));
                case "action": return padName(kind, Options.pad.get("punch"));
                case "web": return padName(kind, Options.pad.get("web"));
                case "select": case "takedown": return padName(kind, Options.pad.get("finisher"));
                case "back": return padName(kind, Options.pad.get("pause"));
                case "menu back": return padName(kind, Options.pad.get("web"));
                case "suit": return padName(kind, Options.pad.get("suit"));
                case "dodge": return padName(kind, Options.pad.get("dodge"));
                case "special": return padName(kind, Options.pad.get("special"));
                default: return action.toUpperCase();              // the directions: stick or D-pad
            }
        }
        return Keys.name(action.equals("menu back") ? "back" : action.equals("web") ? "select" : action);
    }

    /** A controller button's name by its place (A B X Y LB ...) as the controller itself calls it. */
    public static String padName(String kind, String button) {
        if (button == null) return "";
        if (!kind.equals("playstation")) return button;
        switch (button) {
            case "A": return "CROSS";
            case "B": return "CIRCLE";
            case "X": return "SQUARE";
            case "Y": return "TRIANGLE";
            case "LB": return "L1";
            case "RB": return "R1";
            case "LT": return "L2";
            case "RT": return "R2";
            case "BACK": return "SHARE";
            case "START": return "OPTIONS";
            case "LS": return "L3";
            case "RS": return "R3";
            default: return button;
        }
    }

    /** The controller shakes for a moment (the game asks for it when you are hit). */
    public static void rumble(int ms) {
        if (Options.rumble && !last.equals("keyboard")) Pads.rumble(ms);
    }
}
