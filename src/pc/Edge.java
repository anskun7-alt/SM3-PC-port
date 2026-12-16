package pc;

import java.lang.reflect.Field;

/**
 * The front of a building reaches further than the wall that stops him, and the game draws it over the people: who
 * walked up to such a wall was half gone behind it. Here he is drawn beside the front; where he is for the game does
 * not change.
 */
final class Edge {
    private Edge() { }

    private static final int HALF = 21, MOST = 34;
    private static Field w, l, t;
    private static double shown;

    private static Field shorts(String name) {
        for (Field f : Game.canvas().getClass().getDeclaredFields()) if (f.getName().equals(name) && f.getType() == short[].class) { f.setAccessible(true); return f; }
        return null;
    }

    /** How far beside his place he is drawn now. */
    static int shift() {
        try {
            int want = find();
            shown += Math.max(-5, Math.min(5, want - shown));                              // no jump when he comes close or leaves
            return (int) Math.round(shown);
        } catch (ReflectiveOperationException | RuntimeException e) { return 0; }
    }

    private static int find() throws ReflectiveOperationException {
        if (Game.flag("aP", false)) return 0;
        int x = Game.num("bb", 0), y = Game.num("bc", 0), now = Game.num("aX", 0);
        boolean holds = Game.flag("R", false);
        if (holds && now != 1 && now != 3) return 0;                                       // on a ceiling, or turning
        int middle = holds ? y : y - 28;
        boolean wallLeft = Moves.solid(x - 30, middle), wallRight = Moves.solid(x + 30, middle);
        if (wallLeft == wallRight) return 0;
        int side = wallLeft ? 1 : -1, edge = holds ? (x + 11) / 22 * 22 : side > 0 ? ((x - 30) / 22 + 1) * 22 : (x + 30) / 22 * 22, front = front(edge, middle, side);
        return front == edge ? 0 : side * Math.max(0, Math.min(MOST, side * (front - x) + (holds ? -9 : HALF)));
    }

    /** Where the front of the building ends that one sees, for a wall whose own edge is there (side 1: the free place is to the right of it). */
    static int front(int edge, int middle, int side) throws ReflectiveOperationException {
        if (w == null) { w = shorts("F"); l = shorts("G"); t = shorts("H"); }
        Object[] pictures = Game.pictures("l");
        if (w == null || l == null || t == null || pictures == null) return edge;
        short[] which = (short[]) w.get(null), left = (short[]) l.get(null), top = (short[]) t.get(null);
        int most = edge;
        for (int i = 0, n = Math.min(Game.num("bS", 0), which.length); i < n; i++) {
            Object p = which[i] >= 0 && which[i] < pictures.length ? pictures[which[i]] : null;
            if (p == null) continue;
            int[] r = Game.measure(p);
            int from = left[i] + r[0], to = from + r[2], up = top[i] + r[1];
            if (r[3] < 18 || up > middle || up + r[3] < middle || from > edge + 2 || to < edge - 2) continue;      // not a piece of this wall's front
            most = side > 0 ? Math.max(most, to) : Math.min(most, from);
        }
        return most;
    }
}
