package pc;

/**
 * How many pictures a second really come, counted where they are made and where they reach the window.
 * F10 shows it in the corner. Costs next to nothing, so it always counts.
 */
public final class Pace {
    private Pace() { }

    public static volatile boolean shown;
    private static final int MANY = 1024;
    private static final long[] made = new long[MANY], seen = new long[MANY];
    private static int makes, sees;
    /** Time spent since the start, in thousandths of a thousandth: moving everything, drawing it, putting it into the window. */
    public static volatile long moves, draws, paints;
    private static long last;

    /** The loop: 0 = a picture is done and the next one begins, 1 = everything has moved, 2 = drawing begins, 3 = the picture is drawn (and waits for its time). */
    public static synchronized void at(int where) {
        long now = System.nanoTime();
        if (last != 0 && now - last < 1_000_000_000L) { if (where == 1) moves += now - last; else if (where == 3) draws += now - last; }
        last = now;
        if (where == 0) made[makes++ & MANY - 1] = now;
    }

    public static synchronized void painted(long from) {
        long now = System.nanoTime();
        paints += now - from;
        seen[sees++ & MANY - 1] = now;
    }

    /** {pictures in the last second, the longest gap between two of them in thousandths}: made, or put into the window. */
    public static synchronized double[] second(boolean window) {
        long[] t = window ? seen : made;
        int n = window ? sees : makes, count = 0;
        long now = System.nanoTime(), gap = 0;
        for (int i = n - 1; i > 0 && i > n - MANY + 1; i--) {
            long a = t[i & MANY - 1], b = t[i - 1 & MANY - 1];
            if (now - a > 1_000_000_000L) break;
            count++;
            gap = Math.max(gap, a - b);
        }
        return new double[] {count, gap / 1e6};
    }

    /**
     * Windows saves power on programs it takes for unimportant: it runs them slower and lets their pauses end late, which
     * makes the pictures come unevenly. This asks it not to do that to the game. Where it cannot be asked, nothing changes.
     */
    public static void steady() {
        if (!System.getProperty("os.name", "").startsWith("Windows")) return;
        try (java.lang.foreign.Arena a = java.lang.foreign.Arena.ofConfined()) {
            java.lang.foreign.ValueLayout.OfInt i = java.lang.foreign.ValueLayout.JAVA_INT;
            java.lang.foreign.AddressLayout p = java.lang.foreign.ValueLayout.ADDRESS;
            java.lang.foreign.Linker link = java.lang.foreign.Linker.nativeLinker();
            java.lang.foreign.SymbolLookup kernel = java.lang.foreign.SymbolLookup.libraryLookup("kernel32", a);
            java.lang.foreign.MemorySegment me = (java.lang.foreign.MemorySegment) link.downcallHandle(kernel.find("GetCurrentProcess").orElseThrow(),
                    java.lang.foreign.FunctionDescriptor.of(p)).invokeExact();
            java.lang.foreign.MemorySegment wish = a.allocate(12, 4);
            wish.set(i, 0, 1);                                    // version
            wish.set(i, 4, 1 | 4);                                // about its speed and its timers:
            wish.set(i, 8, 0);                                    // no saving
            int done = (int) link.downcallHandle(kernel.find("SetProcessInformation").orElseThrow(),
                    java.lang.foreign.FunctionDescriptor.of(i, p, i, p, i)).invokeExact(me, 4, wish, 12);      // 4 = ProcessPowerThrottling
            if (done == 0) Home.log("pace: Windows did not take the wish for steady timing");
        } catch (Throwable e) {
            Home.log("pace: Windows could not be asked for steady timing");
        }
    }

    public static String line() {
        double[] a = second(false), b = second(true);
        return Math.round(b[0]) + " pictures a second (made " + Math.round(a[0]) + ", longest gap " + Math.round(b[1]) + " ms)";
    }

    public static synchronized int count(boolean window) { return window ? sees : makes; }
    /** The time of that picture (by its number, as long as it is one of the last 1000). */
    public static synchronized long time(boolean window, int i) { return (window ? seen : made)[i & MANY - 1]; }
}
