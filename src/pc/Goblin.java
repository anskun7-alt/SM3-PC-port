package pc;

import java.util.ArrayList;
import java.util.List;
import javax.microedition.lcdui.Graphics;

/**
 * The goblins. The glider is always under his feet: it is never taken from him and he never leaves it. He throws razor
 * bats, two of them when he is hurt: they turn, follow Spider-Man and cut the web he hangs on, and can be thrown back.
 * Whoever stays too close and only hits is grabbed. When he is losing he
 * sets a bomb somewhere in the city: there is enough time, but not for ever.
 */
final class Goblin implements Bosses.Boss {
    private static final int CLOCK = 908, OPEN = 2200;
    private static final int[] TIME = {100000, 60000};

    /** A razor bat in the air. */
    private static final class Bat { double x, y, vx, vy, turn; int age; boolean mine, gone; }

    private final List<Bat> bats = new ArrayList<>();
    private final Flame flame = new Flame();
    private int level, fireIn, open, batIn, more, aims, close, calm, grabs, bomb, blasts, flash, died;
    private boolean begun;

    @Override public void begin(int level) {
        this.level = level;
        bats.clear();
        flame.stop();
        fireIn = 4500; open = 0; batIn = 7000; more = 0; aims = -1; close = 0; calm = 0; grabs = -1; bomb = -1; blasts = 0; flash = 0; died = 0;
        begun = false;
    }

    @Override public boolean busy() { return false; }
    @Override public boolean warns() {
        if (grabs >= 0 || aims >= 0 || flame.warns()) return true;
        for (Bat b : bats) if (!b.mine && Math.hypot(b.x - Game.num("bb", 0), b.y - Game.num("bc", 0)) < 110) return true;
        return false;
    }
    @Override public int[] slams() { return new int[] {23, 20}; }

    @Override public double hit(int lost, int state) throws ReflectiveOperationException {
        int way = Bosses.moods()[0] == 5 ? 0 : 1;
        if (state == 1 && Math.abs(Game.num("bb", 0) - Bosses.x()) < 70) { close++; calm = 0; }
        if (close >= 3 && grabs < 0 && way >= 0 && !Bosses.beaten()) {
            close = 0;
            grabs = 0;
            Bosses.say("TOO CLOSE!");
        }
        return open > 0 ? 1.35 : 1;
    }

    @Override public void step(int ms, boolean free) throws ReflectiveOperationException {
        if (!begun) { begun = true; Game.startClock(CLOCK, 12288, 0); Art.still(CLOCK, 45); }
        int mood = Bosses.moods()[0], px = Game.num("bb", 0), py = Game.num("bc", 0), x = Bosses.x(), y = Bosses.y();
        flash = Math.max(0, flash - ms);
        died = Math.max(0, died - ms);
        carried(mood, x, y);
        if (Bosses.beaten() || mood == 4) { bomb = -1; grabs = -1; aims = -1; bats.clear(); flame.stop(); return; }
        bomb(ms);
        for (int i = 0; i < bats.size(); i++) fly(bats.get(i), ms);
        bats.removeIf(b -> b.gone);
        boolean ready = mood == 1 || mood == 3;
        int way = px >= x ? 1 : -1;
        if (flame.on()) {
            if (!ready) flame.stop();                                                       // hit, or he flies off: it goes out
            else {
                Moves.waits(0, 300);
                flame.step(ms, x + way * 25, y - 5, px, py, Game.ask("h", false) || Symbiote.lies());
            }
        } else if ((fireIn -= ms) < 0 && ready && aims < 0 && bats.isEmpty() && grabs < 0 && open <= 0 && free && Flame.fits(x, y, px, py) && Moves.line(px, py, x, y)) {
            fireIn = 6500 + Bosses.random.nextInt(3000) - (Bosses.part(100) < 50 ? 2000 : 0);
            flame.start(px, py, x + way * 25, y - 5);
            if (Bosses.random.nextInt(3) == 0) Bosses.say("TOO HOT FOR YOU?");
        }
        if ((calm += ms) > 3500) close = 0;
        if (grabs >= 0) {                                                                  // half a second to get away from him
            grabs += ms;
            if (grabs > 480) {
                grabs = -1;
                if (free && Math.abs(px - x) < 64 && Math.abs(py - y) < 40 && Venom.stands()) { Bosses.punish("TOO CLOSE!"); return; }
            }
        }
        open = Math.max(0, open - ms);
        if (flame.on()) return;
        if (aims >= 0) {
            aims += ms;
            if (mood == 5) { aims = -1; more = 0; }                                         // hit before he could throw
            else if (aims > 560) {
                aims = -1;
                Bat b = new Bat();
                double far = Math.max(1, Math.hypot(px - x, py - y));
                b.x = x + (px >= x ? 14 : -14);
                b.y = y - 44;
                b.vx = (px - x) / far * 150;
                b.vy = more > 0 ? -60 : -120;
                bats.add(b);
                Game.run("g", 7);
                if (more > 0) { more--; aims = 240; }                                        // the second one right behind it
            }
        } else if ((batIn -= ms) < 0 && ready && bats.isEmpty() && open <= 0) {
            boolean hurt = Bosses.part(100) < 50;
            batIn = 7000 + Bosses.random.nextInt(3500) - (hurt ? 2000 : 0);
            more = hurt ? 1 : 0;
            aims = 0;
        }
    }

    /** The game lets him stand beside his glider when he is thrown back: it follows him at once. */
    private void carried(int mood, int x, int y) throws ReflectiveOperationException {
        if (!Game.flag("L", false)) return;
        int picture = Art.frame(Moves.bossClock());
        Game.setNum("aK", x);
        if (level != 10 || mood != 3) Game.setNum("aL", y - (picture == 50 ? 16 : picture == 51 ? 5 : 0));   // it leaps with him; hanging in the air it carries him up and down
    }

    /** Is the glider in the picture he shows, or drawn by the game? */
    private static boolean shown() throws ReflectiveOperationException {
        int picture = Art.frame(Moves.bossClock());
        return Game.flag("L", false) || picture >= 26 && picture <= 49;
    }

    private void spark(int x, int y) throws ReflectiveOperationException { Air.mark(x, y); }

    /** It turns after him, but not as fast as he can; it cuts the line he hangs on. */
    private void fly(Bat b, int ms) throws ReflectiveOperationException {
        int px = Game.num("bb", 0), py = (Game.num("bf", 0) + Game.num("bc", 0)) / 2, x = Bosses.x(), y = Bosses.y() - 34;
        boolean hangs = Game.flag("X", false);
        b.age += ms;
        b.turn += ms * .03;
        int tx = b.mine ? x : px, ty = b.mine ? y : py;
        double far = Math.max(1, Math.hypot(tx - b.x, ty - b.y)), speed = b.mine ? 430 : 185 + Math.min(90, b.age / 25.0), bend = (b.mine ? 9 : 2.3) * ms / 1000;
        b.vx += ((tx - b.x) / far * speed - b.vx) * Math.min(1, bend);
        b.vy += ((ty - b.y) / far * speed - b.vy) * Math.min(1, bend);
        b.x += b.vx * ms / 1000;
        b.y += b.vy * ms / 1000;
        boolean wall = b.age > 250 && Moves.solid((int) b.x, (int) b.y);
        if (wall || b.age > 5200) { spark((int) b.x, (int) b.y); b.gone = true; return; }
        if (b.mine) {
            if (far > 26) return;
            spark(x, y);
            b.gone = true;
            Bosses.takes(Moves.full(0) / 16);
            Game.run("g", 9);
            open = OPEN;                                                                   // for a moment he is hurt more easily
            aims = -1;
            more = 0;
            Moves.waits(0, 1000);
            return;
        }
        if (hangs && b.y < py - 8 && Math.abs(b.x - px) < 26 && b.y > py - 130) {            // through the web
            Moves.noWeb();
            Game.run("g", 9);
            spark((int) b.x, (int) b.y);
            Game.run("l", 10);
            return;
        }
        if (far < 24 && !Game.ask("h", false) && !Bosses.busy()) {
            Game.run("g", 9);
            Moves.reel(70);
            b.gone = true;
            return;
        }
        if (far < 160 && b.age > 180 && Input.ownWeb() && (Venom.stands() || Game.num("aX", 0) == 23 || Game.num("aX", 0) == 24)) {
            Prompts.offer("Throw it back", Prompts.UP, Moves.webButton());
            if (Buttons.web && Input.upHeld()) { Buttons.used(); b.mine = true; b.age = 0; Fury.face(x >= px ? 1 : -1); Game.run("g", 7); }
        }
    }

    // ---- the bomb -------------------------------------------------------------------------------------------------

    private void bomb(int ms) throws ReflectiveOperationException {
        if (bomb < 0) {
            if (blasts == 0 && Bosses.part(100) < 65) { bomb = TIME[0] - (level == 10 ? 10000 : 0); Bosses.say("BEAT ME, OR THEY DIE!"); Game.run("g", 10); }
            return;
        }
        int before = bomb;
        bomb -= ms;
        if (bomb < 10000 && before / 1000 != bomb / 1000) Game.run("g", 8);
        if (bomb > 0) return;
        blasts++;
        flash = 420;
        died = 4200;
        Game.run("x", 900);
        Game.run("g", 12);
        for (int i = -2; i <= 2; i++) Moves.explosion(Game.num("bb", 0) + i * 120, Game.num("bc", 0) - 70 - Math.abs(i) * 22);
        if (blasts > 1) { bomb = -1; Moves.reel(4000); return; }                             // the second one: the city is lost
        bomb = TIME[1];
        Moves.health()[0] = (short) Math.min(Moves.full(0), Moves.health()[0] + Moves.full(0) * 15 / 100);
        Game.setNum("aY", Math.max(60, Game.num("aY", 0) - 300));
        Bosses.say("THEIR BLOOD IS ON YOU!");
    }

    // ---- pictures ---------------------------------------------------------------------------------------------------

    private static void box(Graphics g, int colour, int x, int y, int wide, int high) { g.setColor(colour); g.fillRect(x, y, wide, high); }

    /** A small steel bat with two sharp wings, turning. */
    private static void razor(Graphics g, int x, int y, double turn) {
        double c = Math.cos(turn), s = Math.sin(turn);
        for (int part = 0; part < 2; part++) for (int i = -13; i <= 13; i++) {                      // dark edge, then steel; thick in the middle, sharp at the ends
            double back = i * i * .03;                                                      // the wings are bent back
            int size = Math.max(1, 5 - Math.abs(i) / 3) + (part == 0 ? 2 : 0);
            box(g, part == 0 ? 0x10161A : i % 5 == 0 ? 0x7C8C9A : 0xBCC8D2, (int) Math.round(x + i * c - back * s) - size / 2, (int) Math.round(y + i * s + back * c) - size / 2, size, size);
        }
        box(g, 0x46D878, x - 1, y - 1, 3, 3);
    }

    /** In some of his pictures the game leaves the glider out: then it is drawn here, under his feet. */
    @Override public void under(Graphics g, int left, int top) {
        try {
            if (!shown()) Game.drawThing(g, "m", CLOCK, Bosses.x() - left, Bosses.y() - top);
        } catch (ReflectiveOperationException | RuntimeException e) { /* not drawn */ }
    }

    @Override public void draw(Graphics g, int left, int top) {
        try {
            int x = Bosses.x() - left, y = Bosses.y() - top, side = Game.num("bb", 0) >= Bosses.x() ? 1 : -1;
            if (aims >= 0) razor(g, x + side * 12, y - 46, aims * .02);
            flame.draw(g, left, top);
            for (Bat b : bats) {
                for (int i = 3; i > 0; i--) box(g, i == 1 ? 0xB8FFC8 : i == 2 ? 0x3CC86A : 0x14602E, (int) (b.x - b.vx * i * .035 - left) - 2, (int) (b.y - b.vy * i * .035 - top) - 1, 5 - i, 4 - i);
                razor(g, (int) (b.x - left), (int) (b.y - top), b.turn);
            }
            if (bomb >= 0) clock(g);
            if (died > 0) line(g, blasts > 1 ? "THE CITY IS LOST" : "PEOPLE DIED. HE SET ANOTHER ONE", 82);
            if (flash > 0) {                                                               // white, in bars, then gone
                int wide = g.getClipWidth(), high = g.getClipHeight();
                for (int row = 0; row < high; row += 2) if (flash > 300 || row % 4 == 0) box(g, flash > 300 ? 0xFFE2A8 : 0xE8A860, 0, row, wide, 1);
            }
        } catch (ReflectiveOperationException | RuntimeException e) { bats.clear(); flame.stop(); }
    }

    static void line(Graphics g, String text, int y) {
        Game.lettering(16);
        int w = Game.textWidth(text), x = (g.getClipWidth() - w) / 2;
        Game.write(g, text, x, y, 20);
    }

    /** The time that is left, at the top in the middle: black plate, the blues of the game's own frames, his pumpkin. */
    private void clock(Graphics g) {
        boolean last = bomb < 15000, lit = last && bomb / 250 % 2 == 0;
        int seconds = (bomb + 999) / 1000, middle = g.getClipWidth() / 2, x = middle - 46, y = 30, full = blasts == 0 ? TIME[0] : TIME[1];
        box(g, 532571, x - 2, y - 2, 96, 30);
        box(g, 2637947, x - 1, y - 1, 94, 28);
        box(g, 4743323, x - 1, y - 1, 94, 1);
        box(g, 0x04060C, x, y, 92, 26);
        int bx = x + 13, by = y + 12;                                                       // the bomb
        int[] half = {2, 4, 6, 7, 7, 7, 7, 6, 4, 2};
        for (int row = 0; row < 10; row++) { box(g, 0x7A2C06, bx - half[row] - 1, by - 4 + row, 2 * half[row] + 2, 1); box(g, row < 3 ? 0xFFB438 : row < 7 ? 0xF07C10 : 0xB04A08, bx - half[row], by - 4 + row, 2 * half[row], 1); }
        box(g, 0x2E6E22, bx - 1, by - 7, 2, 3);
        int eyes = lit ? 0xFFFFE0 : 0x2A0E02;
        box(g, eyes, bx - 4, by - 1, 3, 2); box(g, eyes, bx + 1, by - 1, 3, 2); box(g, eyes, bx - 4, by + 2, 8, 1); box(g, eyes, bx - 2, by + 3, 4, 1);
        Game.lettering(16);
        String text = seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
        if (!last || lit) Game.write(g, text, x + 32, y + 4, 20);
        box(g, 0x1A2030, x + 4, y + 21, 84, 3);
        box(g, last ? 0xE03020 : 0xF09020, x + 4, y + 21, (int) (84L * bomb / full), 3);
    }
}
