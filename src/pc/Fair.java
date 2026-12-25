package pc;

import java.util.ArrayList;
import java.util.List;

/**
 * Strong moves have a price, so the enemies keep a chance.
 * The same takedown again and again is seen coming: the third one within a quarter of a minute is blocked by whoever still
 * has his strength, and he hits back. What the black suit gives, it takes: rage and spikes cost some of his own health.
 */
final class Fair {
    private Fair() { }

    static final int SUPLEX = 0, SWEEP = 1;
    private static final int WINDOW = 15000, OFTEN = 2;
    private static final List<List<int[]>> used = List.of(new ArrayList<>(), new ArrayList<>());
    private static Object round;

    static void step(int ms) {
        if (round != Moves.round()) { round = Moves.round(); for (List<int[]> u : used) u.clear(); }
        for (List<int[]> u : used) u.removeIf(t -> (t[0] += ms) > WINDOW);
    }

    /** Is less than half of his strength left? The takedowns that end it need that: before, he would not stay where he is. */
    static boolean low(int i) throws ReflectiveOperationException { return Moves.health()[i] * 2 <= Moves.full(i); }

    /** Is he all but beaten? The last blow of Maximum Spider leaves only those in the web. */
    static boolean nearlyBeaten(int i) throws ReflectiveOperationException { return Moves.health()[i] * 10 <= Moves.full(i) * 3; }

    /** Can he be got hold of from close by? Dazed, worn down a little, in the middle of a row of blows, or from behind. */
    static boolean open(int i) throws ReflectiveOperationException {
        int dx = Game.num("bb", 0) - Moves.placeX(i);
        return Moves.mood(i) == 8 || Moves.health()[i] * 10 <= Moves.full(i) * 7 || Buttons.hits() > 1 || !Alarm.alerted(i) && Moves.looksRight(i) != dx > 0;
    }

    /** He tries this move on that man: does it fail? (It also counts as used.) */
    static boolean blocked(int move, int i) throws ReflectiveOperationException {
        boolean often = used.get(move).size() >= OFTEN, strong = Moves.health()[i] * 5 > Moves.full(i) * 2;
        if (!often || !strong || Moves.boss()) { used.get(move).add(new int[] {0}); return false; }
        used.get(move).clear();                                                            // after that he can surprise them again
        Moves.look(i, Game.num("bb", 0) >= Moves.placeX(i) ? 1 : -1);
        Alarm.say(i, "NOT AGAIN!");
        Game.run("j", i, 5);                                                               // the game's own blow
        return true;
    }

    /** The suit feeds on him: so much of 1024, but it never kills him. */
    static void cost(int health) {
        int now = Game.num("aY", 0);
        if (now > 160) { Difficulty.own(now - Math.max(160, now - health)); Game.setNum("aY", Math.max(160, now - health)); }
    }
}
