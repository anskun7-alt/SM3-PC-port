package pc;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.microedition.lcdui.Graphics;

/**
 * The moment of the film: in the subway Spider-Man presses Sandman's face against a train that races by. It happens
 * once in his first fight, when he is wet and has lost half of his strength. The takedown button holds him there; he
 * pushes back. Whoever wins it, Sandman is only angry after that. The scene is hidden: Ctrl + Shift + T turns it on (and off
 * again) until the game is closed.
 */
final class Train {
    private Train() { }

    private static final int NEAR = 2, IN = 700, LONG = 6200, OUT = 1100;
    private static int time = -1, rest, end, used;
    private static double push;
    private static boolean won, finished, shown;
    private static long tells;
    private static final List<double[]> dust = new CopyOnWriteArrayList<>();

    static void begin() { time = -1; rest = 0; used = 0; won = false; dust.clear(); }
    static boolean shown() { return shown; }
    static void secret() { if (busy()) return; shown = !shown; tells = System.currentTimeMillis() + 2200; Game.run("g", 7); }

    /** Says for a moment what the hidden key did. */
    static void tells(Graphics g) { if (System.currentTimeMillis() < tells) { Goblin.line(g, shown ? "SUBWAY SCENE ON" : "SUBWAY SCENE OFF", 62); } }
    static boolean busy() { return time >= 0; }
    static boolean won() { return won; }

    static void offer(int ms, boolean near) throws ReflectiveOperationException {
        rest = Math.max(0, rest - ms);
        if (!shown || !near || won || rest > 0 || Bosses.part(100) > 55) return;
        Prompts.offer("Into the train", Prompts.LEFT, Prompts.FINISH);
        if (!Buttons.finisher || Moves.way() == 0) return;
        Buttons.used();
        time = 0;
        push = .55;
        finished = false;
        end = 0;
        Moves.noWeb();
        Body.hold();
        Game.run("g", 9);
        Game.run("x", 300);
    }

    static void step(int ms) throws ReflectiveOperationException {
        time += ms;
        if (Game.num("aX", 0) != Venom.HELD) { time = -1; return; }
        Body.hold();
        Moves.waits(0, 900);
        for (double[] s : dust) { s[0] += s[2] * ms / 1000; s[1] += s[3] * ms / 1000; s[3] += ms * .35; s[4] += ms; if (s[4] > 700) dust.remove(s); }
        if (time < IN) return;
        if (!finished) {
            push -= ms * (.00019 + .00005 * time / 1000);                                  // he pushes back, harder and harder
            Prompts.offer("Hold him there!", Prompts.FINISH);
            if (Buttons.finisher) { Buttons.used(); push = Math.min(1, push + .085); }
            if (time % 90 < ms) Game.run("x", 90);
            for (int i = 0; i < Math.max(1, ms / 5); i++)
                dust.add(new double[] {0, 0, -260 - Bosses.random.nextInt(420), -150 + Bosses.random.nextInt(240), 0, Bosses.random.nextInt(9)});
            if (push > 0 && time < IN + LONG) return;
            finished = true;
            end = time;
            won = push > 0;
            used++;
            Game.run("g", 9);
            Game.run("x", 500);
            return;
        }
        if (time - end < OUT) return;
        time = -1;
        dust.clear();
        rest = 9000;
        Game.run("l", 0);
        Fury.face(Bosses.x() >= Game.num("bb", 0) ? 1 : -1);
        if (won) {
            Bosses.takes(Moves.full(0) / 5);
            Bosses.say("NOW I AM ANGRY!");
            Moves.waits(0, 1200);
        } else {
            Bosses.say("MY TURN!");
            Moves.knock(150, Bosses.x());
        }
    }

    private static void box(Graphics g, int colour, int x, int y, int wide, int high) { g.setColor(colour); g.fillRect(x, y, wide, high); }

    /** A place of its own: the platform's edge in the tunnel, and the train so near that one could touch it. */
    static void draw(Graphics g) throws ReflectiveOperationException {
        int wide = g.getClipWidth(), high = g.getClipHeight(), floor = high - 66, middle = wide / 2;
        boolean comes = time < IN / 2, gone = finished && time - end > OUT - 250;
        double dark = comes ? time / (IN / 2.0) : gone ? 1 - Math.max(0, OUT - (time - end)) / 250.0 : 0;
        if (comes || gone && dark >= 1) { bars(g, wide, high, dark); return; }
        int shake = finished ? 0 : (time / 40 % 2) * 2;
        box(g, 0x0A0D12, 0, 0, wide, high - 28);
        for (int y = 4; y < 92; y += 11) for (int x = -(y / 11 % 2) * 11; x < wide; x += 22) { box(g, 0x182026, x, y + shake, 20, 9); box(g, 0x212B33, x, y + shake, 20, 1); }
        for (int x = 60 - (int) (time * 0L); x < wide; x += 190) { box(g, 0x3A3A30, x, 18, 44, 7); box(g, 0xFFF3B0, x + 3, 22, 38, 3); }
        // the train
        long run = time * 1150L / 1000;
        int roof = 70 + shake, low = floor - 12 + shake, car = 360;
        box(g, 0x14181D, 0, roof - 6, wide, 6);
        box(g, 0xA4AEB6, 0, roof, wide, low - roof);
        for (int i = 0; i < 6; i++) box(g, i % 2 == 0 ? 0x8B969F : 0xB9C3CA, 0, roof + 4 + i * 4, wide, 2);
        box(g, 0x2B56A8, 0, low - 62, wide, 12);
        box(g, 0xD8DEE4, 0, low - 50, wide, 2);
        for (int i = 0; i < 9; i++) box(g, i % 2 == 0 ? 0x7C8790 : 0xA8B2BA, 0, low - 46 + i * 5, wide, 2);
        for (int x = 18 - (int) (run % 36) - 36; x < wide; x += 36) box(g, 0x98A3AB, x, roof + 100, 1, low - 64 - roof - 100);
        for (int x = car - (int) (run % car) - car; x < wide; x += car) {
            box(g, 0x0C0F13, x, roof - 6, 12, low - roof + 6);                            // between two cars
            for (int w = 0; w < 5; w++) {
                int at = x + 26 + w * 66, width = w == 2 ? 40 : 52;
                box(g, 0x2A3138, at - 3, roof + 28, width + 6, 64);
                box(g, 0xA8803C, at, roof + 31, width, 58);
                box(g, 0x8A6630, at, roof + 66, width, 23);
                box(g, 0xE8C878, at, roof + 31, width, 5);
                box(g, 0xC89C50, at, roof + 36, width, 4);
                if (w != 2) { int p = at + 10 + (w * 17 + x / car) % 20; person(g, p, roof + 89, w % 2 == 0); }
                else { box(g, 0x2A3138, at + 19, roof + 22, 2, low - roof - 26); box(g, 0x565F67, at - 5, roof + 22, 2, low - roof - 26); box(g, 0x565F67, at + width + 3, roof + 22, 2, low - roof - 26); }
            }
        }
        for (int i = 0; i < 16; i++) {                                                     // so fast that one sees lines
            int y = roof + (i * 37 + 11) % Math.max(1, low - roof), x = wide - (int) ((time * (9 + i % 5) / 8 + i * 97L) % (wide + 160));
            box(g, i % 3 == 0 ? 0xF4F8FC : 0xC4CDD4, x, y, 60 + i * 5, 1);
        }
        box(g, 0x06080A, 0, low, wide, 10);
        // the platform
        box(g, 0xC8A838, 0, floor - 4, wide, 5);
        for (int x = 0; x < wide; x += 24) box(g, 0x2A2618, x, floor - 4, 10, 5);
        box(g, 0x343A40, 0, floor + 1, wide, high - floor);
        for (int x = 0; x < wide; x += 44) box(g, 0x262B30, x, floor + 1, 2, high - floor);
        box(g, 0x4A525A, 0, floor + 1, wide, 2);
        int feet = floor + 16;
        double hold = Math.max(0, Math.min(1, push)), p = Math.min(1, (time - IN / 2) / 200.0);
        int bx = middle - 18 + (int) (14 * (1 - hold)), face = feet - 96;
        // he, his face on the metal
        int look = finished && won ? 55 : finished ? 35 : 51 + time / 90 % 3;
        Art.still(Moves.bossClock(), look);
        for (double[] s : dust) {
            int x = (int) (bx - 26 + s[0]), y = (int) (face + s[1]);
            boolean spark = s[5] < 2;
            box(g, spark ? 0xFFF0A0 : s[5] < 5 ? 0xD8C48A : 0xA08A58, x, y, spark ? 7 : 2 + (int) s[5] % 3, spark ? 1 : 2 + (int) s[5] % 2);
        }
        if (!finished) for (int i = 0; i < 13; i++) {                                      // the light where he grinds
            double a = i * .9 + time / 30.0;
            g.setColor(i % 2 == 0 ? 0xFFFFE0 : 0xFFC850);
            g.drawLine(bx - 26, face, bx - 26 - (int) (10 + 34 * Math.abs(Math.sin(a * 3))), face + (int) (22 * Math.sin(a)));
        }
        // and Spider-Man behind him with all his weight
        double s = finished && !won ? -1 : 1, tremble = finished ? 0 : Math.sin(time / 28.0);
        double lean = s > 0 ? 22 + 12 * hold : -50;
        double[] v = {0, 0, -22,   lean, lean + 6, lean + 8, 6,   28, -46 + tremble, 27, -34 - tremble,   8, 0, -20, 0,   -1, 1, 1, -1,   4, 2.5, .92};
        int clock = Moves.bossClock();
        java.awt.image.BufferedImage both = g.render(280, 130, on -> {                      // near, as the film shows it
            Game.drawThing(on, "m", clock, 140, 112, 2);
            Puppet.draw(on, v, 140 + 42 * (s > 0 ? 1 : 1.8) * (2 - p), 112, -1, 229, 116, true, true);
        });
        g.hang(both, bx, feet - 112 * NEAR, 280 * NEAR, 130 * NEAR, 0);
        if (!finished) for (int i = 0; i < 9; i++) {
            double a = i * 1.3 + time / 23.0;
            g.setColor(i % 2 == 0 ? 0xFFFFE0 : 0xFFC850);
            g.drawLine(bx - 24, face, bx - 24 - (int) (6 + 26 * Math.abs(Math.sin(a * 2))), face + (int) (16 * Math.sin(a)));
        }
        if (!finished) {                                                                   // who is winning
            int x = middle - 60, y = 40;
            box(g, 0x05070E, x - 2, y - 2, 124, 12);
            box(g, 0x1A1C28, x, y, 120, 8);
            box(g, hold < .3 ? 0xE04030 : 0xE8C860, x, y, (int) (120 * hold), 8);
            box(g, 0xFFFFFF, x, y, (int) (120 * hold), 2);
        }
        if (gone) bars(g, wide, high, dark);
    }

    /** Someone in the train, only his shape against the light. */
    private static void person(Graphics g, int x, int feet, boolean tall) {
        int y = feet - (tall ? 46 : 38);
        g.setColor(0x2C2014);
        g.fillRect(x + 4, y, 7, 1); g.fillRect(x + 3, y + 1, 9, 8); g.fillRect(x + 4, y + 9, 7, 1); g.fillRect(x + 5, y + 10, 5, 2);
        g.fillRect(x + 1, y + 12, 13, 1); g.fillRect(x - 1, y + 13, 17, 3); g.fillRect(x - 2, y + 16, 19, feet - y - 16);
        g.setColor(0x4A361E);
        g.fillRect(x + 3, y + 2, 1, 6); g.fillRect(x - 1, y + 14, 2, feet - y - 14);
    }

    /** It gets dark from both sides. */
    private static void bars(Graphics g, int wide, int high, double part) {
        int w = (int) Math.ceil(wide / 2.0 * Math.max(0, Math.min(1, part)));
        box(g, 0, 0, 0, w, high - 28);
        box(g, 0, wide - w, 0, w, high - 28);
    }
}
