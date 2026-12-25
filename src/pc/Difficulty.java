package pc;

/**
 * Easy, normal, hard (Settings).
 *   - How much a hit hurts him: on easy he gets 30 of 100 of every hit back at once; on hard every hit takes 30 of 100
 *     more. What a move of his own costs him (the black suit's rage and spikes) and the suit's slow drain are not hits.
 *   - How strong the enemies are: 80, 100 or 115 of 100 (bosses 75, 100, 115), set once when a level begins.
 *   - The bosses' own tricks ask for it too (by): on easy Sandman stays wet longer, his sand is slower and comes less often.
 *   - Attack turns: only one, two or three of them go for him at the same time; the others near him wait a moment.
 */
final class Difficulty {
    private Difficulty() { }

    private static final int HIT = 12;                                                    // a smaller loss in one picture is the suit's drain
    private static int last = -1, own;
    private static Object round;

    /** A move of his own takes this much of his health in this picture: not a hit. */
    static void own(int health) { own += health; }

    /** Once in every picture while playing. */
    static void step() throws ReflectiveOperationException {
        int now = Game.num("aY", 0);
        if (round != Moves.round()) { round = Moves.round(); last = now; own = 0; strength(); return; }
        turns();
        int lost = last - now - own;
        own = 0;
        if (last > 0 && now > 0 && lost >= HIT && !Options.difficulty.equals("normal")) {
            now = Options.difficulty.equals("easy") ? Math.min(last, now + lost * 3 / 10) : Math.max(0, now - lost * 3 / 10);
            Game.setNum("aY", now);
        }
        last = now;
    }

    /** How much one stroke on the rods counts in the last fight: more on easy, less on hard. */
    static double qte() { return level() == 0 ? 1.35 : level() == 2 ? .8 : 1; }

    /** One of three numbers: for easy, normal, hard. */
    static double by(double easy, double normal, double hard) { return level() == 0 ? easy : level() == 2 ? hard : normal; }

    /** 0 = easy, 1 = normal, 2 = hard. */
    static int level() { return Options.difficulty.equals("easy") ? 0 : Options.difficulty.equals("hard") ? 2 : 1; }

    /** A level has begun: its enemies get their strength for this difficulty. */
    private static void strength() throws ReflectiveOperationException {
        int of = (Moves.boss() ? new int[] {75, 100, 115} : new int[] {80, 100, 115})[level()];
        if (of == 100) return;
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
        for (int i = 0; i < n; i++) if (Moves.standing(i) && Moves.far(i) < 200 && Moves.doing(i) >= 3 && Moves.doing(i) <= 10) at++;
        if (at < may) return;
        for (int i = 0; i < n; i++) {
            if (!Moves.standing(i) || Moves.far(i) > 130 || Moves.doing(i) > 2) continue;
            Moves.waitsAtLeast(i, 350);
        }
    }
}
