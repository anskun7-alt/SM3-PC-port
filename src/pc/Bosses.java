package pc;

import java.util.Random;
import javax.microedition.lcdui.Graphics;

/**
 * The fights with the bosses: what all of them have in common, and which one is there now.
 *   - the same move again and again is punished: the third one in a row is caught, and he is slammed into the ground,
 *   - who sits on a boss's shoulders does half as much, and the second time he is torn down and slammed too.
 * Each boss has his own moves in a class of his own (Sandman, Goblin, Symbiote) and the last fight in Final.
 */
final class Bosses {
    private Bosses() { }

    /** What one of them has to know. */
    interface Boss {
        void begin(int level) throws ReflectiveOperationException;
        void step(int ms, boolean free) throws ReflectiveOperationException;
        /** He lost so much to a blow (state: what Spider-Man was doing): which part of it counts. */
        double hit(int lost, int state) throws ReflectiveOperationException;
        boolean busy();
        boolean warns();
        /** His pictures while he holds Spider-Man up, and while he slams him down. */
        int[] slams();
        void under(Graphics g, int left, int top);
        void draw(Graphics g, int left, int top);
    }

    static final Random random = new Random();
    private static final int WINDOW = 14000, UP = 430, DOWN = 150, LIES = 120;
    private static final Boss SAND = new Sandman(), GOBLIN = new Goblin(), VENOM = new Symbiote();
    private static Boss now;
    private static Object round;
    private static int last = -1, was, sort = -1, often, since, slam = -1, side, sx, sy, shown;
    private static String words;

    static boolean busy() { return Ruin.on() || slam >= 0 || now != null && now.busy() || Final.busy(); }
    static boolean warns() { return now != null && now.warns() || Final.warns(); }
    static boolean drawing() { return now != null || Final.drawing(); }
    /** Another level: none of them yet. */ static void afresh() { Ruin.afresh(); slam = -1; now = null; round = null; words = null; Final.begin(0); }
    static void clear() { slam = -1; }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        if (round != Moves.round()) {
            round = Moves.round();
            last = -1; slam = -1; sort = -1; words = null;
            int level = Game.num("ak", 0);
            now = !Moves.boss() ? null : level == 12 || level == 13 ? SAND : level == 3 || level == 10 ? GOBLIN : level == 14 ? VENOM : null;
            if (now != null) now.begin(level);
            Final.begin(level);
        }
        if (now == null || !Moves.boss() || Game.num("U", 0) != 0 || Game.flag("aP", false)) return;
        if (Ruin.on()) { Ruin.step(ms); return; }
        shown += ms;
        if (shown > 1500) words = null;
        since += ms;
        if (since > WINDOW) sort = -1;
        blows();
        if (slam >= 0) { slams(ms); return; }
        if (Game.num("aY", 1) <= 0) { if (now == VENOM) ((Symbiote) VENOM).bites(ms); return; }
        Final.step(ms, free);
        if (!Final.busy()) now.step(ms, free);
        last = Moves.health()[0];
        was = Game.num("aX", 0);
    }

    private static long rang;

    /**
     * Metal hits the street there (a thrown bin, a mail box, a manhole cover): the second way to hurt Venom's ears besides
     * the rods. Only near him, and not again for a while, so the rods stay the main way.
     */
    static void ring(int at) throws ReflectiveOperationException {
        long t = System.currentTimeMillis();
        if (now != VENOM || !Moves.boss() || t - rang < 9000 || Math.abs(x() - at) > 150) return;
        rang = t;
        ((Symbiote) VENOM).sound(at, 150);
    }

    static int x() throws ReflectiveOperationException { return Moves.placeX(0); }
    static int y() throws ReflectiveOperationException { return Moves.placeY(0); }
    static byte[] moods() throws ReflectiveOperationException { return (byte[]) Moves.in("h", byte[].class).get(null); }
    static int part(int of) throws ReflectiveOperationException { return Moves.health()[0] * of / Math.max(1, Moves.full(0)); }
    static boolean beaten() throws ReflectiveOperationException { return Moves.health()[0] <= 0; }

    /** Only for trying things out (see Tester): to the next part of the fight. */
    static void weaken() throws ReflectiveOperationException {
        if (Final.alone()) return;
        int part = now == null ? 0 : part(100), to = part > 50 ? 45 : part > 25 ? 23 : 12;
        if (part <= to) return;
        Moves.health()[0] = (short) (Moves.full(0) * to / 100);
        last = Moves.health()[0];
    }

    /** So much less for the boss, without one of his own pictures for it; it never finishes him. */
    static void takes(int hard) throws ReflectiveOperationException {
        Moves.health()[0] = (short) Math.max(1, Moves.health()[0] - hard);
        last = Moves.health()[0];
    }

    /** He stands still and shows this picture, looking at Spider-Man. */
    static void still(int picture) throws ReflectiveOperationException {
        Moves.waits(0, 600);
        Moves.look(0, Game.num("bb", 0) >= x() ? 1 : -1);
        Art.still(Moves.bossClock(), picture);
    }

    static void say(String what) { words = what; shown = 0; }

    private static void blows() throws ReflectiveOperationException {
        int health = Moves.health()[0];
        if (last < 0 || health >= last) { last = health; return; }
        int lost = last - health, state = Game.num("aX", 0), what = state == 15 || was == 15 ? 15 : state == 20 || state == 58 || state == 21 || was == 20 || was == 58 ? 20 : 1;
        double part = now.hit(lost, what);
        often = what == sort ? often + 1 : 1;
        sort = what;
        since = 0;
        boolean punished = what != 1 && often >= (what == 20 ? 2 : 3) && health > 0 && !busy();
        if (what == 20) part *= .5;
        int left = (int) Math.round(last - lost * part);
        if (now == VENOM) left = Math.max(left, Moves.full(0) * Final.least() / 100);
        if (moods()[0] == (now == VENOM ? 5 : 4) && left > 0) {                                       // the game thought he was beaten already
            moods()[0] = (byte) (now == VENOM ? 6 : 5);
            Game.run(now == SAND ? "n" : now == GOBLIN ? "m" : "o", now == SAND ? 7 : now == GOBLIN ? 19 : 46);
        }
        if (left > 0) Moves.health()[0] = (short) left;
        else if (health > 0) Moves.health()[0] = 1;                                          // the game itself gives him the last one
        last = Moves.health()[0];
        if (punished) punish(what == 20 ? "GET OFF ME!" : "SAME TRICK AGAIN?");
    }

    static boolean slamming() { return slam >= 0; }

    /** Someone has freed him. */
    static void let() {
        slam = -1;
        Game.run("l", 19);
        Game.setNum("bk", 0);
    }

    /** He catches Spider-Man and slams him into the ground. */
    static void punish(String why) throws ReflectiveOperationException {
        say(why);
        slam = 0;
        often = 0;
        sort = -1;
        side = Game.num("bb", 0) >= x() ? 1 : -1;
        sx = x();
        sy = y();
        if (now == VENOM) Rods.drop();
        Moves.noWeb();
        Game.setFlag("R", false);
        Body.hold();
        Game.run("g", 9);
    }

    private static void slams(int ms) throws ReflectiveOperationException {
        int before = slam;
        slam += ms;
        if (Game.num("aX", 0) != Venom.HELD && Symbiote.lies() || beaten()) { slam = -1; return; }    // off the ground the game lets him fall: he is held again
        Body.hold();
        int floor = Moves.floorBelow(sx, sy - 30), to = side * 46;
        if (floor < 0 || floor > sy + 30) floor = sy;
        if (!Moves.open(sx, sx + to + side * 20, floor)) to = -to;
        double p = Math.max(0, Math.min(1, (slam - UP) / (double) DOWN));
        Moves.place((int) Math.round(sx + side * 14 * (1 - p) + to * p), (int) Math.round(floor - 58 * Math.min(1, slam / 160.0) * (1 - p * p)));
        int[] own = now.slams();
        if (now == VENOM) Symbiote.hold(700); else Moves.waits(0, 700);
        if (now == VENOM && before < 250 && slam >= 250) { ((Symbiote) VENOM).saves(ms); if (slam < 0) return; }
        Moves.look(0, to > 0 ? 1 : -1);
        Art.still(Moves.bossClock(), own[slam < UP ? 0 : 1]);
        if (before < UP + DOWN && slam >= UP + DOWN) {
            Moves.dust(sx + to, floor);
            Game.run("x", 420);
            Game.run("g", 9);
        }
        if (slam < UP + DOWN + LIES) return;
        slam = -1;
        if (now == VENOM) Symbiote.hold(700); else Moves.waits(0, 700);
        Moves.knock(130, sx);
    }

    static void under(Graphics g, int left, int top) {
        if (now == null || !Moves.boss()) return;
        now.under(g, left, top);
        Final.under(g, left, top);
    }

    static void draw(Graphics g, int left, int top) {
        if (now == null || !Moves.boss()) return;
        try {
            if (round != Moves.round() || Game.num("U", 0) != 0 || Game.flag("aP", false)) return;      // a new fight that has not begun, or they talk: nothing of the last one
            now.draw(g, left, top);
            Final.draw(g, left, top);
            if (slam >= 0) {
                double turn = slam < UP ? Math.min(1, slam / 160.0) : 1, p = Math.max(0, Math.min(1, (slam - UP) / (double) DOWN));
                double flat = 1.4 - 2.9 * p;                                                // on his back in the other's hand, then head down into the ground
                double[] v = {0, 0, -20,   70 * turn + 20 * p, 84 * turn + 20 * p, 92 * turn + 24 * p, 80 * turn,   30, -22 - 8 * flat, 24, -30,   -18, -20 - 6 * flat, -22, -12,   1, -1, 1, -1,   4, 2.5, .95};
                Puppet.draw(g, v, Game.num("bb", 0) - left, Game.num("bc", 0) - top, side, 229, 116, true, true);
            }
            if (words != null) Bubble.draw(g, words, x() - left, y() - top - 100, shown);
        } catch (ReflectiveOperationException | RuntimeException e) { slam = -1; }
    }
}
