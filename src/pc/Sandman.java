package pc;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.microedition.lcdui.Graphics;

/**
 * Sandman. Blows go into dry sand: only when he is wet they hurt him, and he dries again. Water comes out of the pipes
 * in the tunnel and the pumps on the roof when a web tears them open, and the extinguishers on the wall do it too.
 * He has the ground on his side: sand that pulls one down, shots of sand, and men of sand that look like him.
 */
final class Sandman implements Bosses.Boss {
    private static final int PIPE = 0, PUMP = 1, BOTTLE = 2, WHOLE = 0, RUNS = 1, EMPTY = 2;
    private static final int REACH = 250, RUN = 5200, REFILL = 15000;

    private static final class Water { int kind, x, y, state, time, floor; double fx, fy; Water(int kind, int x, int y) { this.kind = kind; this.x = x; this.y = y; } }
    private static final class Grain { double x, y, vx, vy; int age, life, size, colour; boolean water; }
    private static final class Shot { double x, y, vx, vy; int age; }
    private static final class Twin { int clock, time, act, way; double x; int y; boolean hit; }

    private static final int[] SAND = {0x5E4C2E, 0x8E7848, 0xB8A068, 0xD8C48A, 0xEEE0B0};
    private final List<Water> waters = new ArrayList<>();
    private final List<Grain> grains = new CopyOnWriteArrayList<>();
    private final List<Shot> shots = new CopyOnWriteArrayList<>();
    private final List<Twin> twins = new CopyOnWriteArrayList<>();
    private final Map<Integer, BufferedImage> tinted = new HashMap<>();
    private int level, wet, dry, swampIn, shotsIn, twinsIn, aim = -1, fired, told;
    private boolean angry;

    // the sand that pulls him down
    private static final int NONE = 0, OPENS = 1, HOLDS = 2, FREE = 3;
    private int swamp, swampTime, sandX, sandY, lastWay, hurtIn, outFrom;
    private double deep;

    // inside of him after a kick
    private int trapped = -1, presses;

    @Override public void begin(int level) throws ReflectiveOperationException {
        this.level = level;
        waters.clear(); grains.clear(); shots.clear(); twins.clear(); tinted.clear();
        wet = 0; dry = level == 13 ? 5600 : 7000; swampIn = 9000; shotsIn = 4000; twinsIn = 6000; aim = -1; told = 0;
        angry = false; swamp = NONE; trapped = -1;
        Train.begin();
        if (level == 12) {
            for (int[] w : new int[][] {{PIPE, 110, 636}, {PIPE, 429, 669}, {PIPE, 742, 672}, {PIPE, 200, 208}, {PIPE, 740, 168}, {BOTTLE, 214, 668}, {BOTTLE, 640, 706}, {BOTTLE, 330, 246}})
                waters.add(new Water(w[0], w[1], w[2]));
        } else for (int[] w : new int[][] {{PUMP, 250, 352}, {PUMP, 484, 352}, {PUMP, 712, 352}}) waters.add(new Water(w[0], w[1], w[2]));
    }

    @Override public boolean busy() { return swamp == HOLDS || swamp == FREE || trapped >= 0 || Train.busy(); }
    @Override public boolean warns() { return swamp == OPENS || aim >= 0 && fired == 0; }
    @Override public int[] slams() { return new int[] {35, 43}; }

    @Override public double hit(int lost, int state) throws ReflectiveOperationException {
        int x = Bosses.x(), y = Bosses.y();
        if (wet > 0) { burst(x, y - 34, 16, true); return 1.5; }
        burst(x, y - 34, 26, false);
        if (state == 15 && trapped < 0 && swamp != HOLDS) {                                 // the kick goes in and does not come out
            trapped = 0;
            presses = 0;
            lastWay = 0;
            Bosses.say("CAUGHT YOU!");
            Moves.noWeb();
            Game.setFlag("R", false);
            Body.hold();
        } else if (told++ % 3 == 0) Bosses.say("YOU CAN'T HIT SAND!");
        return .2;
    }

    @Override public void step(int ms, boolean free) throws ReflectiveOperationException {
        flies(ms);
        if (Train.busy()) { Train.step(ms); if (!Train.busy()) after(); return; }
        water(ms);
        if (trapped >= 0) { inside(ms); return; }
        if (swamp != NONE) { sinks(ms); if (busy()) return; }
        if (wet > 0) { wet -= ms; if (Bosses.random.nextInt(60) < ms) grain(Bosses.x() - 18 + Bosses.random.nextInt(36), Bosses.y() - 46 + Bosses.random.nextInt(30), 0, 20, true, 500); }
        if (Bosses.beaten()) { twins.clear(); shots.clear(); swamp = NONE; aim = -1; return; }
        twins(ms, free);
        shoots(ms);
        int mood = Bosses.moods()[0];
        if (free) tears();
        if (level == 12) Train.offer(ms, free && wet > 0 && Venom.stands() && Math.abs(Bosses.x() - Game.num("bb", 0)) < 110 && Math.abs(Bosses.y() - Game.num("bc", 0)) < 30 && mood != 4);
        if (Train.busy()) { swamp = NONE; aim = -1; shots.clear(); return; }
        if (!angry && (level != 12 || !Train.shown()) && Bosses.part(100) <= 50 && mood != 4) {  // the second half of the fight
            angry = true;
            wet = 0;
            twinsIn = 1500;
            swampIn = 5000;
            Bosses.say("NOW I AM ANGRY!");
        }
        if (mood == 4 || wet > 0 || swamp != NONE || aim >= 0) return;                      // wet sand does not obey him
        int px = Game.num("bb", 0), py = Game.num("bc", 0);
        if ((swampIn -= ms) < 0 && free && Venom.stands() && Moves.ground(px, py) && Moves.ground(px - 30, py) && Moves.ground(px + 30, py)) {
            swamp = OPENS;
            swampTime = 0;
            sandX = px;
            sandY = py;
            swampIn = (angry ? 8500 : 12000) + Bosses.random.nextInt(3000);
            Bosses.say("SINK!");
            Game.run("g", 10);
        } else if ((shotsIn -= ms) < 0 && mood == 1 && Math.abs(px - Bosses.x()) < 340 && Moves.line(Bosses.x(), Bosses.y(), px, py)) {
            aim = 0;
            fired = 0;
            shotsIn = (angry ? 3200 : 5200) + Bosses.random.nextInt(2000);
        } else if (Bosses.part(100) < 70 && (twinsIn -= ms) < 0 && twins.isEmpty() && Venom.stands()) {
            twinsIn = angry ? 13000 : 19000;
            for (int way = -1; way <= 1; way += 2) {
                int x = px + way * 150;
                if (!Moves.open(px, x, py) || !Moves.ground(x, py)) continue;
                Twin t = new Twin();
                t.clock = 906 + (way + 1) / 2;
                t.x = x;
                t.y = py;
                t.way = -way;
                Game.startClock(t.clock, 10240, 0);
                twins.add(t);
            }
            if (!twins.isEmpty()) Bosses.say("WHICH ONE IS ME?");
        }
    }

    private void after() {
        if (Train.won()) { angry = true; wet = 0; twinsIn = 1500; swampIn = 5000; }
    }

    // ---- water -----------------------------------------------------------------------------------------------

    private Water near(int px, int py, int reach) throws ReflectiveOperationException {
        Water best = null;
        for (Water w : waters) {
            double far = Math.hypot(w.x - px, w.y - py + 30);
            if (w.state != WHOLE || far > reach || best != null && far > Math.hypot(best.x - px, best.y - py + 30) || !Moves.line(px, py, w.x, w.y + (w.kind == PUMP ? 0 : 30))) continue;
            best = w;
        }
        return best;
    }

    /** The web tears the pipe open (or the extinguisher off the wall). */
    private void tears() throws ReflectiveOperationException {
        if (pull != null || !Input.ownWeb() || !Venom.stands()) return;
        int px = Game.num("bb", 0), py = Game.num("bc", 0);
        Water w = near(px, py, REACH);
        if (w == null) return;
        Prompts.offer(w.kind == BOTTLE ? "Throw the extinguisher" : (w.kind == PUMP ? "Break the pump" : "Tear the pipe open") + (Math.abs(Bosses.x() - w.x) < 34 && Bosses.y() > w.y - 30 && Bosses.y() < w.y + 200 ? ": he stands there!" : ""), Prompts.UP, Moves.webButton());
        if (!Buttons.web || !Input.upHeld()) return;
        Buttons.used();
        pull = w;
        pulled = 0;
        Fury.face(w.x >= px ? 1 : -1);
    }

    private Water pull;
    private int pulled;

    private void opens(Water w) throws ReflectiveOperationException {
        w.state = RUNS;
        w.time = 0;
        w.fx = w.x;
        w.fy = w.y;
        Game.run("g", w.kind == BOTTLE ? 9 : 12);
        Game.run("x", 160);
    }

    private void water(int ms) throws ReflectiveOperationException {
        if (pull != null && (pulled += ms) > 170) { opens(pull); pull = null; }
        int bx = Bosses.x(), by = Bosses.y() - 34, px = Game.num("bb", 0), py = Game.num("bc", 0);
        for (Water w : waters) {
            if (w.state == WHOLE) continue;
            w.time += ms;
            if (w.state == EMPTY) { if (w.time > REFILL) { w.state = WHOLE; w.time = 0; } continue; }
            if (w.kind == BOTTLE) {                                                        // it flies at him and bursts
                double p = Math.min(1, w.time / 420.0);
                w.fx = w.x + (bx - w.x) * p;
                w.fy = w.y + (by - w.y) * p - 50 * Math.sin(p * Math.PI);
                if (Moves.solid((int) w.fx, (int) w.fy)) p = 1;
                if (p < 1) continue;
                w.state = EMPTY;
                w.time = 0;
                burst(w.fx, w.fy, 60, true);
                Game.run("g", 12);
                Game.run("x", 220);
                if (Math.hypot(w.fx - bx, w.fy - by) < 70) soaks(dry * 3 / 4);
                continue;
            }
            if (w.time > RUN) { w.state = EMPTY; w.time = 0; continue; }
            // water only falls: out of a pipe straight down to the floor, out of a pump up a little and down around it. Who stands in it gets wet
            boolean pump = w.kind == PUMP;
            int ground = Bodies.floor(w.x, w.y + (pump ? -20 : 8));
            if (ground < 0) ground = w.y + (pump ? 0 : 200);
            w.floor = ground;
            for (int n = 0; n < Math.max(2, ms / 5); n++)
                if (pump) grain(w.x, w.y - 24, (Bosses.random.nextDouble() - .5) * 150, -250 - Bosses.random.nextInt(70), true, 899);
                else grain(w.x + Bosses.random.nextInt(13) - 6, w.y + 6, (Bosses.random.nextDouble() - .5) * 22, 60 + Bosses.random.nextInt(50), true, 899);
            boolean down = pump || w.time > Math.sqrt(Math.max(1, ground - w.y) / 260.0) * 1000;
            if (down && !pump) for (int n = 0; n < Math.max(1, ms / 16); n++)                // where it meets the floor
                grain(w.x + Bosses.random.nextInt(25) - 12, ground - 3, (Bosses.random.nextDouble() - .5) * 190, -50 - Bosses.random.nextInt(80), true, 300);
            int feet = Bosses.y();
            boolean under = Math.abs(bx - w.x) < (pump ? 40 : 30) && feet > w.y - (pump ? 24 : 0) && feet - 70 < ground;
            if (down && under) {
                soaks(dry);
                for (int n = 0; n < Math.max(1, ms / 16); n++) grain(bx + Bosses.random.nextInt(33) - 16, feet - 58 + Bosses.random.nextInt(10), (Bosses.random.nextDouble() - .5) * 160, -60 - Bosses.random.nextInt(50), true, 320);
            }
            if (down && swamp == HOLDS && Math.abs(w.x - px) < 46) deep -= ms / 900.0;
        }
    }

    private void soaks(int ms) throws ReflectiveOperationException {
        if (wet <= 0) {
            Bosses.say("NO! NOT WATER!");
            Game.run("g", 10);
            if (Bosses.moods()[0] != 4) Moves.waits(0, 1500);
        }
        wet = Math.max(wet, ms);
        aim = -1;
    }

    // ---- what flies around -------------------------------------------------------------------------------------

    private void grain(double x, double y, double vx, double vy, boolean water, int life) {
        if (grains.size() > 700) return;
        Grain s = new Grain();
        s.x = x; s.y = y; s.vx = vx; s.vy = vy; s.water = water; s.life = life;
        if (water && life == 900) s.life = 620;
        s.size = 1 + Bosses.random.nextInt(2);
        s.colour = water ? new int[] {0x5FA8E8, 0x9FD4FF, 0xE4F6FF}[Bosses.random.nextInt(3)] : SAND[1 + Bosses.random.nextInt(4)];
        grains.add(s);
    }

    private void burst(double x, double y, int many, boolean water) {
        for (int i = 0; i < many; i++) {
            double a = Bosses.random.nextDouble() * Math.PI * 2, f = 40 + Bosses.random.nextInt(150);
            grain(x, y, Math.cos(a) * f, Math.sin(a) * f - 60, water, 350 + Bosses.random.nextInt(350));
        }
    }

    private void flies(int ms) throws ReflectiveOperationException {
        List<Grain> gone = new ArrayList<>();
        for (Grain s : grains) {
            s.age += ms;
            s.vy += ms * .52;
            s.x += s.vx * ms / 1000;
            s.y += s.vy * ms / 1000;
            if (s.age > s.life || s.age > 60 && Moves.solid((int) s.x, (int) s.y)) gone.add(s);
        }
        if (!gone.isEmpty()) grains.removeAll(gone);
    }

    // ---- shots of sand -----------------------------------------------------------------------------------------

    private void shoots(int ms) throws ReflectiveOperationException {
        int px = Game.num("bb", 0), py = Game.num("bf", 0) + 25;
        for (Shot s : shots) {
            s.age += ms;
            s.vy += ms * .06;
            s.x += s.vx * ms / 1000;
            s.y += s.vy * ms / 1000;
            if (Bosses.random.nextInt(40) < ms) grain(s.x, s.y, -s.vx * .15, 0, false, 260);
            boolean hits = Math.abs(s.x - px) < 19 && Math.abs(s.y - py) < 26 && !Moves.safe() && !busy();
            if (!hits && s.age < 2200 && !Moves.solid((int) s.x, (int) s.y)) continue;
            shots.remove(s);
            burst(s.x, s.y, 10, false);
            if (hits) { Game.run("g", 9); Moves.reel(45); }
        }
        if (aim < 0) return;
        aim += ms;
        Bosses.still(aim < 520 ? 33 : 48);
        int x = Bosses.x() + (px >= Bosses.x() ? 26 : -26), y = Bosses.y() - 40;
        while (fired < (angry ? 5 : 3) && aim > 520 + fired * 170) {
            Shot s = new Shot();
            double t = Math.max(.3, Math.hypot(px - x, py - y) / 290);
            s.x = x;
            s.y = y;
            s.vx = (px - x) / t;
            s.vy = (py - y) / t - 30 * t + (fired - 1) * 22;
            shots.add(s);
            fired++;
            Game.run("g", 7);
        }
        if (aim > 520 + 170 * (angry ? 5 : 3) + 150) { aim = -1; Moves.waits(0, 900); }
    }

    // ---- men of sand --------------------------------------------------------------------------------------------

    private static final int RISES = 0, WALKS = 1, WINDS = 2, STRIKES = 3, FALLS = 4;

    private void twins(int ms, boolean free) throws ReflectiveOperationException {
        int px = Game.num("bb", 0), py = Game.num("bc", 0), state = Game.num("aX", 0);
        boolean blow = free && (Buttons.hands() || Buttons.takedown()) || state == 15 || state == 20 || state == 58;
        for (Twin t : twins) {
            t.time += ms;
            double dx = px - t.x;
            boolean close = Math.abs(dx) < 58 && Math.abs(py - t.y) < 46;
            if (t.act != FALLS && t.act != RISES && blow && close || t.act == WALKS && t.time > 7000) {      // one blow and it is a heap again
                t.act = FALLS;
                t.time = 0;
                burst(t.x, t.y - 30, 50, false);
                Game.run("g", 10);
                continue;
            }
            if (t.act == RISES && t.time > 900) { t.act = WALKS; t.time = 0; }
            if (t.act == WALKS) {
                t.way = dx >= 0 ? 1 : -1;
                double to = t.x + t.way * ms * .055;
                if (Math.abs(dx) > 48 && Moves.open((int) t.x, (int) to, t.y) && Moves.ground((int) to, t.y)) t.x = to;
                if (close && Math.abs(dx) <= 54) { t.act = WINDS; t.time = 0; t.hit = false; }
            }
            if (t.act == WINDS && t.time > 480) { t.act = STRIKES; t.time = 0; }
            if (t.act == STRIKES) {
                if (!t.hit && t.time > 80 && t.way * dx > -10 && Math.abs(dx) < 66 && Math.abs(py - t.y) < 30 && !Moves.safe() && !busy()) {
                    t.hit = true;
                    Game.run("g", 9);
                    Moves.reel(55);
                }
                if (t.time > 420) { t.act = WALKS; t.time = 0; }
            }
            if (t.act == FALLS && t.time > 500) { twins.remove(t); continue; }
            int[][] show = {{7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17}, {18, 20, 22, 24, 26, 28}, {30, 31, 32, 33}, {47, 48, 49, 50}, {17, 16, 15, 14}};
            int[] own = show[t.act];
            int each = t.act == RISES ? 82 : t.act == WALKS ? 120 : t.act == WINDS ? 120 : t.act == STRIKES ? 60 : 125;
            Art.still(t.clock, own[t.act == WALKS ? t.time / each % own.length : Math.min(own.length - 1, t.time / each)]);
        }
    }

    /** He, but nothing except sand. */
    private void twin(Graphics g, Twin t, int left, int top) throws ReflectiveOperationException {
        int picture = Art.frame(t.clock), key = picture * 10 + g.detail();
        BufferedImage p = tinted.get(key);
        if (p == null) {
            p = g.render(150, 120, on -> Game.drawThing(on, "m", t.clock, 75, 104));
            for (int y = 0; y < p.getHeight(); y++) for (int x = 0; x < p.getWidth(); x++) {
                int c = p.getRGB(x, y), a = c >>> 24;
                if (a < 40) continue;
                double l = (.3 * (c >> 16 & 255) + .59 * (c >> 8 & 255) + .11 * (c & 255)) / 255, at = Math.min(3.4, (.04 + l * .95) * 4);
                int i = (int) at, m = SAND[i], n = SAND[i + 1], mix = 0;
                for (int s = 0; s <= 16; s += 8) mix |= (int) ((m >> s & 255) + ((n >> s & 255) - (m >> s & 255)) * (at - i)) << s;
                p.setRGB(x, y, a << 24 | mix);
            }
            if (tinted.size() > 60) tinted.clear();
            tinted.put(key, p);
        }
        g.hang(p, t.x - left, t.y - top - 104, t.way * 150, 120, 0);
    }

    // ---- the ground pulls him down --------------------------------------------------------------------------------

    private static final int OPENING = 900;

    private void sinks(int ms) throws ReflectiveOperationException {
        swampTime += ms;
        int px = Game.num("bb", 0), py = Game.num("bc", 0);
        if (swamp == OPENS) {
            if (Bosses.random.nextInt(30) < ms) grain(sandX - 30 + Bosses.random.nextInt(60), sandY - 2, 0, -60, false, 300);
            if (swampTime < OPENING) return;
            if (Math.abs(px - sandX) > 36 || py != sandY || !Venom.stands()) { if (swampTime > OPENING + 500) swamp = NONE; return; }      // it closes over nothing
            swamp = HOLDS;
            swampTime = 0;
            deep = .5;
            lastWay = 0;
            hurtIn = 500;
            Moves.noWeb();
            Body.hold();
            Game.run("g", 10);
            return;
        }
        if (Game.num("aX", 0) != Venom.HELD) { swamp = NONE; return; }
        Body.hold();
        if (swamp == FREE) {                                                               // up on his web
            double p = Math.min(1, swampTime / 340.0);
            Moves.place(sandX, (int) Math.round(Body.below(sandX, sandY, sandY - 96 * p, 52)));
            if (p < 1) return;
            swamp = NONE;
            Game.run("l", 19);
            Game.setNum("bk", 0);
            return;
        }
        Moves.place(sandX, sandY);
        if (Bosses.moods()[0] == 1 || Bosses.moods()[0] == 3) Bosses.still(30 + swampTime / 300 % 2);      // he watches it
        deep += ms * (angry ? .000165 : .000135) * (wet > 0 ? .5 : 1);
        int way = Moves.way();
        if (way != 0 && way != lastWay) {                                                  // left, right, left, right
            lastWay = way;
            deep -= .048;
            if (deep < .3) deep = .3;                                                      // struggling alone does not get him out
            for (int i = 0; i < 3; i++) grain(sandX + way * 14, sandY - 4, way * (30 + Bosses.random.nextInt(60)), -110, false, 360);
        }
        if ((hurtIn -= ms) < 0) { hurtIn = 520; Game.setNum("aY", Math.max(1, Game.num("aY", 1) - 9)); }
        Water w = near(sandX, sandY, 270);
        boolean loose = deep < .4;
        if (w != null) Prompts.offer("Wash the sand off", Prompts.DOWN, Moves.webButton());
        if (loose) Prompts.offer("Pull yourself out", Prompts.UP, Moves.webButton());
        else Prompts.offer("Struggle", Prompts.LEFT, Prompts.RIGHT);
        if (Buttons.web && w != null && Moves.downHeld()) {
            Buttons.used();
            opens(w);
            for (int i = 0; i < 70; i++) grain(w.x + (sandX - w.x) * i / 70.0, w.y + (sandY - 30 - w.y) * i / 70.0, (sandX - w.x) * .8, 40, true, 500);
            outFrom = 1;
            swamp = FREE;
            swampTime = 0;
            return;
        }
        if (Buttons.web && Input.upHeld()) {
            Buttons.used();
            if (loose) { swamp = FREE; swampTime = 0; outFrom = 0; Game.run("g", 7); return; }
            deep += .05;                                                                   // too deep: the web tears
            Game.run("g", 10);
        }
        if (deep < .02) { swamp = FREE; swampTime = 0; return; }
        if (deep < 1) return;
        swamp = NONE;
        burst(sandX, sandY - 10, 60, false);
        Game.run("x", 420);
        Moves.knock(210, sandX + 10);
    }

    /** His foot is in the sand and does not come out. */
    private void inside(int ms) throws ReflectiveOperationException {
        trapped += ms;
        if (Game.num("aX", 0) != Venom.HELD || Bosses.beaten()) { trapped = -1; return; }
        Body.hold();
        int x = Bosses.x(), y = Bosses.y(), side = Game.num("bb", 0) >= x ? 1 : -1;
        Moves.place(x + side * 20, y - 10);
        Bosses.still(trapped < 1500 ? 24 : trapped < 1900 ? 35 : 43);
        Prompts.offer("Struggle", Prompts.LEFT, Prompts.RIGHT);
        int way = Moves.way();
        if (way != 0 && way != lastWay) { lastWay = way; presses++; burst(x + side * 14, y - 30, 4, false); }
        if (presses >= (angry ? 10 : 8) || wet > 0) {
            trapped = -1;
            burst(x + side * 14, y - 30, 26, false);
            Game.run("l", 19);
            Game.setNum("bk", 0);
            Moves.place(x + side * 34, y - 30);
            return;
        }
        if (trapped < 2000) return;
        trapped = -1;
        Game.run("x", 320);
        Game.run("g", 9);
        Moves.knock(120, x);
    }

    private static final int[] HALF = {2, 4, 5, 6, 6, 6, 6, 5, 4, 2};

    /** A lump of wet looking sand: round, never quite the same, and what it loses flies behind it. */
    private static void clod(Graphics g, int x, int y, Shot s) {
        double fast = Math.max(1, Math.hypot(s.vx, s.vy));
        for (int i = 9; i >= 1; i--) {
            int far = 4 + i * 3, wide = Math.max(1, 5 - i / 2), off = (int) (2.5 * Math.sin(s.age / 40.0 + i * 1.7));
            box(g, SAND[1 + (i & 1) * 2], x - (int) (s.vx / fast * far) - wide / 2, y - (int) (s.vy / fast * far) - wide / 2 + off, wide, wide);
        }
        for (int row = 0; row < 10; row++) {
            int half = HALF[row] + ((s.age / 50 + row * 7) % 5 == 0 ? 1 : 0);
            box(g, SAND[0], x - half, y - 5 + row, 2 * half, 1);
            if (half > 2 && row > 0 && row < 9) box(g, SAND[row < 3 ? 3 : row < 7 ? 2 : 1], x - half + 1, y - 5 + row, 2 * half - 2, 1);
        }
        box(g, SAND[4], x - 3, y - 3, 2, 2); box(g, SAND[1], x + 1, y - 1, 2, 1); box(g, SAND[1], x - 2, y + 2, 2, 1); box(g, SAND[4], x + 2, y + 1, 1, 1);
    }

    // ---- pictures ---------------------------------------------------------------------------------------------------

    @Override public void under(Graphics g, int left, int top) {
        for (Water w : waters) if (w.kind != BOTTLE || w.state == WHOLE) fitting(g, w, w.x - left, w.y - top);
        if (swamp == NONE) return;
        double open = swamp == OPENS ? Math.min(1, swampTime / 700.0) * (swampTime > OPENING ? Math.max(0, 1 - (swampTime - OPENING) / 500.0) : 1) : swamp == FREE ? 1 - swampTime / 340.0 : 1;
        pool(g, sandX - left, sandY - top, open, false);
    }

    /** The sand turns around its middle: rings of it, the inner ones darker. front: only the half before him. */
    private void pool(Graphics g, int x, int y, double open, boolean front) {
        if (open <= 0) return;
        for (int ring = 0; ring < 5; ring++) {
            double wide = (46 - ring * 8) * open, high = (9 - ring * 1.5) * open;
            g.setColor(SAND[4 - ring]);
            for (int row = front ? 0 : (int) -high; row <= high; row++) {
                int half = (int) Math.round(wide * Math.sqrt(Math.max(0, 1 - row * row / Math.max(.5, high * high))));
                int shift = (int) Math.round(3 * Math.sin(System.currentTimeMillis() / 130.0 + ring * 1.3 + row * .6));
                if (half > 0) g.fillRect(x - half + shift, y + row, 2 * half, 1);
            }
        }
    }

    private static void box(Graphics g, int colour, int x, int y, int wide, int high) { g.setColor(colour); g.fillRect(x, y, wide, high); }

    private void fitting(Graphics g, Water w, int x, int y) {
        if (x < -40 || x > g.getClipWidth() + 40) return;
        boolean whole = w.state == WHOLE, ready = whole && System.currentTimeMillis() / 300 % 2 == 0;
        if (w.kind == PUMP) {                                                              // a pump as it stands in the street
            box(g, 0x2A0A0A, x - 7, y - 25, 14, 25);
            box(g, 0xB02A20, x - 6, y - 22, 12, 21);
            box(g, 0xE0523C, x - 4, y - 22, 3, 21);
            box(g, 0x6E1612, x + 3, y - 22, 3, 21);
            box(g, 0xB02A20, x - 4, y - 26, 8, 4);
            box(g, 0x6E1612, x - 8, y - 3, 16, 3);
            box(g, 0xC8C4B4, x - 10, y - 17, 4, 6);
            box(g, 0xC8C4B4, x + 6, y - 17, 4, 6);
            if (whole) box(g, 0xD8D4C8, x - 2, y - 29, 4, 4); else box(g, 0x120606, x - 4, y - 26, 8, 3);
            return;
        }
        if (w.kind == BOTTLE) {
            box(g, 0x1C0606, x - 5, y - 10, 10, 22);
            box(g, 0xC4281E, x - 4, y - 8, 8, 19);
            box(g, 0xF06A50, x - 3, y - 7, 2, 16);
            box(g, 0xE8E4D8, x - 4, y - 1, 8, 4);
            box(g, 0x30343C, x - 2, y - 13, 5, 4);
            box(g, 0x14161C, x + 3, y - 11, 2, 12);
            return;
        }
        int[] steel = {0x15191D, 0x4A555C, 0x8D9AA0, 0x6A767C, 0x2C3338};                  // a pipe along the wall with its wheel
        for (int i = 0; i < 5; i++) box(g, steel[i], x - 34, y - 5 + i * 2, 68, 2);
        for (int s = -1; s <= 1; s += 2) { box(g, steel[0], x + s * 22 - 4, y - 7, 8, 14); box(g, steel[2], x + s * 22 - 3, y - 6, 2, 12); box(g, steel[3], x + s * 22, y - 6, 2, 12); }
        if (whole) {
            g.setColor(ready ? 0xE05038 : 0x9A2A1E);
            g.drawArc(x - 8, y - 8, 16, 16, 0, 360);
            g.drawArc(x - 7, y - 7, 14, 14, 0, 360);
            g.drawLine(x - 7, y, x + 7, y);
            g.drawLine(x, y - 7, x, y + 7);
            box(g, 0xD8D4C8, x - 1, y - 1, 3, 3);
        } else { box(g, 0x06090B, x - 5, y - 5, 10, 10); box(g, steel[2], x - 6, y - 6, 2, 12); box(g, steel[2], x + 4, y - 5, 2, 11); }
    }

    @Override public void draw(Graphics g, int left, int top) {
        try {
            if (Train.busy()) { Train.draw(g); return; }
            for (Twin t : twins) twin(g, t, left, top);
            if (swamp == HOLDS || swamp == FREE) {
                int x = sandX - left, feet = Game.num("bc", 0) - top, wide = g.getClipWidth(), high = g.getClipHeight();
                double low = swamp == HOLDS ? deep * 56 : Math.max(0, deep * 56 * (1 - swampTime / 120.0)), t = System.currentTimeMillis() / 90.0, s = Math.sin(t), lean = swamp == HOLDS ? lastWay * 10 : 0;
                g.setClip(0, 0, wide, Math.max(1, swamp == HOLDS ? sandY - top : high));
                double[] v = swamp == FREE ? new double[] {0, 0, -24,  2, 4, 6, 10,   6, -66, 3, -62,   5, 4, -5, 8,   -1, -1, 1, 1,   4, 2.5, .95}
                        : new double[] {0, 0, -24,  lean * .5, lean * .8, lean, lean,   18 + 4 * s, -52 - 10 * s, -18 + 4 * s, -52 + 10 * s,   6, 2, -6, 2,   1, -1, 1, -1,   6, 3.4, 1};
                Puppet.draw(g, v, x, feet + low, 1, 222, 116, true, true);
                g.setClip(0, 0, wide, high);
                if (swamp == HOLDS) pool(g, x, sandY - top, 1, true);
                else if (outFrom == 0) Webs.string(g, x + 6, (int) (feet + low) - 66, x + 8, Math.max(0, feet - 190));
            }
            if (trapped >= 0) {
                int x = Bosses.x() - left, y = Bosses.y() - top, side = Game.num("bb", 0) >= Bosses.x() ? 1 : -1;
                double s = Math.sin(System.currentTimeMillis() / 70.0);
                double[] v = {0, 0, -24,   14 + 4 * s, 18 + 6 * s, 22 + 6 * s, 10,   18, -46 + 8 * s, 20, -30 - 8 * s,   -16, -20, -14, -10,   -1, 1, 1, 1,   4, 2.5, .95};
                Puppet.draw(g, v, x + side * 22, y - 8, side, 222, 116, true, true);
            }
            for (Shot s : shots) {
                int x = (int) s.x - left, y = (int) s.y - top;
                clod(g, x, y, s);
            }
            for (Grain s : grains) {
                g.setColor(s.colour);
                int x = (int) s.x - left, y = (int) s.y - top;
                if (s.water && Math.abs(s.vx) + Math.abs(s.vy) > 120) { int tx = x - (int) (s.vx / 38), ty = y - (int) (s.vy / 38); g.drawLine(x, y, tx, ty); if (s.size > 1) g.drawLine(x, y + 1, tx, ty + 1); } else g.fillRect(x, y, s.size, s.size);
            }
            for (Water w : waters) if (w.kind == BOTTLE && w.state == RUNS) fitting(g, w, (int) w.fx - left, (int) w.fy - top);
            if (pull != null) Webs.shot(g, Game.num("bb", 0) - left, Game.num("bf", 0) + 18 - top, pull.x - left, pull.y - top, pulled / 110.0);
            if (wet > 0 && !Bosses.beaten()) {                                             // how long he stays wet, under his own bar
                int x = Bosses.x() - left - 25, y = Bosses.y() - top - 62;
                box(g, 0x05070E, x - 1, y - 1, 52, 5);
                box(g, 0x2E6FC0, x, y, Math.max(1, 50 * wet / dry), 3);
                box(g, 0x9FD4FF, x, y, Math.max(1, 50 * wet / dry), 1);
            }
        } catch (ReflectiveOperationException | RuntimeException e) { swamp = NONE; trapped = -1; }
    }
}
