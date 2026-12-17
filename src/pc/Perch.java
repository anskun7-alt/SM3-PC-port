package pc;

import javax.microedition.lcdui.Graphics;

/**
 * Where there is a lot of room below a ceiling he lets himself down on his web, head first and slowly, until an enemy is
 * close enough: Down and the web button under the ceiling. Down goes on, Up climbs again, the jump button lets go, and
 * the takedown button webs the one below: he goes up where Spider-Man came from, and Spider-Man lands on his feet.
 * Out there he is easy to see. Whoever looks his way for a moment has seen him, calls the others and shoots the web.
 */
final class Perch {
    private Perch() { }

    private static final int ROOM = 150, SPEED = 62, CLIMBS = 80, REACH = 120, SIDE = 60, SEES = 230, NOTICES = 1100, UP = 330;
    private static int time = -1, x, ceiling, caught = -1, caughtTime, caughtX, caughtY, floor;
    private static double y, noticed, sway;

    /** He could let himself down now: "down" alone, which makes him fall, waits for the web button (see Input). */
    static volatile boolean above;

    static boolean busy() { return time >= 0; }
    static void clear() { time = caught = -1; noticed = 0; above = false; }

    private static boolean under() {
        int now = Game.num("aX", 0);
        return Game.flag("R", false) && Game.flag("S", false) && (now == 0 || now == 2);
    }

    /** Is there enough room below the ceiling he hangs on? */
    static boolean room() throws ReflectiveOperationException {
        if (!under() || Game.num("ak", 0) < 2) return false;
        int at = Game.num("bb", 0), from = Game.num("bc", 0), low = Bodies.floor(at, from + 50);
        return low > 0 && low - from >= ROOM;
    }

    static void step(int ms, boolean start) throws ReflectiveOperationException {
        if (start) {
            above = !Moves.busy() && Input.ownWeb() && room();
            if (Moves.busy() || !Input.ownWeb() || !room()) return;
            Prompts.offer("Let yourself down", Prompts.DOWN, Moves.webButton());
            if (!Buttons.web || !Moves.downHeld()) return;
            Buttons.used();
            x = Game.num("bb", 0);
            ceiling = Game.num("bc", 0);
            floor = Bodies.floor(x, ceiling + 50);
            y = ceiling + 50;
            time = 0;
            above = false;
            noticed = 0;
            caught = -1;
            Game.setFlag("R", false);
            Game.setFlag("S", false);
            Body.hold();
            Game.run("g", 7);
            return;
        }
        time += ms;
        if (Game.num("aX", 0) != Venom.HELD && Game.num("aX", 0) != 19) { clear(); return; }                          // he was hit
        Body.hold();
        if (caught >= 0) { takes(ms); return; }
        boolean down = Moves.downHeld(), up = Input.upHeld();
        double speed = down ? SPEED : up ? -CLIMBS : time < 900 ? SPEED * .6 : 0;
        double to = Math.max(ceiling + 46, Math.min(floor - 34, y + speed * ms / 1000));
        y = to;
        sway += ms / 1000.0;
        Moves.place(x, (int) Math.round(y));
        if (up && y <= ceiling + 47) { back(); return; }
        if (y >= floor - 35) { falls(); return; }                                          // the ground: he steps off the web
        int one = below();
        look(ms);
        if (time < 0) return;
        if (one >= 0) Prompts.offer(Moves.wary(one) ? "Takedown: he is ready for you" : "Takedown from the web", Prompts.FINISH);
        if (Buttons.web) { Buttons.used(); falls(); return; }
        if (!Buttons.finisher || one < 0) return;
        Buttons.used();
        if (Moves.wary(one)) { time = -1; Moves.grab(one); return; }
        caught = Moves.clockOf(one);
        caughtTime = 0;
        caughtX = Moves.placeX(one);
        caughtY = Moves.placeY(one);
        Game.run("e", one, 17);
        Game.run("g", 7);
    }

    private static void back() throws ReflectiveOperationException {
        time = -1;
        Game.setFlag("R", true);
        Game.setFlag("S", true);
        Moves.place(x, ceiling);
        Game.run("l", 0);
    }

    private static void falls() throws ReflectiveOperationException {
        time = -1;
        Game.run("l", 19);
        Game.setNum("bk", 19);
    }

    private static int below() throws ReflectiveOperationException {
        int best = -1;
        for (int i = 0; i < Moves.count(); i++) {
            int far = Math.abs(Moves.placeX(i) - x), low = Moves.placeY(i) - (int) y;
            if (!Moves.canWeb(i) || far > SIDE || low < 0 || low > REACH || !Moves.line(x, (int) y + 20, Moves.placeX(i), Moves.placeY(i))) continue;
            if (best < 0 || far < Math.abs(Moves.placeX(best) - x)) best = i;
        }
        return best;
    }

    /** Who looks his way? The nearer, the sooner he is noticed. */
    private static void look(int ms) throws ReflectiveOperationException {
        int sees = -1, shoots = -1;
        for (int i = 0; i < Moves.count(); i++) {
            int dx = x - Moves.placeX(i), far = Math.abs(dx), high = Moves.placeY(i) - (int) y;
            if (!Moves.canWeb(i) || Moves.mood(i) == 8 || far > SEES || high < -20 || high > 170) continue;
            if (far > 16 && Moves.looksRight(i) != dx > 0 || !Moves.line(x, (int) y + 10, Moves.placeX(i), Moves.placeY(i))) continue;
            if (high > far * 1.6 + 46) continue;                                           // straight above him: nobody looks up there
            if (Alarm.alerted(i) && shoots < 0) shoots = i;
            if (sees < 0 || far < Math.abs(x - Moves.placeX(sees))) sees = i;
        }
        if (sees < 0) { noticed = Math.max(0, noticed - ms * .6); return; }
        noticed += ms * (shoots >= 0 ? 1.4 : 1 + (SEES - Math.abs(x - Moves.placeX(sees))) / (double) SEES);
        if (noticed < NOTICES) return;
        Alarm.all(sees, "UP THERE!");
        Game.run("g", 9);
        time = -1;                                                                         // the web is shot through
        Moves.knock(50, Moves.placeX(sees));
    }

    /** The one below goes up, he comes down. */
    private static void takes(int ms) throws ReflectiveOperationException {
        caughtTime += ms;
        int i = Troopers.find(caught);
        if (i < 0 || !Moves.alive(i)) { falls(); return; }
        double part = Math.min(1, Math.max(0, caughtTime - 120) / (double) UP), soft = part * part * (3 - 2 * part);
        int high = (int) Math.round(caughtY + (ceiling + 64 - caughtY) * soft), at = (int) Math.round(caughtX + (x - caughtX) * soft);
        Moves.place(x, (int) Math.round(Math.min(floor - 2, y + (floor - y) * soft)));
        Moves.drag(i, at, high);
        if (part < 1) return;
        int up = ceiling;
        caught = -1;
        if (Moves.black() || Moves.strong(i)) {                                            // against the ceiling, and down again
            Game.run("x", 220);
            Blood.splash(at, ceiling + 10, 1, 12, floor);
            Game.run("g", i, Math.max(1, Moves.full(i) * 6 / 10));
            if (Moves.alive(i)) { ((short[]) Moves.in("h", short[].class).get(null))[i] = (short) high; Game.run("e", i, 24); }
        } else Moves.hangUp(i, up, at);
        Game.run("g", 9);
        falls();
    }

    static void draw(Graphics g, int left, int top) {
        if (time < 0) return;
        int mx = x - left;
        if (caught >= 0) {
            try {
                int i = Troopers.find(caught);
                if (i >= 0) {
                    int tx = Moves.placeX(i) - left, ty = Moves.placeY(i) - 34 - top, hy = Game.num("bc", 0) - 40 - top;
                    Webs.string(g, mx, ceiling - top, mx + 4, hy);
                    Webs.shot(g, mx, ceiling - top, tx, ty, caughtTime / 110.0);
                    Webs.net(g, mx, ceiling - top + 5, 2, 1);
                    Webs.wraps(g, tx, ty + 34, caughtTime / 240.0, false, 0);
                }
            } catch (ReflectiveOperationException | RuntimeException e) { return; }
            double part = Math.min(1, caughtTime / 300.0);
            Body.flips(g, mx, Game.num("bc", 0) - top, 1, Math.PI * (1 - part), part, 0, 0, false);
            return;
        }
        // upside down: his feet at the web, his knees wide, both hands on it, his head the lowest
        double turn = Math.PI + .05 * Math.sin(sway * 2.1), feet = y - 46 - top;
        boolean moves = Moves.downHeld() || Input.upHeld();
        double hand = moves ? 2.5 * Math.sin(sway * 9) : 0;
        double[] v = {0, 0, -14,   0, 0, 0, 0,   3, -7 + hand, -3, -3 - hand,   5, 0, -5, 0,   -1, 1, 1.3, -1.3,   6, 4, 1};
        Webs.net(g, mx, ceiling - top + 5, 2, 1);
        Webs.string(g, mx, ceiling - top, mx, (int) feet + 12);
        Body.turned(g, v, mx, feet, 0, 0, 1, turn, 222, 116);
        if (noticed < 80) return;                                                          // how much they have seen of him
        int wide = 34, full = (int) (wide * Math.min(1, noticed / NOTICES)), bx = mx - wide / 2, by = (int) (y - top) + 8;
        g.setColor(0x10182C);
        g.fillRect(bx - 1, by - 1, wide + 2, 5);
        g.setColor(noticed > NOTICES * .6 ? 0xE04028 : 0xF0C030);
        g.fillRect(bx, by, full, 3);

    }
}
