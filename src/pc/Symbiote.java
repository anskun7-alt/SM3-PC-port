package pc;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.microedition.lcdui.Graphics;

/**
 * Venom. Spikes come out of the ground in a row, a tendril pulls in whoever stands far away, and left alone he heals.
 * What he cannot stand is the sound of metal: two rods struck together stop him and make him soft (see Rods). In the second half
 * Harry comes on his glider and helps. Whoever loses against him loses his head.
 */
final class Symbiote implements Bosses.Boss {
    private static final int RINGS = 3200, HARRY = 909, STREET = 792;

    private static final class Spike { int x, y, wait, age; boolean hit; Goo goo, small; }

    private final List<Spike> spikes = new CopyOnWriteArrayList<>();
    private int spikesIn, armIn, act, time, side, calm, healed, stunned, ringX, ringing, pulls, from, floor;
    private boolean second;
    private double reach;

    private static final int NONE = 0, GROUND = 1, ARM = 2, PULLS = 3;

    // Harry
    private static int harry = -1;
    private int harryIn, fallX, fallY, falls = -1, saveIn;
    private boolean dropped;

    private int bite = -1;

    @Override public void begin(int level) {
        spikes.clear();
        Rods.begin();
        spikesIn = 6000; armIn = 9000; act = NONE; calm = 0; healed = 0; stunned = 0; ringing = 0; second = false;
        harry = -1; harryIn = 5000; falls = -1; saveIn = 0; bite = -1;
    }

    /** He stands where he is for so long and does nothing of his own. */
    static void hold(int ms) throws ReflectiveOperationException {
        if (Bosses.moods()[0] != 4) { Game.run("o", 80); Bosses.moods()[0] = 4; }
        Moves.waits(0, ms);
    }

    @Override public boolean busy() { return act == PULLS || Rods.busy(); }
    @Override public boolean warns() { return act == GROUND && time < 650 || act == ARM && time < 560; }
    @Override public int[] slams() { return new int[] {61, 26}; }

    @Override public double hit(int lost, int state) {
        calm = 0;
        return Final.rods() ? 0 : stunned > 0 ? 1.5 : .6;
    }

    @Override public void step(int ms, boolean free) throws ReflectiveOperationException {
        int px = Game.num("bb", 0), py = Game.num("bc", 0), x = Bosses.x(), y = Bosses.y(), part = Bosses.part(100), mood = Bosses.moods()[0];
        floor = y;
        ringing = Math.max(0, ringing - ms);
        spikes(ms, px, py);
        if (mood == 5) { spikes.clear(); act = NONE; harry = -1; return; }
        if (stunned > 0) { stunned -= ms; hold(Math.max(60, stunned)); }
        if (!second && part <= 72) { second = true; Bosses.say("WE ARE STRONGER NOW!"); harryIn = 4500; }
        if (second) harry(ms, x, y);
        Rods.step(ms, free && act != PULLS, this);
        if (act == PULLS) { pulls(ms); return; }
        if (Final.rods()) { act = NONE; return; }
        calm += ms;
        int most = !second ? 100 : Final.healsTo();
        if (calm > 5500 && stunned <= 0 && part < most && (healed += ms) > 480) {
            healed = 0;
            Moves.health()[0] = (short) Math.min(Moves.full(0) * most / 100, Moves.health()[0] + Math.max(1, Moves.full(0) / 110));
        }
        if (act != NONE) { acts(ms, px, py, x, y); return; }
        if (stunned > 0 || mood == 6 || mood == 4) return;
        int slow = second ? 2 : 3;
        if ((spikesIn -= ms) < 0 && Math.abs(px - x) > 40 && Math.abs(py - y) < 6 && !lies()) {
            act = GROUND;
            time = 0;
            side = px >= x ? 1 : -1;
            spikesIn = Difficulty.pause(3200 * slow + Bosses.random.nextInt(3500));
            hold(1900);
            Game.run("g", 10);
        } else if ((armIn -= ms) < 0 && Math.abs(px - x) > 120 && Math.abs(py - y) < 6 && !lies()) {
            act = ARM;
            time = 0;
            reach = 0;
            side = px >= x ? 1 : -1;
            armIn = Difficulty.pause(4200 * slow + Bosses.random.nextInt(3500));
            hold(1500);
        }
    }

    private void acts(int ms, int px, int py, int x, int y) throws ReflectiveOperationException {
        if (stunned > 0 || Bosses.moods()[0] != 4) { act = NONE; return; }
        int before = time;
        time += ms;
        Moves.look(0, side);
        if (act == GROUND) {
            Art.still(Moves.bossClock(), time < 650 ? 50 : 85);
            if (before < 650 && time >= 650) {
                int many = second ? 9 : 7;
                for (int i = 1; i <= many; i++) {
                    Spike s = new Spike();
                    s.x = x + side * (18 + i * 38);
                    s.y = y;
                    s.wait = i * 95 + 260;
                    s.goo = new Goo(s.x, y + 3, 90 - side * 14 + Bosses.random.nextInt(14) - 7, 50 + Bosses.random.nextInt(16), 10);
                    s.goo.bend = side * 14;
                    s.small = new Goo(s.x + side * 9, y + 3, 90 + side * 22, 24, 6);
                    if (s.x > 20 && s.x < 590 && Moves.ground(s.x, y)) spikes.add(s);
                }
                Game.run("x", 260);
            }
            if (time > 1750) act = NONE;
            return;
        }
        Art.still(Moves.bossClock(), time < 560 ? 105 : 106);
        if (time < 560) return;
        if (before < 560) Game.run("g", 7);
        reach = time < 1000 ? Math.min(330, (time - 560) * .85) : Math.max(0, 330 - (time - 1000) * 1.2);
        int state = Game.num("aX", 0);
        boolean under = state == 40 || state == 7 || lies(), there = side * (px - x) > 0 && Math.abs(px - x) < reach + 26 && py > y - 14;
        if (there && !under && time < 1000 && !Moves.safe()) {
            act = PULLS;
            pulls = 0;
            from = px;
            Moves.noWeb();
            Body.hold();
            Game.run("g", 9);
            return;
        }
        if (time > 1300) act = NONE;
    }

    private void pulls(int ms) throws ReflectiveOperationException {
        pulls += ms;
        if (Game.num("aX", 0) != Venom.HELD && lies()) { act = NONE; return; }
        Body.hold();
        hold(900);
        Art.still(Moves.bossClock(), 107);
        double p = Math.min(1, pulls / 300.0);
        int x = Bosses.x();
        Moves.place((int) Math.round(from + (x + side * 24 - from) * p * p), (int) Math.round(floor - 14 * Math.sin(p * Math.PI)));
        reach = Math.abs(Game.num("bb", 0) - x);
        if (p < 1) return;
        act = NONE;
        Bosses.punish("COME HERE!");
    }

    private void spikes(int ms, int px, int py) throws ReflectiveOperationException {
        for (Spike s : spikes) {
            int before = s.age;
            s.age += ms;
            int out = s.age - s.wait;
            if (before < s.wait && out >= 0) { Game.run("x", 60); if (Math.abs(s.x - px) < 160) Game.run("g", 9); }
            if (out > 20 && out < 260 && !s.hit && Math.abs(px - s.x) < 17 && py > s.y - 34 && py < s.y + 6 && !Moves.safe() && !lies()) {
                for (Spike all : spikes) all.hit = true;                                   // one of them is enough
                Moves.knock(95, s.x - side * 10);
            }
            if (out > 900) spikes.remove(s);
        }
    }

    /** He is down, or someone holds him: nobody kicks him then. */
    static boolean lies() { int s = Game.num("aX", 0); return s == Venom.HELD || s >= 42 && s <= 49 || s >= 66 && s <= 68 || s == 87; }

    // ---- the sound ------------------------------------------------------------------------------------------------

    /** Metal rings there: if he is near he holds his head. */
    void sound(int at, int far) throws ReflectiveOperationException {
        ringX = at;
        ringing = 900;
        Game.run("g", 12);
        Game.run("x", 300);
        if (Math.abs(Bosses.x() - at) > far || Final.rods()) return;
        stunned = RINGS;
        act = NONE;
        Bosses.say("AAARGH! THAT NOISE!");
        hold(RINGS);
    }

    /** Is Harry in the picture? He and the Goblin are one man: never both at a time. */
    static boolean harryHere() { return harry >= 0; }

    // ---- Harry ------------------------------------------------------------------------------------------------------

    private void harry(int ms, int x, int y) throws ReflectiveOperationException {
        saveIn = Math.max(0, saveIn - ms);
        if (falls >= 0 && (falls += ms) >= 480) {
            falls = -1;
            Moves.explosion(fallX, y - 30);
            Game.run("x", 300);
            Game.run("g", 12);
            if (Math.abs(fallX - x) < 70 && !Final.rods()) {
                if (Bosses.slamming()) Bosses.let();
                Bosses.takes(Moves.full(0) / 40);
                stunned = Math.max(stunned, 1300);
            }
            Final.bombed(fallX);
        }
        if (harry < 0) {
            if (Final.goblin()) { harryIn = 2600; return; }
            if ((harryIn -= ms) > 0) return;
            Cast.of(12288);
            Game.startClock(HARRY, 12288, 0);
            harry = 0;
            dropped = false;
            harryIn = 12000;
            return;
        }
        harry += ms;
        Art.still(HARRY, 38 + harry / 90 % 4);
        if (!dropped && harryX() >= Final.target(x) - 40) {
            dropped = true;
            falls = 0;
            fallX = Final.target(x);
            fallY = harryY();
        }
        if (harry >= 2600) harry = -1;
    }

    /** Venom has Spider-Man in his hands: once in a while Harry is there in time. */
    void saves(int ms) throws ReflectiveOperationException {
        if (!second || saveIn > 0 || Final.goblin()) return;
        saveIn = 25000;
        Cast.of(12288);
        Game.startClock(HARRY, 12288, 0);
        Art.still(HARRY, 38);
        harry = Math.max(0, (Bosses.x() + 50) * 2600 / 800);
        dropped = true;
        harryIn = 12000;
        Bosses.let();
        Moves.explosion(Bosses.x(), Bosses.y() - 40);
        Game.run("x", 300);
        Game.run("g", 12);
        stunned = 1500;
        hold(1500);
    }

    private int harryX() { return -90 + harry * 800 / 2600; }
    private int harryY() { return STREET - 165 - (int) (26 * Math.sin(harry / 420.0)); }

    // ---- the end of Spider-Man -----------------------------------------------------------------------------------------

    void bites(int ms) throws ReflectiveOperationException {
        if (bite < 0) { Rods.drop(); bite = 0; side = Game.num("bb", 0) >= Bosses.x() ? 1 : -1; from = Bosses.x(); floor = Bosses.y(); spikes.clear(); harry = -1; Game.run("g", 10); }
        bite += ms;
        hold(3000);
        Moves.look(0, side);
        Art.still(Moves.bossClock(), bite < 350 ? 26 : 84);
        if (bite < 1500) Art.hide(5);                                                       // after that the game goes on with its own end
    }

    private static void box(Graphics g, int colour, int x, int y, int wide, int high) { g.setColor(colour); g.fillRect(x, y, wide, high); }

    // ---- pictures ---------------------------------------------------------------------------------------------------

    @Override public void under(Graphics g, int left, int top) {
        Rods.under(g, left, top);
        for (Spike s : spikes) {                                                           // a dark puddle says where it will come out
            double p = Math.min(1, s.age / (double) Math.max(1, s.wait)), gone = Math.max(0, (s.age - s.wait - 650) / 250.0);
            int half = (int) (17 * p * (1 - gone)), x = s.x - left, y = s.y + 2 - top;
            for (int row = -2; row <= 3; row++) { int w = half - Math.abs(row) * 3; if (w > 0) box(g, row == -2 ? Goo.RIM : Goo.DARK, x - w, y + row, 2 * w, 1); }
            if (half > 6) box(g, Goo.SHINE, x - half / 2 + (s.age / 60 + s.x) % half, y - 1, 2, 1);
        }
    }

    @Override public void draw(Graphics g, int left, int top) {
        try {
            int y = STREET - top, t = (int) (System.currentTimeMillis() % 1000000);
            for (Spike s : spikes) {
                int out = s.age - s.wait;
                if (out < 0) continue;
                double up = out < 90 ? out / 90.0 * 1.08 : out < 650 ? 1 : Math.max(0, 1 - (out - 650) / 230.0);
                s.small.draw(g, left, top, up, t);
                s.goo.draw(g, left, top, up, t);
            }
            if ((act == ARM && time >= 560 || act == PULLS) && reach > 4) {
                for (int i = 0; i < 2; i++) {
                    Goo arm = new Goo(Bosses.x() + side * 22, floor - 46 + i * 5, side > 0 ? 0 : 180, reach, 8 - i * 3);
                    arm.sway = 16 + i * 14;
                    arm.beat = i * 400;
                    arm.draw(g, left, top, 1, t);
                }
            }
            if (act == PULLS) {
                double[] v = {0, 0, -22,  -30, -34, -38, -20,   -20, -34, -16, -26,   20, -14, 22, -6,   1, 1, 1, 1,   4, 2.5, .95};
                Puppet.draw(g, v, Game.num("bb", 0) - left, Game.num("bc", 0) - top, -side, 229, 116, true, true);
            }
            if (harry >= 0) {
                Game.drawSet(g, Cast.of(12288), HARRY, harryX() - left, harryY() - top, 0);
                Game.lettering(16);                                                        // the Goblin looks just like him
                Game.write(g, "HARRY", harryX() - left - Game.textWidth("HARRY") / 2, harryY() - top + 8, 20);
                if (harry > 500 && harry < 2300) Bubble.draw(g, saveIn > 22000 ? "HANDS OFF HIM!" : "NEED A HAND, PETE?", harryX() - left, harryY() - top - 62, harry - 500);
            }
            if (falls >= 0) {
                double p = falls / 480.0;
                pumpkin(g, fallX - left, (int) (fallY + (floor - 30 - fallY) * p * p) - top);
            }
            Rods.draw(g, left, top);
            if (ringing > 0) waves(g, ringX - left, y - 66, ringing);
            if (bite >= 0) end(g, left, top);
        } catch (ReflectiveOperationException | RuntimeException e) { act = NONE; harry = -1; }
    }

    private static void pumpkin(Graphics g, int x, int y) {
        int[] half = {2, 4, 5, 5, 5, 4, 2};
        for (int row = 0; row < 7; row++) { box(g, 0x6A2404, x - half[row] - 1, y - 3 + row, 2 * half[row] + 2, 1); box(g, row < 3 ? 0xFFB438 : 0xE87010, x - half[row], y - 3 + row, 2 * half[row], 1); }
        box(g, 0xFFF8C0, x - 3, y - 1, 2, 1); box(g, 0xFFF8C0, x + 1, y - 1, 2, 1); box(g, 0x2E6E22, x, y - 5, 1, 2);
    }

    /** What one sees of a sound: rings that run away from the metal. */
    static void waves(Graphics g, int x, int y, int left) {
        for (int i = 0; i < 4; i++) {
            int r = (900 - left) / 4 + i * 26 - 40;
            if (r < 4 || r > 230) continue;
            g.setColor(r < 90 ? 0xFFFFFF : r < 150 ? 0xB8D4FF : 0x6E8CC8);
            for (int wide = 0; wide < 2; wide++) {
                g.drawArc(x - r - wide, y - r, 2 * (r + wide), 2 * r, -50, 100);
                g.drawArc(x - r - wide, y - r, 2 * (r + wide), 2 * r, 130, 100);
            }
        }
    }

    private void end(Graphics g, int left, int top) {
        double up = Math.max(0, Math.min(1, (bite - 250) / 450.0)), shut = Math.max(0, Math.min(1, (bite - 850) / 420.0));
        int x = from + side * 30 - left, feet = floor - top - (int) (34 * up), wide = g.getClipWidth(), high = g.getClipHeight() - 26;
        double s = Math.sin(bite / 60.0);
        double[] v = {0, 0, -24,  4 + s * 3, 2, -2, -8 - s * 6,   10 + 4 * s, -30, -12 - 4 * s, -28,   5 + 5 * s, 2, -6 - 5 * s, 4,   -1, 1, 1, 1,   5, 3, .95};
        if (shut < 1) Puppet.draw(g, v, x, feet, side, 229, 116, true, true);
        if (up > 0) new Goo(from + side * 14, floor - 58, side > 0 ? 35 : 145, 26, 7).draw(g, left, top, up, bite);
        if (shut <= 0) return;
        double p = shut < .55 ? shut * .8 : .44 + (shut - .55) / .45 * .56;                 // first the mouth opens around him, then it snaps
        int edge = (int) (high / 2.0 * p), bend = (int) (26 * (1 - p));
        for (int half = 0; half < 2; half++) {
            boolean low = half == 1;
            for (int c = 0; c < wide; c += 2) {                                            // gums: the dark of the suit with its wet edge
                double off = (c - x) / (wide / 2.0);
                int h = edge + (int) (bend * off * off) + (int) (2 * Math.sin(c / 9.0 + half * 2));
                box(g, Goo.DARK, c, low ? high - h : 0, 2, h);
                box(g, 0x4A1018, c, low ? high - h : h - 3, 2, 3);
                box(g, Goo.RIM, c, low ? high - h + 5 : h - 7, 2, 1);
            }
            for (int tooth = -14; tooth < 40; tooth++) {                                   // long ones and short ones, as he has them
                int tx = x % 26 + tooth * 26 + half * 13, long_ = tooth % 3 == 0 ? 46 : tooth % 3 == 1 ? 34 : 28, thick = tooth % 3 == 0 ? 13 : 10;
                if (tx < -20 || tx > wide + 20) continue;
                double off = (tx - x) / (wide / 2.0);
                int root = edge + (int) (bend * off * off) - 2;
                for (int d = 0; d < long_; d++) {
                    int w = Math.max(1, thick * (long_ - d) / long_), at = low ? high - root - d : root + d, lean = d * d / 160;
                    box(g, 0x6E6A50, tx - w / 2 - 1 + lean, at, w + 2, 1);
                    box(g, d < 5 ? 0xB8B090 : 0xE4DEC4, tx - w / 2 + lean, at, w, 1);
                    if (w > 3) box(g, 0xFCFAEC, tx - w / 2 + 1 + lean, at, w / 3, 1);
                }
            }
        }
        if (shut >= 1) box(g, 0, 0, 0, wide, g.getClipHeight());
    }
}
