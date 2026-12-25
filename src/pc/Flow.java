package pc;

/**
 * One move runs into the next. The phone let every blow, web and landing play to its end before it listened to a button
 * again, and here every greater move was followed by a moment in which all buttons were dead. Now the end of a move, when
 * the blow has landed or the web is on its way, gives way to whatever is pressed: the next blow, a jump, a dodge. The blow
 * itself is never cut short, only what comes after it.
 */
final class Flow {
    private Flow() { }

    private static final int REST = 12, LANDS = 6, WEB_OUT = 24, LIES = 48, RISES = 42;
    private static final int HAS_HIT = 125, WEB_AWAY = 150, FIST = 230, LAIN = 320;  // a blow is seen to land; the ball has left his hand; the fist in the floor; so long he lies there at least
    private static int was = -1, in;

    static void afresh() { was = -1; in = 0; }

    /** The blow of the row he is at has landed, and has been seen to land. */
    static boolean landed() { int now = Game.num("aX", 0); return Options.moves && now == was && in >= HAS_HIT && (now == 39 || now == 37 || now == 27); }

    private static boolean dazed;                                                          // (the game itself calls him dazed the moment the fourth blow lands)
    private static int reels = -1, strength;                                               // who still reeled in the picture before, within his reach, and with how much strength

    /** The phone lets nobody be hit who still reels from the blow before: with a row that flows, every third blow did nothing. Now it counts. */
    private static void counts(int now) throws ReflectiveOperationException {
        boolean blow = now == 39 || now == 37 || now == 27 || now == 31;
        int i = Game.num("br", -1);
        if (blow && in == 0 && i >= 0 && i == reels && i < Moves.count() && Moves.alive(i) && Moves.health()[i] >= strength && !(Moves.boss() && i == 0)) {
            Game.run("e", i, now == 27 ? 23 : 22);
            Game.run("g", i, dazed ? 4 : 20);
            Game.run("g", 9);
        }
        boolean winds = now == 38 || now == 36 || now == 26 || now == 30;
        reels = winds && i >= 0 && i < Moves.count() && (Moves.doing(i) == 22 || Moves.doing(i) == 23) ? i : -1;
        strength = reels >= 0 ? Moves.health()[i] : 0;
        dazed = reels >= 0 && Moves.webbed(i);
    }

    /** The game puts him onto a roof edge he only brushes, and he is pushed off it again at once: for that moment he does not stand. */
    static boolean slips() throws ReflectiveOperationException {
        int x = Game.num("bb", 0), y = Game.num("bc", 0);
        return Options.moves && in < 120 && !Game.flag("R", false) && !Moves.ground(x, y) && !Moves.ground(x - 12, y) && !Moves.ground(x + 12, y);
    }

    /** Once in every picture, before the moves are asked. */
    static void step(int ms) throws ReflectiveOperationException {
        int now = Game.num("aX", 0);
        if (now != was) { was = now; in = 0; } else in += ms;
        if (!Moves.busy()) counts(now); else reels = -1;
        if (!Input.ownWeb() || Game.num("ak", 0) < 2 || Game.num("aY", 0) <= 0 || Game.flag("R", false) || Game.flag("al", false) || Game.flag("X", false) || Moves.busy()) return;
        boolean jump = Input.jumpWaits(), roll = Buttons.dodge && (Moves.way() != 0 || Moves.downHeld()), hands = Buttons.hands();
        if (now == LIES) {                                                                  // he does not have to lie there: up with a jump of the legs, or he rolls away from them
            if (in < LAIN || !jump && !roll && !hands) return;
            if (roll && Moves.way() != 0) { stands(); return; }
            Input.jumpPressed();
            Buttons.handsUsed();
            Game.run("l", RISES);
            Game.setNum("bk", Game.num("aW", 0));
            return;
        }
        boolean over = landed() || now == REST || now == LANDS && in >= (Moves.slammed() ? FIST : 0) || now == WEB_OUT && in >= WEB_AWAY || now <= 1 && in < 90;                         // (or he has just come to stand after a move: a jump asked for during it)
        if (!over || slips()) return;
        if (jump) {
            Input.jumpPressed();
            Moves.forgetJump();                                                             // the game must not hear of it once more: in the black suit a second press means the high jump
            Game.setNum("bx", 0);
            Game.run("l", 7);
            Game.setNum("bk", 8);
            return;
        }
        if (roll || now != REST && hands && Buttons.hits() == 0 || now == WEB_OUT && Buttons.finisher) stands();      // what was pressed begins in this same picture
    }

    private static void stands() {
        Game.setNum("bx", 0);
        Game.run("l", 0);
        was = 0;
        in = 0;
    }

    /** In the middle of a move in the air, or at its end: a web, and he swings on. */
    static void swings(int x, int y, int way) throws ReflectiveOperationException {
        if (Moves.ground(x, y + 8)) y -= 16;
        Moves.place(x, y);
        Game.setFlag("U", way > 0);
        Game.setNum("bo", way > 0 ? 0 : 2);
        Game.setNum("bk", 17);
        Game.setNum("bl", 0);
        Game.setNum("bm", 0);
        Game.run("l", 22);
        Game.run("X");
    }

    /** Is something asked for that he could do from the middle of the air? (A blow, a web, a dodge.) */
    static boolean asked() { return Buttons.hands() || Buttons.web || Buttons.dodge; }
}
