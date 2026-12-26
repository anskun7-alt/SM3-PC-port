package pc;

import java.lang.reflect.Field;

/**
 * Three buttons where the phone had one. On the phone the action button was the punch and the web: which
 * of the two came depended on how far away the next enemy was. Here
 *   A  is the hands: it punches, kicks and picks things up, and never shoots a web;
 *   D  is the web: it shoots whenever it is pressed, however near or far the enemy is.
 *   E  (the top button of a controller) is for takedowns, and the special moves of the black suit.
 * The presses come here first (see Input) and are handed on once in every picture: to a move of
 * pc.Moves, to a combo, or to the game. A press made a moment too early waits until it can be used.
 *
 * The combos are hits with A and then D:
 *   A A D      two hits and a web right in his face;
 *   A A A D    three hits, then he is webbed to the next wall (black suit: smashed into it);
 *   A A A A D  four hits, then over the head and onto the ground.
 * More of them in pc.Combos. The blows follow one another also with nobody there.
 *
 * The web ball: on the phone it flew a fixed, short way. Now it flies until it meets something or
 * leaves the screen, and it is aimed: at the next enemy in front of him, or, with nobody there and no
 * direction held, at the one behind him.
 *
 * The original keyboard keys keep the phone's single button.
 */
final class Buttons {
    private Buttons() { }

    private static final int ACTION_BIT = 2097408, WEB_CLOCK = 7, LEFT = 3;
    private static final int WIND_UP = 23, OUT = 24, HIT = 38;
    private static final int NEAR = 62;                                        // nearer than this the ball has no room to fly

    /** The web button was pressed and no move has used it yet. */
    static boolean web;
    /** The takedown button was pressed and no move has used it yet. */
    static boolean finisher;
    /** The dodge button, and the special button (the moves that use a bar), pressed and not used yet. */
    static boolean dodge, special;
    private static int dodgeFor, specialFor;
    private static boolean punch;
    private static int webFor, punchFor, finishFor, webAgo = 999, finishAgo = 999;
    private static int close = -1, target = -1, ballX;
    private static boolean flew;

    /** The punch button was pressed and nothing has used it yet. */
    static boolean hands() { return punch; }
    static void handsUsed() { punch = false; }
    /** After the leap at someone: the press counts once more, for the blow itself. */
    static void again() { punch = true; punchFor = 0; }

    /** The press has been used. */
    static void used() { web = finisher = dodge = special = kept = false; webAgo = finishAgo = 999; }

    private static boolean kept, wasKept;
    /** A combo needs this press of the web button when the blow is over: until then no other move gets it, and it is not forgotten so soon. */
    static void keep() { if (web) { web = false; kept = true; } }

    /** Both of them, pressed together or one right after the other. */
    static boolean both() { return webAgo < 240 && finishAgo < 240; }

    /** Either of the two: a takedown works with both. */
    static boolean takedown() { return web || finisher; }

    /** Between two moves: a press that was meant for the one before is forgotten. */
    static void hush() { web = finisher = special = kept = false; webAgo = finishAgo = 999; }

    static void clear() { web = punch = finisher = dodge = special = kept = false; close = target = -1; }

    /** At the start of a picture: what was pressed since the last one? */
    static void begin(int ms) {
        webAgo = Math.min(999, webAgo + ms);
        finishAgo = Math.min(999, finishAgo + ms);
        wasKept = kept;
        if (kept) { web = true; kept = false; }
        if (Input.webPressed()) { web = true; webFor = webAgo = 0; } else if (web && (webFor += ms) > (wasKept ? 1100 : hits() > 0 ? 700 : 260)) web = false;
        if (Input.finishPressed()) { finisher = true; finishFor = finishAgo = 0; } else if (finisher && (finishFor += ms) > 300) finisher = false;
        if (Input.dodgePressed()) { dodge = true; dodgeFor = 0; } else if (dodge && (dodgeFor += ms) > 260) dodge = false;
        if (Input.specialPressed()) { special = true; specialFor = 0; } else if (special && (specialFor += ms) > 300) special = false;
        if (Input.punchPressed()) { punch = true; punchFor = 0; } else if (punch && (punchFor += ms) > (hits() > 0 ? 600 : 300)) punch = false;
    }

    /** At the end of a picture: what no move has used. free = no move of ours is going on. */
    static void finish(Object canvas, Field clocks, Field keysPressed, boolean free) throws ReflectiveOperationException {
        ball((short[]) clocks.get(canvas));
        if (!free) return;                                                     // a press near the end of a move waits for that end (see begin), and starts the next one
        boolean asked = Game.num("ak", 0) != 1 || light();                     // the first level listens only to the buttons it shows
        if (web && asked) web(canvas, keysPressed);
        if (punch) punch(canvas, keysPressed, asked);
    }

    private static boolean light() {
        boolean[] h = Game.flags("h");
        return h != null && h.length > 5 && h[5];
    }

    private static void toGame(Object canvas, Field keysPressed) throws ReflectiveOperationException {
        synchronized (canvas) { keysPressed.setInt(canvas, keysPressed.getInt(canvas) | ACTION_BIT); }
    }

    private static boolean air(int now) { return now == 8 || now == 10 || now == 11 || now == 16 || now == 19 || now == 20; }

    private static boolean ground(int now) {
        return Game.flag("R", false) ? now == 2 && !Game.flag("S", false) : now <= 5 || now == 12;
    }

    // ---- A: the hands -------------------------------------------------------------------------------

    private static void punch(Object canvas, Field keysPressed, boolean asked) throws ReflectiveOperationException {
        int now = Game.num("aX", 0);
        boolean over = Flow.landed();                                          // the blow has landed: the next one does not wait until the arm is back
        if (hits() > 0 && now != 12 && !over) return;                          // in the middle of a blow: it waits for the end of it
        if (air(now) || now == 6 && Options.moves || now == 70 || now == WIND_UP || now == OUT) return;
        if (now <= 5 && Flow.slips()) return;
        if ((now == 12 || over) && Game.num("ak", 0) != 1) {                             // the row goes on, also with nobody there (the game itself often misses the press when it comes early)
            punch = false;
            int next = new int[] {HIT, 36, 26, 30, HIT}[hits()];
            if (Air.goesOn(next)) return;                                      // nobody within reach any more, but someone a few steps away: he takes the row to him
            Game.run("l", next);
            Game.setNum("bk", next + 1);
            return;
        }
        if (Game.flag("R", false) && !ground(now)) { punch = false; return; }
        punch = false;
        if (!asked) return;
        if (!ground(now) || now == 12) { toGame(canvas, keysPressed); return; }
        boolean somebody = Game.num("br", -1) >= 0 && Moves.standing(Game.num("br", -1));
        boolean thing = Game.num("bs", -1) >= 0 || Game.num("bt", -1) >= 0 || Game.flag("E", false) && Game.flag("F", false) && !Game.ask("k", true);
        if (somebody || thing) { Game.run("V"); return; }
        if (Game.flag("R", false)) return;                                      // he clings to a wall: no blow into the air, he would only fall off
        Game.setFlag("R", false);                                              // nobody there: he hits the air, where the phone shot a web
        Game.run("l", HIT);
        Game.setNum("bk", HIT + 1);
    }

    /** Which blow of the row of four he is at or has just done; 0 = none. */
    static int hits() {
        int now = Game.num("aX", 0);
        if (now == 12) now = Game.num("bx", 0);
        switch (now) {
            case 38: case 39: return 1;
            case 36: case 37: return 2;
            case 26: case 27: return 3;
            case 30: case 31: return 4;
            default: return 0;
        }
    }

    /** Has the blow landed, so the next move may follow? */
    static boolean landed() {
        int now = Game.num("aX", 0);
        return now == 12 || now == 39 || now == 37 || now == 27 || now == 31;
    }

    // ---- D: the web ---------------------------------------------------------------------------------

    private static void web(Object canvas, Field keysPressed) throws ReflectiveOperationException {
        int now = Game.num("aX", 0);
        if (now == WIND_UP || now == OUT) {                                    // the second tap: he keeps hold of the web (or a blow of the game's own)
            toGame(canvas, keysPressed);
            web = false;
            return;
        }
        if (Game.flag("Z", false) || Game.flag("al", false)) return;           // one web at a time
        boolean jumping = air(now);
        if (jumping && Game.flag("Y", false)) return;
        if (!jumping && !ground(now) && !(hits() > 0 && landed())) return;
        web = false;
        boolean right = Game.flag("U", false);
        close = -1;
        int way = Moves.way(), there = Moves.ahead(right ? 1 : -1, jumping);
        if (there < 0 && way == 0 && Moves.ahead(right ? -1 : 1, jumping) >= 0) {
            right = !right;
            there = Moves.ahead(right ? 1 : -1, jumping);
            Game.setFlag("U", right);
        }
        if (jumping && Options.moves && Art.ready() && !glides(Game.num("bb", 0), right)) {
            if (!Air.web(right)) web = true;                                   // nearly down: he throws it from the ground
            return;
        }
        if (there >= 0 && Moves.far(there) < NEAR) close = there;
        shoot(jumping, right);
    }

    private static void shoot(boolean jumping, boolean right) {
        Game.setFlag("R", false);
        Game.setFlag("X", false);
        Game.setNum("bu", -1);
        Game.setNum("bv", -1);
        Game.setNum("bo", right ? 0 : 2);
        if (jumping) {
            Game.setNum("bk", 19);
            Game.run("l", 70);
            Game.run("T");
            Game.setFlag("Y", true);
        } else {
            Game.setNum("bk", OUT);
            Game.run("l", WIND_UP);
        }
    }

    /** The web of the combo: right at this one, who stands in front of him. */
    static void inHisFace(int enemy) {
        close = enemy;
        web = false;
        shoot(false, Game.flag("U", false));
    }

    /** A ball on its way: it does not stop before the edge of the screen, and it goes to the one it was meant for. */
    private static int lastX;

    private static void ball(short[] clock) throws ReflectiveOperationException {
        boolean flies = Game.flag("Z", false);
        int now = Game.num("aX", 0), x = Game.num("bz", 0);
        if (flies && flew && x != lastX && Math.abs(x - lastX) < 40) {             // the web is nearly twice as fast as it was on the phone
            int way = x > lastX ? 1 : -1, more = Math.abs(x - lastX) * 4 / 5;
            while (more > 0 && Moves.solid(x + way * (more + 8), Game.num("bA", 0))) more -= 4;
            if (target >= 0) more = Math.min(more, Math.max(0, way * (Moves.placeX(target) - x) - 10));
            if (more > 0) { x += way * more; Game.setNum("bz", x); }
        }
        lastX = x;
        if (close >= 0 && now != WIND_UP) {                                    // too near for a ball: he has the web on him at once
            int i = close;
            close = -1;
            if ((now == OUT || now == 70) && Moves.canWeb(i) && Moves.far(i) < NEAR + 20) {
                Game.setFlag("Z", false);
                Game.run("e", i, 17);
                if (Game.flag("X", false)) Moves.holdWith(i);
                if (now == OUT && !Game.flag("X", false)) Game.run("g", 9);
                flew = false;
                return;
            }
        }
        if (flies && !flew) {
            clock[WEB_CLOCK * 8 + LEFT] = 120;
            target = Moves.ahead(Game.flag("ac", false) ? 1 : -1, true);
            if (glides(x)) target = 0;
            ballX = x;
        } else if (flies && target >= 0) {
            int rest = Moves.placeX(target) - x, step = Math.abs(x - ballX), y = Game.num("bA", 0), off = Moves.placeY(target) - 25 - y;
            ballX = x;
            if (!Moves.canWeb(target) && !(target == 0 && Moves.boss() && Moves.mood(0) == 2) || (rest > 0) != Game.flag("ac", false)) target = -1;
            else if (step > 0) Game.setNum("bA", y + Math.round(off * Math.min(1f, step / (float) Math.max(1, Math.abs(rest)))));
        }
        if (!flies) target = -1;
        flew = flies;
    }

    /** The Goblin in the air, on the side he shoots to and not too high: the ball goes up to him. */
    private static boolean glides(int x) throws ReflectiveOperationException { return glides(x, Game.flag("ac", false)); }
    private static boolean glides(int x, boolean right) throws ReflectiveOperationException {
        if (!Moves.boss() || Game.num("ak", 0) != 3 && Game.num("ak", 0) != 10 || Moves.mood(0) != 2) return false;
        int rest = Moves.placeX(0) - x, up = Moves.placeY(0) - 25 - Game.num("bA", 0);
        return Math.abs(rest) > 8 && (rest > 0) == right && Math.abs(rest) < 260 && Math.abs(up) < Math.abs(rest) * 1.3 + 30;
    }
}
