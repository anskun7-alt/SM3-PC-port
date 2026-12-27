package pc;

import java.lang.reflect.Field;
import javax.microedition.lcdui.Graphics;

/**
 * New moves the phone game never had. They are built from the game's own poses, sounds and hits,
 * and watched once in every picture (see GameLoader.sleep), like the repairs in Fixes.
 * Settings > Display > New moves switches them all off.
 *
 * The ground slam: in the air, hold Down and press the action button. He shoots a web from each
 * hand at the ground, pulls on both and comes down feet first, straight as an arrow. Whoever he
 * lands on is knocked over; the dust hurts nobody.
 *
 * The wall web: an enemy caught in web stands further away. Towards him + the action button
 * sends him flying and webs him to the next wall (he counts as beaten); away from him + the
 * action button pulls him over, dazed, ready for one of the game's own special blows - or, with
 * another enemy behind Spider-Man, over his head and into that one. A dazed enemy right in front
 * of him with others further on is thrown into them the same way: towards them + the action button. With a
 * street lamp near him, Up + the action button hangs him from it in a cocoon.
 *
 * All of them are on the web button (D); the hands (A) only hit. See Buttons for the two and for the combos, and
 * Sense for what flies at him and is sent back.
 *
 * The ceiling takedown: under a ceiling with an enemy below, press the web button. A web catches
 * the enemy, pulls him up and leaves him hanging, wrapped in web. He counts as beaten.
 *
 * The ground pound: the same key with a dazed enemy in front of him. He slides under the enemy and
 * takes his legs away, flips backwards over him and comes down on him with the ground slam.
 *
 * The two suits differ. The red one does not kill: it webs enemies to walls, hangs them in cocoons from
 * ceilings and lamps, and wraps a dazed one up where he stands. The black one is brutal: the ground
 * pound, an enemy smashed into the wall, or pulled up against the ceiling and dropped - with blood (see
 * Blood). The ground slam, the throws and the pull belong to both.
 */
public final class Moves {
    private Moves() { }

    private static final int TILE = 22, SOLID = 2;
    private static final int DOWN_BIT = 16777280, ACTION_BIT = 2097408;
    // what the player can be doing (the game's own numbers)
    private static final int LANDING = 6, DIVE = 20, STOMP = 21, SHOOTS_IN_AIR = 70;

    private static final int HANG = 210, LEAST_HEIGHT = 40, REACH = 36, DUST = 62;       // thousandths of a second, game pixels
    private static final int SHAKE = 280, WAVE = 320, STILL = 230;

    /** Down alone dives at once and lands before anyone could press a second button. While Down stays held he waits this long. */
    private static final int WAIT_FOR_ACTION = 180;

    private static final int NONE = 0, HANGING = 1, FALLING = 2, SLIDING = 3, FLIPPING = 4;
    private static boolean waiting;
    private static int lastDoing, lastX, lastY, waited = WAIT_FOR_ACTION;
    private static int phase, time;
    private static int holdX, holdY, floor;
    private static int pressedAgo = 1000;                                      // since the action button was pressed
    private static volatile int sinceHit = 10_000, hitX, hitY;                 // for the shake and the wave on the floor

    private static Object canvas;
    private static boolean missing;
    private static Field clocks, animations, took, keysPressed, keysHeld;
    private static Field tiles, mapWidth, enemies, enemyX, enemyY, enemyDoing, enemyMood, enemyFacing, enemyHealth, enemyFull, enemyKind, enemyClock, enemyWebbed, enemyWait, looks, decoration, decorationX, decorationY;

    /** Is a move of ours going on? (The repairs then leave the buttons alone.) */
    static boolean busy() { return phase != NONE || Sense.busy() || Venom.busy() || Fury.busy() || Dance.busy() || Air.busy() || Suplex.busy() || Hurl.busy() || Blast.busy() || Body.busy() || Whirl.busy() || Foes.busy() || Disarm.busy() || Bosses.busy() || hauling > 0 || spraying > 0 || tied >= 0 || wrapping >= 0 || grabbed >= 0 || gripped >= 0 || Perch.busy() || Flips.busy() || Roots.busy() || Combos.busy() || Gentle.busy(); }

    /** Is he wearing the black suit? */
    static boolean black() { return Game.flag("ap", false); }

    /** Called by the game's loop once in every picture, before the repairs. */
    static void step() {
        Hurl.fresh();
        if (missing || !Game.playing() || Game.canvas() == null) { phase = NONE; tied = -1; return; }
        try {
            if (canvas != Game.canvas()) { phase = NONE; find(); }
            if (missing) return;
            Object list = enemyX.get(null);
            if (list != started && list != Troopers.people() || list == null) { started = list; forget(); afresh(); }       // another level, or this one again: nothing of the last one stays, not even during the talk
            if (Game.num("U", 0) != 0) return;                                            // a talk box: everything waits
            if (tiles.get(null) == null || enemyX.get(null) == null || enemyY.get(null) == null || enemyHealth.get(null) == null) { forget(); return; }   // between two levels
            int ms = took.getInt(canvas);
            Art.step(Options.moves);
            Glide.time(ms);
            Buttons.begin(ms);
            Blood.step(ms, round(), (short[]) enemyX.get(null), (short[]) enemyY.get(null), (short[]) enemyHealth.get(null),
                    enemies.getInt(null), Game.flag("E", false) ? 1 : 0, !busy() && smashing < 0);
            if (sinceHit < 10_000) sinceHit += ms;
            boolean scene = Game.flag("aP", false);
            Suit.step(ms);
            if (Suit.busy()) return;
            if (!Options.moves || scene) {                                                // a story scene, or the game's own moves only
                forget();
                if (scene) Buttons.clear(); else Buttons.finish(canvas, clocks, keysPressed, true);
                return;
            }
            Flow.step(ms);
            boolean before = carries();
            if (rest > 0) { rest -= ms; if (!Sense.danger()) Buttons.hush(); }
            play(ms);
            if (before && !carries()) { rest = REST; Buttons.hush(); }
            Bodies.step(ms, carries());
            Buttons.finish(canvas, clocks, keysPressed, !busy() && target < 0 && smashing < 0);
        } catch (RuntimeException e) {                                                    // one stumble ends the move, not all of them for good
            forget();
            missing = ++faults >= 5;
            Home.log(missing ? "new moves: stumbled too often - they are off" : "new moves: a move was given up", e);
        } catch (ReflectiveOperationException e) {
            missing = true;
            phase = NONE;
            Home.log("new moves: the game is not what was expected - they are off", e);
        }
    }

    private static int faults;

    /** One great move after the other: a web, takedown or special pressed while one was going on does not start the next. A blow, a jump or a dodge does (see Flow). */
    private static final int REST = 50;
    private static int rest;

    /** Is one of the great moves going on, in which he may have someone on his web? (Not the quick blows in the air.) */
    private static boolean carries() { return smashing >= 0 || pounded >= 0 || target >= 0 || busy() && !Air.busy(); }

    private static Object started;

    /** Everything that outlives a move but not the level: what lies, hangs, flies and sticks there, and who is counted. */
    private static void afresh() {
        hung.clear();
        hungIn = null;
        hauled = sprayed = null;
        target = pounded = -1;
        showPound = showCombo = false;
        energyFor = rest = 0;
        sinceHit = 10_000;
        Bosses.afresh();
        Chiefs.nobody();
        Blood.afresh();
        Disarm.afresh();
        Hurl.afresh();
        Roots.afresh();
        Gentle.afresh();
        Bodies.afresh();
        Air.afresh();
        Suit.afresh();
        Buttons.clear();
    }

    private static void forget() {
        phase = NONE;
        tied = wrapping = smashing = grabbed = gripped = -1;
        throwing = false;
        Perch.clear();
        Flips.clear();
        WallTake.clear();
        Roots.clear();
        Combos.clear(); Gentle.clear();
        Sense.clear();
        Venom.clear();
        Fury.clear();
        Dance.clear();
        Air.clear();
        Suplex.clear();
        Alarm.clear();
        Hurl.clear();
        Blast.clear();
        Body.clear();
        Whirl.clear();
        Foes.clear();
        Disarm.clear();
        Bosses.clear();
        hauling = spraying = 0;
        Rockets.clear();
    }

    /** Can the two buttons be kept apart? (Not when the game is another one than expected.) */
    static boolean working() { return !missing; }

    private static void play(int ms) throws ReflectiveOperationException {
        {
            Art.blank(false);
            showCombo = false;
            holdDown = false;
            Troopers.step();
            Rockets.step(ms);
            Bombs.step(ms);
            Chiefs.step(ms, !busy());
            Alarm.step(ms);
            Roots.hold(ms);
            Gentle.hold(ms);
            Fair.step(ms);
            Difficulty.step(ms);
            if (WallTake.busy() || !busy()) WallTake.step(ms);
            Roles.step();
            Skills.step();
            Foes.step(ms);
            Bosses.step(ms, !busy());
            if (Bosses.busy()) { Combos.clear(); Flips.clear(); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            Air.fall(ms, busy());
            Air.old(ms);
            Dance.step(ms);
            if (Dance.busy()) { throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            Sense.step(ms);
            if (Sense.busy()) { Combos.clear(); Flips.clear(); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (Body.busy()) { Body.step(ms); if (Hurl.drawing()) Hurl.step(ms, false); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            energy();
            if (Roots.busy()) { Roots.step(ms, false); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (Gentle.busy()) { Gentle.step(ms, false); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (Combos.busy()) { Combos.step(ms, false); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (Flips.busy()) { Flips.step(ms, false); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (Suplex.busy() || Air.busy()) { if (Air.busy()) Air.step(ms, false); else Suplex.step(ms, false); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (Venom.busy() || Fury.busy()) { if (Venom.busy()) Venom.step(ms, false); else Fury.step(ms, false); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (Blast.busy()) { Blast.step(ms, false); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (Hurl.drawing()) { Hurl.step(ms, false); if (Hurl.busy()) { throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; } }
            if (Foes.busy()) { Foes.slides(ms, false); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (Disarm.busy()) { Disarm.step(ms, false); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (Whirl.busy()) { Whirl.step(ms); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (spraying > 0) { spray(ms); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (Perch.busy()) { Perch.step(ms, false); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (grabbed >= 0) { pulledDown(ms); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (gripped >= 0) { grips(ms); throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            ceiling(ms);
            if (hauling > 0 || grabbed >= 0) { throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (smashing >= 0) smash(ms);
            if (target < 0 && smashing < 0) Perch.step(ms, true);
            if (Perch.busy()) { throwSide = 0; showPound = false; lastDoing = Game.num("aX", 0); return; }
            if (wrapping >= 0) { wrap(ms); lastDoing = Game.num("aX", 0); return; }
            if (phase == NONE && tied < 0 && target < 0 && smashing < 0) Roots.step(ms, true);
            if (Roots.busy()) return;
            if (phase == NONE && tied < 0) combo();
            if (Combos.busy()) return;
            if (phase == NONE) wallWeb(ms);
            if (phase == NONE && tied < 0) pound();
            if (stuckFor > 0) {
                stuckFor -= ms;
                if (stuckFor <= 0) stuckOn = null;
                if (stuckStands) {                                                           // he stands and throws the web: nothing else begins meanwhile
                    if (Game.num("aX", 0) != WEB_SHOT) { stuckFor = 0; stuckStands = false; }
                    else {
                        noWeb();
                        Art.pose(Art.NOBODY);
                        place(wrapX, wrapY);
                        if (stuckFor <= 0) { stuckStands = false; Game.run("l", 0); }
                        lastDoing = Game.num("aX", 0);
                        return;
                    }
                }
            }
            if (phase == NONE && tied < 0 && wrapping < 0 && !showPound && sticks()) { lastDoing = Game.num("aX", 0); return; }
            boolean free = phase == NONE && tied < 0 && target < 0 && smashing < 0 && wrapping < 0;
            Fury.step(ms, free);
            Venom.step(ms, free && !Fury.busy());
            if (Venom.busy() || Fury.busy()) return;
            free = free && phase == NONE;
            Foes.slides(ms, free);
            if (Foes.busy()) return;
            Disarm.step(ms, free);
            if (Disarm.busy()) return;
            Blast.step(ms, free);
            if (Blast.busy()) return;
            Gentle.step(ms, free);
            if (Gentle.busy()) return;
            Combos.step(ms, free);
            if (Combos.busy()) return;
            Air.step(ms, free);                                                             // the suplex is out of the game (2026-12-22)
            if (Suplex.busy() || Air.busy()) return;
            Flips.step(ms, free);
            if (Flips.busy()) return;
            Hurl.step(Hurl.drawing() ? 0 : ms, free && !Hurl.drawing() && pounded < 0 && !showPound && dazed() < 0);
            if (Hurl.busy()) return;
            if (pounded >= 0) lie(ms);
            if (phase == NONE) { waitForAction(ms); start(ms); offerSlam(); }
            else if (phase >= SLIDING) slide(ms);
            else slam(ms);
            if (phase == NONE) pounded = -1;
            teach(ms);
            lastDoing = Game.num("aX", 0);
            lastX = Game.num("bb", 0);
            lastY = Game.num("bc", 0);
            if (sinceHit < STILL && Game.num("aX", 0) == LANDING) {                      // he stays down for a moment, the fist in the floor
                if (!fist) { frozen = null; freeze(); }
                fist = true;
                Venom.fist();
            } else if (fist) {                                                            // and gets up as the game lets him
                if (frozen != null && Game.num("aX", 0) == LANDING) {
                    short[] c = clock();
                    System.arraycopy(frozen, 0, c, 40, 8);
                    if (Art.jump()) { c[42] = c[47] = 2; c[44] = 0; }                     // up from the crouch, not once more out of the air
                }
                fist = false;
                frozen = null;
            } else if (phase == NONE && waited >= WAIT_FOR_ACTION) {
                frozen = null;
            }
        }
    }

    // ---- what Buttons and Sense ask ------------------------------------------------------------------

    /** The picture for the button of the web moves: the web button, or the phone's one button. */
    static int finishButton() { return Input.ownWeb() ? Prompts.FINISH : webButton(); }
    /** With the phone's keys: was the one action button pressed? It is then used up. */
    /** Dazed, or with a web on him. */
    static boolean webbed(int i) throws ReflectiveOperationException { return ((boolean[]) enemyWebbed.get(null))[i]; }

    /** He has just come down with the fist into the floor. */
    static boolean slammed() { return sinceHit < STILL + 40; }

    /** The game does not hear of this press of the jump button any more. */
    static void forgetJump() throws ReflectiveOperationException {
        synchronized (canvas) { keysPressed.setInt(canvas, keysPressed.getInt(canvas) & ~262146); }
        Game.setFlag("o", false);
    }

    /** Off his feet and up in the air, thrown there by a blow or a throw, with some strength left: the next blow can still catch him. */
    static boolean airborne(int i) throws ReflectiveOperationException {
        if (i < (boss() ? 1 : 0) || i >= count() || !alive(i) || doing(i) != 38 || health()[i] <= 0) return false;
        int below = floorBelow(placeX(i), placeY(i) - 12);
        return below > 0 && below - placeY(i) > 14;
    }

    static boolean actionPressed() throws ReflectiveOperationException {
        if (!Game.flag("q", false) && (keysPressed.getInt(canvas) & ACTION_BIT) == 0) return false;
        synchronized (canvas) { keysPressed.setInt(canvas, keysPressed.getInt(canvas) & ~ACTION_BIT); }
        Game.setFlag("q", false);
        return true;
    }

    static int webButton() { return Input.ownWeb() ? Prompts.WEB : Prompts.ACTION; }

    /** Left or right, whichever is held: -1, 0 or 1. */
    static int way() {
        int b = Input.heldBits();
        return (b & 4194336) != 0 ? 1 : (b & 1048580) != 0 ? -1 : 0;
    }

    static boolean downHeld() { return (Input.heldBits() & DOWN_BIT) != 0; }

    static int count() throws ReflectiveOperationException { return Math.min(enemies.getInt(null), ((short[]) enemyX.get(null)).length); }
    static int placeX(int i) throws ReflectiveOperationException { return ((short[]) enemyX.get(null))[i]; }
    static int placeY(int i) throws ReflectiveOperationException { return ((short[]) enemyY.get(null))[i]; }
    static int far(int i) throws ReflectiveOperationException { return Math.abs(placeX(i) - Game.num("bb", 0)); }
    static boolean boss() { return Game.flag("E", false); }
    /** The enemies, or the boss: he is number 0 and the game does not count him. */
    static int people() throws ReflectiveOperationException { return boss() ? Math.max(1, count()) : count(); }
    static boolean alive(int i) throws ReflectiveOperationException {
        if (i == 0 && boss()) return ((short[]) enemyHealth.get(null))[0] > 0;
        return i >= 0 && i < count() && ((byte[]) enemyMood.get(null))[i] != 9;
    }

    /** On his feet: not falling, lying, thrown or beaten. */
    static boolean standing(int i) throws ReflectiveOperationException {
        if (i < 0 || i >= count()) return false;
        int what = ((byte[]) enemyDoing.get(null))[i];
        return what < 21 || what > 43;
    }

    static boolean thrown(int i) throws ReflectiveOperationException { return ((byte[]) enemyDoing.get(null))[i] == 19; }

    /** On the spikes: he is lifted off his feet ... */
    static void fall(int i, int way) throws ReflectiveOperationException {
        ((short[]) enemyFacing.get(null))[i] = (short) (way > 0 ? 2 : 0);
        Game.run("e", i, 38);
    }

    /** ... hangs there ... */
    static void hold(int i, int x, int y) throws ReflectiveOperationException { hold(i, x, y, 1); }

    /** step: which picture of his fall (1 reeling, then thrown back and over). */
    static void hold(int i, int x, int y, int step) throws ReflectiveOperationException {
        if (i >= count() || !alive(i)) return;
        ((short[]) enemyWait.get(null))[i] = 3000;
        pose(((short[]) enemyClock.get(null))[i], 38, step, 0);
        ((short[]) enemyX.get(null))[i] = (short) x;
        ((short[]) enemyY.get(null))[i] = (short) y;
    }

    /** On the web, on his way to Spider-Man. */
    static void drag(int i, int x, int y) throws ReflectiveOperationException {
        if (solid(x, y - 30) && !solid(placeX(i), y - 30)) x = placeX(i);                  // nobody is pulled into a wall
        if (i >= count() || !alive(i)) return;
        ((short[]) enemyWait.get(null))[i] = 3000;
        ((short[]) enemyX.get(null))[i] = (short) x;
        ((short[]) enemyY.get(null))[i] = (short) y;
    }

    static short[] health() throws ReflectiveOperationException { return (short[]) enemyHealth.get(null); }
    static short[] fulls() throws ReflectiveOperationException { return (short[]) enemyFull.get(null); }

    /** In the middle of the blows: he only reels, and does not get away. */
    static void stagger(int i, int x) throws ReflectiveOperationException {
        if (!standing(i)) return;
        if (doing(i) != 22) Game.run("e", i, 22);
        ((short[]) enemyWait.get(null))[i] = 3000;
        short[] ex = (short[]) enemyX.get(null);
        int way = ex[i] >= x ? 1 : -1;
        if (way * (ex[i] - x) < 26) ex[i] = (short) (x + way * 26);
    }

    /** One blow of the rage: he reels, or, at the last one or without strength left, he flies off. */
    static void beat(int i, int way, int hard, boolean last) throws ReflectiveOperationException {
        ((short[]) enemyFacing.get(null))[i] = (short) (way > 0 ? 2 : 0);
        boolean over = last || health()[i] <= hard;
        Game.run("e", i, over ? 38 : 22);
        Game.run("g", i, hard);
    }

    /** ... and drops, and only the big ones get up again. */
    static void drop(int i, int x, int y) throws ReflectiveOperationException {
        if (i >= count() || !alive(i)) return;
        ((short[]) enemyX.get(null))[i] = (short) x;
        ((short[]) enemyY.get(null))[i] = (short) y;
        Game.run("e", i, 25);
        Game.run("g", i, strong(i) ? 90 : Math.max(80, ((short[]) enemyHealth.get(null))[i]));
    }

    /** The same after spikes: they take a third of his strength, less from the big ones, so only someone already hurt stays down. */
    static void pierced(int i, int x, int y) throws ReflectiveOperationException {
        if (i >= count() || !alive(i)) return;
        ((short[]) enemyX.get(null))[i] = (short) x;
        ((short[]) enemyY.get(null))[i] = (short) y;
        Game.run("e", i, 25);
        Game.run("g", i, Math.max(1, ((short[]) enemyFull.get(null))[i] * (Chiefs.is(i) ? 10 : kind(i) == 2 ? 20 : 35) / 100));
    }

    /** Someone a web holds: not a boss, not one the story needs. */
    static boolean canWeb(int i) throws ReflectiveOperationException {
        return i >= (boss() ? 1 : 0) && alive(i) && standing(i) && ((byte[]) enemyDoing.get(null))[i] != 19 && !(Game.num("ak", 0) == 4 && i == 3);
    }

    /** The next one on that side a web would reach, anywhere on the screen; -1 = nobody. slanted: from the air it may fly up or down. */
    static int ahead(int way, boolean slanted) throws ReflectiveOperationException {
        int x = Game.num("bb", 0), y = Game.num("bc", 0), best = -1, left = Game.num("ac", 0), top = Game.num("ad", 0), nearest = 1 << 20;
        for (int i = 0, n = count(); i < n; i++) {
            int ex = placeX(i), ey = placeY(i), far = way * (ex - x), high = Math.abs(ey - y);
            if (far < 0 || far >= nearest || !canWeb(i) || ex < left || ex > left + javax.microedition.lcdui.Window.width() || ey < top) continue;
            if (high > (slanted ? Math.max(30, far * 8 / 10) : 30) || !line(x, y, ex, ey)) continue;
            nearest = far;
            best = i;
        }
        return best;
    }

    /** Nothing solid between the two, at the height of their chests? */
    static boolean line(int x, int y, int ex, int ey) throws ReflectiveOperationException {
        byte[] map = (byte[]) tiles.get(null);
        int across = mapWidth.getInt(null), steps = Math.max(1, Math.abs(ex - x) / 8);
        for (int i = 0; i <= steps; i++) {
            int at = (y + (ey - y) * i / steps - 30) / TILE * across + (x + (ex - x) * i / steps) / TILE;
            if (at < 0 || at >= map.length || (map[at] & SOLID) != 0) return false;
        }
        return true;
    }

    /** He keeps the web in his hand with this one at the other end (the game's own numbers for that). */
    static void holdWith(int i) throws ReflectiveOperationException {
        Game.setNum("bu", i);
        Game.setNum("bD", placeX(i));
        Game.setNum("bE", placeY(i) - 25);
        Game.setNum("cd", placeX(i) - 25);
        Game.setNum("ce", placeY(i) - 50);
    }

    static int flyingCount() throws ReflectiveOperationException { return sparks == null ? 0 : sparks.getInt(null); }
    static short[] flyingX() throws ReflectiveOperationException { return sparkX == null ? null : (short[]) sparkX.get(null); }
    static short[] flyingY() throws ReflectiveOperationException { return sparkY == null ? null : (short[]) sparkY.get(null); }
    static byte[] flyingKind() throws ReflectiveOperationException { return sparkKind == null ? null : (byte[]) sparkKind.get(null); }
    static short[] flyingTime() throws ReflectiveOperationException { return (short[]) sparkTime.get(null); }
    static short[][] flyingSpeed() throws ReflectiveOperationException {
        return sparkSpeedX == null || sparkSpeedY == null || sparkTime == null ? null : new short[][] {(short[]) sparkSpeedX.get(null), (short[]) sparkSpeedY.get(null)};
    }

    private static java.lang.reflect.Method bombPicture, newSpark, hurtHim;

    /** The bomb on his web, with the game's own picture. */
    static void drawBomb(Graphics g, int x, int y) {
        try {
            for (Class<?> k = canvas.getClass(); k != null && bombPicture == null; k = k.getSuperclass())
                for (java.lang.reflect.Method m : k.getDeclaredMethods()) {
                    Class<?>[] p = m.getParameterTypes();
                    if (m.getName().equals("a") && p.length == 6 && p[0] == Graphics.class && p[1].isArray() && p[2] == int.class) { m.setAccessible(true); bombPicture = m; }
                }
            Object pictures = Fixes.look(canvas, "e", "m", bombPicture.getParameterTypes()[1]).get(null);
            short[] clock = (short[]) Fixes.look(canvas, "e", "Y", short[].class).get(null);
            for (int i = 0, n = flyingCount(); i < n; i++) if (flyingKind()[i] == 99) bombPicture.invoke(canvas, g, pictures, (int) clock[i], x, y, 0);
        } catch (ReflectiveOperationException | RuntimeException e) { Home.log("the bomb was not drawn", e); }
    }

    private static java.lang.reflect.Method own(Class<?>... types) {
        for (Class<?> k = canvas.getClass(); k != null; k = k.getSuperclass()) {
            if (!k.getName().equals("e")) continue;
            try { java.lang.reflect.Method m = k.getDeclaredMethod("a", types); m.setAccessible(true); return m; } catch (NoSuchMethodException e) { return null; }
        }
        return null;
    }

    /** One of the game's own small explosions. */
    static void explosion(int x, int y) throws ReflectiveOperationException {
        if (newSpark == null) newSpark = own(int.class, int.class, int.class, int.class, byte.class);
        if (newSpark != null) newSpark.invoke(canvas, x, y, 0, 0, (byte) 4);
    }

    /** Nothing can hit him now: he reels already, or he spins out of its way. */
    static boolean safe() { return Flips.dodges() || Game.ask("h", false); }

    /** A rocket has hit him: the game's own "hit by a bomb". */
    static void hurt() throws ReflectiveOperationException {
        if (hurtHim == null) hurtHim = own(int.class, boolean.class, boolean.class);
        if (hurtHim != null) hurtHim.invoke(canvas, Game.num("H", 120), true, true);
    }

    private static void takes(int hard, boolean reels, boolean shakes) throws ReflectiveOperationException {
        if (hurtHim == null) hurtHim = own(int.class, boolean.class, boolean.class);
        if (hurtHim != null) hurtHim.invoke(canvas, hard, reels, shakes);
    }

    /** So much strength gone, and he reels. */
    static void reel(int hard) throws ReflectiveOperationException { takes(Difficulty.bearable(hard), true, true); }

    /** Knocked off his feet by someone who stands there. */
    static void knock(int hard, int from) throws ReflectiveOperationException {
        hard = Difficulty.bearable(hard);
        if (Game.num("aY", 0) <= hard) { takes(hard, true, true); return; }
        takes(hard, false, true);
        noWeb();
        Game.setFlag("R", false);
        Fury.face(Game.num("bb", 0) < from ? 1 : -1);
        Game.run("l", 45);
        Game.setNum("bk", 0);
    }

    /** The dust of a heavy blow. */
    static void dust(int x, int y) { sprung = true; hitX = x; hitY = y; sinceHit = 0; }
    static short[] clock() throws ReflectiveOperationException { return (short[]) clocks.get(canvas); }
    static int bossClock() throws ReflectiveOperationException { return ((short[]) enemyClock.get(null))[0]; }
    static Object map() throws ReflectiveOperationException { return tiles.get(null); }
    /** A new one each time a level starts, also when the same level starts again: its list of people is made anew then. */
    static Object round() { return Troopers.people(); }
    static int full(int i) throws ReflectiveOperationException { return ((short[]) enemyFull.get(null))[i]; }
    static int mood(int i) throws ReflectiveOperationException { return ((byte[]) enemyMood.get(null))[i]; }
    static void waitsAtLeast(int i, int ms) throws ReflectiveOperationException { short[] w = (short[]) enemyWait.get(null); if (w[i] < ms) w[i] = (short) ms; }
    static void waits(int i, int ms) throws ReflectiveOperationException { ((short[]) enemyWait.get(null))[i] = (short) ms; }
    static int kind(int i) throws ReflectiveOperationException { return ((byte[]) enemyKind.get(null))[i]; }
    static int doing(int i) throws ReflectiveOperationException { return ((byte[]) enemyDoing.get(null))[i]; }
    static void again(int i) throws ReflectiveOperationException { ((short[]) enemyWait.get(null))[i] = 250; if (doing(i) == 0) Game.run("e", i, 0); }
    static void look(int i, int way) throws ReflectiveOperationException { ((short[]) enemyFacing.get(null))[i] = (short) (way > 0 ? 0 : 2); }
    static boolean firing(int i) throws ReflectiveOperationException { int d = doing(i); return d >= 11 && d <= 14; }
    static boolean looksRight(int i) throws ReflectiveOperationException { return (((short[]) enemyFacing.get(null))[i] & 2) == 0; }
    /** On his feet with his hands free (not webbed, dazed, falling or lying). */
    static boolean upright(int i) throws ReflectiveOperationException { return doing(i) <= 16 && ((byte[]) enemyMood.get(null))[i] != 8; }
    static boolean solid(int x, int y) throws ReflectiveOperationException {
        byte[] map = (byte[]) tiles.get(null);
        int at = y / TILE * mapWidth.getInt(null) + x / TILE;
        return y > 0 && (at < 0 || at >= map.length || (map[at] & SOLID) != 0);
    }

    /** Hit by what he sent himself. */
    static void struck(int i, int way, boolean bomb) throws ReflectiveOperationException {
        Game.run("g", 9);
        if (bomb) Game.run("x", SHAKE);
        if (i == 0 && boss()) { Game.run("p", bomb ? Game.num("ak", 0) == 3 || Game.num("ak", 0) == 10 ? 22 : 60 : 40); return; }
        ((short[]) enemyFacing.get(null))[i] = (short) (way > 0 ? 2 : 0);
        Game.run("e", i, 38);
        Game.run("g", i, bomb ? 80 : 60);
        Blood.splash(placeX(i), placeY(i) - 34, way, 6, placeY(i));
    }

    // ---- combos: hits with the hands, then the web button --------------------------------------------

    private static boolean showCombo;

    private static void combo() throws ReflectiveOperationException {
        int hits = Buttons.hits();
        if (hits < 2 || !Input.ownWeb() || Game.num("ak", 0) == 1 || Game.flag("R", false) || Game.flag("al", false)) return;
        if (way() != 0 || downHeld() || Input.upHeld()) return;                           // a move with a direction is meant
        int facing = Game.flag("U", false) ? 1 : -1, x = Game.num("bb", 0), y = Game.num("bc", 0), enemy = -1, feet = y;
        if (hits == 4 && !ground(x, y)) {                                                 // the fourth blow is a kick in the air: the man is looked for where Spider-Man will stand
            int below = floorBelow(x, y - 12);
            if (below > 0) feet = below;
        }
        for (int i = boss() ? 1 : 0, n = count(), nearest = 80; i < n; i++) {
            int far = facing * (placeX(i) - x);
            if (far < -8 || far >= nearest || !alive(i) || Math.abs(placeY(i) - feet) > 30 || Game.num("ak", 0) == 4 && i == 3) continue;
            nearest = far;
            enemy = i;
        }
        if (enemy < 0) {                                                                  // nobody in front of him: only with something on his web he can swing that around
            if (hits < 3 || boss() && far(0) < 90) return;
            int caught = -1;
            for (int i = boss() ? 1 : 0, n = count(); i < n; i++) if (alive(i) && doing(i) == 17 && !strong(i) && far(i) < 150 && Math.abs(placeY(i) - y) < 12 && (caught < 0 || far(i) < far(caught))) caught = i;
            boolean thing = caught < 0 && Hurl.beside();
            if (caught < 0 && !thing) return;
            Prompts.offer(thing ? "Swing it at them" : "Swing him around", Prompts.WEB);
            if (!Buttons.web || !Buttons.landed()) return;
            Buttons.used();
            Game.setNum("bx", 0);
            if (thing) Hurl.now(); else { Body.hold(); Whirl.begin(caught); }
            return;
        }
        if (hits == 2 && !black() && dazed() >= 0) return;                                // he is dazed already: the web goes all around him
        showCombo = true;
        boolean fourth = hits == 3 && Buttons.hands();                                    // A A A A D pressed fast: the fourth blow is asked for and still to come
        if (!Buttons.web) {
            Prompts.offer(hits == 2 ? "Web in the face" : hits == 3 && !fourth ? "Web to the wall" : "Over the head", Prompts.WEB);
            return;
        }
        // the web press waits for the fourth blow and for his feet on the ground; it used to be shot as a plain web in the air, and nothing came of it
        if (fourth || hits == 4 && (feet != y || !Buttons.landed())) { Buttons.keep(); return; }
        if (!Buttons.landed()) return;                                                    // the blow comes to its end first
        Buttons.used();
        Game.setNum("bx", 0);
        if (hits == 2) { Buttons.inHisFace(enemy); return; }
        Game.run("e", enemy, 17);
        lifting = false;
        slamming = hits == 4;
        begin(enemy, facing, hits == 4 ? -facing : facing);
        if (hits == 3) tieTime = -RISES;                                                  // he comes up out of the low kick first
    }

    private static final int RISES = 90;

    static boolean air(int now) {
        return now == 8 || now == 10 || now == 11 || now == 16 || now == 19 || now == DIVE || now == SHOOTS_IN_AIR;
    }

    private static void waitForAction(int ms) throws ReflectiveOperationException {
        int now = Game.num("aX", 0);
        waiting = waited < WAIT_FOR_ACTION;                                               // up to the picture before this one
        if (now != DIVE || (keysHeld.getInt(canvas) & DOWN_BIT) == 0) { waited = WAIT_FOR_ACTION; return; }
        if (lastDoing != DIVE && lastDoing != LANDING && lastDoing != 50) {                // the dive has just begun
            int below = floorBelow(lastX, lastY);
            boolean high = air(lastDoing) && below >= 0 && below - lastY >= LEAST_HEIGHT;
            waited = high ? 0 : WAIT_FOR_ACTION;
        }
        if (waited >= WAIT_FOR_ACTION) return;
        waited += ms;
        place(lastX, lastY);
        freeze();
    }

    private static short[] frozen;
    private static boolean fist, sprung;                                       // sprung: no webs of the slam are there

    /** The player's animation stays at the point it had at the first call (eight numbers, see Fixes). */
    private static void freeze() throws ReflectiveOperationException {
        short[] clock = (short[]) clocks.get(canvas);
        if (frozen == null || frozen[0] != clock[40] || frozen[1] != clock[41]) frozen = java.util.Arrays.copyOfRange(clock, 40, 48);
        else System.arraycopy(frozen, 0, clock, 40, 8);
    }

    /** In the air above an enemy: the two buttons of the slam show. */
    private static void offerSlam() throws ReflectiveOperationException {
        int now = Game.num("aX", 0);
        if (phase != NONE || !air(now) || now == SHOOTS_IN_AIR || Game.flag("R", false) || Game.flag("al", false)) return;
        int x = Game.num("bb", 0), y = Game.num("bc", 0), below = floorBelow(x, y);
        if (below < 0 || below - y < LEAST_HEIGHT) return;
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null);
        byte[] what = (byte[]) enemyDoing.get(null), mood = (byte[]) enemyMood.get(null);
        for (int i = 0, n = enemies.getInt(null); i < n && i < ex.length; i++) {
            if (what[i] >= 21 && what[i] <= 43 || what[i] == 19 || mood[i] == 9 || !near(x, below, ex[i], ey[i])) continue;
            Prompts.offer("Ground slam", Prompts.DOWN, webButton());
            return;
        }
    }

    private static void start(int ms) throws ReflectiveOperationException {
        boolean own = Input.ownWeb(), action = own ? Buttons.takedown() : Game.flag("q", false) || (keysPressed.getInt(canvas) & ACTION_BIT) != 0;
        pressedAgo = action ? 0 : Math.min(1000, pressedAgo + ms);
        if (pressedAgo > 150 || (keysHeld.getInt(canvas) & DOWN_BIT) == 0) return;
        if (!air(Game.num("aX", 0)) || Game.flag("R", false) || Game.flag("al", false)) return;
        int x = waiting ? lastX : Game.num("bb", 0), y = waiting ? lastY : Game.num("bc", 0), below = floorBelow(x, y);
        if (below < 0 || below - y < LEAST_HEIGHT) return;                                // too low: the usual web
        pressedAgo = 1000;
        Buttons.used();
        synchronized (canvas) { keysPressed.setInt(canvas, keysPressed.getInt(canvas) & ~ACTION_BIT); }
        noWeb();
        phase = HANGING;
        time = 0;
        holdX = x;
        holdY = y;
        floor = below;
        Game.run("l", SHOOTS_IN_AIR);
        Game.setNum("bk", 19);
        Game.run("g", 7);                                                                 // the sound of a web
    }

    private static Field allSteps;

    static int[] steps(int set) throws ReflectiveOperationException { return ((int[][]) allSteps.get(canvas))[set]; }

    /** One of his pictures, held until the next one. */
    private static void picture(int number) throws ReflectiveOperationException { if (Art.ready()) Art.picture(number); else pose(21, 2); }

    /** One step of one of his animations, held until the next picture. */
    static void pose(int animation, int step) throws ReflectiveOperationException { pose(animation, step, 0); }

    /** The game's animations also move him; that movement is taken out here, only "down" (game pixels) is left. */
    static void pose(int animation, int step, int down) throws ReflectiveOperationException { pose(5, animation, step, down); }

    /** The same for anyone: "who" is the number of his animation clock (5 is Spider-Man). */
    static void pose(int who, int animation, int step, int down) throws ReflectiveOperationException {
        short[] clock = (short[]) clocks.get(canvas);
        int c = who * 8;
        // the pictures of all animations lie one after another: a step past the end of one is in a later one,
        // and the game would look for its end for ever
        int[] all = ((int[][]) animations.get(canvas))[clock[c]];
        int wanted = (all[animation] >>> 16) + step;
        for (int i = 0; i < all.length; i++) {
            int first = all[i] >>> 16, steps = all[i] & 1023;
            if (wanted >= first && wanted < first + steps) { animation = i; step = wanted - first; break; }
        }
        clock[c + 1] = (short) animation;
        step = Math.min(step, (all[animation] & 1023) - 1);
        set(clock, c, step);
        advance.invoke(canvas, who, took.getInt(canvas));                                 // how far the game would move him in the next picture
        short x = clock[c + 5], y = clock[c + 6];
        set(clock, c, step);
        clock[c + 5] = x;
        clock[c + 6] = (short) (y - down);
    }

    private static void set(short[] clock, int c, int step) {
        clock[c + 2] = (short) step;
        clock[c + 3] = 5;
        clock[c + 4] = clock[c + 5] = clock[c + 6] = 0;
        clock[c + 7] = (short) step;
    }

    private static java.lang.reflect.Method advance;

    private static double fallen;                                              // how far, in game pixels

    private static void slam(int ms) throws ReflectiveOperationException {
        time += ms;
        int now = Game.num("aX", 0);
        if (phase == HANGING) {
            if (now != SHOOTS_IN_AIR && !air(now)) { phase = NONE; return; }              // hit while hanging
            noWeb();
            // arms out, both webs fly down; then he pulls his arms up and lifts a little before the drop
            double lift = time < 90 ? 0 : 9 * Math.sin(Math.min(1, (time - 90) / 120.0) * Math.PI / 2);
            place(holdX, holdY - (int) Math.round(lift));
            picture(time < 100 ? 65 : time < 135 ? 63 : time < 170 ? 60 : 62);
            if (time < HANG) return;
            phase = FALLING;
            time = 0;
            fallen = -lift;
            dive();
            pose(21, 2);
            return;
        }
        if (now == LANDING || now == STOMP) {
            phase = NONE;
            hit(Game.num("bb", 0), Game.num("bc", 0));
            return;
        }
        if (now == SHOOTS_IN_AIR || now == 19) {                                          // another press: he goes on falling
            noWeb();
            dive();
        } else if (now != DIVE || Game.flag("R", false) || time > 3000) {
            phase = NONE;                                                                 // a wall, a swing, or he was hit
            return;
        }
        fallen += Math.min(1150, 250 + time * 5.5) * ms / 1000;                           // slowly first, then faster and faster
        int y = holdY + (int) Math.round(fallen);
        if (y < floor - 14) {
            place(holdX, y);
            if (floor - y < 75 && Art.ready()) Art.picture(223); else pose(21, 2);        // the webs pull him down; the last bit the fist is up
        } else {
            if (Art.ready()) Art.down(223, 24); else pose(21, 2, 24);                                                              // the game stops him at the ground and lands him
        }
    }

    private static void dive() {
        Game.run("l", DIVE);
        Game.setNum("bk", 19);
    }

    /** The web the action button has just shot straight ahead is taken back. */
    static void noWeb() {
        Game.setFlag("Z", false);
        Game.setFlag("X", false);
    }

    static void place(int x, int y) {
        Game.setNum("bb", x);
        Game.setNum("bc", y);
        Game.setNum("aZ", x << 8);
        Game.setNum("ba", y << 8);
        Game.run("y");                                                                    // the box he is hit and stopped by
    }

    private static void hit(int x, int y) throws ReflectiveOperationException {
        sprung = false;
        hitX = x;
        hitY = y;
        sinceHit = 0;
        Game.run("g", 9);                                                                 // the sound of a heavy blow
        Game.run("x", SHAKE);                                                             // the game's own shaking ground
        int count = enemies.getInt(null), first = 0;
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null), facing = (short[]) enemyFacing.get(null);
        byte[] what = (byte[]) enemyDoing.get(null), mood = (byte[]) enemyMood.get(null);
        if (ex == null || ey == null || what == null || mood == null) return;
        if (Game.flag("E", false)) {                                                      // a boss stands in the first place
            first = 1;
            if (near(x, y, ex[0], ey[0]) && mood[0] != 4 && mood[0] != 5 && !Game.ask("k", true)) Game.run("p", 40);
        }
        if (pounded >= 0 && pounded < count) {                                            // the one he came down on
            int i = pounded;
            short[] health = (short[]) enemyHealth.get(null), full = (short[]) enemyFull.get(null);
            boolean strong = ((byte[]) enemyKind.get(null))[i] == 2 && health[i] * 2 > full[i];
            ey[i] = (short) poundY;
            Game.run("e", i, 25);                                                         // he bounces once and stays down
            Game.run("g", i, strong ? 80 : 120);
            Blood.splash(ex[i], poundY - 10, 0, 18, poundY);
        }
        for (int i = first; i < count && i < ex.length; i++) {
            if (i == pounded) continue;
            if (what[i] >= 21 && what[i] <= 43 || what[i] == 19 || mood[i] == 9) continue;  // already down
            if (!near(x, y, ex[i], ey[i])) continue;
            if (facing != null) facing[i] = (short) (ex[i] >= x ? 2 : 0);                 // they are thrown away from him
            Game.run("e", i, 38);
            Game.run("g", i, 60);
            Blood.splash(ex[i], ey[i] - 30, ex[i] >= x ? 1 : -1, 7, ey[i]);
        }
    }

    private static boolean near(int x, int y, int ex, int ey) throws ReflectiveOperationException {
        if (Math.abs(ex - x) > REACH || Math.abs(ey - y) > 30) return false;
        byte[] map = (byte[]) tiles.get(null);
        int across = mapWidth.getInt(null), way = ex >= x ? 1 : -1;
        for (int column = x / TILE; way * (ex / TILE - column) >= 0; column += way) {     // a wall between them
            int at = (y - 30) / TILE * across + column;
            if (y >= 30 && at >= 0 && at < map.length && (map[at] & SOLID) != 0) return false;
        }
        return true;
    }

    /** The height of the first solid ground under him, or -1. */
    static int floorBelow(int x, int y) throws ReflectiveOperationException {
        byte[] map = (byte[]) tiles.get(null);
        int across = mapWidth.getInt(null);
        if (map == null || across <= 0) return -1;
        for (int row = Math.max(0, y / TILE); row < y / TILE + 40; row++) {
            for (int side = -20; side <= 20; side += 20) {
                int at = row * across + (x + side) / TILE;
                if (at >= map.length) return -1;
                if (at >= 0 && (map[at] & SOLID) != 0) return row * TILE;
            }
        }
        return -1;
    }

    // ---- the ground pound ---------------------------------------------------------------------------

    private static final int PAST = 48, HIGH = 92, SLIDE = 300, RISE = 70, FLIP = 400;
    private static boolean showPound;
    /** Down alone is a blow of the game's own here, and Down + the web button the ground pound: Input waits a moment to see which. */
    static volatile boolean holdDown;
    private static int pounded = -1, poundX, poundY, poundSide, slideFrom, slideTo, flipTo, down;

    /** The dazed enemy right in front of him, when there is room for the whole move, or -1. */
    private static int dazed() throws ReflectiveOperationException {
        int now = Game.num("aX", 0), i = -1;
        if (now > 5 && now != 12 && now != 40 || Game.flag("R", false) || Game.flag("X", false) || Game.flag("al", false)) return -1;
        if (!Input.ownWeb()) return -1;
        int x = Game.num("bb", 0), y = Game.num("bc", 0), side = Game.flag("U", false) ? 1 : -1, nearest = 56;
        short[] xs = (short[]) enemyX.get(null), ys = (short[]) enemyY.get(null);
        boolean[] webbed = (boolean[]) enemyWebbed.get(null);
        byte[] mood = (byte[]) enemyMood.get(null);
        for (int n = Game.flag("E", false) ? 1 : 0; n < enemies.getInt(null) && n < xs.length; n++) {      // not a boss
            int far = side * (xs[n] - x);
            if (!webbed[n] || mood[n] != 8 || far < 0 || far >= nearest || Math.abs(ys[n] - y) > 8) continue;
            if (Game.num("ak", 0) == 4 && n == 3) continue;                               // the story needs him
            nearest = far;
            i = n;
        }
        if (i < 0) return -1;
        int ex = xs[i], ey = ys[i];
        poundSide = side;
        poundX = ex;
        poundY = ey;
        if (!Fair.low(i)) {                                                               // he has too much strength left: he would not stay there for it, in either suit
            if (Buttons.finisher && (black() ? downHeld() : way() == 0 && !downHeld())) { Buttons.used(); Alarm.say(i, "NOT YET!"); }
            return -1;
        }
        if (!black()) return i;                                                           // the red suit wraps him up: no room needed
        int past = PAST, high = HIGH;                                                     // less behind him when there is a wall or an edge
        while (past > 0 && !(open(x, ex + poundSide * (past + 24), y) && ground(ex + poundSide * past, y))) past -= 6;
        while (high >= 56 && !clear(ex, y - high - 50, y - 12)) high -= 6;
        if (high < 56) return -1;
        poundX = ex;
        poundY = ey;
        slideFrom = x;
        slideTo = ex + poundSide * Math.max(0, past);
        flipTo = high;
        return i;
    }

    static boolean ground(int x, int y) throws ReflectiveOperationException {
        byte[] map = (byte[]) tiles.get(null);
        int at = (y + 4) / TILE * mapWidth.getInt(null) + x / TILE;
        return at >= 0 && at < map.length && (map[at] & 6) != 0;
    }

    private static void pound() throws ReflectiveOperationException {
        int enemy = dazed();
        showPound = enemy >= 0;
        if (enemy < 0) return;
        boolean[] blows = Game.flags("i");
        holdDown = black() && blows != null && blows.length > 4 && blows[4];
        if (black() ? !Buttons.finisher || !downHeld() : !Buttons.finisher || way() != 0 || downHeld()) {
            if (black()) Prompts.offer("Ground pound", Prompts.DOWN, finishButton());
            else if (!showCombo && !strong(enemy)) Prompts.offer("Web him down", finishButton());
            return;
        }
        Buttons.used();
        showPound = false;
        if (!black()) {
            sure = false;
            wrapping = enemy;
            wrapTime = 0;
            wrapX = Game.num("bb", 0);
            wrapY = Game.num("bc", 0);
            wrapped = false;
            Game.run("l", WEB_SHOT);
            Game.setNum("bk", 0);
            pose(23, 0);
            noWeb();
            Game.run("g", 7);
            return;
        }
        pounded = enemy;
        phase = SLIDING;
        time = down = 0;
        Game.setFlag("U", poundSide > 0);
        Game.setNum("bo", poundSide > 0 ? 0 : 2);
        Game.run("l", WEB_SHOT);
        Game.setNum("bk", 0);
        pose(57, 0);
        noWeb();
    }


    private static int wrapping = -1, wrapTime, wrapX, wrapY;
    private static boolean wrapped;
    private static final int ROUND = 140, ROUNDS = 6, BALL = 100;                                      // four webs, one after the other, until he is wrapped up

    /** The big ones must be worn down before they can be webbed for good. */
    static boolean strong(int i) throws ReflectiveOperationException {
        if (Chiefs.is(i)) return Chiefs.strong(i);
        return ((byte[]) enemyKind.get(null))[i] == 2 && ((short[]) enemyHealth.get(null))[i] * 2 > ((short[]) enemyFull.get(null))[i];
    }

    /** The red suit: the dazed enemy is wrapped in web where he stands. */
    private static void wrap(int ms) throws ReflectiveOperationException {
        wrapTime += ms;
        int i = wrapping;
        if (Game.num("aX", 0) != WEB_SHOT || !wrapped && (i >= enemies.getInt(null) || ((byte[]) enemyMood.get(null))[i] == 9)) { wrapping = -1; return; }
        noWeb();
        Art.pose(Art.NOBODY);                                                              // he is drawn with joints, see Body
        place(wrapX, wrapY);
        if (!wrapped) {
            ((short[]) enemyWait.get(null))[i] = 3000;
            int more = ((byte[]) enemyKind.get(null))[i] == 2 ? 17 : 0;                        // his legs go, he falls on his back, and the webs hold him there
            int hit = ROUND + BALL;
            if (wrapTime > hit) Art.still(clockOf(i), (wrapTime < hit + 80 ? 99 : wrapTime < hit + 170 ? 102 : 105) + more);
            if (wrapTime / ROUND != (wrapTime - ms) / ROUND) Game.run("g", 7);                  // one web after the other
            if (wrapTime >= ROUND * 2 && !sure && (Alarm.tears(i) || strong(i))) {                   // still too strong: he tears it, but it has cost him something
                wrapping = -1;
                Game.run("l", 0);
                Alarm.torn(i);
                Game.run("e", i, 22);
                Game.run("g", i, 30);
                return;
            }
            if (wrapTime < ROUND * ROUNDS) return;
            wrapped = true;
            Hung h = new Hung();
            h.x = h.fromX = ((short[]) enemyX.get(null))[i];
            h.from = h.to = ((short[]) enemyY.get(null))[i];
            h.side = 3;
            h.kind = ((byte[]) enemyKind.get(null))[i];
            h.mirrored = (((short[]) enemyFacing.get(null))[i] & 2) != 0;
            h.time = 380;                                                                  // the threads are around him already
            keep(h, i);
            beaten(i);
            Game.run("g", 9);
        }
        if (wrapTime < ROUND * ROUNDS + 90) return;
        wrapping = -1;
        Game.run("l", 0);
    }

    // ---- one who is beaten, or has next to nothing left, close by: webbed to what is nearest to him ----------------

    private static final int CLOSE = 84, STICKS = 260;
    private static boolean sure;                                                           // the web-down of one who has nothing left: he cannot tear it
    private static int stuckFor, stuckX, stuckY;                                           // the web from his hand to there, for a moment
    private static Hung stuckOn;                                                           // whom it holds now: the web follows him up to the ceiling
    private static boolean stuckStands;

    /** While Spider-Man hangs in the air and shoots (see Combos), the one he has just stuck goes on up all the same. */
    static void lifts(int ms) { Hung h = stuckOn; if (h != null) h.time += ms; }

    /** Where the web that has just stuck someone ends now. */
    static int[] stuckAt() {
        Hung h = stuckOn;
        if (h == null) return new int[] {stuckX, stuckY};
        if (h.side == 0) {
            double up = Math.min(1, h.time / (double) LIFT);
            up = 1 - (1 - up) * (1 - up);
            return new int[] {(int) (h.fromX + (h.x - h.fromX) * up), (int) (h.from + (h.to - h.from) * up) + 24};
        }
        return h.side == 1 || h.side == -1 ? new int[] {h.x, h.to - 26} : new int[] {h.x, h.to - 8};
    }

    /** Has he next to nothing left? A fifth of his strength, or less. */
    static boolean spent(int i) throws ReflectiveOperationException { return health()[i] <= Math.max(12, full(i) / 5); }

    /** What is nearest to someone there: {0 the floor he is on, its height} / {1 a ceiling, its height} / {2 a wall, where, on which side of him}; null = nothing near enough. */
    private static int[] nearest(int ex, int ey) throws ReflectiveOperationException {
        int floor = Bodies.floor(ex, ey - 6);
        if (floor > 0 && floor - ey <= 14) return new int[] {0, floor, 0};
        int best = 70, at = 0, which = -1, where = 0;
        for (int up = 44; up <= 44 + best; up += 4) if (solid(ex, ey - up)) { best = up - 44; which = 1; at = ey - up + 4; break; }
        for (int out = 8; out <= 8 + best; out += 4) {
            for (int side = -1; side <= 1; side += 2) {
                if (out - 8 >= best || !solid(ex + side * out, ey - 12) || !solid(ex + side * out, ey - 38)) continue;    // a wall: solid from his knees to his chest
                best = out - 8; which = 2; at = ex + side * out; where = side;
            }
        }
        return which < 0 ? null : new int[] {which, at, where};
    }

    /** Offered when it can be done, and done when he asks for it. True = it was done now. */
    static boolean sticks() throws ReflectiveOperationException {
        int now = Game.num("aX", 0), x = Game.num("bb", 0), y = Game.num("bc", 0);
        boolean ground = now <= 1 || now == 12, air = now == 7 || now == 8 || now == 19 || now == Venom.HELD;
        if (!ground && !air || !Input.ownWeb() || Game.num("ak", 0) < 2 || Game.flag("R", false) || Game.flag("X", false) || Game.flag("al", false)) return false;
        int best = -1, least = CLOSE + 1;
        int[] on = null;
        for (int i = boss() ? 1 : 0; i < count(); i++) {
            if (!alive(i) || Chiefs.is(i) || Game.num("ak", 0) == 4 && i == 3) continue;
            int ex = placeX(i), ey = placeY(i), far = Math.abs(ex - x);
            if (far >= least || Math.abs(ey - y) > 110 || health()[i] > 0 && !spent(i) || !line(x, y - 20, ex, ey - 20)) continue;
            int[] to = nearest(ex, ey);
            if (to == null || to[0] == 0 && !ground) continue;                                // one on the ground: from the ground
            least = far; best = i; on = to;
        }
        Hung cold = null;
        if (best < 0 && ground) for (Hung h : hung) if (h.side == COLD && Math.abs(h.x - x) < 60 && Math.abs(h.to - y) < 12 && (cold == null || Math.abs(h.x - x) < Math.abs(cold.x - x))) cold = h;
        if (best < 0 && cold == null) return false;
        Prompts.offer(on == null || on[0] == 0 ? "Web him to the floor" : on[0] == 1 ? "Web him to the ceiling" : "Web him to the wall", finishButton());
        if (!Buttons.finisher) return false;
        Buttons.used();
        Game.run("g", 7);
        if (cold != null) {                                                                 // out cold already: the web holds him there for the police
            cold.side = 3;
            cold.time = 0;
            stuckOn = cold;
            shoots(cold.x, cold.to - 8, ground);
            return true;
        }
        int i = best, ex = placeX(i), ey = placeY(i), way = ex >= x ? 1 : -1;
        if (on[0] == 0 && standing(i) && far(i) > 14) {                                     // still on his feet: his legs go, and the webs hold him down
            Game.setFlag("U", way > 0);
            Game.setNum("bo", way > 0 ? 0 : 2);
            poundX = ex; poundY = ey; poundSide = way;
            sure = true;
            wrapping = i;
            wrapTime = 0;
            wrapX = x;
            wrapY = y;
            wrapped = false;
            Game.run("l", WEB_SHOT);
            Game.setNum("bk", 0);
            pose(23, 0);
            noWeb();
            return true;
        }
        Hung h = new Hung();
        h.kind = kind(i);
        if (on[0] == 0) {
            ((short[]) enemyY.get(null))[i] = (short) on[1];
            shoots(ex, on[1] - 8, ground);
            tie(i);
            for (Hung last : hung) if (last.x == ex && last.side == 3 && last.time == 380) { last.time = 0; stuckOn = last; }   // the threads grow over him
            return true;
        }
        shoots(ex, ey - 26, ground);
        if (on[0] == 1) {                                                                   // up to the ceiling, head down, in a cocoon
            h.x = h.fromX = ex;
            h.ceiling = on[1];
            h.from = ey - 50;
            h.to = h.ceiling + Math.max(14, Math.min(44, ey - h.ceiling - 62));
            h.mirrored = looksRight(i);
        } else {                                                                            // against the wall, where he is
            h.fromX = ex;
            h.x = on[1] - on[2] * 12;
            h.wall = on[1];
            h.side = on[2];
            h.from = ey;
            h.to = ey - 4;
            h.mirrored = on[2] > 0;
        }
        keep(h, i);
        stuckOn = h;
        Game.run("g", 9);
        beaten(i);
        return true;
    }

    private static void shoots(int toX, int toY, boolean ground) throws ReflectiveOperationException {
        stuckFor = STICKS;
        stuckX = toX;
        stuckY = toY;
        stuckStands = false;
        int now = Game.num("aX", 0);
        if (!ground || now > 1 && now != 12) return;
        int way = toX >= Game.num("bb", 0) ? 1 : -1;                                        // on his feet: he turns to him and throws it with both hands
        Game.setFlag("U", way > 0);
        Game.setNum("bo", way > 0 ? 0 : 2);
        wrapX = Game.num("bb", 0);
        wrapY = Game.num("bc", 0);
        poundSide = way;
        stuckStands = true;
        stuckFor = STICKS + 80;
        Game.run("l", WEB_SHOT);
        Game.setNum("bk", 0);
        pose(23, 0);
        noWeb();
    }

    /** He lies there: worn out, and the web holds him for good; or he still has his strength and gets up again. */
    static boolean pin(int i, int way, int hard) throws ReflectiveOperationException {
        // the weak and the ordinary ones stay in the web for good; only a strong one pulls at it until it tears (user, 2026-12-22)
        if (Chiefs.is(i)) { beat(i, way, hard, true); return false; }
        if (strong(i)) { Gentle.binds(i, hard); return false; }
        tie(i);
        return true;
    }

    /** On the ground, in a web, for the police. */
    static void tie(int i) throws ReflectiveOperationException {
        Hung h = new Hung();
        h.x = h.fromX = placeX(i);
        h.from = h.to = placeY(i);
        h.side = 3;
        h.kind = kind(i);
        h.mirrored = !looksRight(i);
        h.time = 380;
        keep(h, i);
        beaten(i);
    }

    /** The enemy while the move goes on: dazed until his legs are hit, then up and flat on his back. */
    private static void lie(int ms) throws ReflectiveOperationException {
        int i = pounded;
        if (i >= enemies.getInt(null) || ((byte[]) enemyMood.get(null))[i] == 9) { pounded = -1; return; }
        ((short[]) enemyWait.get(null))[i] = 3000;
        if (down == 0) return;
        down += ms;
        pose(((short[]) enemyClock.get(null))[i], 38, down < 110 ? 1 : 2, 0);
        double fall = Math.min(1, down / 260.0);
        ((short[]) enemyX.get(null))[i] = (short) poundX;
        ((short[]) enemyY.get(null))[i] = (short) (poundY - Math.round(20 * Math.sin(fall * Math.PI)));
    }

    private static void slide(int ms) throws ReflectiveOperationException {
        time += ms;
        int now = Game.num("aX", 0);
        if (pounded < 0 || now != (phase == SLIDING ? WEB_SHOT : SHOOTS_IN_AIR)) { phase = NONE; return; }      // he was hit
        noWeb();
        if (phase == SLIDING) {
            double part = Math.min(1, Math.max(0, time - 50) / (double) SLIDE);
            part = 1 - (1 - part) * (1 - part) * (1 - .4 * part);                         // fast, then he slows down
            int x = slideFrom + (int) Math.round((slideTo - slideFrom) * part);
            if (down == 0 && (poundSide * (poundX - x) < 30 || part >= 1)) {              // the legs are gone
                down = 1;
                ((short[]) enemyFacing.get(null))[pounded] = (short) (poundSide > 0 ? 0 : 2);
                Game.run("e", pounded, 38);
                Game.run("g", 9);
            }
            place(x, poundY);
            if (time < 50) pose(57, 0);
            else if (time < 50 + SLIDE) pose(72, time < 90 ? 4 : 5);
            else pose(6, 1);
            if (time < 50 + SLIDE + RISE) return;
            phase = FLIPPING;
            time = 0;
            Game.run("l", SHOOTS_IN_AIR);
            Game.setNum("bk", 19);
            pose(54, 0);
            return;
        }
        double part = Math.min(1, time / (double) FLIP), up = Math.sin(part * Math.PI / 2);
        int x = slideTo + (int) Math.round((poundX - slideTo) * part);
        place(x, poundY - (int) Math.round(flipTo * up));
        int step = (int) (part * 7);
        if (step < 6) pose(54, step); else picture(63);
        if (part < 1) return;
        phase = HANGING;                                                                  // from here on it is the ground slam
        time = 0;
        holdX = poundX;
        holdY = poundY - flipTo;
        floor = poundY;
        Game.run("g", 7);
    }

    // ---- a beaten enemy's energy ----------------------------------------------------------------------

    private static Field sparks, sparkX, sparkY, sparkKind, sparkTime, sparkSpeedX, sparkSpeedY;             // everything small that flies: energy, shots, bombs, smoke
    private static int energyX, energyY, energyFor, energyAt;

    /**
     * In the black suit the energy of a beaten enemy flies to Spider-Man, from where the enemy is. One that
     * hangs in a cocoon has been taken off the level (he is at its very top), so it is sent from the cocoon.
     */
    private static void energy() throws ReflectiveOperationException {
        if (energyFor <= 0 || sparks == null || sparkX == null || sparkY == null || sparkKind == null) return;
        energyFor--;
        short[] sx = (short[]) sparkX.get(null), sy = (short[]) sparkY.get(null);
        byte[] kind = (byte[]) sparkKind.get(null);
        for (int i = 0, n = sparks.getInt(null); i < n && i < sx.length; i++) {
            if (kind[i] != 0 && kind[i] != 2 || sy[i] > 60 || Math.abs(sx[i] - energyAt) > 60) continue;
            sx[i] = (short) energyX;
            sy[i] = (short) energyY;
        }
    }

    // ---- hanging an enemy from the ceiling ----------------------------------------------------------

    private static final int SHOT = 110, LIFT = 620;
    private static final int CLOCKS = 900;                                                // animation clocks the game never uses
    private static int target = -1, shot;                                                 // the enemy the web is on its way to
    private static Object hungIn;                                                         // the round they hang in

    /** Someone left hanging: where, how long the web is, what he looks like. */
    private static final class Hung { int x, fromX, ceiling, from, to, kind, clock, time, wall, side; boolean mirrored, lamp; }   // side: 0 = ceiling, 1 and -1 = a wall, 3 = lying on the floor
    private static int next;
    private static final java.util.List<Hung> hung = new java.util.concurrent.CopyOnWriteArrayList<>();

    private static void ceiling(int ms) throws ReflectiveOperationException {
        Object map = round();
        if (map != hungIn) { hung.clear(); hungIn = map; target = smashing = wrapping = -1; }
        for (Hung h : hung) h.time += ms;
        int now = Game.num("aX", 0);
        boolean pressed = Input.ownWeb() ? Buttons.finisher : Game.flag("q", false);
        boolean under = Game.flag("R", false) && Game.flag("S", false) && (now == 0 || now == 2);
        if (hauling > 0) {                                                                // hand over hand, until he hangs and is wrapped up
            hauling -= ms;
            if (!under) hauling = 0; else Body.clings(haulX, haulY);
            if (hauling <= 0) hauled = null;
            return;
        }
        if (under && smashing >= 0 && smashTime < PULL + AGAINST) Body.clings(haulX, haulY);
        if (!under || smashing >= 0) { target = -1; return; }
        if (target >= 0) {
            shot += ms;
            Body.clings(haulX, haulY);
            if (shot < CATCH) return;
            int caught = target;
            target = -1;
            if (caught != below()) return;
            if (wary(caught)) { grab(caught); return; }                                   // he has seen it coming, or he is too strong: now he pulls
            if (!black()) { hang(caught); return; }
            smashing = caught;
            smashTime = fall = 0;
            smashFrom = ((short[]) enemyX.get(null))[caught];
            smashY = ((short[]) enemyY.get(null))[caught];
            smashTop = Game.num("bc", 0) + 54;
            int x = Game.num("bb", 0), beside = x + (smashFrom >= x ? 30 : -30);          // up beside him, where there is ceiling too
            smashTo = clear(beside, smashTop - 50, smashY - 12) && !clear(beside, smashTop - 62, smashTop - 61) ? beside : smashFrom;
            Game.run("e", caught, 17);
            return;
        }
        int enemy = below();
        if (enemy < 0) return;
        if (!pressed) {                                                                   // the button to press shows above him
            Prompts.offer(wary(enemy) ? strong(enemy) ? "Takedown: he is strong" : "Takedown: he has seen you" : black() ? "Ceiling smash" : "Ceiling takedown", finishButton());
            return;
        }
        Buttons.used();
        target = enemy;
        shot = 0;
        haulX = Game.num("bb", 0);
        haulY = Game.num("bc", 0);
        Body.clings(haulX, haulY);
        Game.run("g", 7);
    }


    // ---- he gets hold of the web and pulls Spider-Man down ------------------------------------------------

    private static final int HOLDS_IT = 330, DOWN_TO_HIM = 300;
    private static int grabbed = -1, grabTime, grabX, grabY, grabFloor;

    /** Does he look out for Spider-Man and still have his strength, or is he one of the big ones? Then he is not pulled up: he pulls. */
    static boolean wary(int i) throws ReflectiveOperationException { return strong(i) || Alarm.alerted(i) && !Fair.low(i); }

    static void grab(int i) throws ReflectiveOperationException {
        grabbed = clockOf(i);
        grabTime = 0;
        haulX = Game.num("bb", 0);
        haulY = Game.num("bc", 0);
        int way = haulX >= placeX(i) ? 1 : -1;
        grabFloor = placeY(i);
        grabX = placeX(i) + way * 36;
        if (!open(placeX(i), grabX, grabFloor) || !ground(grabX, grabFloor)) grabX = placeX(i) - way * 36;
        if (!open(placeX(i), grabX, grabFloor) || !ground(grabX, grabFloor)) grabX = placeX(i);
        grabY = haulY;
        look(i, haulX >= placeX(i) ? 1 : -1);
        Game.run("e", i, 0);
        Alarm.say(i, strong(i) ? "COME HERE!" : "GOT YOU!");
        Game.run("g", 9);
    }

    private static void pulledDown(int ms) throws ReflectiveOperationException {
        grabTime += ms;
        int i = Troopers.find(grabbed);
        if (i < 0 || !alive(i)) { grabbed = -1; Game.setFlag("R", false); Game.run("l", 19); Game.setNum("bk", 19); return; }
        waits(i, 3000);
        if (doing(i) != 0) Game.run("e", i, 0);
        if (kind(i) == 2) Art.still(grabbed, grabTime < HOLDS_IT ? 99 + grabTime / 110 % 2 : 90);
        if (grabTime < HOLDS_IT) { if (Body.hangs()) Body.clings(haulX + grabTime / 40 % 2, haulY); else { Body.hold(); place(haulX, haulY); } return; }
        Game.setFlag("R", false);
        Game.setFlag("S", false);
        Body.hold();
        double part = Math.min(1, (grabTime - HOLDS_IT) / (double) DOWN_TO_HIM), soft = part * part;
        grabY = (int) Math.round(haulY + 50 * Math.min(1, part * 4) + (grabFloor - haulY - 50 * Math.min(1, part * 4)) * soft);
        place((int) Math.round(haulX + (grabX - haulX) * part), Math.min(grabFloor, grabY));
        if (part < 1) return;
        grabbed = -1;
        dust(grabX, grabFloor);
        Game.run("x", SHAKE);
        Game.run("g", 9);
        waits(i, 900);
        knock(60, placeX(i));
    }

    private static final int CATCH = 160, HAUL = LIFT + 420;
    private static int hauling, haulX, haulY;                                              // the red suit pulls someone up to him
    private static Hung hauled;

    private static final int PULL = 230, AGAINST = 110;
    private static int smashing = -1, smashTime, smashFrom, smashTo, smashY, smashTop, fall;

    /** The black suit: the caught enemy is torn up against the ceiling and dropped. */
    private static void smash(int ms) throws ReflectiveOperationException {
        int i = smashing;
        if (i >= enemies.getInt(null) || ((byte[]) enemyMood.get(null))[i] == 9) { smashing = -1; return; }
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null);
        int was = smashTime;
        smashTime += ms;
        ((short[]) enemyWait.get(null))[i] = 3000;
        if (smashTime < PULL) {
            double part = smashTime / (double) PULL;
            part *= part;                                                                 // faster and faster
            ex[i] = (short) Math.round(smashFrom + (smashTo - smashFrom) * part);
            ey[i] = (short) Math.round(smashY + (smashTop - smashY) * part);
            return;
        }
        ex[i] = (short) smashTo;
        if (was < PULL) {                                                                 // against the ceiling
            Game.run("g", 9);
            Game.run("x", SHAKE);
            Blood.splash(smashTo, smashTop - 46, 0, 14, smashY);
            Blood.stain(smashTo, smashTop - 52, 26, 6);
        }
        if (smashTime < PULL + AGAINST) { ey[i] = (short) (smashTop - 3); return; }
        fall += ms;
        int y = smashTop + (int) (fall * fall * .0009);
        if (y < smashY) { ey[i] = (short) y; return; }
        ey[i] = (short) smashY;
        smashing = -1;
        Game.run("g", 9);
        Game.run("e", i, 25);                                                             // he bounces once and stays down
        Game.run("g", i, strong(i) ? 80 : Math.max(80, ((short[]) enemyHealth.get(null))[i]));
        Blood.splash(smashTo, smashY - 8, 0, 8, smashY);
    }

    /** The enemy he could catch from where he hangs, or -1. */
    private static int below() throws ReflectiveOperationException {
        int x = Game.num("bb", 0), y = Game.num("bc", 0), count = enemies.getInt(null), best = -1, level = Game.num("ak", 0);
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null);
        byte[] what = (byte[]) enemyDoing.get(null), mood = (byte[]) enemyMood.get(null);
        for (int i = Game.flag("E", false) ? 1 : 0; i < count && i < ex.length; i++) {
            int across = Math.abs(ex[i] - x), down = ey[i] - y;
            if (across > 45 || down < 75 || down > 300) continue;
            if (what[i] >= 21 && what[i] <= 43 || what[i] == 19 || mood[i] == 9) continue;
            if (level == 4 && i == 3) continue;                                           // someone the story needs
            if (!clear(ex[i], y + 12, ey[i] - 12)) continue;
            boolean better = best < 0 || (wary(i) != wary(best) ? wary(best) : across < Math.abs(ex[best] - x));
            if (better) best = i;
        }
        return best;
    }

    private static boolean clear(int x, int from, int to) throws ReflectiveOperationException {
        byte[] map = (byte[]) tiles.get(null);
        int across = mapWidth.getInt(null);
        for (int y = from; y < to; y += 11) {
            int at = y / TILE * across + x / TILE;
            if (at < 0 || at >= map.length || (map[at] & SOLID) != 0) return false;
        }
        return true;
    }

    private static void hang(int i) throws ReflectiveOperationException {
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null);
        Hung h = new Hung();
        h.x = ex[i];
        h.fromX = h.x;
        h.ceiling = Game.num("bc", 0);
        h.from = ey[i] - 50;                                                              // upside down: his feet are the upper end
        h.to = h.ceiling + Math.max(14, Math.min(44, ey[i] - h.ceiling - 62));
        h.kind = ((byte[]) enemyKind.get(null))[i];
        h.mirrored = (((short[]) enemyFacing.get(null))[i] & 2) == 0;                    // he is turned over on the way up
        keep(h, i);
        hauled = h;
        hauling = HAUL;
        Game.run("g", 9);
        beaten(i);
    }

    /** Pulled off a roof: he hangs from its edge, head down, in a cocoon. */
    static void hangFromEdge(int i, int x, int edge) throws ReflectiveOperationException {
        Hung h = new Hung();
        h.lamp = true;
        h.x = h.fromX = x;
        h.ceiling = edge;
        h.from = edge + 4;
        h.to = edge + 18;
        h.kind = kind(i);
        h.mirrored = !looksRight(i);
        keep(h, i);
        Game.run("g", 9);
        beaten(i);
    }

    /** Kicked against that wall, and the web holds him there (side: 1 = the wall is on his right). */
    static void webToWall(int i, int x, int feet, int wall, int side) throws ReflectiveOperationException {
        Hung h = new Hung();
        h.x = h.fromX = x;
        h.wall = wall;
        h.side = side;
        h.from = feet;
        h.to = feet - 24;
        h.kind = kind(i);
        h.mirrored = side > 0;
        keep(h, i);
        Game.run("g", 9);
        beaten(i);
    }

    /** He was pulled up from below by the web Spider-Man came down on. */
    static void hangUp(int i, int ceiling, int x) throws ReflectiveOperationException {
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null);
        Hung h = new Hung();
        h.x = h.fromX = x;
        h.ceiling = ceiling;
        h.from = h.to = ceiling + 20;
        h.kind = kind(i);
        h.mirrored = !looksRight(i);
        h.time = LIFT - 160;
        keep(h, i);
        beaten(i);
    }

    /** Beaten: the game would take him away now. He stays there instead, on his back, out cold. */
    static void leave(int i) throws ReflectiveOperationException {
        Hung h = new Hung();
        h.x = h.fromX = placeX(i);
        h.from = h.to = placeY(i);
        int floor = Bodies.floor(h.x, h.from - 6);
        if (floor > 0) h.to = floor;
        h.side = COLD;
        h.kind = kind(i);
        h.mirrored = !looksRight(i);
        put(h, i);
        beaten(i);
    }

    private static final int COLD = 4;

    /** For the game he is beaten: its own last step counts him and takes him away. */
    private static void beaten(int i) throws ReflectiveOperationException {
        Game.run("j", i, 9);
        short[] clock = (short[]) clocks.get(canvas), own = (short[]) enemyClock.get(null);
        clock[own[i] * 8 + 3] = 0;
        short[] ey = (short[]) enemyY.get(null);
        energyAt = energyX = ((short[]) enemyX.get(null))[i];
        energyY = ey[i] - 25;
        energyFor = 4;
        ey[i] = 0;
    }

    // ---- throwing and pulling a webbed enemy ------------------------------------------------------

    private static final int WEB_SHOT = 23, NEAREST = 55, FARTHEST = 270, FLIGHT = 340;
    private static int tied = -1, tieTime, side, tiedX, tiedY, tiedFrom, tieX, tieY;                   // which enemy, since when, on which side of him
    private static boolean pulling, pushed, lifting, slamming;
    /** Towards this side (1 right, -1 left) the dazed enemy in front of him can be thrown at others; 0 = no. Read by Input, which sets throwAsked. */
    static volatile int throwSide;
    static volatile boolean throwAsked;

    /** Has the player the game's own sideways blow? Then a direction alone means something too. */
    static boolean blowSideways() {
        boolean[] blows = Game.flags("i");
        return blows != null && blows.length > 5 && blows[5];
    }
    private static int lampX, lampY;

    private static final int LAMP_HOLDS = 3;
    private static final int[][] HOOKS = {{0, 26}, {25, 44}, {-21, 36}};                   // where the next one hangs: beside the light, and how far below it

    /** How many hang there already. */
    private static int onLamp(int x, int y) {
        int n = 0;
        for (Hung h : hung) if (h.side == 0 && h.lamp && h.ceiling == y && Math.abs(h.x - x) < 40) n++;
        return n;
    }

    private static final int LAMP_HEAD = 79;                                               // the game's picture number

    /** Looks for a street lamp an enemy could be hung from; the place of its light goes into lampX and lampY. */
    private static boolean lamp(int enemy) throws ReflectiveOperationException {
        int count = Game.num("bS", 0), best = 1000, x = ((short[]) enemyX.get(null))[enemy], y = ((short[]) enemyY.get(null))[enemy];
        short[] what = (short[]) decoration.get(null), dx = (short[]) decorationX.get(null), dy = (short[]) decorationY.get(null);
        if (what == null || strong(enemy)) return false;
        for (int i = 0; i < count && i < what.length; i++) {
            if (what[i] != LAMP_HEAD) continue;
            int lx = dx[i] - 51, ly = dy[i] - 197, far = Math.abs(lx - x);
            if (far > 170 || far >= best || onLamp(lx, ly) >= LAMP_HOLDS || y - ly < 95 || y - ly > 290 || !clear(lx, ly + 50, y - 12)) continue;
            best = far;
            lampX = lx;
            lampY = ly;
        }
        return best < 1000;
    }

    private static void upTheLamp(int i, int[] hook) throws ReflectiveOperationException {
        Hung h = new Hung();
        h.lamp = true;
        h.x = lampX + hook[0];
        h.fromX = ((short[]) enemyX.get(null))[i];
        h.ceiling = lampY;
        h.from = ((short[]) enemyY.get(null))[i] - 50;
        h.to = lampY + hook[1];
        h.kind = ((byte[]) enemyKind.get(null))[i];
        h.mirrored = (((short[]) enemyFacing.get(null))[i] & 2) == 0;
        keep(h, i);
        beaten(i);
    }

    private static void wallWeb(int ms) throws ReflectiveOperationException {
        int now = Game.num("aX", 0);
        boolean own = Input.ownWeb(), asked = own ? Buttons.web : throwAsked;
        throwAsked = false;
        if (tied >= 0) { throwSide = 0; tie(ms, now); return; }
        int ahead = 0;
        int held = Game.num("bu", -1);
        if (own && now == 24 && Game.flag("X", false) && !Game.flag("Z", false) && held >= 0 && held < count() && canWeb(held) && doing(held) == 17) {       // the web of the game is in his hand, and someone hangs on it
            throwSide = 0;
            grip(held, true);
            return;
        }
        if (own && Buttons.finisher) asked = false;                                       // that is a takedown
        if (own && now != WEB_SHOT && now <= 5 && !Game.flag("R", false) && !Game.flag("X", false) && !Game.flag("al", false)) {       // to throw someone he must have him on his web first
            int one = farWebbed(8, FARTHEST);
            if (one >= 0 && (others(one) || far(one) < NEAREST)) {
                throwSide = 0;
                Prompts.offer("Take hold of him", webButton());
                if (asked) { Buttons.used(); grip(one, false); }
                return;
            }
        }
        boolean ground = (now <= 5 || own && now == 12 || now == 7 || now == WEB_SHOT && lastDoing <= 5) && !Game.flag("R", false);
        if (!ground || Game.flag("X", false) && now != WEB_SHOT || Game.flag("al", false)) { throwSide = 0; return; }
        int x = Game.num("bb", 0);
        short[] ex = (short[]) enemyX.get(null);
        if (now != WEB_SHOT) {                                                            // a dazed one right in front of him, others behind that one
            int front = farWebbed(8, NEAREST), facing = Game.flag("U", false) ? 1 : -1;
            if (!own && front >= 0 && facing * (ex[front] - x) > 0 && behind(ex[front], facing, FLIGHT - 60) >= 0) {
                ahead = facing;
                if (asked && (!own || way() == facing)) { Buttons.used(); throwSide = 0; lifting = slamming = false; begin(front, facing, facing); return; }
                Prompts.offer("Throw at them", facing > 0 ? Prompts.RIGHT : Prompts.LEFT, webButton());
            }
        }
        throwSide = ahead;
        boolean close = Game.num("br", -1) >= 0;                                          // someone within arm's reach: only the throw over the head
        int enemy = farWebbed(close ? 10 : NEAREST, FARTHEST);
        int way = own ? way() : Game.flag("f", false) ? 1 : Game.flag("e", false) ? -1 : 0;
        if (enemy < 0) {                                                                  // nobody webbed: away from someone he still yanks him over
            if (!own || !asked || way == 0 || now == WEB_SHOT || Game.num("ak", 0) == 1 || someoneElse(x, way)) return;
            enemy = ahead(-way, false);
            if (enemy < 0 || far(enemy) < NEAREST || far(enemy) > FARTHEST || strong(enemy)) return;
            Buttons.used();
            Game.run("e", enemy, 17);
            lifting = slamming = false;
            begin(enemy, -way, way);
            return;
        }
        int where = ex[enemy] > x ? 1 : -1;
        boolean other = !own && behind(x, -where, THROW) >= 0;
        if (now != WEB_SHOT) {                                                            // the buttons show above him
            int to = where > 0 ? Prompts.RIGHT : Prompts.LEFT, back = where > 0 ? Prompts.LEFT : Prompts.RIGHT;
            if (!close) Prompts.offer(behind(ex[enemy], where, FLIGHT - 60) >= 0 ? "Throw at them" : "Web to the wall", to, webButton());
            if (other) Prompts.offer("Throw back", back, webButton());
            else if (!close && !someoneElse(x, -where)) Prompts.offer("Yank", back, webButton());
            if (!close && !black() && lamp(enemy)) Prompts.offer("Hang from the lamp", Prompts.UP, webButton());
        }

        if (close && (way != -where || !other)) return;
        if (own ? !Buttons.web : !Game.flag("q", false)) return;
        lifting = Input.upHeld() && !black() && lamp(enemy);
        if (way == 0 && !lifting) return;
        slamming = !lifting && way != where && other;
        if (!lifting && !slamming && way != where && someoneElse(x, way)) return;         // he means the one on the other side
        Buttons.used();
        begin(enemy, where, way);
    }

    // ---- someone on his web: only now he can be thrown -----------------------------------------------------

    private static final int GRIPS = 2600, CATCHES = 130;
    private static int gripped = -1, gripTime, gripX, gripY, gripWay;
    private static boolean throwing, overAsked;

    /** Is there anyone he could be thrown at, on one side or the other? */
    private static boolean others(int i) throws ReflectiveOperationException {
        int x = Game.num("bb", 0), side = placeX(i) > x ? 1 : -1;
        return behind(placeX(i), side, FLIGHT - 60) >= 0 || behind(x, -side, THROW + 60) >= 0 || Whirl.pays(i);
    }

    private static void grip(int i, boolean there) throws ReflectiveOperationException {
        gripped = clockOf(i);
        gripTime = there ? CATCHES : 0;
        gripX = Game.num("bb", 0);
        gripY = Game.num("bc", 0);
        gripWay = way();                                                                  // a direction held since before does not count: it has to be pressed
        overAsked = false;
        Game.setFlag("X", false);
        Game.setNum("bu", -1);
        if (doing(i) != 17) Game.run("e", i, 17);
        Fury.face(placeX(i) >= gripX ? 1 : -1);
        Game.run("g", 7);
        Body.hold();
    }

    private static void lets(boolean stands) throws ReflectiveOperationException {
        gripped = -1;
        if (stands && Game.num("aX", 0) == Venom.HELD) Game.run("l", 0);
    }

    /**
     * He has him. The direction away from him, alone, is the game's own throw: over his head and onto the ground behind him,
     * as its first level teaches it. Everything new needs the web button: with the direction towards him at the others or to
     * the wall, with Down around in a circle, with Up to the lamp, and alone to himself.
     */
    private static void grips(int ms) throws ReflectiveOperationException {
        gripTime += ms;
        int i = Troopers.find(gripped);
        if (i < 0 || !canWeb(i) || Game.num("aX", 0) != Venom.HELD) { lets(true); return; }
        Body.hold();
        place(gripX, gripY);
        waits(i, 3000);
        if (doing(i) != 17) Game.run("e", i, 17);
        int x = gripX, ex = placeX(i), to = ex >= x ? 1 : -1, way = way();
        if (way == -to && gripWay != -to) overAsked = true;                               // pressed just now, as the game itself asks for it
        gripWay = way;
        if (gripTime < CATCHES) return;
        boolean at = behind(ex, to, FLIGHT - 60) >= 0, round = Whirl.pays(i), up = !black() && lamp(i);
        int there = to > 0 ? Prompts.RIGHT : Prompts.LEFT, here = to > 0 ? Prompts.LEFT : Prompts.RIGHT;
        Prompts.offer("Over the head", here);
        Prompts.offer(at ? "Throw at them" : "Web to the wall", there, webButton());
        if (round) Prompts.offer("Swing him round", Prompts.DOWN, webButton());
        if (up) Prompts.offer("Hang from the lamp", Prompts.UP, webButton());
        Prompts.offer("Yank", webButton());
        if (Buttons.web || overAsked) {
            boolean web = Buttons.web;
            Buttons.used();
            boolean circle = web && downHeld() && round, lift = web && Input.upHeld() && up;
            boolean over = !circle && !lift && (overAsked || way == -to);                  // away from him, with the web button or without it
            boolean yank = !circle && !lift && !over && way != to;
            overAsked = false;
            if (!yank && strong(i)) {                                                     // too heavy and too strong: he tears himself free, but it costs him something
                Alarm.torn(i);
                Alarm.say(i, "HA!");
                Game.run("e", i, 22);
                Game.run("g", i, 25);
                lets(true);
                return;
            }
            gripped = -1;
            if (circle) { Whirl.begin(i); return; }
            if (over) { overHead(i); return; }
            lifting = lift;
            slamming = false;
            throwing = !lift && way == to && at;
            begin(i, to, lift || throwing || way == to ? to : -to);
            return;
        }
        if (gripTime > GRIPS) lets(true);
    }

    /** The web flies out to him; what follows is in tie(). */
    private static void begin(int enemy, int where, int way) throws ReflectiveOperationException {
        short[] ex = (short[]) enemyX.get(null);
        tied = enemy;
        tieTime = 0;
        side = where;
        pulling = !lifting && way != where;
        if (way != where) throwing = false;
        pushed = false;
        tieX = Game.num("bb", 0);
        tieY = Game.num("bc", 0);
        tiedFrom = tiedX = ex[enemy];
        tiedY = ((short[]) enemyY.get(null))[enemy];
        Game.setFlag("U", side > 0);
        Game.setNum("bo", side > 0 ? 0 : 2);
        Game.run("l", WEB_SHOT);
        Game.setNum("bk", 0);
        pose(23, 0);
        noWeb();
        Game.run("g", 7);
    }

    /** The nearest enemy wrapped in web who is out of arm's reach, or -1. */
    private static int farWebbed() throws ReflectiveOperationException { return farWebbed(NEAREST, FARTHEST); }

    private static int farWebbed(int nearest, int farthest) throws ReflectiveOperationException {
        int x = Game.num("bb", 0), y = Game.num("bc", 0), count = enemies.getInt(null), best = -1, level = Game.num("ak", 0);
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null);
        boolean[] webbed = (boolean[]) enemyWebbed.get(null);
        byte[] mood = (byte[]) enemyMood.get(null);
        if (ex == null || webbed == null || mood == null) return -1;
        for (int i = Game.flag("E", false) ? 1 : 0; i < count && i < ex.length; i++) {
            int far = Math.abs(ex[i] - x);
            if (!webbed[i] || mood[i] != 8 || far < nearest || far > farthest || Math.abs(ey[i] - y) > 30) continue;
            if (level == 4 && i == 3) continue;                                           // someone the story needs
            if (best >= 0 && far >= Math.abs(ex[best] - x) || !open(x, ex[i], Math.min(y, ey[i]))) continue;
            best = i;
        }
        return best;
    }

    /** An enemy on that side near enough for another one to be thrown into him, or -1. */
    private static int behind(int x, int way, int farthest) throws ReflectiveOperationException {
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null);
        byte[] mood = (byte[]) enemyMood.get(null), what = (byte[]) enemyDoing.get(null);
        int y = Game.num("bc", 0);
        for (int i = Game.flag("E", false) ? 1 : 0, n = enemies.getInt(null); i < n && i < ex.length; i++) {
            int ahead = way * (ex[i] - x);
            if (ahead < 10 || ahead > farthest || Math.abs(ey[i] - y) > 30 || mood[i] == 9 || what[i] >= 21 && what[i] <= 43) continue;
            if (open(x, ex[i], Math.min(y, ey[i]))) return i;
        }
        return -1;
    }

    private static final int THROW = 150;

    /** The game's own throw over the head; whoever the thrown one meets is knocked over too (see e.f). */
    private static void overHead(int i) throws ReflectiveOperationException {
        short[] ex = (short[]) enemyX.get(null);
        boolean right = Game.num("bb", 0) < ex[i];
        ((short[]) enemyFacing.get(null))[i] = (short) (right ? 0 : 2);
        Game.setNum("bu", i);
        Game.setNum("bv", -1);
        Game.run("e", i, 35);
        boolean[] over = Game.flags("b");
        if (over != null && i < over.length) over[i] = true;
        Game.setNum("cd", ex[i] - 25);
        Game.setNum("ce", ((short[]) enemyY.get(null))[i] - 50);
        Game.setNum("cf", 50);
        Game.setNum("cg", 50);
        Game.setFlag("ah", !right);
        noWeb();
        Game.setFlag("al", true);
        Game.setFlag("U", !right);
        Game.setNum("bo", right ? 2 : 0);
        Game.run("l", 34);
        Game.setNum("bk", 0);
    }

    /** An enemy on his feet on that side, near enough to be shot at. */
    private static boolean someoneElse(int x, int way) throws ReflectiveOperationException {
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null);
        byte[] mood = (byte[]) enemyMood.get(null);
        for (int i = 0, n = enemies.getInt(null); i < n && i < ex.length; i++) {
            int ahead = way * (ex[i] - x);
            if (ahead > 0 && ahead < 220 && Math.abs(ey[i] - Game.num("bc", 0)) < 30 && mood[i] != 8 && mood[i] != 9) return true;
        }
        return false;
    }

    /** No wall between two places at the height of his chest. */
    static boolean open(int from, int to, int y) throws ReflectiveOperationException {
        byte[] map = (byte[]) tiles.get(null);
        int across = mapWidth.getInt(null), way = to >= from ? 1 : -1;
        for (int column = from / TILE; way * (to / TILE - column) >= 0; column += way) {
            int at = (y - 30) / TILE * across + column;
            if (y < 30 || at < 0 || at >= map.length || (map[at] & SOLID) != 0) return false;
        }
        return true;
    }

    private static void tie(int ms, int now) throws ReflectiveOperationException {
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null);
        byte[] mood = (byte[]) enemyMood.get(null);
        boolean still = now == WEB_SHOT;                                                  // he has not been hit meanwhile
        if (tied >= enemies.getInt(null) && !(lifting && pushed) || mood[Math.min(tied, mood.length - 1)] == 9 && !(lifting && pushed) || !still && !pushed) { tied = -1; return; }
        tieTime += ms;
        if (!(lifting && pushed)) ((short[]) enemyWait.get(null))[tied] = 3000;           // he does not break free on the way
        if (still) {
            noWeb();
            Art.pose(Art.NOBODY);                                                         // he is drawn with joints, see Body; and he stays where he is
            place(tieX, tieY);
        }
        if (tieTime < SHOT + 50) return;                                                  // the web is on its way
        int t = tieTime - SHOT - 50, x = Game.num("bb", 0);
        if (lifting) {
            if (!pushed) {
                if (Alarm.tears(tied)) {
                    Alarm.torn(tied);
                    tied = -1;
                    if (still) Game.run("l", 0);
                    return;
                }
                pushed = true;
                upTheLamp(tied, HOOKS[onLamp(lampX, lampY)]);
                for (int i = Game.flag("E", false) ? 1 : 0; i < enemies.getInt(null) && onLamp(lampX, lampY) < LAMP_HOLDS; i++) {        // the other webbed ones go up with him
                    if (i == tied || !((boolean[]) enemyWebbed.get(null))[i] || mood[i] != 8 || strong(i) || Alarm.tears(i) || Math.abs(ex[i] - lampX) > 190 || ey[i] < 0 || Math.abs(ey[i] - tiedY) > 30
                            || Game.num("ak", 0) == 4 && i == 3) continue;
                    upTheLamp(i, HOOKS[onLamp(lampX, lampY)]);
                }
                Game.run("g", 9);
            }
            if (still && t < LIFT) return;                                                // he holds the web until the enemy is up
            tied = -1;
            if (still) Game.run("l", 0);
            return;
        }
        if (pulling) {
            double way = Math.min(1, t / 300.0);
            way = way * way * (3 - 2 * way);                                              // soft start, soft end
            int to = x + side * 42;
            tiedX = (int) Math.round(tiedFrom + (to - tiedFrom) * way);
            if (side * (tiedX - tiedFrom) > 0) tiedX = tiedFrom;
            ex[tied] = (short) tiedX;
            ey[tied] = (short) (tiedY - Math.round(12 * Math.sin(way * Math.PI)));
            bowl(tied, -side);                                                            // whoever stands in between
            if (way < 1) return;
            ey[tied] = (short) tiedY;
            if (slamming && still) {
                int thrown = tied;
                tied = -1;
                overHead(thrown);
                return;
            }
            Game.run("e", tied, 18);                                                      // dazed, right in front of him
            ((short[]) enemyWait.get(null))[tied] = 2500;
            Game.run("g", 9);
            tied = -1;
            Game.run("l", 0);
            return;
        }
        if (!pushed) {
            pushed = true;
            Game.run("g", 9);
            ((short[]) enemyFacing.get(null))[tied] = (short) (side > 0 ? 2 : 0);         // his back to the wall
        }
        if (throwing && still && t > 130) { Body.follow(side); still = false; }            // he has let go of the web
        if (still && t > 420) Game.run("l", 0);
        int step = Math.max(1, Math.min(650, 350 + t * 3) * ms / 1000), front = tiedX + side * 24;
        for (int go = 0; go < step; go++) {
            if (!wallAt(front + side * (go + 1))) continue;
            boolean stuck = stick(tied, tiedX + side * go, front + side * go);
            tied = -1;
            if (stuck && still && Game.num("aX", 0) == WEB_SHOT) { sprayed = hung.get(hung.size() - 1); spraying = SPRAY; return; }
            if (still && Game.num("aX", 0) == WEB_SHOT) { Game.run("l", 0); }
            return;
        }
        tiedX += side * step;
        ex[tied] = (short) tiedX;
        ey[tied] = (short) (tiedY - Math.round(14 * Math.sin(Math.min(1, t / 400.0) * Math.PI / 2)));
        boolean met = bowl(tied, side);
        if (!(throwing && met) && Math.abs(tiedX - tiedFrom) < FLIGHT && tiedX > Game.num("au", 0) + 30 && tiedX < Game.num("av", 1 << 20) - 30) return;
        ey[tied] = (short) tiedY;                                                         // no wall near: he lands on the floor
        Game.run("e", tied, 38);
        Game.run("g", tied, throwing ? 50 : 40);
        Blood.splash(tiedX, tiedY - 12, side, 5, tiedY);
        tied = -1;
        throwing = false;
        if (still && Game.num("aX", 0) == WEB_SHOT) Game.run("l", 0);
    }

    /** A wall there, from the knees to the chest of the one who flies? */
    private static boolean wallAt(int x) throws ReflectiveOperationException {
        byte[] map = (byte[]) tiles.get(null);
        int across = mapWidth.getInt(null);
        for (int up = 12; up <= 41; up += 14) {
            int at = (tiedY - up) / TILE * across + x / TILE;
            if (x < 0 || tiedY < up || at >= map.length || (map[at] & SOLID) == 0) return false;
        }
        return true;
    }

    /** Whoever stands in the way is knocked over; the big ones only reel. True: he has met someone. */
    private static boolean bowl(int flying, int side) throws ReflectiveOperationException {
        boolean met = false;
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null), facing = (short[]) enemyFacing.get(null);
        byte[] what = (byte[]) enemyDoing.get(null), mood = (byte[]) enemyMood.get(null);
        if (Hurl.smash(tiedX, tiedY, side)) Game.run("g", flying, 25);                     // a bench or a crate in the way: it breaks, and it hurts
        for (int i = Game.flag("E", false) ? 1 : 0, n = enemies.getInt(null); i < n && i < ex.length; i++) {
            if (i == flying || Math.abs(ex[i] - tiedX) > 28 || Math.abs(ey[i] - tiedY) > 25) continue;
            if (what[i] >= 21 && what[i] <= 43 || what[i] == 19 || mood[i] == 9) continue;
            if (what[i] == 22 || what[i] == 23) { met = true; continue; }                  // he has had it already
            facing[i] = (short) (side > 0 ? 2 : 0);
            boolean stands = strong(i);
            Game.run("e", i, stands ? 22 : 38);
            Game.run("g", i, stands ? 25 : throwing ? 50 : 40);
            Game.run("g", 9);
            Blood.splash(ex[i], ey[i] - 34, side, 5, ey[i]);
            met = true;
        }
        return met;
    }

    private static boolean stick(int i, int x, int wall) throws ReflectiveOperationException {
        Game.run("g", 9);
        Game.run("x", 120);
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null);
        ex[i] = (short) x;
        boolean hard = black();
        if (hard) {                                                                       // the wall takes his strength, then the web holds him there
            Blood.splash(wall - side * 4, tiedY - 42, -side, 14, tiedY);
            Blood.stain(wall - side * 2, tiedY - 40, 5, 26);
        }
        boolean tears = !hard && Alarm.tears(i);
        if (hard && strong(i)) {
            ey[i] = (short) tiedY;
            ((short[]) enemyFacing.get(null))[i] = (short) (side > 0 ? 2 : 0);
            Game.run("e", i, 38);
            Game.run("g", i, 80);
            return false;
        }
        if (tears || !hard && strong(i)) {                                                // the big ones must be worn down first
            ey[i] = (short) tiedY;
            if (tears) Alarm.torn(i);
            Game.run("e", i, 38);
            Game.run("g", i, 60);
            return false;
        }
        Hung h = new Hung();
        h.x = x;
        h.wall = wall;
        h.side = side;
        h.from = ey[i];
        h.to = tiedY - 24;
        h.kind = ((byte[]) enemyKind.get(null))[i];
        h.mirrored = side > 0;
        keep(h, i);
        beaten(i);
        return true;
    }

    private static final int SPRAY = 760, EVERY = 130, FLIES = 90, BALLS = 5;
    private static int spraying;                                                           // two hands full of web onto the one who sticks to the wall
    private static Hung sprayed;

    private static void spray(int ms) throws ReflectiveOperationException {
        int was = spraying;
        spraying -= ms;
        if (Game.num("aX", 0) != WEB_SHOT) { spraying = 0; return; }
        noWeb();
        Art.pose(Art.NOBODY);
        place(tieX, tieY);
        if ((SPRAY - was) / EVERY != (SPRAY - spraying) / EVERY && (SPRAY - spraying) / EVERY < BALLS) Game.run("g", 7);
        if (spraying <= 0 || spraying < SPRAY - 200 && (Buttons.hands() || Buttons.dodge || Input.jumpWaits())) { spraying = 0; Game.run("l", 0); }      // he hangs there for good: the rest of the web is only for show
    }

    /** Someone flies on from here: into the next ones, or to the wall (see Whirl). */
    static void flyOn(int i, int way, int x) throws ReflectiveOperationException {
        tied = i;
        side = way;
        tieTime = SHOT + 200;
        tiedX = tiedFrom = x;
        tiedY = Game.num("bc", 0);
        tieX = Game.num("bb", 0);
        tieY = tiedY;
        pulling = lifting = slamming = false;
        pushed = true;
        ((short[]) enemyFacing.get(null))[i] = (short) (way > 0 ? 2 : 0);
        Game.run("e", i, 17);
    }

    private static void keep(Hung h, int i) throws ReflectiveOperationException {
        Alarm.seen(i, h.fromX != 0 ? h.fromX : h.x, h.side == 1 || h.side == -1 ? h.from : placeY(i));
        put(h, i);
    }

    private static void put(Hung h, int i) throws ReflectiveOperationException {
        h.clock = CLOCKS + next;
        next = (next + 1) % 60;
        Game.startClock(h.clock, ((int[]) looks.get(null))[h.kind], 17);                  // 17 = wrapped in web
        Troopers.same(h.clock, clockOf(i));
        Art.still(h.clock, h.side >= 3 ? (h.kind == 2 ? 122 : 105) : h.kind == 2 ? 17 : 16);                                        // straight, his arms at his sides, his legs together
        if (hung.size() >= 60) hung.remove(0);
        hung.add(h);
    }

    /** Stuck to a wall: the game's net behind him, its threads around him, and its strings from him to the wall. */
    private static void drawStuck(Graphics g, Hung h, int left, int top) {
        double in = Math.min(1, h.time / 160.0), spun = Body.grown(h.time, EVERY, FLIES, BALLS);              // the web grows with every ball that hits him
        int feet = (int) Math.round(h.from + (h.to - h.from) * in) - top, x = h.x - left, wall = h.wall - left, s = h.side, since = h.time % 4200;
        int shake = h.time < 260 ? (h.time / 40 & 1) * 2 : since < 320 && h.time > 4000 ? since / 45 & 1 : 0;      // the blow; later he pulls at it now and then
        x -= s * shake;
        if (spun > 0) {                                                                   // the great net on the wall, behind all of him
            double size = .35 + .65 * spun;
            Webs.put(g, Webs.NET, x + s * 2, feet - 27, 1.55 * size, 1.9 * size, 0);
        }
        int[][] threads = {{-70, -42}, {-48, -36}, {-8, -22}, {12, -10}};
        for (int[] one : threads) Webs.string(g, x - s * 4, feet + one[1], (int) (x + (wall - x) * Math.max(.3, spun)), (int) (feet + one[1] + (one[0] - one[1]) * spun));
        Game.drawPerson(g, h.kind, h.clock, x, feet, h.mirrored ? 2 : 0, false);
        Webs.wraps(g, x, feet, spun, false, 0);
        if (spun < .4) return;
        Webs.string(g, x - s * 11, feet - 37, wall, feet - 58);
        Webs.string(g, x - s * 11, feet - 25, wall, feet - 24);
        Webs.string(g, x - s * 10, feet - 14, wall, feet + 4);
    }

    // ---- teaching them, in the game's own talk box --------------------------------------------------

    private static int quiet = 4000;                                           // since the last lesson, or since the level began

    private static void teach(int ms) throws ReflectiveOperationException {
        int now = Game.num("aX", 0), level = Game.num("ak", 0);
        if (Game.num("U", 0) != 0 || !Game.hintsOn()) return;
        if (tiles.get(null) != lessonIn) { lessonIn = tiles.get(null); quiet = 4000; }
        if (Sense.danger() && Input.ownWeb() && !Options.taught("sendback")) {
            lesson("sendback", "Spider-sense!  A rocket or a bomb is flying at you.  Press ± when it is close: he webs it, swings it around and sends it back.  On a wall or a ceiling ± makes him leap clear of it.");
            return;
        }
        if (quiet > 0) { quiet -= ms; return; }
        if (level == 1 || busy() || target >= 0) return;                                  // level 1 is the game's own lesson
        boolean under = Game.flag("R", false) && Game.flag("S", false) && (now == 0 || now == 2);
        if (black() && !Options.taught("smash") && under && below() >= 0) {
            lesson("smash", "Ceiling smash:  an enemy is below you.  Press ±"
                    + " to tear him up against the ceiling.  The black suit shows no mercy.");
        } else if (!black() && !Options.taught("hang") && under && below() >= 0) {
            lesson("hang", "Ceiling takedown:  an enemy is below you.  Press ±"
                    + " to web him, pull him up and leave him hanging.");
        } else if (!black() && !Options.taught("wrap") && showPound) {
            lesson("wrap", "This enemy is dazed.  Press ± to web him up and leave him for the police.");
        } else if (black() && !Options.taught("wallsmash") && now <= 1 && !Game.flag("R", false) && Game.num("br", -1) < 0 && farWebbed() >= 0) {
            boolean right = ((short[]) enemyX.get(null))[farWebbed()] > Game.num("bb", 0);
            lesson("wallsmash", "This enemy is webbed.  In the black suit hold " + (right ? 'µ' : '´') + " and press ± to smash him into the next wall and leave him in the web there.  Hold "
                    + (right ? '´' : 'µ') + " and press ± to pull him to you.");
        } else if (black() && !Options.taught("pound") && showPound) {
            lesson("pound", "Ground pound:  this enemy is dazed.  Hold ³ and press ±"
                    + " to slide under him, trip him and slam down on him.");
        } else if (!black() && !Options.taught("wall") && now <= 1 && !Game.flag("R", false) && Game.num("br", -1) < 0 && farWebbed() >= 0) {
            int enemy = ((short[]) enemyX.get(null))[farWebbed()];
            boolean right = enemy > Game.num("bb", 0);
            char to = right ? '\u00B5' : '\u00B4', back = right ? '\u00B4' : '\u00B5';
            lesson("wall", "This enemy is webbed.  Hold " + to + " and press \u00B1 to web him to the next wall.  Hold " + back
                    + " and press \u00B1 to pull him to you.");
        } else if (Input.ownWeb() && !Options.taught("combo") && Options.taught("slam") && Buttons.hits() == 0 && now <= 1 && !Game.flag("R", false) && someoneNear()) {
            lesson("combo", "Combos:  press " + punchName() + " twice and then ± to web him in the face.  After three hits ± sends him to the next wall, after four over your head.");
        } else if (Input.ownWeb() && !Options.taught("hurl") && level > 1 && Hurl.near() && someoneNear()) {
            lesson("hurl", "Benches, crates and bins are weapons too.  Stand beside one and press ± to web it, swing it over your head and throw it.");
        } else if (!black() && Input.ownWeb() && !Options.taught("blast") && Options.taught("wrap") && Blast.crowd() && now <= 1) {
            lesson("blast", "Web blast:  press ± to web everyone around you at once.  The WEB bar must be full; it fills up again by itself.");
        } else if (black() && Input.ownWeb() && !Options.taught("spikes") && now <= 1 && !Game.flag("R", false) && someoneNear()) {
            lesson("spikes", "Venom spikes:  jump, and in the air press ±." + "  A web pulls you down, your fist hits the floor, and black spikes shoot up through everyone near you.  The suit needs some seconds before you can do it again.");
        } else if (black() && Input.ownWeb() && !Options.taught("burst") && Options.taught("spikes") && now <= 1 && !Game.flag("R", false) && someoneNear()) {
            lesson("burst", "Spike burst:  press ± to web everyone near you, pull them in and let the black suit burst into spikes.");
        } else if (black() && Input.ownWeb() && !Options.taught("rage") && Fury.full() && now <= 1 && !Game.flag("R", false)) {
            lesson("rage", "The rage bar is full.  Hold \u00B4 or \u00B5 and press ± when enemies are around you: every blow hits all of them.  Afterwards he is out of breath, and the suit takes some of his health.");
        } else if (Input.ownWeb() && !Options.taught("grip") && now <= 1 && !Game.flag("R", false) && farWebbed(8, FARTHEST) >= 0 && others(farWebbed(8, FARTHEST))) {
            boolean right = placeX(farWebbed(8, FARTHEST)) > Game.num("bb", 0);
            lesson("grip", "To throw an enemy, take hold of him first:  web him and press ±.  While he hangs on your web press " + (right ? '´' : 'µ') + " alone to throw him over your head, or hold " + (right ? 'µ' : '´')
                    + " and press ± to throw him at the others, or ³ and ± to swing him round.  The big ones are too heavy until they are worn down.");
        } else if (Input.ownWeb() && !Options.taught("feet") && now <= 1 && !Game.flag("R", false) && Roots.one() >= 0) {
            lesson("feet", "This one is too strong for a takedown.  Hold ³ and press ± to web his feet to the ground.  He cannot move while the web holds:  hit him until half his strength is gone, then everything works on him.");
        } else if (Input.ownWeb() && !Options.taught("sling") && now <= 1 && !Game.flag("R", false) && Hurl.slings()) {
            lesson("sling", "Leap and sling:  press " + (Game.flag("U", false) ? 'µ' : '´') + " twice quickly to leap, and in the leap press ±.  He webs the nearest bench, crate or bin, swings it along and slings it at whoever is ahead.");
        } else if (Input.ownWeb() && !Options.taught("perch") && under && Perch.room()) {
            lesson("perch", "There is a lot of room below.  Press ³ and ± to let yourself down on your web, and " + Input.label("takedown") + " when an enemy is close enough.  Do not stay in sight for long: whoever sees you shoots the web.");
        } else if (!black() && !Options.taught("lamp") && Options.taught("wall") && now <= 1 && !Game.flag("R", false) && Game.num("br", -1) < 0
                && farWebbed() >= 0 && lamp(farWebbed())) {
            lesson("lamp", "There is a street lamp near this webbed enemy.  Hold \u00B2 and press \u00B1 to hang him from it.");
        } else if (!Options.taught("slam") && now <= 1 && !Game.flag("R", false) && someoneNear()) {
            String jump = Input.label("jump");
            lesson("slam", "Enemies close by?  Jump (" + (jump.isEmpty() || Input.hintKind().equals("original") ? "\u00B2" : jump)
                    + "), then hold \u00B3 and press \u00B1 to slam down on the one below you.");
        }
    }

    private static String punchName() {
        String a = Input.label("action");
        return a.isEmpty() ? "the punch button" : a;
    }

    private static Object lessonIn;

    private static boolean someoneNear() throws ReflectiveOperationException {
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null);
        byte[] mood = (byte[]) enemyMood.get(null);
        int x = Game.num("bb", 0), y = Game.num("bc", 0);
        if (Game.flag("E", false) || ex == null) return false;
        for (int i = 0, n = enemies.getInt(null); i < n && i < ex.length; i++) {
            int far = Math.abs(ex[i] - x);
            if (far > 60 && far < 170 && Math.abs(ey[i] - y) < 30 && mood[i] != 9) return true;
        }
        return false;
    }

    private static void lesson(String name, String text) {
        if (!Skills.lessonOpen(name)) return;
        quiet = 15_000;
        boolean finishes = name.equals("smash") || name.equals("hang") || name.equals("wrap") || name.equals("pound");
        String button = Input.label(!Input.ownWeb() ? "action" : name.equals("burst") || name.equals("rage") || name.equals("blast") || name.equals("spikes") ? "special" : name.equals("hurl") || finishes ? "takedown" : "web");
        if (Game.tell(Input.hintKind().equals("original") || button.isEmpty() ? text : text.replace("±", button))) {
            Options.teach(name);
        }
    }

    private static void drawHung(Graphics g, int left, int top) {
        if (target >= 0) {                                                                // both webs on their way down
            try {
                Body.cling(g, left, top, ((short[]) enemyX.get(null))[target] - left, ((short[]) enemyY.get(null))[target] - 34 - top, shot / (double) CATCH, 0, 9);
            } catch (ReflectiveOperationException | RuntimeException e) {
                target = -1;
            }
        } else if (hauling > 0 && hauled != null) {
            Hung h = hauled;
            double up = Math.min(1, h.time / (double) LIFT);
            up = 1 - (1 - up) * (1 - up);
            Body.cling(g, left, top, h.fromX + (h.x - h.fromX) * up - left, h.from + (h.to - h.from) * up + 8 - top, 1, h.time + 1, 7);
        }
        for (Hung h : hung) {
            if (h.x - left < -80 || h.x - left > 1200) continue;
            if (h.side >= 3) continue;                                                    // under everyone's feet, see floor
            if (h.side != 0) { drawStuck(g, h, left, top); continue; }
            double up = Math.min(1, h.time / (double) LIFT);
            up = 1 - (1 - up) * (1 - up);                                                 // fast first, then slower
            double feet = h.from + (h.to - h.from) * up, over = h.fromX + (h.x - h.fromX) * up;
            // he struggles now and then; each time the bundle swings and comes to rest again
            int since = h.time % 4200;
            double swing = (.05 + .16 * Math.exp(-h.time / 1300.0) + .07 * Math.exp(-since / 500.0)) * Math.sin(h.time / 300.0) * up;
            boolean pulls = h == hauled && hauling > 0;                                   // both webs are still in his hands
            int rope = (int) Math.round(feet) - h.ceiling;
            double hangX = over - Math.sin(swing) * rope, hangY = h.ceiling + Math.cos(swing) * rope;
            double held = pulls ? Math.max(0, (h.time - LIFT) / 200.0) : h.lamp ? h.time / 200.0 : 1;
            if (held > 0) {
                Webs.string(g, h.x - left, h.ceiling - top, (int) Math.round(hangX) - left, (int) Math.round(hangY) + 6 - top);
                Webs.net(g, h.x - left, h.ceiling - top + 5, 2, Math.min(1, held));
            }
            double grown = Math.max(0, Math.min(1, h.time / (LIFT + 250.0)));             // round after round, the threads close around him all the way up
            java.awt.image.BufferedImage own = Cocoon.picture();
            if (own != null && grown >= 1) { g.hang(own, hangX - left, hangY - top, Cocoon.WIDE, Cocoon.HIGH, swing); continue; }
            java.awt.image.BufferedImage body = g.render(BODY, BODY, on -> {
                Game.drawPerson(on, h.kind, h.clock, BODY / 2, 6, 1 | (h.mirrored ? 2 : 0), false);
                Webs.wraps(on, BODY / 2, 6, grown, true, 0);
            });
            double rest = Math.max(0, 1 - h.time / 260.0), turned = swing + rest * rest * (3 - 2 * rest) * Math.PI;         // his feet are pulled away, he turns over
            double midX = hangX - left - Math.sin(swing) * 25, midY = hangY - top + Math.cos(swing) * 25;
            g.hang(body, midX + Math.sin(turned) * 31, midY - Math.cos(turned) * 31, BODY, BODY, turned);
        }
    }

    /** Who lies on the floor is drawn before everyone who walks there. */
    static void drawFloor(Graphics g, int left, int top) {
        for (Hung h : hung) {
            if (h.side < 3 || h.x - left < -80 || h.x - left > 1200) continue;
            if (h.side == 3) { drawDown(g, h, left, top); continue; }
            int y = (int) Math.min(h.to, h.from + h.time * (double) h.time * .0007);       // whatever is left of his fall
            Game.drawPerson(g, h.kind, h.clock, h.x - left, y - top, h.mirrored ? 2 : 0, false);
        }
    }

    private static final int BODY = 74;

    /** On his back, the game's own web from him to the floor; he pulls at it now and then. */
    private static void drawDown(Graphics g, Hung h, int left, int top) {
        int since = h.time % 3600, x = h.x - left, feet = h.from - top, shake = since < 420 && h.time > 900 ? since / 45 & 1 : 0;
        Game.drawPerson(g, h.kind, h.clock, x + shake, feet, h.mirrored ? 2 : 0, false);
        down(g, x + shake, feet, Math.min(1, h.time / 300.0));
    }

    /** The web over someone who lies there: the one the game itself spreads on the ground, nothing else. grown 0 to 1. */
    static void down(Graphics g, int x, int feet, double grown) {
        if (grown <= 0) return;
        double size = grown >= 1 ? 1 : .4 + .6 * grown + .12 * Math.sin(grown * Math.PI);
        Webs.put(g, Webs.NET, x, feet - 3, 1.5 * size, 1.15 * size, 0);
    }

    // ---- what is seen -----------------------------------------------------------------------------

    public static boolean drawing() {
        if (Ruin.lost()) return true;
        if (Game.num("U", 0) != 0) return Game.playing() && (!hung.isEmpty() || Blood.any()) && !Game.flag("P", false);
        return Game.playing() && (stuckFor > 0 || Skills.shown() || Gentle.drawing() || WallTake.drawing() || Suit.busy() || Suit.says() || Combos.drawing() || Roots.drawing() || Flips.drawing() || Perch.busy() || gripped >= 0 || grabbed >= 0 || Sense.drawing() || Venom.drawing() || Dance.busy() || Suplex.busy() || Air.drawing() || Hurl.drawing() || Blast.busy() || Body.busy() || Whirl.busy() || Foes.drawing() || Disarm.drawing() || Bosses.drawing() || Hurl.street() || hauling > 0 || spraying > 0 || Alarm.drawing() || Fury.drawing() || Rockets.drawing() || Chiefs.drawing() || Blood.any() || wrapping >= 0 || smashing >= 0 || phase != NONE || sinceHit < WAVE || target >= 0 || tied >= 0 || !hung.isEmpty());
    }

    /** Drawn over the finished picture: the web to the ground, and the dust that runs along the floor. */
    /** Called after every picture, by the checks only. */
    public static Runnable after;

    /** The picture is finished. */
    public static void drawn() { Glide.over(); }

    public static void draw(Graphics g) {
        int left = Game.num("ac", 0), top = Game.num("ad", 0);
        g.setClip(0, 0, g.getClipWidth(), g.getClipHeight() - 26);                        // not over the bar at the bottom
        if (Ruin.lost()) { Ruin.over(g); return; }
        if (Game.num("U", 0) != 0) {                                                      // a talk box lies over the top of the picture
            int box = Math.max(0, Game.num("db", 0) + 1);
            g.setClip(0, box, g.getClipWidth(), Math.max(0, g.getClipHeight() - box));
            Blood.draw(g, left, top);
            drawHung(g, left, top);
            return;
        }
        if (Ruin.on()) { Ruin.draw(g, left, top); return; }                               // nothing of the level is left
        Hurl.under(g);
        Blood.draw(g, left, top);
        drawHung(g, left, top);
        Skills.draw(g);
        if (Disarm.drawing()) Disarm.draw(g, left, top);
        if (Foes.drawing()) Foes.draw(g, left, top);
        if (Bosses.drawing()) Bosses.draw(g, left, top);
        if (Rockets.drawing()) Rockets.draw(g, left, top);
        if (Chiefs.drawing()) Chiefs.draw(g, left, top);
        if (Hurl.drawing()) Hurl.draw(g, left, top);
        if (Blast.busy()) Blast.draw(g, left, top);
        if (Body.busy()) Body.draw(g, left, top);
        if (Whirl.busy()) Whirl.draw(g, left, top);
        if (Alarm.drawing()) Alarm.draw(g, left, top);
        if (Venom.drawing()) Venom.draw(g, left, top);
        if (Fury.drawing()) Fury.draw(g, left, top);
        if (Dance.busy()) Dance.draw(g, left, top);
        if (Suit.busy()) Suit.draw(g, left, top);
        if (gripped >= 0) {                                                               // he stands with the web in both hands, the other one hangs on it
            try {
                int i = Troopers.find(gripped);
                if (i >= 0) {
                    int tx = placeX(i) - left, ty = placeY(i) - 28 - top, mx = gripX - left, feet = gripY - top, far = Math.abs(tx - mx);
                    double low = far > 60 ? 60.0 / far : 1;
                    int[] hand = Body.swings(g, mx, feet, (tx - mx) * low, -42 + (ty - feet + 42) * low, .35 + .08 * Math.sin(gripTime / 90.0), false);
                    Webs.shot(g, hand[0], hand[1], tx - Integer.signum(tx - mx) * 6, ty, gripTime / (double) CATCHES);
                    if (gripTime >= CATCHES) Webs.wraps(g, tx, placeY(i) - top, Math.min(1, (gripTime - CATCHES + 60) / 200.0), false, 0);
                }
            } catch (ReflectiveOperationException | RuntimeException e) { gripped = -1; }
        }
        if (Perch.busy()) Perch.draw(g, left, top);
        if (grabbed >= 0) {                                                               // the web between the two
            try {
                int i = Troopers.find(grabbed);
                if (i >= 0) {
                    int hx = placeX(i) - left, hy = placeY(i) - 36 - top;
                    if (grabTime < HOLDS_IT && Body.hangs()) Body.cling(g, left, top, hx, hy, 1, grabTime + 1, 5);
                    else Body.pulled(g, Game.num("bb", 0) - left, Game.num("bc", 0) - top, hx, hy);
                }
            } catch (ReflectiveOperationException | RuntimeException e) { grabbed = -1; }
        }
        if (Flips.drawing()) Flips.draw(g, left, top);
        if (WallTake.drawing()) WallTake.draw(g, left, top);
        if (Roots.drawing()) Roots.draw(g, left, top);
        if (Combos.drawing()) Combos.draw(g, left, top);
        if (Gentle.drawing()) Gentle.draw(g, left, top);
        Suit.drawNote(g);
        if (Suplex.busy()) Suplex.draw(g, left, top);
        if (Air.drawing()) Air.draw(g, left, top);
        if (Sense.drawing()) Sense.draw(g, left, top);
        if (smashing >= 0 && smashTime < PULL + AGAINST) {                                // the two webs that tear him up
            try {
                Body.cling(g, left, top, ((short[]) enemyX.get(null))[smashing] - left, ((short[]) enemyY.get(null))[smashing] - 40 - top, 1, smashTime + 1, 7);
            } catch (ReflectiveOperationException | RuntimeException e) {
                smashing = -1;
            }
        }
        if (stuckFor > 0 && !Combos.shooting()) {                                          // the web that has just stuck someone to the floor, a wall or a ceiling
            int[] at = stuckAt();
            int mx = Game.num("bb", 0) - left, my = Game.num("bc", 0) - top;
            if (stuckStands) Body.balls(g, mx, my, poundSide, STICKS + 80 - stuckFor, at[0] - left, at[1] - top, 1000, 110, 1);
            else Webs.shot(g, mx + (at[0] - left >= mx ? 8 : -8), my - 34, at[0] - left, at[1] - top, (STICKS - stuckFor) / 90.0);
        }
        if (wrapping >= 0) {                                                              // also in the last moment, when the man is wrapped up: Spider-Man was not drawn then
            int ex = poundX - left, ey = poundY - top;
            boolean up = wrapTime < ROUND + BALL;                                         // the first two at his chest, the others at him on the floor
            double grown = Body.grown(wrapTime, ROUND, BALL, ROUNDS);
            if (wrapped) { } else if (up) Webs.wraps(g, ex, ey, grown * 2, false, 0); else down(g, ex, ey, grown);
            Body.balls(g, Game.num("bb", 0) - left, Game.num("bc", 0) - top, poundSide, wrapTime, ex - poundSide * (up ? 4 : -(wrapTime / ROUND * 11 % 34) + 14), ey - (up ? 32 : 9), ROUND, BALL, ROUNDS);
        }

        if (phase >= SLIDING) return;
        if (phase != NONE) {
            int way = (Game.num("bo", 0) & 2) == 0 ? 1 : -1;
            int x = Game.num("bb", 0) - left, y = Game.num("bc", 0) - top, end = floor - top;
            boolean low = phase == HANGING && time < 100;                                 // arms still out, not up
            boolean fist = phase == FALLING && end - y < 75 && Art.ready();              // one hand holds both webs
            for (int hand = -1; hand <= 1; hand += 2) {
                int from = x + way * (fist ? -2 : hand < 0 ? -15 : low ? 22 : 19), height = y - (fist ? 66 : low ? 36 : 55);
                int toX = holdX + hand * 46 - left;
                boolean shoots = phase == HANGING && time < 80;                           // they shoot down
                if (!shoots) Webs.net(g, toX, end - 3, 0, phase == HANGING ? (time - 80) / 90.0 : 1);
                Webs.shot(g, from, height, toX, end, shoots ? time / 80.0 : 1);
            }
            return;
        }
        if (spraying > 0 && sprayed != null) {
            Body.balls(g, tieX - left, tieY - top, side, SPRAY - spraying, sprayed.x - side * 6 - left, sprayed.to - 28 - top, EVERY, FLIES, BALLS);
        } else if (tied >= 0) {                                                               // the webs to the one he throws or pulls
            boolean still = Game.num("aX", 0) == WEB_SHOT;
            int mx = tieX - left, feet = tieY - top;
            double out = (tieTime - 50) / (double) SHOT, t = Math.max(0, tieTime - SHOT - 50);
            int toX = lifting && pushed ? lampX - left : tiedX - left - side * 6, toY = lifting && pushed ? lampY - top : tiedY - 30 - top;
            if (!still) { if (out > 1) Webs.wraps(g, tiedX - left, tiedY - top, (tieTime - 50 - SHOT) / 130.0, false, 0); }
            else if (pulling || lifting || throwing) {
                double dx = toX - mx, dy = toY - feet, far = Math.max(1, Math.abs(dx)), low = far > 60 ? 60 / far : 1;
                int[] hand = Body.swings(g, mx, feet, dx * low, -42 + (dy + 42) * low, Math.min(1, t / 140.0), false);
                if (out > 0) Webs.shot(g, hand[0], hand[1], toX, toY, out);
                if (out > 1 && !(lifting && pushed)) Webs.wraps(g, tiedX - left, tiedY - top, (tieTime - 50 - SHOT) / 130.0, false, 0);
            } else {
                if (tieTime < 0) Sprite.stands(g, Sprite.HIM, tieTime < -45 ? 147 : 105, mx, feet, side);
                else Body.balls(g, mx, feet, side, tieTime, toX, toY, 60, SHOT - 10, 2);              // two at once: they throw him against the wall
                if (out > 1) Webs.wraps(g, tiedX - left, tiedY - top, (tieTime - 50 - SHOT) / 130.0, false, 0);
            }
        }
        int t = sinceHit;
        if (t >= WAVE) return;
        if (t < 110 && !sprung) {                                                                    // the two webs spring back
            for (int hand = -1; hand <= 1; hand += 2) {
                int foot = hitX + hand * 46 - left, part = 110 - t;
                Webs.string(g, foot, hitY - top, foot - hand * 26 * part / 110, hitY - top - 22 * part / 110);
            }
        }
        int x = hitX - left, y = hitY - top, reach = DUST * t / WAVE;
        for (int i = 0; i < 9; i++) {                                                     // small puffs close to the floor
            int away = reach - i * 7;
            if (away < 12) break;
            int size = Math.max(1, (5 - i / 2) * (WAVE - t) / WAVE + 1), up = (i * 5 + 2) % 6 * t / WAVE;
            for (int way = -1; way <= 1; way += 2) {
                int px = x + way * away, py = y - size / 2 - up;
                g.setColor(i % 3 == 0 ? 0xD9CDE6 : i % 3 == 1 ? 0xB9A8CC : 0x9C8BB5);
                if (size < 3) { g.fillRect(px, py, size, size); continue; }
                g.fillRect(px - size / 2, py - size / 2 + 1, size, size - 2);             // round: a wide and a tall piece
                g.fillRect(px - size / 2 + 1, py - size / 2, size - 2, size);
            }
        }
    }
    // ---- the game's variables ---------------------------------------------------------------------

    private static void find() {
        canvas = Game.canvas();
        clocks = in("c", "d", short[].class);
        animations = in("c", "a", int[][].class);
        allSteps = in("c", "b", int[][].class);
        took = in("c", "j", int.class);
        keysPressed = in("c", "x", int.class);
        keysHeld = in("c", "y", int.class);
        tiles = in("e", "b", byte[].class);
        mapWidth = in("e", "ar", int.class);
        advance = null;
        for (Class<?> c = clocks == null ? null : clocks.getDeclaringClass(); c != null && advance == null; c = null) {
            for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                if (m.getName().equals("a") && m.getReturnType() == boolean.class && java.util.Arrays.equals(m.getParameterTypes(), new Class<?>[] {int.class, int.class})
                        && !java.lang.reflect.Modifier.isStatic(m.getModifiers())) advance = m;
            }
        }
        if (advance == null) missing = true; else advance.setAccessible(true);
        enemies = in("e", "bH", int.class);
        enemyX = in("e", "k", short[].class);
        enemyY = in("e", "l", short[].class);
        enemyDoing = in("e", "i", byte[].class);
        enemyMood = in("e", "h", byte[].class);
        enemyFacing = in("e", "r", short[].class);
        enemyHealth = in("e", "i", short[].class);
        enemyFull = in("e", "j", short[].class);
        enemyKind = in("e", "e", byte[].class);
        enemyClock = in("e", "g", short[].class);
        enemyWebbed = in("e", "a", boolean[].class);
        enemyWait = in("e", "f", short[].class);
        looks = in("e", "a", int[].class);
        sparks = Fixes.look(canvas, "e", "cn", int.class);
        sparkX = Fixes.look(canvas, "e", "V", short[].class);
        sparkY = Fixes.look(canvas, "e", "W", short[].class);
        sparkKind = Fixes.look(canvas, "e", "v", byte[].class);
        sparkTime = Fixes.look(canvas, "e", "X", short[].class);
        sparkSpeedX = Fixes.look(canvas, "e", "Z", short[].class);
        sparkSpeedY = Fixes.look(canvas, "e", "aa", short[].class);
        decoration = in("e", "F", short[].class);
        decorationX = in("e", "G", short[].class);
        decorationY = in("e", "H", short[].class);
    }

    private static final java.util.Map<String, Field> found = new java.util.HashMap<>();
    private static Object foundIn;

    /** A variable of the game's main class, by name and kind. */
    static Field in(String name, Class<?> type) throws ReflectiveOperationException {
        if (foundIn != canvas) { found.clear(); foundIn = canvas; }
        Field f = found.computeIfAbsent(name + type.getName(), k -> Fixes.look(canvas, "e", name, type));
        if (f == null) throw new NoSuchFieldException(name);
        return f;
    }

    static int clockOf(int i) throws ReflectiveOperationException { return ((short[]) enemyClock.get(null))[i]; }

    /** The right edge of the level, in game pixels. */
    static int right() throws ReflectiveOperationException { return mapWidth.getInt(null) * TILE; }

    /** Left or right of the level? There the game's own wall check runs on into the next row, so nothing stops a thing. */
    static boolean outside(double x) throws ReflectiveOperationException { return x < 0 || x >= right(); }

    static int rows() throws ReflectiveOperationException { return ((byte[]) tiles.get(null)).length / Math.max(1, mapWidth.getInt(null)); }

    /** Every square of the level a way through the air leads to from there. */
    static boolean[] airFrom(int x, int y) throws ReflectiveOperationException {
        byte[] map = (byte[]) tiles.get(null);
        int across = mapWidth.getInt(null);
        boolean[] seen = new boolean[map.length];
        java.util.ArrayDeque<Integer> next = new java.util.ArrayDeque<>();
        next.add((y - 30) / TILE * across + x / TILE);
        while (!next.isEmpty()) {
            int at = next.poll();
            if (at < 0 || at >= map.length || seen[at] || (map[at] & SOLID) != 0) continue;
            seen[at] = true;
            if (at % across > 0) next.add(at - 1);
            if (at % across < across - 1) next.add(at + 1);
            next.add(at - across);
            next.add(at + across);
        }
        return seen;
    }

    static boolean free(int x, int y, boolean[] air) throws ReflectiveOperationException {
        int at = y / TILE * mapWidth.getInt(null) + x / TILE;
        return y >= 0 && x >= 0 && at < air.length && air[at];
    }

    private static Field in(String owner, String name, Class<?> type) {
        Field f = Fixes.look(canvas, owner, name, type);
        if (f == null) missing = true;
        return f;
    }
}
