package pc;

import java.lang.reflect.Field;

/**
 * Small repairs to the game's own rules, checked once in every picture right after the game has
 * moved everything (see GameLoader.sleep). game.jar itself is never changed.
 *
 * The web: the game lets a shot web go when it leaves the screen. On the phone's narrow screen it
 * always did; on a wide screen its flight ends in the middle of the picture, and the game waited
 * for it for ever: the player stood there holding it, or the ball hung in the air and the next
 * swing was tied to it. Now a web that has flown its full length lets go.
 */
public final class Fixes {
    private Fixes() { }

    /** For the automated checks: -Dsm3.nofixes=true plays with the game's own rules. */
    private static final boolean OFF = Boolean.getBoolean("sm3.nofixes");

    private static Object canvas;
    private static boolean missing;
    // class c: the animation clocks (eight numbers each), and the time this picture took
    private static Field clocks, took;
    // the player: what is being done, and whether a web is flying / has hit something / is held
    private static Field doing, webFlies, webEnded, webHeld, jumpPressed, downPressed, actionPressed;
    // class c: buttons pressed since the last picture, held, and let go
    private static Field keysPressed, keysHeld, keysReleased;
    // something pulled or thrown with a web: whether it is on its way, which enemy, which thing
    private static Field thrown, cameraOnThrown, enemyHeld, thingHeld;
    private static Field enemies, enemyClock, enemyDoing, enemyMood, enemyWebbed, enemyWait, thingDoing;

    // where everything is: the map of solid squares (22 x 22), the player, the enemies
    private static Field tiles, mapWidth, playerX, playerY, playerFineX, playerFineY, box, enemyX, enemyY, enemyBox, enemyBoxTop;

    private static final int PLAYER_CLOCK = 5, WEB_CLOCK = 7;
    private static final int LEFT = 3, TIME = 4;                       // in a clock: rounds left, time in this step
    private static final int WEB_WIND_UP = 23, WEB_OUT = 24;           // what the player can be doing

    private static int lostThrow, windUp, thingTime;
    private static final int THING_HOLD = 1400;                        // so long he keeps a street thing on his web and waits for the pull

    /** Beside a sign its text stays open. A talk box that comes then takes the text away when it closes, and the game fell
     *  over the sign without a text. Now he simply comes upon the sign once more. */
    private static void sign() {
        if (!Game.flag("aK", false) || Game.words("n") != null) return;
        Game.setFlag("aK", false);
        Game.setNum("dk", -1);
    }

    /** Called by the game's loop once in every picture. */
    static void step() {
        if (OFF || missing || !Game.playing() || Game.canvas() == null) return;
        sign();
        try {
            if (canvas != Game.canvas()) find();
            if (missing) return;
            int ms = took.getInt(canvas);
            ball(ms);
            inTheAir();
            crouch(ms);
            web(ms);
            thrown(ms);
            walls();
            apart(ms);
            if (Options.quick) quicker(ms);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // one bad picture is passed over; only a game that is really different keeps its own rules
            if (faults++ == 0) Home.log("fixes: a repair could not be done in this picture", e);
            if (faults > 200) {
                missing = true;
                Home.log("fixes: the game is not what was expected - its own rules are kept");
            }
        }
    }

    private static final int UP_BIT = 262146, DOWN_BIT = 16777280, ACTION_BIT = 2097408, LEFT_RIGHT = 1048580 | 4194336;
    private static int putBack, left;

    /**
     * In the air the game does not look at Jump (swing), Down (dive) or the action button (web)
     * while left or right is held: on the phone one thumb did everything. When such a press was
     * passed over, it is given again with the direction let go for that one picture.
     */
    private static void inTheAir() throws ReflectiveOperationException {
        int down = Input.heldBits();                                   // what the player really holds now
        synchronized (canvas) {                                        // the game changes its keys under the same lock
            // a direction the game still believes in although nobody holds it: he would walk on by himself
            int alone = keysHeld.getInt(canvas) & (UP_BIT | DOWN_BIT | LEFT_RIGHT) & ~down & ~keysPressed.getInt(canvas);
            if ((alone & left) != 0) keysHeld.setInt(canvas, keysHeld.getInt(canvas) & ~(alone & left));
            left = alone;
            if (putBack != 0) {                                        // the direction comes back, unless it was let go meanwhile
                keysHeld.setInt(canvas, keysHeld.getInt(canvas) | putBack & down & ~keysReleased.getInt(canvas));
                putBack = 0;
                return;
            }
            if (Moves.busy()) return;
            int now = doing.getInt(null);
            boolean air = now == 8 || now == 10 || now == 11 || now == 16 || now == 19 || now == 20;
            int way = keysHeld.getInt(canvas) & LEFT_RIGHT;
            if (!air || way == 0 || Game.flag("R", false) || !Game.flag("e", false) && !Game.flag("f", false)) return;
            int missed = jumpPressed.getBoolean(null) ? UP_BIT
                    : downPressed.getBoolean(null) && now != 20 ? DOWN_BIT
                    : actionPressed.getBoolean(null) ? ACTION_BIT : 0;
            if (missed == 0) return;
            keysHeld.setInt(canvas, keysHeld.getInt(canvas) & ~way);
            keysPressed.setInt(canvas, keysPressed.getInt(canvas) | missed);
            putBack = way;
        }
    }

    private static final int CROUCHES = 40, CROUCHED = 2;              // on his way down, and all the way down
    private static int downsSeen, downWaits;
    private static boolean wentDown;

    /**
     * Down, Down drops him through a thin platform (an awning, a ledge). The game looks at the second press only once he is
     * all the way down, a sixth of a second after the first: a quick double tap, as it is done on a keyboard or a
     * controller, lost its second half and he only crouched. Now a press made on the way down waits until he is there.
     */
    private static void crouch(int ms) throws ReflectiveOperationException {
        int now = doing.getInt(null), downs = Input.downs();
        if (now == CROUCHES) {
            if (wentDown && downs != downsSeen) downWaits = 400;       // not the press that sent him down
            wentDown = true;
        } else {
            boolean there = now == CROUCHED && Game.flag("R", false) && !Game.flag("S", false);
            if (there && wentDown && downs != downsSeen) downWaits = 400;   // pressed in the very picture he got there: the game had looked a moment before
            if (downWaits > 0 && there && wentDown) {
                synchronized (canvas) { keysPressed.setInt(canvas, keysPressed.getInt(canvas) | DOWN_BIT); }
                downWaits = 0;
            }
            wentDown = false;
            if (!there) downWaits = 0;
        }
        if (downWaits > 0) downWaits -= ms;
        downsSeen = downs;
    }

    private static int faults, stillFor, ballX, ballY;

    /** A web ball that flies but does not move any more, for whatever reason, is taken away. */
    private static void ball(int ms) throws ReflectiveOperationException {
        int x = Game.num("bz", 0), y = Game.num("bA", 0);
        stillFor = webFlies.getBoolean(null) && Game.num("U", 0) == 0 && x == ballX && y == ballY ? stillFor + ms : 0;
        ballX = x;
        ballY = y;
        if (stillFor <= 150) return;
        stillFor = 0;
        webFlies.setBoolean(null, false);
        webEnded.setBoolean(null, true);
        if (enemyHeld.getInt(null) < 0 && thingHeld.getInt(null) < 0) webHeld.setBoolean(null, false);
    }

    private static void web(int ms) throws ReflectiveOperationException {
        short[] clock = (short[]) clocks.get(canvas);
        boolean flies = webFlies.getBoolean(null), held = webHeld.getBoolean(null);
        int now = doing.getInt(null);
        // flown its full length without meeting anything: the same as having hit a wall
        if (flies && !webEnded.getBoolean(null) && clock[WEB_CLOCK * 8 + LEFT] == 0) webEnded.setBoolean(null, true);
        // the second tap that makes him hold the web keeps the time it had before the wind-up was shortened
        windUp = now == WEB_WIND_UP || now == WEB_OUT && windUp > 0 ? windUp + ms : 0;
        if (Options.quick && now == WEB_OUT && flies && !held && windUp > 0 && windUp < 330 && actionPressed.getBoolean(null)) {
            webHeld.setBoolean(null, true);
            held = true;
        }
        if (!held || now == WEB_WIND_UP) return;
        boolean letGo = now != WEB_OUT;                                // hit or fallen while holding it
        if (!letGo && !flies) {
            int enemy = enemyHeld.getInt(null), thing = thingHeld.getInt(null);
            if (enemy < 0 && thing < 0) letGo = true;                  // nothing at the other end
            else if (thing < 0) {
                boolean[] webbed = (boolean[]) enemyWebbed.get(null);
                letGo = enemy >= enemies.getInt(null) || !webbed[enemy];
            }
        }
        if (!letGo && jumpPressed.getBoolean(null)) letGo = true;      // Jump lets go of the web
        // a street thing on the web: the phone game waited for the pull without end, and no other button did anything
        boolean thingOnly = !letGo && !flies && thingHeld.getInt(null) >= 0 && enemyHeld.getInt(null) < 0 && !thrown.getBoolean(null);
        thingTime = thingOnly ? thingTime + ms : 0;
        if (thingTime > THING_HOLD || thingTime > 120 && Buttons.hands()) {
            thingTime = 0;
            letGo = true;
            thingHeld.setInt(null, -1);
            if (Game.num("aX", 0) == WEB_OUT) Game.run("l", 0);
        }
        if (letGo) webHeld.setBoolean(null, false);
    }

    /** "Something is being thrown" must end when nothing is, or no new web can be shot. */
    private static void thrown(int ms) throws ReflectiveOperationException {
        boolean lost = false;
        if (thrown.getBoolean(null)) {
            int enemy = enemyHeld.getInt(null), thing = thingHeld.getInt(null);
            boolean flying = false;
            if (enemy >= 0 && enemy < enemies.getInt(null)) {
                int mood = ((byte[]) enemyMood.get(null))[enemy];
                flying = mood == 7 || mood == 9;                       // being hit, falling, beaten
            }
            byte[] things = (byte[]) thingDoing.get(null);
            if (thing >= 0 && things != null && thing < things.length) {
                flying |= things[thing] != 0 && things[thing] != 5;    // standing again, or gone
            }
            lost = !flying;
        }
        lostThrow = lost ? lostThrow + ms : 0;
        if (lostThrow > 400) {
            lostThrow = 0;
            thrown.setBoolean(null, false);
            cameraOnThrown.setBoolean(null, false);
        }
    }

    // ---- buildings are solid ----------------------------------------------------------------------

    private static final int TILE = 22, WALL = 2;
    private static int wasX = -1, wasY;
    private static Object wasMap;

    /**
     * Only the outside of a building is solid in the game, and it looks for walls only from where
     * the player stands now. Moves that put him somewhere in one go (a special move, being pushed)
     * could end inside, and from there he walked through the whole building. Now the way from the
     * last place to this one is checked too, and a wall on it stops him in front of it.
     */
    private static void walls() throws ReflectiveOperationException {
        byte[] map = (byte[]) tiles.get(null);
        int x = playerX.getInt(null), y = playerY.getInt(null), across = mapWidth.getInt(null);
        boolean same = map == wasMap && wasX >= 0 && !Game.flag("aP", false);
        if (Game.flag("R", false)) {                                   // on a wall: the free place is beside it
            int now = doing.getInt(null);
            wasMap = map;
            wasX = now == 1 || now == 3 ? x + (Game.flag("T", false) ? 25 : -25) : x;
            wasY = y;
            return;
        }
        int dx = x - wasX;
        if (same && map != null && dx != 0 && Math.abs(dx) < 400 && Math.abs(y - wasY) < 200) {
            int way = dx > 0 ? 1 : -1, stop = x;
            for (int column = wasX / TILE + way; way * (x / TILE - column) >= 0; column += way) {
                if (wall(map, across, column, wasY) && wall(map, across, column, y)) {
                    stop = way > 0 ? column * TILE - 25 : (column + 1) * TILE + 25;
                    break;
                }
            }
            if (stop != x) {
                playerX.setInt(null, stop);
                playerFineX.setInt(null, stop << 8);
                box.setInt(null, stop - 25);
                x = stop;
            }
        }
        // still inside (he came in from above or below): back to the last free place
        if (same && map != null && wall(map, across, x / TILE, y) && Math.abs(x - wasX) < 400 && Math.abs(y - wasY) < 200) {
            playerX.setInt(null, wasX);
            playerFineX.setInt(null, wasX << 8);
            playerY.setInt(null, wasY);
            playerFineY.setInt(null, wasY << 8);
            box.setInt(null, wasX - 25);
            return;
        }
        // inside without a last place that helps, or half inside the edge of a wall: out on the nearer side
        if (map != null && !Game.flag("aP", false)) {
            int free = beside(map, across, x, y);
            if (free != x) {
                playerX.setInt(null, free);
                playerFineX.setInt(null, free << 8);
                box.setInt(null, free - 25);
                x = free;
            }
        }
        wasMap = map;
        wasX = x;
        wasY = y;
    }

    private static final int THIN = 13;

    /** The place nearest to x where nothing of him is in a wall; x itself when all is well. */
    private static int beside(byte[] map, int across, int x, int y) {
        if (!wall(map, across, x / TILE, y)) {
            boolean left = wall(map, across, (x - THIN) / TILE, y), right = wall(map, across, (x + THIN) / TILE, y);
            if (left == right) return x;
            return left ? ((x - THIN) / TILE + 1) * TILE + THIN : (x + THIN) / TILE * TILE - THIN - 1;
        }
        for (int far = 1; far < across; far++) {
            int l = x / TILE - far, r = x / TILE + far;
            if (l >= 0 && !wall(map, across, l, y)) return (l + 1) * TILE - 25;
            if (r < across && !wall(map, across, r, y)) return r * TILE + 25;
        }
        return x;
    }

    /** Is this column solid all the way from his knees to his chest? (A step or a roof edge is not a wall.) */
    private static boolean wall(byte[] map, int across, int column, int feet) {
        if (column < 0 || column >= across) return false;
        for (int up = 8; up <= 41; up += 11) {
            int at = (feet - up) / TILE * across + column;
            if (feet < up || at >= map.length || (map[at] & WALL) == 0) return false;
        }
        return true;
    }

    private static int tooClose;

    /** An enemy on exactly the same spot: neither is in front of the other, so no blow landed. */
    private static void apart(int ms) throws ReflectiveOperationException {
        int count = enemies.getInt(null), now = doing.getInt(null), x = playerX.getInt(null), y = playerY.getInt(null);
        short[] ex = (short[]) enemyX.get(null), ey = (short[]) enemyY.get(null), left = (short[]) enemyBox.get(null), top = (short[]) enemyBoxTop.get(null);
        byte[] what = (byte[]) enemyDoing.get(null);
        int found = -1;
        boolean standing = !Game.flag("R", false) && (now >= 0 && now <= 7 || now == WEB_WIND_UP || now == WEB_OUT);
        if (standing && ex != null && what != null && !Game.flag("aP", false)) {
            for (int i = 0; i < count && i < ex.length; i++) {
                boolean up = what[i] < 17;                             // on his feet, not webbed, hit or beaten
                if (up && Math.abs(ex[i] - x) < 25 && Math.abs(ey[i] - y) <= 12) { found = i; break; }
            }
        }
        tooClose = found < 0 ? 0 : tooClose + ms;
        if (tooClose == 0) aside = 0;
        if (tooClose < 120) return;
        // the one of them who has room steps aside, a little in every picture and always the same way
        byte[] map = (byte[]) tiles.get(null);
        int across = mapWidth.getInt(null), step = Math.max(1, ms / 8);
        if (aside == 0) {
            aside = ex[found] >= x ? 1 : -1;
            if (!room(map, across, ex[found] + aside * 30, ey[found])) aside = -aside;
        }
        if (Math.abs(ey[found] - y) <= 12) ey[found] = (short) y;      // on the same floor again, so blows land
        ex[found] += (short) (aside * step);
        if (left != null && found < left.length) left[found] = (short) (ex[found] - 25);
        if (top != null && found < top.length) top[found] = (short) (ey[found] - 50);
    }

    private static int aside;

    /** Could someone stand here: no wall, and a floor under his feet? */
    private static boolean room(byte[] map, int across, int x, int feet) {
        int column = x / TILE;
        if (map == null || column < 0 || column >= across || wall(map, across, column, feet)) return false;
        for (int down = 2; down <= 24; down += 11) {
            int at = (feet + down) / TILE * across + column;
            if (at >= 0 && at < map.length && (map[at] & 6) != 0) return true;
        }
        return false;
    }

    // ---- a little quicker -------------------------------------------------------------------------

    /**
     * Only the waits before something happens are shortened: the crouch before a jump, the wind-up
     * before a web, landing, getting up, and a gunman raising his gun. Every picture of the
     * animation is still shown, and running, jumping, swinging and hitting keep their speed.
     */
    private static int playerExtra(int doing) {                        // extra time, in hundredths
        switch (doing) {
            case 7: return Game.flag("ap", false) ? 40 : 100;           // the crouch before a jump (in the black suit a second tap counts here)
            case WEB_WIND_UP: return 50;
            case 22: return 55;                                        // reaching for a swing
            case 6: return 85;                                         // landing
            case 2: case 4: return 65;                                 // turning, stopping
            case 41: case 42: return 35;                               // getting up
            default: return 0;
        }
    }

    private static void quicker(int ms) throws ReflectiveOperationException {
        if (Game.flag("aP", false)) return;                            // a story scene plays at its own pace
        short[] clock = (short[]) clocks.get(canvas);
        if (!Game.flag("R", false)) hurry(clock, PLAYER_CLOCK, ms * playerExtra(doing.getInt(null)) / 100);
        int count = enemies.getInt(null);
        short[] own = (short[]) enemyClock.get(null), wait = (short[]) enemyWait.get(null);
        byte[] what = (byte[]) enemyDoing.get(null), mood = (byte[]) enemyMood.get(null);
        if (own == null || what == null) return;
        for (int i = 0; i < count && i < own.length; i++) {
            if (what[i] >= 11 && what[i] <= 14) hurry(clock, own[i], ms * 60 / 100);      // the gun comes up, and down
            if (mood[i] == 6 && wait[i] > 0) wait[i] -= (short) (ms * 25 / 100);          // making up his mind
        }
    }

    private static void hurry(short[] clock, int which, int ms) {
        int at = which * 8;
        if (ms <= 0 || at < 0 || at + TIME >= clock.length || clock[at + LEFT] == 0) return;
        clock[at + TIME] += (short) ms;
    }

    // ---- the game's variables ---------------------------------------------------------------------

    private static void find() {
        canvas = Game.canvas();
        clocks = in("c", "d", short[].class);
        took = in("c", "j", int.class);
        doing = in("e", "aX", int.class);
        webFlies = in("e", "Z", boolean.class);
        webEnded = in("e", "ab", boolean.class);
        webHeld = in("e", "X", boolean.class);
        jumpPressed = in("e", "o", boolean.class);
        downPressed = in("e", "p", boolean.class);
        actionPressed = in("e", "q", boolean.class);
        keysPressed = in("c", "x", int.class);
        keysHeld = in("c", "y", int.class);
        keysReleased = in("c", "z", int.class);
        thrown = in("e", "al", boolean.class);
        cameraOnThrown = in("e", "ai", boolean.class);
        enemyHeld = in("e", "bu", int.class);
        thingHeld = in("e", "bv", int.class);
        enemies = in("e", "bH", int.class);
        enemyClock = in("e", "g", short[].class);
        enemyDoing = in("e", "i", byte[].class);
        enemyMood = in("e", "h", byte[].class);
        enemyWebbed = in("e", "a", boolean[].class);
        enemyWait = in("e", "f", short[].class);
        thingDoing = in("e", "r", byte[].class);
        tiles = in("e", "b", byte[].class);
        mapWidth = in("e", "ar", int.class);
        playerX = in("e", "bb", int.class);
        playerY = in("e", "bc", int.class);
        playerFineX = in("e", "aZ", int.class);
        playerFineY = in("e", "ba", int.class);
        box = in("e", "be", int.class);
        enemyX = in("e", "k", short[].class);
        enemyY = in("e", "l", short[].class);
        enemyBox = in("e", "m", short[].class);
        enemyBoxTop = in("e", "n", short[].class);
    }

    private static Field in(String owner, String name, Class<?> type) {
        Field f = look(canvas, owner, name, type);
        if (f == null) missing = true;
        return f;
    }

    static Field look(Object canvas, String owner, String name, Class<?> type) {
        Class<?> k = canvas.getClass();
        while (k != null && !k.getName().equals(owner)) k = k.getSuperclass();
        if (k != null) for (Field f : k.getDeclaredFields()) {
            if (f.getName().equals(name) && f.getType() == type) { f.setAccessible(true); return f; }
        }
        Home.log("fixes: variable " + owner + "." + name + " was not found - the game's own rules are kept");
        return null;
    }
}