package pc;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.microedition.lcdui.Graphics;

/**
 * The last fight, the hardest one: when Venom has lost half of his strength Sandman and the Goblin come to finish
 * Spider-Man together with him. When those two are gone and Venom cannot any more, metal rods are driven into the
 * ground around him and struck until the suit lets go of him.
 */
final class Final {
    private Final() { }

    private static final int VENOM = 0, ALL = 1, RAGE = 2, RODS = 3, RING = 4, LOOSE = 5, OVER = 6;
    private static final int WITH = 46, KEEPS = 22, LAST = 13, FOUR = 4, SET = 19000;
    private static final int[] AT = {-96, -50, 50, 96};

    private static int stage, time, rest, words;
    private static String text;
    private static boolean here;
    private static final List<Rival> rivals = new CopyOnWriteArrayList<>();
    private static Rival turn;
    private static int turnIn;

    // the rods
    private static int middle, floor, struck;
    private static final int[] rod = new int[FOUR];
    private static double ring;

    static void begin(int level) {
        here = level == 14;
        stage = VENOM;
        time = 0; rest = 0; text = null; turn = null; turnIn = 1500; ring = 0; floor = 792;
        rivals.clear();
    }

    /** Is the Goblin one of them now? */
    static boolean goblin() { for (Rival r : rivals) if (!r.sand) return true; return false; }

    static boolean busy() { return false; }
    static boolean drawing() { return here && stage != VENOM; }
    static boolean rods() { return here && stage >= RODS && stage < OVER; }
    static int healsTo() { return stage == VENOM ? 72 : stage == ALL ? WITH : 30; }
    static boolean warns() { for (Rival r : rivals) if (r.warns()) return true; return false; }

    /** He does not lose more than this before it is time (in hundredths). */
    static int least() { return !here ? 0 : stage == VENOM ? WITH : stage == ALL ? KEEPS : stage == RAGE ? LAST : stage < OVER ? 1 : 0; }

    private static void tell(String what) { text = what; words = 3200; }

    static void step(int ms, boolean free) throws ReflectiveOperationException {
        if (!here) return;
        words -= ms;
        time += ms;
        int part = Bosses.part(100);
        if (stage == VENOM && part <= WITH && !Symbiote.harryHere()) {
            stage = ALL;
            time = 0;
            Cast.of(10240);
            Cast.of(12288);
            rivals.add(new Rival(true));
            rivals.add(new Rival(false));
            tell("SANDMAN COMES. THE SUIT TAKES HARRY!");
            Bosses.say("NOW ALL OF US!");
            Game.run("x", 500);
        } else if (stage == ALL) {
            if ((rest += ms) > 8500) rest = 0;
            if (rest > 5000) Symbiote.hold(200);                                           // one after the other, so that there is a chance
            if (turn == null || !turn.acting()) {
                if ((turnIn -= ms) < 0 && !Symbiote.lies()) {
                    turnIn = Difficulty.pause(1300 + Bosses.random.nextInt(900));
                    Rival next = null;
                    for (Rival r : rivals) if (r.ready() && r != turn) next = r;
                    if (next == null) for (Rival r : rivals) if (r.ready()) next = r;
                    if (next != null) { turn = next; next.go(); }
                }
            }
            boolean goblin = goblin();
            for (Rival r : rivals) r.step(ms, free);
            rivals.removeIf(r -> r.gone);
            if (goblin && !goblin()) tell("HARRY IS HIMSELF AGAIN");
            if (rivals.isEmpty()) { stage = RAGE; time = 0; Bosses.say("THEN WE DO IT ALONE!"); }
        } else if (stage == RAGE && part <= LAST) {
            stage = RODS;
            time = 0;
            middle = Math.max(150, Math.min(444, Bosses.x()));
            java.util.Arrays.fill(rod, -1);
            ring = 0;
            tell(Rods.mine() ? "SET THE RODS AROUND HIM" : "GET THE RODS!");
            Symbiote.hold(900);
        } else if (stage == RODS || stage == RING) rods(ms, free);
        if (stage == RING || stage == LOOSE) Buttons.used();                               // nothing else starts from all that striking
        if (stage == LOOSE) {
            Symbiote.hold(900);
            Art.still(Moves.bossClock(), 61 + time / 80 % 2);
            if (time % 160 < ms) Game.run("x", 140);
            if (time > 2600) {
                stage = OVER;
                Bosses.moods()[0] = 2;
                Game.run("g", 10);
                Game.run("p", 5000);
            }
        }
    }

    private static void rods(int ms, boolean free) throws ReflectiveOperationException {
        int px = Game.num("bb", 0), py = Game.num("bc", 0), set = 0, x = Bosses.x();
        Symbiote.hold(900);
        if (x != middle) Moves.drag(0, x + Math.max(-3, Math.min(3, middle - x)), floor);
        Art.still(Moves.bossClock(), stage == RING ? 61 + (time / 110 & 1) : 50 + (time / 400 & 1));
        if (stage == RODS && !Rods.mine()) { time -= ms; return; }                          // first he has to fetch them
        boolean low = Game.flag("R", false) && Game.num("aX", 0) <= 5 || Game.num("aX", 0) == 7;     // down on the floor: the down key does that
        boolean on = free && !Rods.posing() && (Venom.stands() || low) && Math.abs(py - floor) < 8;
        for (int i = 0; i < FOUR; i++) {
            if (rod[i] >= 0) {
                int before = rod[i];
                rod[i] += ms;
                set++;
                if (before < 190 && rod[i] >= 190 && stage != LOOSE) { Game.run("g", 12); Game.run("x", 200); Moves.dust(middle + AT[i], floor); }
                continue;
            }
            if (!on || Math.abs(px - middle - AT[i]) > 20) continue;
            Prompts.offer("Drive a rod in", Prompts.DOWN, Moves.webButton());
            if (Buttons.web && Moves.downHeld()) {
                Buttons.used();
                if (low) { Game.setFlag("R", false); Game.run("l", 0); Game.setNum("bk", 0); }
                rod[i] = 0;
                Rods.drive(AT[i] > 0 ? -1 : 1);
                on = false;
            }
        }
        struck = Math.max(0, struck - ms);
        if (stage == RODS) {
            if (set == FOUR) { stage = RING; time = 0; ring = .3; tell("STRIKE THEM! DO NOT STOP!"); return; }
        } else {
            ring -= ms * .00016;
            boolean near = false;
            for (int a : AT) near |= Math.abs(px - middle - a) < 34;
            if (on && near) {
                Prompts.offer("Strike the rods", Prompts.FINISH);
                if (Buttons.finisher) {
                    Buttons.used();
                    struck = 260;
                    ring += .075 * Difficulty.qte();
                    Rods.strike(Math.abs(px - middle) > 73 == px < middle ? 1 : -1);
                    Game.run("g", 12);
                    Game.run("x", 170);
                }
            }
            if (ring >= 1) { stage = LOOSE; time = 0; Bosses.say("NOOO! LET US BE!"); Game.run("g", 10); return; }
        }
        if (time < SET && ring > -.05) return;
        Rods.lie(middle > 300 ? middle - 130 : middle + 130);
        stage = RAGE;                                                                      // he is back, and it has to be earned again
        time = 0;
        Moves.health()[0] = (short) (Moves.full(0) * 28 / 100);
        Bosses.say("WE ARE STILL HERE!");
    }

    /** Only for trying things out: the two others leave him. */
    static boolean alone() {
        if (stage != ALL || rivals.isEmpty()) return false;
        for (Rival r : rivals) if (r.act != Rival.LEAVES) { r.flame.stop(); r.to(Rival.LEAVES); }
        return true;
    }

    /** Whom Harry throws at, and what his bomb does to the others. */
    static int target(int venom) {
        for (Rival r : rivals) if (r.act == Rival.LIES || r.act == Rival.STANDS) return (int) r.x;
        return venom;
    }

    static void bombed(int x) {
        for (Rival r : rivals) if (Math.abs(r.x - x) < 60 && (r.act == Rival.LIES || r.act == Rival.STANDS)) r.hurt();
    }

    // ---- the two others -----------------------------------------------------------------------------------------------

    private static final class Rival {
        static final int AWAY = 0, RISES = 1, WINDS = 2, STRIKES = 3, STANDS = 4, SINKS = 5, FLIES = 6, AIMS = 7, DIVES = 8, LIES = 9, LEAVES = 10, FIRES = 11;
        private static final int[][] SHOWS = {{102}, {7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17}, {34, 35, 36, 37, 38}, {39, 40, 41, 42, 43, 44}, {18, 20, 22, 24, 26, 28}, {17, 16, 15, 14, 12, 10, 8}};
        private static final int[] FALLS = {51, 52, 53, 54, 55, 94, 95, 96}, EACH = {100, 56, 124, 70, 120, 60};
        private final Flame flame = new Flame();
        private int burnt;
        final boolean sand;
        final int clock, full;
        int act, time, way = 1, hp, flash, pulled = -1;
        double x, y, tx, ty;
        boolean hit, gone;

        Rival(boolean sand) {
            this.sand = sand;
            clock = sand ? 910 : 911;
            full = hp = sand ? 9 : 8;
            act = sand ? AWAY : FLIES;
            x = sand ? 300 : -70;
            y = floor - (sand ? 0 : 150);
            Game.startClock(clock, sand ? 10240 : 12288, 0);
        }

        boolean warns() { return act == WINDS || act == AIMS || flame.warns(); }
        boolean ready() { return sand ? act == AWAY && time > 500 : act == FLIES && x > 60 && x < 530; }
        boolean acting() { return act == RISES || act == WINDS || act == STRIKES || act == AIMS || act == DIVES || act == FIRES; }

        private void to(int what) { act = what; time = 0; hit = false; }

        void go() {
            int px = Game.num("bb", 0);
            if (sand) {
                way = px > 300 ? 1 : -1;
                x = px - way * 58;
                to(RISES);
            } else {
                way = px >= x ? 1 : -1;
                int py = Game.num("bc", 0);
                if (burnt++ % 2 == 0 && Math.abs(px - x) < 200 && Math.abs(px - x) > 20) {                         // every other time with fire, when he is near enough
                    to(FIRES);
                    try { flame.start(px, py, x + way * 24, y - 6); } catch (ReflectiveOperationException e) { to(AIMS); }
                } else to(AIMS);
            }
            Game.run("g", sand ? 10 : 7);
        }

        void hurt() {
            hp--;
            flash = 220;
            Game.run("g", 9);
            if (hp <= 0 && act != LEAVES) { flame.stop(); to(LEAVES); }
        }

        void step(int ms, boolean free) throws ReflectiveOperationException {
            int px = Game.num("bb", 0), py = Game.num("bc", 0), state = Game.num("aX", 0);
            time += ms;
            flash = Math.max(0, flash - ms);
            boolean safe = Moves.safe() || Symbiote.lies(), close = Math.abs(px - x) < 62 && Math.abs(py - floor) < 50;
            if (flash <= 0 && close && (act == STANDS || act == LIES || act == WINDS) && (free && (Buttons.hands() || Buttons.takedown()) || state == 15 || state == 20 || state == 58)) hurt();
            if (sand) { sand(ms, px, py, safe); return; }
            int picture = 38 + time / 90 % 4;
            if (act == FLIES) {
                x += way * ms * .12;
                y += (floor - 150 + 14 * Math.sin(time / 500.0) - y) * Math.min(1, ms * .004);
                if (x < 70) way = 1;
                if (x > 520) way = -1;
            } else if (act == AIMS) {
                picture = 32 + time / 120 % 3;
                way = px >= x ? 1 : -1;
                y -= ms * .02;
                if (time > 700) {
                    double far = Math.max(60, Math.hypot(px - x, floor - 34 - y));
                    tx = (px - x) / far;
                    ty = (floor - 34 - y) / far;
                    to(DIVES);
                    Game.run("g", 7);
                }
            } else if (act == DIVES) {
                picture = 37;
                x += tx * ms * .42;
                y += ty * ms * .42;
                if (y > floor - 26) { y = floor - 26; ty = 0; tx = way; }
                if (!hit && Math.abs(px - x) < 30 && Math.abs(py - 26 - y) < 34 && !safe) { hit = true; Moves.knock(95, (int) (x - way * 20)); }
                if (time > 900 || x < 24 || x > 570) { x = Math.max(24, Math.min(570, x)); to(FLIES); }
            } else if (act == FIRES) {                                                         // he comes lower and burns the street before him
                way = px >= x ? 1 : -1;
                y += (floor - 104 - y) * Math.min(1, ms * .005);
                if (Math.abs(px - x) > 120) x += way * ms * .05;
                flame.step(ms, x + way * 24, y - 6, px, py, safe);
                if (!flame.on()) to(FLIES);
            } else if (act == LIES) {
                picture = time < 200 ? 66 : time < 1500 ? 68 : time < 2300 ? 62 : 24;
                y += (floor - y) * Math.min(1, ms * .02);
                if (time > 2600) to(FLIES);
            } else if (act == LEAVES) {
                picture = 35;
                x += way * ms * .3;
                y -= ms * .28;
                if (time > 1500) gone = true;
            }
            if ((act == AIMS || act == FLIES || act == FIRES) && pulled < 0 && free && Input.ownWeb() && Venom.stands() && Math.hypot(px - x, py - y) < 210) {
                Prompts.offer("Pull the Goblin down", Prompts.UP, Moves.webButton());
                if (Buttons.web && Input.upHeld()) { Buttons.used(); pulled = 0; Fury.face(x >= px ? 1 : -1); Game.run("g", 7); }
            }
            if (pulled >= 0 && (pulled += ms) > 200) {
                pulled = -1;
                Game.run("x", 200);
                if (act != LEAVES) hurt();
                flame.stop();
                if (act != LEAVES) to(LIES);
            }
            Art.still(clock, picture);
        }

        private void sand(int ms, int px, int py, boolean safe) throws ReflectiveOperationException {
            y = floor;
            if (act == RISES && time > 620) to(WINDS);
            else if (act == WINDS && time > 620) to(STRIKES);
            else if (act == STRIKES) {
                if (!hit && time > 110 && way * (px - x) > -8 && Math.abs(px - x) < 78 && py > floor - 30 && !safe) { hit = true; Game.run("x", 260); Moves.knock(110, (int) x); }
                if (time > 480) to(STANDS);
            } else if (act == STANDS && time > 1900) to(SINKS);
            else if (act == SINKS && time > 420) to(AWAY);
            else if (act == LEAVES && time > 900) gone = true;
            int[] own = act == LEAVES ? FALLS : SHOWS[act];
            int at = time / (act == LEAVES ? 112 : EACH[act]);
            Art.still(clock, own[act == STANDS ? at % own.length : Math.min(own.length - 1, at)]);
        }

        void draw(Graphics g, int left, int top) throws ReflectiveOperationException {
            if (act == AWAY) return;
            if (!sand && act == LIES) {                                                        // down, but still on his glider
                Game.startClock(912, 12288, 0);
                Art.still(912, 45);
                Game.drawSet(g, Cast.of(12288), 912, (int) x - left, (int) y - top, 0);
            }
            if (flash / 40 % 2 == 0) Game.drawSet(g, Cast.of(sand ? 10240 : 12288), clock, (int) x - left, (int) y - top, way > 0 ? 0 : 2);
            if (act == FIRES) flame.draw(g, left, top);
            int bx = (int) x - left - 25, by = (int) y - top - 70;
            box(g, 0x05070E, bx - 1, by - 1, 52, 5);
            box(g, 0xD01818, bx, by, Math.max(0, 50 * hp / full), 3);
            if (pulled >= 0) Webs.shot(g, Game.num("bb", 0) - left, Game.num("bf", 0) + 18 - top, (int) x - left, (int) y - top - 24, pulled / 120.0);
        }
    }

    // ---- pictures ---------------------------------------------------------------------------------------------------------

    private static void box(Graphics g, int colour, int x, int y, int wide, int high) { g.setColor(colour); g.fillRect(x, y, wide, high); }

    static void under(Graphics g, int left, int top) {
        if (!rods()) return;
        for (int i = 0; i < FOUR; i++) {
            int x = middle + AT[i] - left, y = floor + 2 - top;
            if (rod[i] < 0) {                                                              // where one has to go
                if (!Rods.mine() || System.currentTimeMillis() / 260 % 2 != 0) continue;
                box(g, 0xF4F6FF, x - 8, y, 16, 1);
                box(g, 0x8FA8D8, x - 6, y + 1, 12, 1);
                for (int d = 0; d < 5; d++) box(g, 0xF4F6FF, x - 4 + d, y - 16 + d, 9 - 2 * d, 1);
                continue;
            }
            double p = 1;
            if (rod[i] < 185) continue;                                                        // still in his hands
            int shake = struck > 0 || stage == LOOSE ? (int) Math.round(2 * Math.sin(System.currentTimeMillis() / 14.0 + i)) : 0, foot = (int) (y - 40 * (1 - p * p));
            for (int s = 0; s < 76; s += 4) {
                int off = shake * s / 76;
                box(g, 0x14181E, x - 3 + off, foot - s - 4, 7, 4);
                box(g, 0x5C6874, x - 2 + off, foot - s - 4, 5, 4);
                box(g, 0xC4D0DA, x - 1 + off, foot - s - 4, 1, 4);
            }
            box(g, 0xE8EEF4, x - 2 + shake, foot - 78, 5, 2);
        }
    }

    static void draw(Graphics g, int left, int top) throws ReflectiveOperationException {
        if (!here) return;
        for (Rival r : rivals) r.draw(g, left, top);
        if (stage == RING || stage == LOOSE) {
            int wave = stage == LOOSE ? 900 - time % 450 * 2 : struck > 0 ? 900 - (260 - struck) * 3 : 0;
            if (wave > 0) for (int i = 0; i < FOUR; i += stage == LOOSE ? 1 : 3) Symbiote.waves(g, middle + AT[i] - left, floor - 60 - top, wave);
        }
        if (stage == LOOSE) for (int i = 0; i < 14; i++) {                                 // the suit leaves him
            Goo arm = new Goo(Bosses.x() + (i % 5 - 2) * 6, Bosses.y() - 26 - i % 4 * 9, i * 180 / 13.0, 24 + 60 * Math.min(1, time / 1800.0) + i % 3 * 12, 7);
            arm.curl = (i & 1) == 0 ? 120 : -120;
            arm.sway = 60;
            arm.beat = i * 190;
            arm.draw(g, left, top, 1, time * 3);
        }
        if (stage == RING) {
            int x = g.getClipWidth() / 2 - 70, y = 36, part = (int) (140 * Math.max(0, Math.min(1, ring)));
            box(g, 532571, x - 3, y - 3, 146, 14);
            box(g, 2637947, x - 2, y - 2, 144, 12);
            box(g, 0x04060C, x - 1, y - 1, 142, 10);
            box(g, ring < .25 ? 0xE04030 : 0x8FC4FF, x, y, part, 8);
            box(g, 0xFFFFFF, x, y, part, 2);
        }
        if (words > 0 && text != null) Goblin.line(g, text, stage == RING ? 62 : 26);
    }
}
