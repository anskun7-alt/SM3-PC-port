package pc;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Is a key really still down? Now and then Windows or Java never says that a key was let go, and Spider-Man walked on
 * by himself until that key was pressed again. So while a key counts as held, the keyboard itself is asked. Only the
 * keys the player pressed in this window are looked at, and only while they count as held.
 */
public final class Held {
    private Held() { }

    private static final Set<Integer> real = ConcurrentHashMap.newKeySet();           // pressed on a real keyboard (not by a check)
    private static final Map<Integer, Long> up = new HashMap<>();                      // since when the keyboard says it is up
    private static MethodHandle ask;
    private static boolean tried;

    /** The window heard a key go down or up. */
    public static void heard(int key, boolean down) {
        if (down) real.add(key); else real.remove(key);
    }

    /** Does the keyboard say, for a moment already, that this key is not down? */
    static boolean lost(int key) {
        if (!real.contains(key) || isDown(key)) { up.remove(key); return false; }
        long now = System.nanoTime();
        Long since = up.putIfAbsent(key, now);
        if (since == null || now - since < 60_000_000L) return false;                  // its own "let go" is on the way
        up.remove(key);
        real.remove(key);
        return true;
    }

    private static boolean isDown(int key) {
        if (!tried) {
            tried = true;
            try {
                SymbolLookup user = SymbolLookup.libraryLookup("user32.dll", Arena.global());
                ask = Linker.nativeLinker().downcallHandle(user.find("GetAsyncKeyState").orElseThrow(),
                        FunctionDescriptor.of(ValueLayout.JAVA_SHORT, ValueLayout.JAVA_INT));
            } catch (Throwable e) {
                ask = null;
            }
        }
        int[] codes = windows(key);
        if (ask == null || codes == null) return true;                                 // not known: what Java said stays
        try {
            for (int c : codes) if (((short) ask.invokeExact(c) & 0x8000) != 0) return true;
            return false;
        } catch (Throwable e) {
            ask = null;
            return true;
        }
    }

    /** Windows' own numbers for a Java key, or null for a key whose number is not sure (it differs between keyboards). */
    private static int[] windows(int key) {
        if (key >= 'A' && key <= 'Z' || key >= '0' && key <= '9' || key == ' ') return new int[] {key};
        if (key >= 0x25 && key <= 0x28) return new int[] {key, new int[] {0x64, 0x68, 0x66, 0x62}[key - 0x25]};      // arrows, also those of the number pad
        if (key >= 0xE0 && key <= 0xE3) { int i = new int[] {1, 3, 0, 2}[key - 0xE0]; return new int[] {0x25 + i, new int[] {0x64, 0x68, 0x66, 0x62}[i]}; }
        if (key >= 0x60 && key <= 0x69) return new int[] {key, new int[] {0x2D, 0x23, 0x28, 0x22, 0x25, 0x0C, 0x27, 0x24, 0x26, 0x21}[key - 0x60]};
        if (key == 10) return new int[] {13};
        if (key == 16 || key == 17 || key == 8 || key == 9) return new int[] {key};
        return null;
    }
}
