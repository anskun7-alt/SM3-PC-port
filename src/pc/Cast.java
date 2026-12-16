package pc;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/** The people of other levels: the game itself loads their pictures and movements, from its own file, while a level runs. */
final class Cast {
    private Cast() { }

    private static final Map<Integer, Object[]> sets = new HashMap<>();
    private static Object loadedFor;

    /** Sandman 10240, the goblins 12288. */
    static Object[] of(int moves) throws ReflectiveOperationException {
        if (loadedFor != Moves.round()) { loadedFor = Moves.round(); sets.clear(); }
        Object[] all = sets.get(moves);
        if (all != null) return all;
        Method pictures = null, steps = null;
        for (Class<?> k = Game.canvas().getClass(); k != null; k = k.getSuperclass()) {
            for (Method m : k.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (p.length != 1 || p[0] != int.class) continue;
                if (pictures == null && m.getName().equals("a") && m.getReturnType().isArray() && m.getReturnType().getComponentType().getName().equals("b")) pictures = m;
                if (steps == null && k.getName().equals("c") && m.getName().equals("d") && m.getReturnType() == void.class) steps = m;
            }
        }
        if (pictures == null || steps == null) throw new NoSuchMethodException("pictures");
        pictures.setAccessible(true);
        steps.setAccessible(true);
        steps.invoke(Game.canvas(), moves);
        all = (Object[]) pictures.invoke(Game.canvas(), moves + 1);
        sets.put(moves, all);
        return all;
    }
}
