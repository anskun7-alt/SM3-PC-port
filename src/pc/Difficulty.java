package pc;

/**
 * Easy, normal, hard (Settings). Easy can be finished by everybody, normal is tough in places, hard asks for every move.
 * What the enemies can do is the same in all three; how much, how often and how many at once is not:
 *   - a hit takes 40, 80 or 140 of 100 from him. What a move of his own costs him (the black suit's rage and spikes) is no hit.
 *   - the black suit's slow drain takes 25, 60 or 100 of 100.
 *   - he gets his breath back when nothing has hit him for a while: on easy up to 60 of 100, on normal up to 30, on hard never.
 *   - the enemies have 60, 90 or 125 of 100 of their strength (bosses 55, 85, 125), set once when a level begins.
 *   - one, two or three of them go for him at the same time, those who shoot counted in; the others near him wait a moment.
 *   - the bosses and the gang leaders rest longer or shorter between their attacks (pause), and their own tricks ask for it too (by).
 */
final class Difficulty {
    private Difficulty() { }

    private static final int HIT = 12, FULL = 1024;                                       // a smaller loss in one picture is the suit's drain
    private static final double[] TAKES = {.4, .8, 1.4}, DRAINS = {.25, .6, 1}, PAUSES = {2.2, 1.5, .85};
    private static final int[] MEN = {60, 90, 125}, BOSS = {55, 85, 125};
    private static final int[] WAIT = {900, 450, 250};                                    // so long the others hold back at least
    private static final int[] CALM = {3000, 5000, 0}, UP_TO = {FULL * 60 / 100, FULL * 30 / 100, 0}, A_SECOND = {36, 18, 0};
    private static int last = -1, own, calm, were;
    private static double back;                                                           // the part of one point that is still owed to him
    private static Object round;

    /** A move of his own takes this much of his health in this picture: not a hit. */
    static void own(int health) { own += health; }

    /** Once in every picture while playing. */
    static void step(int ms) throws ReflectiveOperationException {
        int now = Game.num("aY", 0);
        if (round != Moves.round()) { round = Moves.round(); last = now; own = 0; calm = 0; back = 0; strength(); return; }
        turns();
        int lost = last - now - own, level = level();
        own = 0;
        calm = lost >= HIT ? 0 : Math.min(60000, calm + ms);
        if (last > 0 && now > 0 && lost > 0) {
            back += lost * (1 - (lost < HIT && Moves.black() ? DRAINS : TAKES)[level]);
            int part = (int) back;
            back -= part;
            if (part != 0) { now = Math.max(1, Math.min(last, now + part)); Game.setNum("aY", now); }
        } else if (now > 0 && A_SECOND[level] > 0 && calm > CALM[level] && now < UP_TO[level]) {
            back += A_SECOND[level] * ms / 1000.0;
            int part = (int) back;
            back -= part;
            if (part > 0) { now = Math.min(UP_TO[level], now + part); Game.setNum("aY", now); }
        }
        last = now;
    }

    /** A blow that would beat him only at full strength leaves him one point: the rest of it comes back in step. */
    static int bearable(int hard) {
        int now = Game.num("aY", 0);
        return now > 1 && now <= hard && hard * TAKES[level()] < now ? now - 1 : hard;
    }

    /** How long a boss or a gang leader waits before the next attack. */
    static int pause(int ms) { return (int) (ms * PAUSES[level()]); }

    /** How much one stroke on the rods counts in the last fight: more on easy, less on hard. */
    static double qte() { return by(1.5, 1.1, .8); }

    /** One of three numbers: for easy, normal, hard. */
    static double by(double easy, double normal, double hard) { return level() == 0 ? easy : level() == 2 ? hard : normal; }

    /** 0 = easy, 1 = normal, 2 = hard. */
    static int level() { return Options.difficulty.equals("easy") ? 0 : Options.difficulty.equals("hard") ? 2 : 1; }

    /** A level has begun: its enemies get their strength for this difficulty. */
    private static void strength() throws ReflectiveOperationException {
        int of = (Moves.boss() ? BOSS : MEN)[level()];
        short[] health = Moves.health(), full = Moves.fulls();
        for (int i = 0; i < Moves.people() && i < full.length; i++) {                         // (a boss is number 0, and the game does not count him)
            if (full[i] <= 0) continue;
            health[i] = (short) Math.max(1, Math.min(32000, health[i] * of / 100));
            full[i] = (short) Math.max(1, Math.min(32000, full[i] * of / 100));
        }
    }

    /** As many as may attack are at it already: the others close by wait for their turn. */
    private static void turns() throws ReflectiveOperationException {
        if (Moves.boss() || Game.num("ak", 0) < 2) return;
        int may = level() + 1, at = 0, n = Moves.count();
        for (int i = 0; i < n; i++) if (Moves.standing(i) && (Moves.far(i) < 200 && Moves.doing(i) >= 3 && Moves.doing(i) <= 10 || Moves.far(i) < 300 && Moves.firing(i))) at++;
        boolean ended = were > at;
        were = at;
        if (at < may && (!ended || level() == 2)) return;                                    // (one of them has just struck: on easy and normal nobody follows at once)
        for (int i = 0; i < n; i++) {
            if (!Moves.standing(i) || Moves.far(i) > (Moves.kind(i) == 1 ? 300 : 130) || Moves.doing(i) > 2) continue;
            Moves.waitsAtLeast(i, WAIT[level()]);
        }
    }
}
