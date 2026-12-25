package pc;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

/**
 * Controllers, read straight from Windows; nothing has to be installed.
 *   Xbox controllers (and others that work the same way) through Windows' XInput;
 *   PlayStation and other controllers through Windows' joystick service (winmm).
 * A controller is found by itself when it is plugged in, also in the middle of a game.
 * Buttons are known by their place, named as on an Xbox controller: A B X Y LB RB LT RT BACK
 * START LS RS (PlayStation: Cross = A, Circle = B, Square = X, Triangle = Y).
 */
final class Pads implements Runnable {
    private static final String[] NAMES = {"UP", "DOWN", "LEFT", "RIGHT", "A", "B", "X", "Y",
                                           "LB", "RB", "LT", "RT", "BACK", "START", "LS", "RS"};
    private static final int UP = 1, DOWN = 2, LEFT = 4, RIGHT = 8, A = 16, B = 32, X = 64, Y = 128,
            LB = 256, RB = 512, LT = 1024, RT = 2048, BACK = 4096, START = 8192, LS = 16384, RS = 32768;
    private static final int SONY = 0x054C;

    private static volatile String connected = "";
    private static volatile long rumbleUntil;
    private static volatile boolean rumbleAsked;

    static void start() {
        try {
            Thread t = new Thread(new Pads(), "controllers");
            t.setDaemon(true);
            t.setPriority(Thread.NORM_PRIORITY + 1);
            t.start();
        } catch (Throwable e) {
            Home.log("controllers: could not be started", e);
        }
    }

    /** The kind of controller plugged in: xbox, playstation, or "" for none. */
    static String connected() { return connected; }

    static void rumble(int ms) {
        rumbleUntil = System.currentTimeMillis() + Math.max(80, Math.min(ms, 1000));
        rumbleAsked = true;
    }

    private MethodHandle xGet, xSet, joyPos, joyCaps;
    private MemorySegment xState, xShake, joyInfo, caps;
    private final boolean[] xOn = new boolean[4], jOn = new boolean[8], jSony = new boolean[8],
            jReal = new boolean[8], jHat = new boolean[8], jRested = new boolean[8], xRested = new boolean[4];
    private final int[] xWas = new int[4], jWas = new int[8];
    private final int[][] jRange = new int[8][4];             // x least, x most, y least, y most
    private boolean shaking;

    private void open() throws Throwable {
        Linker linker = Linker.nativeLinker();
        Arena arena = Arena.global();
        for (String dll : new String[] {"xinput1_4.dll", "xinput1_3.dll", "xinput9_1_0.dll"}) {
            try {
                SymbolLookup x = SymbolLookup.libraryLookup(dll, arena);
                FunctionDescriptor two = FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS);
                xGet = linker.downcallHandle(x.find("XInputGetState").orElseThrow(), two);
                xSet = linker.downcallHandle(x.find("XInputSetState").orElseThrow(), two);
                break;
            } catch (Throwable e) {
                xGet = null;
            }
        }
        try {
            SymbolLookup w = SymbolLookup.libraryLookup("winmm.dll", arena);
            joyPos = linker.downcallHandle(w.find("joyGetPosEx").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
            joyCaps = linker.downcallHandle(w.find("joyGetDevCapsW").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        } catch (Throwable e) {
            joyPos = null;
        }
        xState = arena.allocate(16, 8);
        xShake = arena.allocate(4, 8);
        joyInfo = arena.allocate(52, 8);
        caps = arena.allocate(728, 8);
        if (xGet == null && joyPos == null) throw new IllegalStateException("Windows gave no way to read controllers");
    }

    @Override public void run() {
        try {
            open();
            long nextLook = 0;
            while (true) {
                long now = System.nanoTime();
                boolean look = now >= nextLook;                 // look for newly plugged-in controllers every 2 seconds
                if (look) nextLook = now + 2_000_000_000L;
                int xCount = 0;
                String kind = "";
                if (xGet != null) for (int i = 0; i < 4; i++) {
                    if (!xOn[i] && !look) continue;
                    boolean on = (int) xGet.invokeExact(i, xState) == 0;
                    if (on) {
                        xCount++;
                        kind = "xbox";
                        int b = readX();
                        if (b == 0) xRested[i] = true;
                        if (xRested[i]) report("x" + i, "xbox", xWas[i], xWas[i] = b);
                    } else if (xOn[i]) {
                        report("x" + i, "xbox", xWas[i], xWas[i] = 0);
                    }
                    if (!on) xRested[i] = false;
                    xOn[i] = on;
                }
                if (joyPos != null) for (int j = 0; j < jOn.length; j++) {
                    if (!jOn[j] && !look) continue;
                    joyInfo.set(ValueLayout.JAVA_INT, 0, 52);
                    joyInfo.set(ValueLayout.JAVA_INT, 4, 0xFF);           // everything
                    boolean on = (int) joyPos.invokeExact(j, joyInfo) == 0;
                    if (on && !jOn[j]) describe(j);
                    // a controller XInput already reads would be heard twice: only PlayStation ones are read here then
                    boolean use = on && jReal[j] && (jSony[j] || xCount == 0);
                    String k = jSony[j] ? "playstation" : "xbox";
                    if (use) {
                        // Nothing counts before the controller was seen at rest once: some report
                        // "pushed up and left" until they are really used, which would hold Up for ever.
                        int b = readJoy(j);
                        if (b == 0) jRested[j] = true;
                        if (jRested[j]) {
                            if (kind.isEmpty() || jSony[j]) kind = k;
                            report("j" + j, k, jWas[j], jWas[j] = b);
                        }
                    } else if (jWas[j] != 0) {
                        report("j" + j, k, jWas[j], jWas[j] = 0);
                    }
                    if (!on) jRested[j] = false;
                    jOn[j] = on;
                }
                Spin.feed(rightX, rightY);
                rightX = rightY = 0;
                connected = kind;
                shake();
                Thread.sleep(8);
            }
        } catch (InterruptedException e) {
            // closing
        } catch (Throwable e) {
            connected = "";
            Home.log("controllers: not available on this PC", e);
        }
    }

    private void report(String device, String kind, int was, int now) {
        int changed = was ^ now;
        if (changed == 0) return;
        for (int i = 0; i < NAMES.length; i++) {
            int bit = 1 << i;
            if ((changed & bit) != 0) Input.pad(device, kind, NAMES[i], (now & bit) != 0);
        }
    }

    /** XINPUT_STATE: packet (4 bytes), buttons (2), left trigger, right trigger, left stick x, y, right stick x, y. */
    private int readX() {
        int raw = xState.get(ValueLayout.JAVA_SHORT, 4) & 0xFFFF;
        int lt = xState.get(ValueLayout.JAVA_BYTE, 6) & 0xFF, rt = xState.get(ValueLayout.JAVA_BYTE, 7) & 0xFF;
        int lx = xState.get(ValueLayout.JAVA_SHORT, 8), ly = xState.get(ValueLayout.JAVA_SHORT, 10);
        int b = 0;
        if ((raw & 0x0001) != 0) b |= UP;
        if ((raw & 0x0002) != 0) b |= DOWN;
        if ((raw & 0x0004) != 0) b |= LEFT;
        if ((raw & 0x0008) != 0) b |= RIGHT;
        if ((raw & 0x0010) != 0) b |= START;
        if ((raw & 0x0020) != 0) b |= BACK;
        if ((raw & 0x0040) != 0) b |= LS;
        if ((raw & 0x0080) != 0) b |= RS;
        if ((raw & 0x0100) != 0) b |= LB;
        if ((raw & 0x0200) != 0) b |= RB;
        if ((raw & 0x1000) != 0) b |= A;
        if ((raw & 0x2000) != 0) b |= B;
        if ((raw & 0x4000) != 0) b |= X;
        if ((raw & 0x8000) != 0) b |= Y;
        if (lt > 100) b |= LT;
        if (rt > 100) b |= RT;
        right(xState.get(ValueLayout.JAVA_SHORT, 12) / 32767.0, -xState.get(ValueLayout.JAVA_SHORT, 14) / 32767.0);
        return b | stick(lx / 32767.0, -ly / 32767.0);
    }

    private double rightX, rightY;

    /** The right stick of one controller: the one pushed furthest counts. */
    private void right(double x, double y) { if (Math.hypot(x, y) > Math.hypot(rightX, rightY)) { rightX = x; rightY = y; } }

    /** The stick as four directions; a push of less than 45% is the stick at rest. */
    private static int stick(double x, double y) {
        int b = 0;
        if (x < -0.45) b |= LEFT;
        if (x > 0.45) b |= RIGHT;
        if (y < -0.45) b |= UP;
        if (y > 0.45) b |= DOWN;
        return b;
    }

    /**
     * JOYCAPSW: maker (2 bytes), product (2), name (64), then x least, x most, y least, y most (4 each);
     * at 92 the number of buttons, at 128 what it has (bit 16: a D-pad), at 136 the number of axes.
     * Windows also lists things that are no controller at all (parts of a touchpad or keyboard, with
     * no buttons and no stick): those are left alone.
     */
    private void describe(int j) {
        jSony[j] = false;
        jReal[j] = false;
        jHat[j] = false;
        jRange[j] = new int[] {0, 65535, 0, 65535};
        try {
            if ((int) joyCaps.invokeExact((long) j, caps, 728) != 0) return;
            jSony[j] = (caps.get(ValueLayout.JAVA_SHORT, 0) & 0xFFFF) == SONY;
            int buttons = caps.get(ValueLayout.JAVA_INT, 92), axes = caps.get(ValueLayout.JAVA_INT, 136);
            jReal[j] = buttons >= 4 && axes >= 2;
            jHat[j] = (caps.get(ValueLayout.JAVA_INT, 128) & 16) != 0;
            int[] r = {caps.get(ValueLayout.JAVA_INT, 68), caps.get(ValueLayout.JAVA_INT, 72),
                       caps.get(ValueLayout.JAVA_INT, 76), caps.get(ValueLayout.JAVA_INT, 80)};
            if (r[1] > r[0] && r[3] > r[2]) jRange[j] = r;
        } catch (Throwable e) {
            // the usual range then
        }
    }

    /** JOYINFOEX: size, flags, x, y, z, r, u, v, buttons, button count, hat, two spare (4 bytes each). */
    private int readJoy(int j) {
        int x = joyInfo.get(ValueLayout.JAVA_INT, 8), y = joyInfo.get(ValueLayout.JAVA_INT, 12);
        int raw = joyInfo.get(ValueLayout.JAVA_INT, 32), hat = joyInfo.get(ValueLayout.JAVA_INT, 40) & 0xFFFF;
        int[] r = jRange[j];
        double fx = (x - (r[0] + r[1]) / 2.0) / ((r[1] - r[0]) / 2.0), fy = (y - (r[2] + r[3]) / 2.0) / ((r[3] - r[2]) / 2.0);
        right((joyInfo.get(ValueLayout.JAVA_INT, 16) - 32767.5) / 32767.5, (joyInfo.get(ValueLayout.JAVA_INT, 20) - 32767.5) / 32767.5);      // z and r: the right stick of most
        int b = stick(fx, fy);
        if (jHat[j] && hat != 0xFFFF && hat <= 36000) {
            if (hat >= 31500 - 2250 || hat <= 4500 + 2250) b |= UP;
            if (hat >= 4500 - 2250 && hat <= 13500 + 2250) b |= RIGHT;
            if (hat >= 13500 - 2250 && hat <= 22500 + 2250) b |= DOWN;
            if (hat >= 22500 - 2250 && hat <= 31500 + 2250) b |= LEFT;
        }
        int[] order = jSony[j]
                ? new int[] {X, A, B, Y, LB, RB, LT, RT, BACK, START, LS, RS}      // Square Cross Circle Triangle L1 R1 L2 R2 Share Options L3 R3
                : new int[] {A, B, X, Y, LB, RB, BACK, START, LS, RS};
        for (int i = 0; i < order.length; i++) if ((raw & (1 << i)) != 0) b |= order[i];
        return b;
    }

    /** Xbox controllers can shake; XINPUT_VIBRATION is two strengths of 2 bytes each. */
    private void shake() throws Throwable {
        if (xSet == null) return;
        boolean want = rumbleAsked && System.currentTimeMillis() < rumbleUntil;
        if (want == shaking) return;
        if (!want) rumbleAsked = false;
        shaking = want;
        xShake.set(ValueLayout.JAVA_SHORT, 0, (short) (want ? 26000 : 0));
        xShake.set(ValueLayout.JAVA_SHORT, 2, (short) (want ? 18000 : 0));
        for (int i = 0; i < 4; i++) if (xOn[i]) { int ignored = (int) xSet.invokeExact(i, xShake); }
    }
}
