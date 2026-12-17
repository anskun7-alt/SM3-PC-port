package pc;

/**
 * The bombs the goblin throws. The game's own only hurt whoever they touch; here the blast reaches further: near it one
 * loses nearly as much as by a hit, at its edge little. A bomb Spider-Man catches (see Sense) does not go off.
 */
final class Bombs {
    private Bombs() { }

    private static final int BOMB = 5, BANG = 4, REACH = 64;
    private static int[][] last = {};                                                      // where they were, and where they were going
    private static int health;
    private static Object round;

    static void step(int ms) throws ReflectiveOperationException {
        short[] px = Moves.flyingX(), py = Moves.flyingY();
        byte[] kind = Moves.flyingKind();
        if (px == null || py == null || kind == null) return;
        int count = Math.min(Moves.flyingCount(), px.length), now = Game.num("aY", 0), n = 0;
        if (round != Moves.round()) { round = Moves.round(); last = new int[0][]; health = now; }
        int[][] here = new int[count][];
        for (int i = 0; i < count; i++) if (kind[i] == BOMB) here[n++] = new int[] {px[i], py[i]};
        if (n < last.length) {
            for (int[] b : last) {
                boolean flies = false;
                for (int i = 0; i < n; i++) flies |= Math.hypot(here[i][0] - b[0], here[i][1] - b[1]) < 30;
                if (flies) continue;
                for (int i = 0; i < count; i++) {
                    if (kind[i] != BANG || Math.hypot(px[i] - b[0], py[i] - b[1]) > 30) continue;
                    bursts(px[i], py[i], now < health);
                    break;
                }
            }
        }
        last = java.util.Arrays.copyOf(here, n);
        health = Game.num("aY", 0);
    }

    private static void bursts(int x, int y, boolean touched) throws ReflectiveOperationException {
        Rockets.burst(x, y);
        Game.run("x", 200);
        if (touched) { Game.setNum("aY", Math.max(1, Game.num("aY", 0) - Game.num("H", 120) * 2 / 5)); return; }       // right on him: worse than the game had it
        if (Moves.safe() || Game.ask("j", false) || Moves.busy()) return;
        int left = Game.num("be", 0), top = Game.num("bf", 0), right = left + Game.num("bg", 0), bottom = top + Game.num("bh", 0);
        double far = Math.hypot(Math.max(0, Math.max(left - x, x - right)), Math.max(0, Math.max(top - y, y - bottom)));
        if (far > REACH || !Moves.line(Game.num("bb", 0), Game.num("bc", 0), x, y + 25)) return;                  // a wall keeps it off
        Moves.reel((int) (Game.num("H", 120) * (1.35 - .75 * far / REACH)));
    }
}
