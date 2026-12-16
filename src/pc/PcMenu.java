package pc;

import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Window;

/**
 * The PC version's settings, inside the game's own Settings menu and pause menu.
 *
 * The game draws those two menus itself, every picture anew: five lines of words (six in the
 * pause menu) and a bar behind the chosen one. While one of them is on screen, the words of
 * those lines are swapped for the lines of the list below - which is longer, so it scrolls
 * through the game's five or six lines - and the game goes on drawing them in its own lettering
 * with its own bar. The keys are handled here meanwhile. Lines that are the game's own (Language,
 * Reset game, Restart ...) do exactly what the game does for them.
 */
public final class PcMenu {
    private PcMenu() { }

    private static final class Row {
        final String text, hint;
        final Runnable go;
        final IntConsumer step;
        Row(String text, String hint, Runnable go, IntConsumer step) { this.text = text; this.hint = hint; this.go = go; this.step = step; }
    }

    private static final class Press {
        final int meaning, pcKey;
        final String pad;
        Press(int meaning, int pcKey, String pad) { this.meaning = meaning; this.pcKey = pcKey; this.pad = pad; }
    }

    private static volatile boolean active;
    private static int host;                                  // 0, Game.SETTINGS or Game.PAUSE_MENU
    private static String[] gotE, gotI, gotG;                 // the game's own lists of words, as found
    private static String[] ownE, ownI, ownG;                 // what they really say
    private static String page = "root";
    private static int sel, top;
    private static int resume = -1;                           // the line to come back to after a page of the game's own
    private static String waitingFor;                         // "key jump", "pad punch": the next press is the new button
    private static final ArrayDeque<Press> presses = new ArrayDeque<>();
    private static boolean failed;
    private static final String SPACE = "  ";

    /** True while a settings page is on screen: every press then comes here, not to the game. */
    public static boolean active() { return active; }

    /** A press while a page shows (from any thread; dealt with when the next picture is drawn). */
    static void key(int meaning, int pcKey, String pad) {
        synchronized (presses) {
            if (presses.size() < 32) presses.add(new Press(meaning, pcKey, pad));
        }
    }

    private static List<Row> shown;                           // the page the game is about to draw

    /** Called before the game draws each picture: the page's lines are put where the game reads its own. */
    public static void before() {
        shown = null;
        if (failed || !Game.ready()) return;
        try {
            int s = Game.screen();
            boolean hosting = (s == Game.SETTINGS || s == Game.PAUSE_MENU) && Game.words("e") != null && Game.words("i") != null;
            if (!hosting) {
                if (host != 0) leave();
                return;
            }
            if (host != s) {
                if (host != 0) leave();
                enter(s);
            }
            // the game read its texts again (language, or other buttons to show): its new words are the real ones
            if (Game.words("e") != gotE || Game.words("i") != gotI || Game.words("g") != gotG) learn();

            List<Row> rows = rows();
            Press p;
            while (host != 0 && (p = next()) != null) {
                press(p, rows);
                if (host != 0) rows = rows();
            }
            if (host == 0) return;                            // a line took the player somewhere else
            show(rows);
            shown = rows;
        } catch (RuntimeException e) {
            failed = true;                                    // the game's own menus then stay as they were
            Home.log("settings pages: switched off after a fault", e);
            try { leave(); } catch (RuntimeException again) { active = false; host = 0; }
        }
    }

    /** Called when the game has drawn the picture: what its list cannot show is added. */
    public static void after(Graphics g) {
        List<Row> rows = shown;
        if (rows == null || failed || host == 0 || Game.screen() != host) return;
        try {
            extras(rows, g, lines());
        } catch (RuntimeException e) {
            failed = true;
            Home.log("settings pages: switched off after a fault", e);
            try { leave(); } catch (RuntimeException again) { active = false; host = 0; }
        }
    }

    private static Press next() {
        synchronized (presses) { return presses.poll(); }
    }

    // ---- taking the menu over and giving it back -------------------------------------------------

    private static void enter(int s) {
        host = s;
        learn();
        page = "root";
        sel = resume >= 0 ? resume : 0;
        resume = -1;
        top = 0;
        waitingFor = null;
        synchronized (presses) { presses.clear(); }
        active = true;
    }

    private static void learn() {
        gotE = Game.words("e"); gotI = Game.words("i"); gotG = Game.words("g");
        ownE = gotE == null ? null : gotE.clone();
        ownI = gotI == null ? null : gotI.clone();
        ownG = gotG == null ? null : gotG.clone();
    }

    private static void leave() {
        // the game's words go back exactly as they were
        if (gotE != null && Game.words("e") == gotE) System.arraycopy(ownE, 0, gotE, 0, ownE.length);
        if (gotI != null && Game.words("i") == gotI) System.arraycopy(ownI, 0, gotI, 0, ownI.length);
        if (gotG != null && Game.words("g") == gotG) System.arraycopy(ownG, 0, gotG, 0, ownG.length);
        if (host == Game.SETTINGS) Game.setNum("dM", 0);
        if (host == Game.PAUSE_MENU) Game.setNum("dP", 0);
        host = 0;
        active = false;
        waitingFor = null;
        synchronized (presses) { presses.clear(); }
    }

    private static int lines() { return host == Game.PAUSE_MENU ? 6 : 5; }

    private static String own(String[] list, int i) { return list != null && i < list.length && list[i] != null ? list[i] : ""; }

    // ---- showing a page ------------------------------------------------------------------------

    private static void show(List<Row> rows) {
        int n = lines();
        sel = Math.max(0, Math.min(sel, rows.size() - 1));
        if (sel < top) top = sel;
        if (sel >= top + n) top = sel - n + 1;
        top = Math.max(0, Math.min(top, Math.max(0, rows.size() - n)));
        String[] line = new String[n];
        // (a space after each line: the lettering leans to the right, and a wide last letter would touch the edge)
        for (int i = 0; i < n; i++) line[i] = top + i < rows.size() ? rows.get(top + i).text + SPACE : "";
        if (host == Game.SETTINGS) {
            // the game's Settings lines read: e[0] or i[0], e[2] or i[2], e[3], e[4], e[5]
            put(gotE, 0, line[0]); put(gotI, 0, line[0]);
            put(gotE, 2, line[1]); put(gotI, 2, line[1]);
            put(gotE, 3, line[2]); put(gotE, 4, line[3]); put(gotE, 5, line[4]);
            Game.setNum("dM", sel - top);
        } else {
            // the pause menu's lines: g[0], g[1], g[2] or i[0], g[4] or i[2], g[6], g[7]
            put(gotG, 0, line[0]); put(gotG, 1, line[1]);
            put(gotG, 2, line[2]); put(gotI, 0, line[2]);
            put(gotG, 4, line[3]); put(gotI, 2, line[3]);
            put(gotG, 6, line[4]); put(gotG, 7, line[5]);
            Game.setNum("dP", sel - top);
        }
    }

    private static void put(String[] list, int i, String s) {
        if (list != null && i < list.length) list[i] = s;
    }

    /** What the game's list cannot show: that there are more lines above or below, and a line of help. */
    private static void extras(List<Row> rows, Graphics g, int n) {
        Game.lettering(0);
        int high = Game.lineHeight(), middle = Game.num("x", Window.H / 2), edge = Game.num("r", Window.width());
        int first = middle - (high * n >> 1) - 5, last = first + n * (high + 2);
        int x = edge - 14;
        g.setColor(0xB8C6E0);
        if (top > 0) for (int i = 0; i < 5; i++) g.drawLine(x - i, first - 6 + i, x + i, first - 6 + i);
        if (top + n < rows.size()) for (int i = 0; i < 5; i++) g.drawLine(x - i, last + 6 - i, x + i, last + 6 - i);
        String hint = waitingFor != null ? word("ESC = keep it as it is") : rows.get(sel).hint;
        if (hint != null && !hint.isEmpty()) {
            Game.lettering(16);
            int w = Game.num("w", Window.H - 28);
            Game.write(g, hint, Window.width() / 2, w - Game.lineHeight() - 6, 17);
        }
    }

    // ---- keys ------------------------------------------------------------------------------------

    private static void press(Press p, List<Row> rows) {
        if (waitingFor != null) {
            newButton(p);
            return;
        }
        int n = rows.size();
        sel = Math.max(0, Math.min(sel, n - 1));
        Row row = rows.get(sel);
        switch (p.meaning) {
            case Keys.UP: case Keys.JUMP: sel = (sel + n - 1) % n; break;
            case Keys.DOWN: sel = (sel + 1) % n; break;
            case Keys.LEFT: if (row.step != null) row.step.accept(-1); break;
            case Keys.RIGHT: if (row.step != null) row.step.accept(1); break;
            case Keys.ACTION: case Keys.SELECT: case Input.PAD_JUMP:
                if (row.go != null) row.go.run();
                else if (row.step != null) row.step.accept(1);
                break;
            case Keys.BACK: case Input.PAD_BACK: back(); break;
            default: break;
        }
    }

    private static void back() {
        switch (page) {
            case "moves": if (host == Game.PAUSE_MENU) open("root", 5); else open("root", 4); break;
            case "moves of": open("moves", movesOf); break;
            case "keys": case "pad": open("controls", page.equals("keys") ? 1 : 3); break;
            case "controls": if (host == Game.PAUSE_MENU) open("more", 2); else open("root", 5); break;
            case "display": if (host == Game.PAUSE_MENU) open("more", 3); else open("root", 6); break;
            case "more": open("root", 4); break;
            default:
                if (host == Game.SETTINGS) gameBack(); else resumeGame();
        }
    }

    private static void open(String to, int line) {
        page = to;
        sel = line;
        top = 0;
    }

    /** The next key (or controller button) pressed becomes the button for the action waited for. */
    private static void newButton(Press p) {
        String[] what = waitingFor.split(" ", 2);
        if (what[0].equals("key")) {
            if (p.pcKey == 0) return;                                        // a controller button: not a key
            if (p.pcKey != KeyEvent.VK_ESCAPE) Keys.set(what[1], p.pcKey);
        } else {
            if (p.pad == null) { if (p.pcKey == KeyEvent.VK_ESCAPE) waitingFor = null; return; }
            switch (p.pad) { case "UP": case "DOWN": case "LEFT": case "RIGHT": return; default: break; }
            // a button that was another action's swaps with this one
            String had = Options.pad.get(what[1]);
            for (String a : Options.PAD_ACTIONS) if (p.pad.equals(Options.pad.get(a))) Options.pad.put(a, had);
            Options.pad.put(what[1], p.pad);
            Options.save();
        }
        waitingFor = null;
        Input.changed();
    }

    // ---- the pages -------------------------------------------------------------------------------

    private static List<Row> rows() {
        List<Row> r = new ArrayList<>();
        boolean pause = host == Game.PAUSE_MENU;
        switch (page) {
            case "controls": controls(r); break;
            case "keys": keys(r); break;
            case "pad": pad(r); break;
            case "display": display(r); break;
            case "moves": moves(r); break;
            case "moves of": movesOf(r); break;
            case "more":
                volume(r);
                r.add(new Row(word("CONTROLS"), "", () -> open("controls", 0), null));
                r.add(new Row(word("DISPLAY"), "", () -> open("display", 0), null));
                r.add(new Row(backWord(), "", PcMenu::back, null));
                break;
            default:
                if (pause) {
                    r.add(new Row(own(ownG, 0), "", PcMenu::resumeGame, null));
                    r.add(new Row(own(ownG, 1), "", () -> { leave(); Game.run("d", 1024, 6, 512); }, null));
                    r.add(sound(own(ownG, 2)));
                    r.add(hints(own(ownG, 4)));
                    r.add(new Row(settingsWord(), word("Volume, controls, display"), () -> open("more", 0), null));
                    r.add(new Row(word("MOVES"), word("Every move and how to do it"), () -> open("moves", 0), null));
                    r.add(new Row(own(ownG, 6), "", () -> { leave(); Game.run("d", 94, 6, 7); }, null));
                    r.add(new Row(own(ownG, 7), "", () -> { leave(); Game.run("d", 93, 6, 21); }, null));
                } else {
                    r.add(sound(own(ownE, 0)));
                    volume(r);
                    r.add(hints(own(ownE, 2)));
                    r.add(new Row(word("MOVES"), word("Every move and how to do it"), () -> open("moves", 0), null));
                    r.add(new Row(word("CONTROLS"), word("Keyboard, controller, button hints"), () -> open("controls", 0), null));
                    r.add(new Row(word("DISPLAY"), word("Window, full screen, graphics"), () -> open("display", 0), null));
                    r.add(new Row(own(ownE, 3), "", () -> { resume = sel; leave(); Game.setNum("S", 555); Game.setNum("dS", 0); Game.setNum("do", 145); }, null));
                    r.add(new Row(own(ownE, 4), "", () -> { resume = sel; leave(); Game.run("d", 95, 99, 99); Game.redraw(); }, null));
                    r.add(new Row(own(ownE, 5), "", PcMenu::gameBack, null));
                }
        }
        return r;
    }

    private static void gameBack() {
        leave();
        Game.setNum("S", Game.MAIN_MENU);
        Game.redraw();
        Game.run("e", true);
    }

    private static void resumeGame() {
        leave();
        Game.setFlag("u", false);
        Game.setNum("S", Game.PLAYING);
        Game.redraw();
        Game.run("al");
    }

    private static Row sound(String onWord) {
        Runnable flip = () -> Game.setSound(!Game.soundOn());
        return new Row(Game.soundOn() ? onWord : own(ownI, 0), "", flip, d -> flip.run());
    }

    private static Row hints(String onWord) {
        Runnable flip = () -> Game.setHints(!Game.hintsOn());
        return new Row(Game.hintsOn() ? onWord : own(ownI, 2), "", flip, d -> flip.run());
    }

    private static void volume(List<Row> r) {
        IntConsumer music = d -> { Options.music = around(Options.music + d, 0, 10, d); Options.save(); javax.microedition.media.Manager.volumeChanged(); };
        IntConsumer effects = d -> { Options.effects = around(Options.effects + d, 0, 10, d); Options.save(); javax.microedition.media.Manager.volumeChanged(); };
        String how = word("Left and right change it");
        r.add(new Row(word("MUSIC") + ": " + Options.music, how, () -> { Options.music = Options.music >= 10 ? 0 : Options.music + 1; Options.save(); javax.microedition.media.Manager.volumeChanged(); }, music));
        r.add(new Row(word("EFFECTS") + ": " + Options.effects, how, () -> { Options.effects = Options.effects >= 10 ? 0 : Options.effects + 1; Options.save(); javax.microedition.media.Manager.volumeChanged(); }, effects));
    }

    private static int around(int v, int low, int high, int d) {
        return Math.max(low, Math.min(high, v));
    }

    private static void controls(List<Row> r) {
        Runnable keysFlip = () -> { Options.newKeys = !Options.newKeys; Options.save(); Input.changed(); };
        r.add(new Row(word("KEYBOARD") + ": " + word(Options.newKeys ? "NEW" : "ORIGINAL"),
                Options.newKeys ? word("Jump has its own key. Arrows move.") : word("As on the phone: up is the jump."), keysFlip, d -> keysFlip.run()));
        r.add(new Row(word("CHANGE KEYS"), word("Pick your own keys (new keyboard keys)"), () -> {
            if (!Options.newKeys) { Options.newKeys = true; Options.save(); Input.changed(); }
            open("keys", 0);
        }, null));
        IntConsumer hintStep = d -> { Options.hints = cycle(Options.HINTS, Options.hints, d); Options.save(); Input.changed(); };
        r.add(new Row(word("BUTTONS") + ": " + word(Options.hints.equals("auto") ? "AUTOMATIC" : Options.hints.toUpperCase()),
                word("The buttons shown in hints"), () -> hintStep.accept(1), hintStep));
        String kind = Input.controller();
        r.add(new Row(word("CONTROLLER") + ": " + (kind.isEmpty() ? word("NONE") : kind.toUpperCase()),
                kind.isEmpty() ? word("Plug one in at any time") : word("Change its buttons"), () -> open("pad", 0), null));
        Runnable shake = () -> { Options.rumble = !Options.rumble; Options.save(); };
        r.add(new Row(word("RUMBLE") + ": " + onOff(Options.rumble), word("The controller shakes when you are hit"), shake, d -> shake.run()));
        r.add(new Row(backWord(), "", PcMenu::back, null));
    }

    private static final String[][] KEY_NAMES = {{"jump", "JUMP"}, {"action", "PUNCH"}, {"select", "WEB"}, {"takedown", "TAKEDOWN"}, {"back", "PAUSE"},
                                                 {"up", "UP"}, {"down", "DOWN"}, {"left", "LEFT"}, {"right", "RIGHT"}};

    private static void keys(List<Row> r) {
        for (String[] k : KEY_NAMES) {
            boolean waiting = ("key " + k[0]).equals(waitingFor);
            r.add(new Row(word(k[1]) + ": " + (waiting ? word("PRESS A KEY") : Keys.chosen(k[0])),
                    word("Enter, then the key you want"), () -> waitingFor = "key " + k[0], null));
        }
        r.add(new Row(word("USUAL KEYS"), word("A punch, D web, E takedown, S jump, Esc pause"), () -> { Keys.usual(); Input.changed(); }, null));
        r.add(new Row(backWord(), "", PcMenu::back, null));
    }

    private static final String[][] PAD_NAMES = {{"jump", "JUMP"}, {"punch", "PUNCH"}, {"web", "WEB"}, {"finisher", "TAKEDOWN"}, {"pause", "PAUSE"}};

    private static void pad(List<Row> r) {
        String kind = Input.controller().isEmpty() ? (Input.hintKind().equals("playstation") ? "playstation" : "xbox") : Input.controller();
        for (String[] k : PAD_NAMES) {
            boolean waiting = ("pad " + k[0]).equals(waitingFor);
            String hint = k[0].equals("jump") ? word("Also OK in menus") : k[0].equals("web") ? word("Also BACK in menus") : k[0].equals("finisher") ? word("Also SKIP in menus") : word("Enter, then the button you want");
            r.add(new Row(word(k[1]) + ": " + (waiting ? word("PRESS A BUTTON") : Input.padName(kind, Options.pad.get(k[0]))),
                    hint, () -> waitingFor = "pad " + k[0], null));
        }
        r.add(new Row(word("USUAL BUTTONS"), "", () -> { Options.usualPad(); Options.save(); Input.changed(); }, null));
        r.add(new Row(backWord(), "", PcMenu::back, null));
    }

    // ---- the guide to the moves -------------------------------------------------------------------

    private static int movesOf;

    /** Page name, then its moves: name, how it is done. [A] hands, [D] web, [J] jump, [T] takedown, [E] spikes; < > ^ v the directions. */
    private static final String[][][] MOVES = {
        {{"HANDS"}, {"PUNCH AND KICK", "[A], up to four times in a row"}, {"KICK AWAY", "Dazed enemy: direction shown above you"}, {"PICK UP AND HIT", "[A] beside them"},
            {"AIR PUNCH AND KICK", "In the air: [A], then [A] again"}, {"LEAP AT HIM", "Enemy some steps away: [A]"}, {"DIVE KICK", "In the air: v"}},
        {{"WEBS"}, {"SHOOT A WEB", "[D], at any distance, also in the air"}, {"HOLD HIM ON THE WEB", "[D] twice"}, {"THROW OVER THE HEAD", "[D] twice, then away from him"},
            {"YANK", "Away from him + [D]"}, {"SWING", "[J] in the air"}},
        {{"COMBOS"}, {"WEB IN THE FACE", "[A] [A] [D]"}, {"TO THE WALL", "[A] [A] [A] [D]"}, {"OVER THE HEAD", "[A] [A] [A] [A] [D]"}},
        {{"BOTH SUITS"}, {"SUPLEX", "Beside an enemy: [E]"}, {"LEG SWEEP", "Enemies beside you: v + [E]"}, {"THROW A BENCH", "Beside a bench, crate or bin: [E]"}, {"GROUND SLAM", "In the air: v + [D]"}, {"THROW AT THEM", "Webbed enemy, others behind: towards + [D]"}, {"THROW BACK", "Enemy behind you: away + [D]"},
            {"SEND IT BACK", "Rocket or bomb close: [D]"}},
        {{"RED SUIT"}, {"WEB BLAST", "Full WEB bar: ^ + [E]"}, {"WEB TO THE WALL", "Webbed enemy: towards him + [D]"}, {"WEB HIM UP", "Dazed enemy in front: [T]"}, {"CEILING TAKEDOWN", "Under a ceiling, enemy below: [T]"},
            {"HANG FROM A LAMP", "Webbed enemy near a lamp: ^ + [D]"}},
        {{"BLACK SUIT"}, {"VENOM SPIKES", "Full SPIKES bar, in the air: [D] + [E]"}, {"SPIKE BURST", "Full SPIKES bar: ^ + [E]"}, {"RAGE", "Full RAGE bar: left or right + [E]"}, {"GROUND POUND", "Dazed enemy in front: v + [T]"}, {"SMASH AND WEB TO THE WALL", "Webbed enemy: towards him + [D]"}, {"CEILING SMASH", "Under a ceiling, enemy below: [T]"}},
        {{"MORE MOVES"}, {"SLIDE THROUGH", "Surrounded or charged at: v + [E]"}, {"JUMP OVER THE BULL", "He lowers his head and runs: [J]"}, {"SWING HIM ROUND", "Webbed enemy, others near: v + [D]"},
            {"TAKE HIS WEAPON", "Armed enemy near: ^ + [D]"}, {"SLING A THING", "Leap (a direction twice) beside a thing: [D]"}},
        {{"BOSSES"}, {"THE GOBLIN", "Throw his razor bats back: ^ + [D]"}, {"SANDMAN", "Break a pipe or bottle near him: ^ + [D]"}, {"OUT OF THE SAND", "< > quickly, then ^ + [D]"},
            {"VENOM", "Pick up the rods: [E]. Strike them: ^ + [E]"}, {"THE END", "A rod at each mark: v + [D]. Then [E]"}},
    };

    private static void moves(List<Row> r) {
        for (int i = 0; i < MOVES.length; i++) {
            if (i == 2 && !Input.ownWeb()) continue;                         // one button for all: no combos
            int page = i;
            r.add(new Row(MOVES[i][0][0], "", () -> { movesOf = page; open("moves of", 0); }, null));
        }
        r.add(new Row(backWord(), "", PcMenu::back, null));
    }

    private static void movesOf(List<Row> r) {
        String[][] all = MOVES[movesOf];
        for (int i = 1; i < all.length; i++) r.add(new Row(all[i][0], buttons(all[i][1]), () -> { }, null));
        r.add(new Row(backWord(), "", PcMenu::back, null));
    }

    /** The player's own buttons in a line of the guide; the arrows are the game's small pictures. */
    private static String buttons(String how) {
        String web = Input.label(Input.ownWeb() ? "web" : "action");
        return how.replace("[A]", Input.label("action")).replace("[D]", web).replace("[J]", Input.label("jump"))
                .replace("[T]", Input.padShown() && Input.ownWeb() ? Input.label("takedown") : web).replace("[E]", Input.label("takedown"))
                .replace("v + ", "\u00B3 + ").replace("^ + ", "\u00B2 + ").replaceAll(": v$", ": \u00B3");
    }

    private static void display(List<Row> r) {
        Runnable wide = () -> { Options.wide = !Options.wide; Options.save(); };
        r.add(new Row(word("SCREEN") + ": " + word(Options.wide ? "WIDE" : "ORIGINAL"), word("Changes at the next start of the game"), wide, d -> wide.run()));
        IntConsumer size = d -> { Options.window = cycle(Options.WINDOWS, Options.window, d); Options.save(); Window.resize(); };
        r.add(new Row(word("WINDOW") + ": " + (Options.window.equals("fit") ? word("FIT") : Options.window.toUpperCase().replace('X', ' ')),
                word("The size of the window"), () -> size.accept(1), size));
        Runnable full = () -> Window.setFullscreen(!Options.fullScreen);
        r.add(new Row(word("FULL SCREEN") + ": " + onOff(Options.fullScreen), word("F11 does the same"), full, d -> full.run()));
        Runnable sharp = () -> { Options.sharp = !Options.sharp; Options.save(); Window.repaint(); };
        r.add(new Row(word("PICTURE") + ": " + word(Options.sharp ? "SHARP" : "SOFT"), "", sharp, d -> sharp.run()));
        Runnable smooth = () -> { Options.smooth = !Options.smooth; Options.save(); };
        r.add(new Row(word("MOTION") + ": " + word(Options.smooth ? "SMOOTH" : "ORIGINAL"),
                Options.smooth ? word("60 pictures a second") : word("The game's own pace"), smooth, d -> smooth.run()));
        Runnable quick = () -> { Options.quick = !Options.quick; Options.save(); };
        r.add(new Row(word("ACTIONS") + ": " + word(Options.quick ? "QUICK" : "ORIGINAL"),
                Options.quick ? word("Jumps, webs and guns start a little sooner") : word("As on the phone"), quick, d -> quick.run()));
        Runnable moves = () -> { Options.moves = !Options.moves; if (Options.moves) Options.teachAgain(); Options.save(); };
        r.add(new Row(word("NEW MOVES") + ": " + onOff(Options.moves), word("Slams, wall webs, takedowns, combos"), moves, d -> moves.run()));
        if (Options.moves) {
            Runnable blood = () -> { Options.blood = !Options.blood; Options.save(); };
            r.add(new Row(word("BLOOD") + ": " + onOff(Options.blood), word("Only in the black suit"), blood, d -> blood.run()));
        }
        Runnable enhanced = () -> { Options.enhanced = !Options.enhanced; Options.save(); if (Options.enhanced) Textures.rescan(); };
        int found = Options.enhanced ? Textures.count() : 0;
        r.add(new Row(word("GRAPHICS") + ": " + word(Options.enhanced ? "ENHANCED" : "ORIGINAL"),
                !Options.enhanced ? word("Enhanced shows your pictures from the textures folder")
                        : found == 0 ? word("No pictures in the textures folder yet") : found + " " + word("pictures from the textures folder"),
                enhanced, d -> enhanced.run()));
        if (Options.enhanced) {
            IntConsumer detail = d -> {
                int[] all = {0, 2, 3, 4};
                int at = 0;
                for (int i = 0; i < all.length; i++) if (all[i] == Options.detail) at = i;
                Options.detail = all[(at + (d < 0 ? all.length - 1 : 1)) % all.length];
                Options.save();
            };
            r.add(new Row(word("DETAIL") + ": " + (Options.detail == 0 ? word("AUTOMATIC") : Options.detail + " X"),
                    word("How many times the original detail"), () -> detail.accept(1), detail));
        }
        r.add(new Row(backWord(), "", PcMenu::back, null));
    }

    private static String cycle(String[] all, String now, int d) {
        int at = 0;
        for (int i = 0; i < all.length; i++) if (all[i].equals(now)) at = i;
        return all[(at + (d < 0 ? all.length - 1 : 1)) % all.length];
    }

    // ---- words -----------------------------------------------------------------------------------

    private static String onOff(boolean on) {
        String w = Game.text(on ? 288 : 289);                                // the game's own "On" / "Off"
        return w.isEmpty() ? (on ? "ON" : "OFF") : w.toUpperCase();
    }

    private static String backWord() {
        String w = own(ownE, 5);
        return w.isEmpty() ? "BACK" : w;
    }

    private static String settingsWord() {
        String w = Game.text(4);                                             // the game's own "Settings"
        return w.isEmpty() ? "SETTINGS" : w.toUpperCase();
    }

    /** English, French, Italian, German, Spanish, Portuguese - the game's six languages. */
    private static final String[][] WORDS = {
        {"MUSIC", "MUSIQUE", "MUSICA", "MUSIK", "MUSICA", "MUSICA"},
        {"EFFECTS", "EFFETS", "EFFETTI", "EFFEKTE", "EFECTOS", "EFEITOS"},
        {"CONTROLS", "COMMANDES", "COMANDI", "STEUERUNG", "CONTROLES", "CONTROLOS"},
        {"DISPLAY", "AFFICHAGE", "SCHERMO", "ANZEIGE", "PANTALLA", "IMAGEM"},
        {"KEYBOARD", "CLAVIER", "TASTIERA", "TASTATUR", "TECLADO", "TECLADO"},
        {"NEW", "NOUVEAU", "NUOVA", "NEU", "NUEVO", "NOVO"},
        {"ORIGINAL", "ORIGINAL", "ORIGINALE", "ORIGINAL", "ORIGINAL", "ORIGINAL"},
        {"CHANGE KEYS", "CHOISIR LES TOUCHES", "CAMBIA TASTI", "TASTEN WAHLEN", "CAMBIAR TECLAS", "MUDAR TECLAS"},
        {"BUTTONS", "BOUTONS", "PULSANTI", "TASTEN", "BOTONES", "BOTOES"},
        {"AUTOMATIC", "AUTOMATIQUE", "AUTOMATICO", "AUTOMATISCH", "AUTOMATICO", "AUTOMATICO"},
        {"CONTROLLER", "MANETTE", "CONTROLLER", "CONTROLLER", "MANDO", "COMANDO"},
        {"NONE", "AUCUNE", "NESSUNO", "KEINER", "NINGUNO", "NENHUM"},
        {"RUMBLE", "VIBRATION", "VIBRAZIONE", "VIBRATION", "VIBRACION", "VIBRACAO"},
        {"JUMP", "SAUT", "SALTO", "SPRUNG", "SALTO", "SALTO"},
        {"PUNCH", "COUP", "PUGNO", "SCHLAG", "GOLPE", "SOCO"},
        {"PAUSE", "PAUSE", "PAUSA", "PAUSE", "PAUSA", "PAUSA"},
        {"WEB", "TOILE", "RAGNATELA", "NETZ", "TELARANA", "TEIA"},
        {"TAKEDOWN", "PRISE", "PRESA", "GRIFF", "REMATE", "GOLPE FINAL"},
        {"MOVES", "COUPS", "MOSSE", "ANGRIFFE", "GOLPES", "GOLPES"},
        {"UP", "HAUT", "SU", "HOCH", "ARRIBA", "CIMA"},
        {"DOWN", "BAS", "GIU", "RUNTER", "ABAJO", "BAIXO"},
        {"LEFT", "GAUCHE", "SINISTRA", "LINKS", "IZQUIERDA", "ESQUERDA"},
        {"RIGHT", "DROITE", "DESTRA", "RECHTS", "DERECHA", "DIREITA"},
        {"PRESS A KEY", "APPUYEZ", "PREMI UN TASTO", "TASTE DRUCKEN", "PULSA UNA TECLA", "PRIMA UMA TECLA"},
        {"PRESS A BUTTON", "APPUYEZ", "PREMI UN PULSANTE", "TASTE DRUCKEN", "PULSA UN BOTON", "PRIMA UM BOTAO"},
        {"USUAL KEYS", "TOUCHES HABITUELLES", "TASTI SOLITI", "STANDARDTASTEN", "TECLAS HABITUALES", "TECLAS HABITUAIS"},
        {"USUAL BUTTONS", "BOUTONS HABITUELS", "PULSANTI SOLITI", "STANDARDTASTEN", "BOTONES HABITUALES", "BOTOES HABITUAIS"},
        {"SCREEN", "ECRAN", "FORMATO", "BILD", "FORMATO", "FORMATO"},
        {"WIDE", "LARGE", "LARGO", "BREIT", "ANCHO", "LARGO"},
        {"WINDOW", "FENETRE", "FINESTRA", "FENSTER", "VENTANA", "JANELA"},
        {"FIT", "ADAPTEE", "ADATTA", "PASSEND", "AJUSTADA", "AJUSTADA"},
        {"FULL SCREEN", "PLEIN ECRAN", "SCHERMO INTERO", "VOLLBILD", "PANTALLA COMPLETA", "ECRA INTEIRO"},
        {"PICTURE", "IMAGE", "IMMAGINE", "SCHARFE", "IMAGEN", "NITIDEZ"},
        {"SHARP", "NETTE", "NITIDA", "SCHARF", "NITIDA", "NITIDA"},
        {"SOFT", "DOUCE", "MORBIDA", "WEICH", "SUAVE", "SUAVE"},
        {"MOTION", "MOUVEMENT", "MOVIMENTO", "BEWEGUNG", "MOVIMIENTO", "MOVIMENTO"},
        {"SMOOTH", "FLUIDE", "FLUIDO", "FLUSSIG", "FLUIDO", "FLUIDO"},
        {"ACTIONS", "ACTIONS", "AZIONI", "AKTIONEN", "ACCIONES", "ACOES"},
        {"NEW MOVES", "NOUVEAUX COUPS", "NUOVE MOSSE", "NEUE ANGRIFFE", "GOLPES NUEVOS", "GOLPES NOVOS"},
        {"BLOOD", "SANG", "SANGUE", "BLUT", "SANGRE", "SANGUE"},
        {"QUICK", "RAPIDES", "RAPIDE", "SCHNELL", "RAPIDAS", "RAPIDAS"},
        {"GRAPHICS", "GRAPHISMES", "GRAFICA", "GRAFIK", "GRAFICOS", "GRAFICOS"},
        {"ENHANCED", "AMELIORES", "MIGLIORATA", "VERBESSERT", "MEJORADOS", "MELHORADOS"},
        {"DETAIL", "DETAIL", "DETTAGLIO", "DETAIL", "DETALLE", "DETALHE"},
    };

    /** A word of the PC pages in the language the game is set to (the help lines stay in English). */
    private static String word(String english) {
        int lang = GameLoader.language();
        if (lang > 0) for (String[] w : WORDS) if (w[0].equals(english)) return w[lang];
        return english;
    }
}
