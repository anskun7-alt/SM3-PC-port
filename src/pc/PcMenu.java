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
        if (page.equals("moves of")) sheet(g);
        if (page.equals("moves")) tree(g);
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
                    r.add(guide());
                    r.add(new Row(own(ownG, 6), "", () -> { leave(); Game.run("d", 94, 6, 7); }, null));
                    r.add(new Row(own(ownG, 7), "", () -> { leave(); Game.run("d", 93, 6, 21); }, null));
                } else {
                    r.add(sound(own(ownE, 0)));
                    volume(r);
                    r.add(hints(own(ownE, 2)));
                    r.add(guide());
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

    private static final String[][] KEY_NAMES = {{"jump", "JUMP"}, {"action", "PUNCH"}, {"select", "WEB"}, {"takedown", "TAKEDOWN"}, {"dodge", "DODGE"}, {"special", "SPECIAL"}, {"suit", "OTHER SUIT"}, {"back", "PAUSE"},
                                                 {"up", "UP"}, {"down", "DOWN"}, {"left", "LEFT"}, {"right", "RIGHT"}};

    private static void keys(List<Row> r) {
        for (String[] k : KEY_NAMES) {
            boolean waiting = ("key " + k[0]).equals(waitingFor);
            r.add(new Row(word(k[1]) + ": " + (waiting ? word("PRESS A KEY") : Keys.chosen(k[0])),
                    word("Enter, then the key you want"), () -> waitingFor = "key " + k[0], null));
        }
        r.add(new Row(word("USUAL KEYS"), word("A punch, D web, E takedown, S jump, Q suit, Esc pause"), () -> { Keys.usual(); Input.changed(); }, null));
        r.add(new Row(backWord(), "", PcMenu::back, null));
    }

    private static final String[][] PAD_NAMES = {{"jump", "JUMP"}, {"punch", "PUNCH"}, {"web", "WEB"}, {"finisher", "TAKEDOWN"}, {"dodge", "DODGE"}, {"special", "SPECIAL"}, {"suit", "OTHER SUIT"}, {"pause", "PAUSE"}};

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

    /** Page name, then its moves: name, the buttons, what it does, when it works. [A] hands, [D] web, [J] jump, [E] takedown, [W] dodge, [S] special, [Q] suit; < > ^ v the directions; " > " between two of them: and then. */
    private static final String[][][] MOVES = {
        {{"HANDS"},
            {"PUNCH AND KICK", "[A] > [A] > [A] > [A]", "Four blows. The last one throws him off his feet. Nobody left in front: he leaps to the next one, and the row goes on there.", "It works without an enemy too."},
            {"ONE INTO THE NEXT", "[A], [J], [D] or [W]", "When a blow has landed or the web is away, press the next move: he does not wait for the end. [J] jumps out of the blow, in the air it is a swing.", ""},
            {"LEAP AT HIM", "[A]", "He leaps at an enemy who stands some steps away.", ""},
            {"AIR PUNCH AND KICK", "[J] > [A] > [A]", "Two blows in the air. They also hit a man who is still flying. [J] after it: he swings on.", "The same man three times, then he has to come down."},
            {"DIVE KICK", "[J] > v", "Straight down, feet first.", ""},
            {"SWING KICK", "[J] > [J] > [A]", "Out of a swing, with both feet. In the black suit it is the swing smash.", "While he swings on a web."},
            {"TURN TO THE OTHER SIDE", "< > <", "He leaps that way.", ""},
            {"KICK AWAY", "^ + [A]", "Kicks a dazed enemy away, or up into the air.", "The enemy is dazed. The buttons are shown above you."},
        },
        {{"WEBS"},
            {"SHOOT A WEB", "[D]", "A web at the nearest enemy, as far as you can see. Also in the air.", ""},
            {"TAKE HOLD OF HIM", "[D] > [D]", "He holds a webbed enemy on the web. All the throws below start here.", "The enemy is webbed."},
            {"OVER THE HEAD", "[D] > [D] > <", "The throw of the first lesson: over your head and onto the ground behind you. Whoever stands there falls too.", "You hold him. The direction away from him, alone."},
            {"WEB TO THE WALL", "> + [D]", "Two web balls carry him to the wall ahead and keep him there.", "You hold him, and a wall is near."},
            {"THROW AT THEM", "> + [D]", "He flies into the others and knocks them down.", "You hold him, and others stand in that direction."},
            {"YANK", "[D]", "He is pulled to you and stands dazed in front of you.", "You hold him. No direction."},
            {"SWING HIM ROUND", "v + [D]", "Round and round on the web: whoever is near falls.", "You hold him, and others are near."},
            {"WEB HIS FEET", "v + [D]", "For the big ones: his feet stick to the ground. Hit him until he tears loose.", "A big man or a gang leader. Every blow loosens the web a little."},
            {"WEB HIM UP", "[E]", "Web balls grow over him until he lies there for the police.", "Red suit. The enemy is dazed and at half strength or less."},
            {"WEB HIM TO WHAT IS NEAR", "[E]", "To the floor if he is on it; in the air to the ceiling or the wall beside him. He cannot get out of it.", "Close to him, and he is beaten or has next to nothing left. Also at the top of the Spider Sting and after the swing kick."},
            {"SWING", "[J] > [J]", "Swings on a web. [D] in the swing webs the next enemy.", ""},
            {"DEADLY STING", "[A] [A] > ^ + [A]", "The black suit, when the skill is bought: one hand webs straight up and tears him off the ground, the other hits far harder. It costs a little health.", "Black suit."},
            {"WALL TAKEDOWN", "[E]", "On a wall just under a roof: he webs the face of the man up there, pulls him over the edge and leaves him hanging. The black suit slams him against the wall.", "Only on a man who has not noticed you."},
            {"KICK HIM UP", "[E] > [A]", "Out of the web yank: he kicks the man up as he comes, webs him in the air and he lands webbed to the ground. With ^ he goes to the ceiling, with towards to the next wall.", "Red suit."},
            {"SIDE TWIST", "[J] > [W]", "He turns around his own length in the air and the attack goes past. A swing goes on.", "In the air or on a swing."},
            {"FRONT FLIP", "[J] > towards + [W]", "A tucked somersault forward, over whatever comes.", "In the air."},
            {"BACKFLIP", "[J] > away + [W]", "Over backwards, away from the blow.", "In the air."},
            {"LAYOUT", "[J] > ^ + [W]", "Stretched out, arms wide, once over backwards and a little higher.", "In the air."},
            {"DIVE ROLL", "[J] > v + [W]", "Head first down, and he rolls it off on the ground.", "In the air."},
            {"GROUND ROLL", "< or > + [W]", "A low roll over the shoulder. Nothing touches him in it. After a long fall he rolls by himself.", "On the ground."},
            {"UP AGAIN", "[J]", "He jumps to his feet. < or > + [W]: he rolls away instead.", "He lies on the ground."},
            {"CATCH YOURSELF", "[J]", "A new web, before you hit the ground.", "When your web is cut. Too late, and you fall hard."},
        },
        {{"COMBOS"},
            {"SPIDER STING", "[A] > [A] > ^ + [A]", "A rising uppercut from a deep crouch: the fist under his chin carries him up into the air.", ""},
            {"SPIDER BITE", "[A] > [A] > ^ + [A] > [A]", "At the top of the Spider Sting: the other fist, straight down.", "Only out of the Spider Sting."},
            {"SWING KICK OUT OF THE STING", "[A] > [A] > ^ + [A] > [J]", "At the top of the Spider Sting: a web, and he swings feet first into the man and takes him along. At the far end he kicks him off.", "The man must still be in the air."},
            {"FLIP KICK", "[A] > [A] > < + [A]", "He jumps off the enemy with a somersault backwards.", "Away from him."},
            {"MAXIMUM SPIDER", "[A] > [A] > [A] > [A] > [S]", "Two blows for each of them, along a web or over their heads to the next one, and a last dive on all who are left. In the black suit: the symbiote storm.", "The red suit webs up those who are nearly beaten. The black suit takes some health. After it he needs 15 seconds."},
            {"WEB STRIKE", "> + [E]", "Two webs, and he pulls himself at the enemy, feet first. Also at the Goblin in the air. Jump at the end: he swings away on a web.", "An enemy some steps away."},
            {"WEB IN THE FACE", "[A] > [A] > [D]", "The enemy cannot see for a moment.", ""},
            {"COMBO TO THE WALL", "[A] > [A] > [A] > [D]", "To the next wall. With nobody in front: he swings a webbed enemy near him around, or slings a thing near him at the others.", ""},
            {"COMBO OVER THE HEAD", "[A] > [A] > [A] > [A] > [D]", "Over your head into the ground.", ""},
        },
        {{"BOTH SUITS"},
            {"LEG SWEEP", "v + [A]", "One turn low over the ground: everyone beside you falls.", ""},
            {"SLIDE THROUGH", "v + [W]", "Between his legs to the other side.", "You are surrounded, or somebody runs at you."},
            {"TAKE HIS WEAPON", "^ + [D]", "His weapon flies off. After that he fights with his fists.", "An armed enemy near you."},
            {"GROUND SLAM", "[J] > v + [D]", "A web to the ground and down: the blow knocks everyone near over.", ""},
            {"THROW A THING", "[E]", "A bench, a crate, a bin, a manhole cover: webbed, over your head and at them.", "You stand beside it. < or > chooses the side."},
            {"LEAP AND SLING", "> > > > [D]", "In the leap he webs the nearest thing, pulls it to him and slings it at them. Also from a wall, with a flip.", "A thing is near."},
            {"SEND IT BACK", "[D]", "A rocket or a bomb on the web, round, and back to the sender.", "The spider-sense shows. Not too late!"},
            {"LEAP CLEAR", "[D]", "Over or under the rocket and down to the ground.", "On a wall or a ceiling, when the spider-sense shows."},
            {"DROP THROUGH", "v > v", "Down through an awning or a thin ledge to the floor below.", "You stand on one. Slow or quick, both count."},
            {"LET YOURSELF DOWN", "v + [D]", "Slowly down on the web, head first, until [E] reaches somebody.", "Under a high ceiling. Who sees you shoots the web."},
            {"CEILING TAKEDOWN", "[E]", "Pulls him up and leaves him hanging. In the black suit it is the ceiling smash.", "An enemy below who has not seen you. The strong ones pull YOU down."},
        },
        {{"RED SUIT"},
            {"WEB YANK", "[E]", "He pulls someone far away under himself, flips over him and webs him to the ground.", "An enemy some steps away, nobody close."},
            {"TWO AT ONCE", "^ + [S]", "A leap, one web for each, and their heads meet under him.", "One enemy on each side, some steps away."},
            {"SPIDER-SENSE", "[W]", "He bends back under the blow, then one push sends the man down the street.", "At the very moment an enemy beside you strikes."},
            {"OVER HIS BACK", "[A] > [A] > [A] > [E]", "He vaults over him, pulls his legs away from behind and webs him.", ""},
            {"WEBBED TO THE GROUND", "", "Whoever has less than half his strength stays there. The others tear loose after a while: hit them before that.", ""},
            {"WEB BLAST", "[S]", "Webs everyone around at once.", "The WEB bar is full."},
            {"HANG FROM A LAMP", "^ + [D]", "He hangs from the street lamp.", "You hold him near a lamp."},
            {"CHANGE THE SUIT", "hold [Q]", "The black one creeps up his leg and closes over him. The story does it by itself after the first Goblin.", "Only when the story is finished."},
        },
        {{"BLACK SUIT"},
            {"HITS GIVE HEALTH", "", "The black suit takes a little health all the time. Every hit gives some of it back.", ""},
            {"LEG SNARE", "v + [W]", "In the slide he webs the man's legs and pulls them away from under him.", "Black suit."},
            {"VENOM SPIKES", "[J] > [S]", "His fist hits the ground and spikes shoot up under everyone near.", "In the air, and the SPIKES bar is full."},
            {"SPIKE BURST", "[S]", "Webs them, pulls them in, and spikes shoot out of him.", "The SPIKES bar is full. Three men at most, and it takes some health."},
            {"SPIKES ALL AROUND", "[S]", "Nobody is pulled: the spikes come at once, out of him and out of the ground.", "The SPIKES bar is full and two or more stand close around you."},
            {"RAGE", "> + [S]", "A storm of blows that hit everyone around.", "The RAGE bar is full. It takes some health."},
            {"GROUND POUND", "v + [E]", "He beats him into the ground.", "The enemy is dazed and at half strength or less."},
            {"TEAR HIM DOWN", "[J] > [J] > [D]", "Out of the swing he tears an enemy off his feet.", "While he swings on a web."},
            {"CHANGE THE SUIT", "hold [Q]", "He tears the black one off and throws it away.", "Only when the story is finished."},
        },
        {{"BOSSES"},
            {"GOBLIN IN THE AIR", "[E]", "Web strike: up to him and both feet into him. Or web him on his glider with [D]: for a moment he is open, then he tears it off. His glider stays his.", "He is near you in the air."},
            {"HIS RAZOR BATS", "[A]", "Strike one away. For the second one there is no time: jump. One may come from behind, and one can cut the web you swing on.", "^ + [D] throws one back: that only throws him off his balance."},
            {"HIS BOMBS", "[D]", "Send them back, or get well away: the blast reaches further than the bomb, and they hurt you more than him.", ""},
            {"HIS GLIDER", "[J]", "He howls, the blades come out, and he charges. Get out of the line: then he hits the roof and is open.", "If he catches you: [A] four times, or he throws you down."},
            {"HIS CLAWS AND KICKS", "", "He comes down beside you and strikes three to five times in a row. Step back or jump before the first one.", "After the last one he is open."},
            {"HIS FIRE", "", "The flame turns slowly after you. Over it, behind him, or far away.", ""},
            {"DO NOT SUPLEX HIM", "", "He flies up with you and slams you into the ground.", ""},
            {"HIS BOMB IN THE CITY", "", "Beat him before the clock runs out: 2 minutes on easy, 80 seconds on normal, 50 on hard. When it goes off, the houses fall and the mission is lost.", "He sets it when he is hurt."},
            {"SANDMAN", "^ + [D]", "Break a pipe or a pump near him: only right under the falling water he gets wet, and then he can be hurt.", ""},
            {"OUT OF THE SAND", "< > < >", "On a controller: spin the right stick round and round, whole circles. On the keyboard: left and right, quickly. Then ^ + [D] pulls you out, or v + [D] washes the sand off.", ""},
            {"VENOM", "[S]", "Strike the rods together: he cannot stand the noise.", "Pick them up first with [E]."},
            {"THE END", "v + [D]", "Drive a rod into the ground at each of the four marks. Then strike them with [S].", ""},
            {"THE BULL", "[J]", "A big man lowers his head and runs. Nothing stops him: jump, or slide through with v + [W].", ""},
        },
    };

    /** The one way in: the guide to the moves, and the skills in it. */
    private static Row guide() {
        if (!Options.moves) return new Row(word("MOVES"), word("Every move and how to do it"), () -> open("moves", 0), null);
        return new Row(word("MOVES") + (GameLoader.language() > 0 ? "  " : " AND ") + word("SKILLS") + ": " + Skills.left(), word("Every move, how to do it, and the skills your points buy"), () -> open("moves", 0), null);
    }

    private static String points() { return Skills.left() + " OF " + Skills.earned() + " POINTS LEFT"; }

    private static final int[] pageOfRow = new int[MOVES.length];

    private static void moves(List<Row> r) {
        java.util.Arrays.fill(pageOfRow, -1);
        for (int i = 0; i < MOVES.length; i++) {
            if (i == 2 && !Input.ownWeb()) continue;                         // one button for all: no combos
            int page = i, open = 0;
            if (Options.moves) for (int m = 1; m < MOVES[i].length; m++) { int s = Skills.of(MOVES[i][m][0]); if (s >= 0 && !Skills.owned(s)) open++; }
            pageOfRow[r.size()] = i;
            r.add(new Row(MOVES[i][0][0], open > 0 && Window.width() < ROOM ? open + (open == 1 ? " MOVE" : " MOVES") + " TO BUY HERE - " + points() : "", () -> { movesOf = page; open("moves of", 0); }, null));
        }
        if (Options.moves) {
            Runnable shown = () -> { Options.skillsShown = !Options.skillsShown; Options.save(); };
            r.add(new Row("SKILLS ON SCREEN: " + onOff(Options.skillsShown), "The skills of the suit you wear, small, at the top of the picture", shown, d -> shown.run()));
            if (Skills.test()) {
                r.add(new Row("UNLOCK ALL (TEST)", "Only in the test build", Skills::all, null));
                r.add(new Row("LOCK ALL (TEST)", "Only in the test build", Skills::none, null));
            }
        }
        r.add(new Row(backWord(), "", PcMenu::back, null));
    }

    /** The moves of a page. One that is a skill says what it costs until it is bought: Enter buys it. */
    private static void movesOf(List<Row> r) {
        String[][] all = MOVES[movesOf];
        boolean room = Window.width() >= ROOM;
        for (int i = 1; i < all.length; i++) {
            int s = Options.moves ? Skills.of(all[i][0]) : -1, cost = s < 0 ? 0 : Skills.COST[s];
            boolean buy = s >= 0 && !Skills.owned(s);
            String price = cost + (cost == 1 ? " POINT" : " POINTS"), keys = buttons(all[i][1].isEmpty() ? all[i][2] : all[i][1]);
            String hint = buy ? (Skills.left() >= cost ? "ENTER BUYS IT - " : "NOT ENOUGH POINTS - ") + points() : "";
            r.add(new Row(all[i][0] + (buy ? ": " + price : ""), room ? "" : buy ? keys + " - " + hint : keys, () -> { if (buy && Skills.buy(s)) Game.run("g", 7); }, null));
        }
        r.add(new Row(backWord(), "", PcMenu::back, null));
    }

    private static void plate(Graphics g, int left, int y, int wide, int bottom) {
        for (int i = 0; i < bottom - y + 8; i++) { g.setColor(i < 22 ? 0x0C3C86 : 0x0A1428); g.fillRect(left - 6, y - 4 + i, wide + 12, 1); }
        g.setColor(0x5C8CD0);
        g.drawRect(left - 6, y - 4, wide + 11, bottom - y + 8);
    }

    /** Beside the list of pages: the skill tree. A plate for every skill, branch by branch: full colour = owned, framed = the points are there, dark = not yet; under it what it costs. The skills of the page picked have a white edge. */
    private static void tree(Graphics g) {
        if (Window.width() < ROOM || !Options.moves) return;
        int left = 14, wide = Math.min(232, Window.width() - 214), y = 20, bottom = Game.num("w", Window.H - 28) - 8;
        plate(g, left, y, wide, bottom);
        Game.lettering(16);
        int line = Game.lineHeight() + 2, earned = Skills.earned(), spent = Skills.spent(), per = Math.max(1, wide / 8);
        Game.write(g, word("SKILLS"), left, y + 2, 20);
        Game.write(g, Skills.left() + " / " + earned, left + wide, y + 2, 24);
        y += 32;
        for (int i = 0; i < earned; i++) {                                                  // the points: a box for each, the spent ones dark
            g.setColor(i < spent ? 0x34466A : 0xF4C83C);
            g.fillRect(left + i % per * 8, y + i / per * 8, 6, 6);
        }
        y += (earned - 1) / per * 8 + 12;
        Game.write(g, points(), left, y, 20);
        y += line + 10;
        int page = sel >= 0 && sel < pageOfRow.length ? pageOfRow[sel] : -1, dot = wide >= 226 ? 2 : 1, gap = dot == 2 ? 6 : 4;
        for (int b = 0; b < 3; b++) {
            int have = 0, all = 0;
            for (int i = 0; i < Skills.COUNT; i++) if (Skills.BRANCH[i] == b) { all++; if (Skills.owned(i)) have++; }
            g.setColor(Skills.COLOUR[b]);
            g.fillRect(left, y + line - 1, wide, 1);
            Game.write(g, Skills.BRANCHES[b], left, y - 2, 20);
            Game.write(g, have + " / " + all, left + wide, y - 2, 24);
            y += line + 6;
            int x = left, before = -1, size = 0;
            for (int i = 0; i < Skills.COUNT; i++) {
                if (Skills.BRANCH[i] != b) continue;
                if (before >= 0) { g.setColor(Skills.owned(i) && Skills.owned(before) ? Skills.COLOUR[b] : 0x33405A); g.fillRect(x - gap, y + size / 2 - 1, gap, 2); }
                boolean marked = false;
                if (page >= 0) for (int m = 1; m < MOVES[page].length; m++) if (Skills.of(MOVES[page][m][0]) == i) marked = true;
                size = Skills.badge(g, i, x, y, dot, Skills.state(i), marked);
                int cost = Skills.COST[i], from = x + (size - cost * 5 + 2) / 2;
                for (int c = 0; c < cost; c++) { g.setColor(Skills.owned(i) ? Skills.COLOUR[b] : Skills.state(i) == 1 ? 0xF4C83C : 0x4A566C); g.fillRect(from + c * 5, y + size + 3, 3, 3); }
                x += size + gap;
                before = i;
            }
            y += size + 18;
        }
        String[] says = {"OWNED", "CAN BUY", "NOT YET"};                                    // what the three looks mean
        int x = left;
        for (int s = 0; s < 3 && y + 14 < bottom; s++) {
            Skills.badge(g, Skills.STING, x, y, 1, s, false);
            Game.write(g, says[s], x + 16, y + 6 - Game.lineHeight() / 2, 20);
            x += 22 + Game.textWidth(says[s]);
        }
        y += 22;
        if (page >= 0 && y + 3 * line < bottom) {
            int open = 0;
            for (int m = 1; m < MOVES[page].length; m++) { int s = Skills.of(MOVES[page][m][0]); if (s >= 0 && !Skills.owned(s)) open++; }
            written(g, MOVES[page][0][0] + ": " + (open == 0 ? "nothing to buy here." : open + (open == 1 ? " move" : " moves") + " to buy here (white edge).") + " Open the page: every move, how to do it, and Enter buys it.", left, y, wide, line, false);
        }
    }

    private static final int ROOM = 400;                                                    // so wide the picture must be to have the page beside the list

    /** Beside the list: the move picked, its buttons as they are on the keyboard or the controller in use, what it does and when. */
    private static void sheet(Graphics g) {
        String[][] all = MOVES[movesOf];
        if (Window.width() < ROOM || sel + 1 >= all.length) return;
        String[] m = all[sel + 1];
        int left = 14, wide = Math.min(232, Window.width() - 214), y = 20, bottom = Game.num("w", Window.H - 28) - 8;
        plate(g, left, y, wide, bottom);
        Game.lettering(16);
        int line = Game.lineHeight() + 2;
        Game.write(g, m[0], left, y + 2, 20);
        String kind = Input.hintKind(), device = kind.equals("xbox") ? "XBOX" : kind.equals("playstation") ? "PLAYSTATION" : kind.equals("keyboard") ? "KEYBOARD" : "";
        Game.write(g, device, left + wide, y + 2, 24);
        y += 34;
        int skill = Options.moves ? Skills.of(m[0]) : -1;
        if (skill >= 0) {                                                                    // it is a skill: its picture, its branch, and how it stands
            int state = Skills.state(skill), cost = Skills.COST[skill], size = Skills.badge(g, skill, left, y, 2, state, false);
            String price = cost + (cost == 1 ? " POINT" : " POINTS");
            Game.write(g, Skills.BRANCHES[Skills.BRANCH[skill]] + " SKILL" + (Skills.NAME[skill].equals(m[0]) || m[0].equals("SPIDER-SENSE") || m[0].equals("SPIKES ALL AROUND") ? "" : ": " + Skills.NAME[skill]), left + size + 8, y + 1, 20);
            Game.write(g, state == 0 ? "OWNED" : state == 1 ? price + " - ENTER BUYS IT" : price + " - NOT ENOUGH YET", left + size + 8, y + 1 + line, 20);
            if (state != 0) Game.write(g, points(), left + size + 8, y + 1 + 2 * line, 20);
            for (int c = 0; c < cost; c++) { g.setColor(state == 0 ? Skills.COLOUR[Skills.BRANCH[skill]] : state == 1 ? 0xF4C83C : 0x4A566C); g.fillRect(left + wide - cost * 6 + c * 6, y + 3, 4, 4); }
            y += Math.max(size, 3 * line) + 12;
        }
        if (!m[1].isEmpty()) y = written(g, m[1], left, y, wide, line + 6, true) + 12;
        y = written(g, m[2], left, y, wide, line, false) + 10;
        if (!m[3].isEmpty()) { g.setColor(0x5C8CD0); g.fillRect(left, y - 8, wide, 1); written(g, m[3], left, y, wide, line, false); }
    }

    /** Words and buttons, one after the other, in as many lines as they need. Returns where the next line would be. */
    private static int written(Graphics g, String text, int left, int y, int wide, int line, boolean keys) {
        int x = left, gap = Game.textWidth("a") / 2 + 2, half = Game.lineHeight() / 2;
        String[] words = text.split(" ");
        for (int i = 0; i < words.length; i++) {
            String w = words[i], tail = "";
            boolean then = keys && w.equals(">") && i > 0 && i + 1 < words.length && words[i - 1].startsWith("[") | words[i - 1].equals(">") && i > 1 && !words[i - 2].equals(">") | "v^<".contains(words[i - 1]) && words[i + 1].startsWith("[");
            if (w.length() > 3 && w.startsWith("[")) { tail = w.substring(3); w = w.substring(0, 3); }
            if (w.length() == 2 && "<>^v".indexOf(w.charAt(0)) >= 0) { tail = w.substring(1); w = w.substring(0, 1); }
            int button = then ? -1 : w.equals("[A]") ? Prompts.ACTION : w.equals("[D]") ? Moves.webButton() : w.equals("[E]") ? Prompts.FINISH : w.equals("[W]") ? Prompts.DODGE : w.equals("[S]") ? Prompts.SPECIAL
                    : w.equals("^") ? Prompts.UP : w.equals("v") ? Prompts.DOWN : w.equals("<") ? Prompts.LEFT : w.equals(">") ? Prompts.RIGHT : -1;
            String key = w.equals("[J]") ? Input.label("jump") : w.equals("[Q]") ? Input.label("suit") : null;
            int size = then ? 7 : button >= 0 ? Prompts.picture(null, button, 0, 0) : key != null ? Game.textWidth(key) + 8 : Game.textWidth(w);
            int full = size + (tail.isEmpty() ? 0 : Game.textWidth(tail) + 1);
            if (x > left && x + full > left + wide) { x = left; y += line; }
            if (then) { g.setColor(0x9CC0F4); for (int n = 0; n < 4; n++) g.fillRect(x + n, y + half - 3 + n, 2, 7 - 2 * n); }
            else if (button >= 0) Prompts.picture(g, button, x, y + half);
            else if (key != null) {
                g.setColor(0xE8EEF8);
                g.drawRect(x, y - 2, size - 1, 2 * half + 3);
                Game.write(g, key, x + 4, y, 20);
            } else Game.write(g, w, x, y, 20);
            if (!tail.isEmpty()) Game.write(g, tail, x + size + 1, y, 20);
            x += full + gap;
        }
        return y + line;
    }

    /** The player's own buttons in a line of the guide; the arrows are the game's small pictures. */
    private static String buttons(String how) {
        String web = Input.label(Input.ownWeb() ? "web" : "action");
        return how.replace(" > [", ", [").replace("[Q]", Input.label("suit")).replace("[A]", Input.label("action")).replace("[D]", web).replace("[J]", Input.label("jump"))
                .replace("[T]", Input.padShown() && Input.ownWeb() ? Input.label("takedown") : web).replace("[E]", Input.label("takedown")).replace("[W]", Input.label("dodge")).replace("[S]", Input.label("special"))
                .replace("v + ", "\u00B3 + ").replace("^ + ", "\u00B2 + ").replaceAll(": v$", ": \u00B3");
    }

    private static void display(List<Row> r) {
        // three ways to play, in one line: the game as it was, the same with the new pictures, or with everything that is new
        int which = Options.moves ? (Options.enhanced ? 2 : 3) : Options.enhanced ? 1 : 0;
        IntConsumer game = d -> {
            int next = Math.floorMod((which > 2 ? 2 : which) + (d < 0 ? -1 : 1), 3);
            Options.moves = next == 2;
            Options.enhanced = next >= 1;
            Options.quick = next == 2;
            if (Options.moves) Options.teachAgain();
            Options.save();
            if (Options.enhanced) Textures.rescan();
        };
        r.add(new Row(word("GAME") + ": " + word(which == 0 ? "ORIGINAL" : which == 1 ? "ENHANCED" : which == 2 ? "EVERYTHING NEW" : "YOUR OWN"),
                word(which == 0 ? "The game as it was on the phone" : which == 1 ? "The original game with the new pictures" : which == 2 ? "New pictures, new moves, combos and skills" : "Set by the lines below"),
                () -> game.accept(1), game));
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
        java.util.function.IntConsumer hard = d -> {
            int at = java.util.Arrays.asList(Options.DIFFICULTIES).indexOf(Options.difficulty);
            Options.difficulty = Options.DIFFICULTIES[Math.floorMod(at + (d < 0 ? -1 : 1), Options.DIFFICULTIES.length)];
            Options.save();
        };
        String hurts = Options.difficulty.equals("easy") ? "Weak hits, he recovers, one at a time" : Options.difficulty.equals("hard") ? "Hard hits, strong enemies, three at once" : "Tough in places, two attack at once";
        r.add(new Row(word("DIFFICULTY") + ": " + word(Options.difficulty.toUpperCase()), word(hurts), () -> hard.accept(1), d -> hard.accept(d)));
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
