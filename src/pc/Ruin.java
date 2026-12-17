package pc;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.microedition.lcdui.Graphics;

/**
 * The Goblin's bomb has gone off: the houses around him come down, stone by stone, the street burns, people run and
 * scream, and the Goblin hangs above it and laughs. Then the mission is lost. What falls is the picture of the level itself,
 * cut into blocks at the moment of the blast.
 */
final class Ruin {
    private Ruin() { }

    private static final int SIZE = 30, ENDS = 6600, BOSS = 911, GLIDER = 912;
    private static final String[] SCREAMS = {"HELP!", "RUN!", "AAAAH!", "NOOO!", "MY HOUSE!", "WHERE IS MY SON?", "IT IS COMING DOWN!"};

    private static final class Block { BufferedImage p; double x, y, vx, vy, turn, spin, rests; int from; boolean down; }
    private static final class Man { double x, speed, far; int cloth, skin, hair, says, at; boolean skirt; }

    private static volatile int time = -1;
    private static boolean cut;
    private static int px, py, side;
    private static List<Block> blocks = new ArrayList<>();
    private static List<Man> men = new ArrayList<>();
    private static List<int[]> blasts = new ArrayList<>();                                   // place, when, how large

    static boolean on() { return time >= 0; }
    static void afresh() { time = -1; blocks = new ArrayList<>(); }

    static void begins() throws ReflectiveOperationException {
        Random r = new Random();
        time = 0;
        cut = false;
        px = Game.num("bb", 0);
        py = Game.num("bc", 0);
        side = Game.flag("U", false) ? 1 : -1;
        List<Man> all = new ArrayList<>();
        int[] cloths = {0xC03A30, 0x3A62B8, 0xD8B040, 0x4A8A4E, 0x9050A0, 0xD8D8D0, 0x3C3C48, 0xD07830, 0x6AA8C8}, skins = {0xE8B890, 0xC08858, 0x8A5A38, 0xF0C8A0}, hairs = {0x2A1C14, 0x5A3A1C, 0xC8A050, 0x101014, 0x8A8A88};
        for (int i = 0; i < 15; i++) {
            Man m = new Man();
            int way = i % 2 == 0 ? 1 : -1;
            m.speed = way * (70 + r.nextInt(55));
            m.x = way > 0 ? -20 - r.nextInt(220) : 1 + r.nextInt(220);                          // from the edge of the picture (see draw)
            m.far = r.nextDouble();
            m.cloth = cloths[r.nextInt(cloths.length)];
            m.skin = skins[r.nextInt(skins.length)];
            m.hair = hairs[r.nextInt(hairs.length)];
            m.skirt = r.nextInt(3) == 0;
            m.says = i < 7 ? i : -1;
            m.at = 1300 + i * 560;
            all.add(m);
        }
        men = all;
        List<int[]> bangs = new ArrayList<>();
        for (int i = 0; i < 13; i++) bangs.add(new int[] {r.nextInt(1000), 80 + r.nextInt(620), i == 0 ? 60 : 200 + i * 260 + r.nextInt(150), 26 + r.nextInt(34)});
        blasts = bangs;
        Game.startClock(BOSS, 12288, 6);
        Game.startClock(GLIDER, 12288, 0);
        Art.still(GLIDER, 45);
        Moves.noWeb();
        Game.run("x", 1600);
        Game.run("g", 12);
    }

    static void step(int ms) throws ReflectiveOperationException {
        int before = time;
        time += ms;
        if (before > ENDS) return;
        Moves.waits(0, 900);
        Game.setNum("aK", -900);
        ((short[]) Moves.in("k", short[].class).get(null))[0] = (short) Math.max(30, px - 60);
        ((short[]) Moves.in("l", short[].class).get(null))[0] = -400;                         // out of the picture: he is drawn by hand
        Game.setNum("aL", -400);
        for (int[] b : blasts) if (before < b[2] && time >= b[2]) { Game.run("g", b[3] % 2 == 0 ? 12 : 10); Game.run("x", 500); }
        if (time <= ENDS) { Body.hold(); Moves.place(px, py); return; }
        Game.run("l", 0);                                                                  // and that was it
        Game.setNum("bk", 0);
        if (Moves.black()) Game.setNum("aY", 1);
        Moves.reel(4000);
    }

    /** How high the rubble lies there, with the heap in which he kneels. */
    private static double pile(double x) {
        double d = (x - heap) / 62;
        return Math.max(6, 20 + 11 * Math.sin(x * .031 + 1) + 8 * Math.sin(x * .083) + 6 * Math.sin(x * .19 + 2)) + 34 * Math.exp(-d * d);
    }

    private static void cut(Graphics g, int wide, int high, int floor) {
        Random r = new Random(5);
        heap = Math.max(40, Math.min(wide - 40, px - seenFrom));
        List<Block> all = new ArrayList<>();
        BufferedImage whole = g.take(0, 0, wide, high);
        if (whole == null) return;
        int s = whole.getWidth() / wide;
        for (int y = 0; y < high; y += SIZE) for (int x = 0; x < wide; x += SIZE) {
            Block b = new Block();
            int w = Math.min(SIZE, wide - x), h = Math.min(SIZE, high - y);
            b.p = whole.getSubimage(x * s, y * s, w * s, h * s);
            b.x = x + w / 2.0;
            b.y = y;
            double off = Math.abs(b.x - wide / 2.0) / wide;
            b.from = (int) (500 + off * 2400 + (high - y) * 1.3 + r.nextInt(330));              // from the middle outwards, and from below upwards
            b.vx = (r.nextDouble() - .5) * 60;
            b.spin = (r.nextDouble() - .5) * 3.2;
            b.rests = floor - 2 - pile(b.x) * Math.pow(r.nextDouble(), .7);
            all.add(b);
        }
        blocks = all;
        int[][] t = new int[3][wide / 2 + 1];
        for (int layer = 0; layer < 3; layer++) for (int x = 0; x < t[layer].length; ) {
            int w = 9 + r.nextInt(15), h = 34 + r.nextInt(layer == 0 ? 150 : layer == 1 ? 110 : 60), kind = r.nextInt(4), way = r.nextBoolean() ? 1 : -1;
            for (int i = 0; i < w && x < t[layer].length; i++, x++) {
                double p = (way > 0 ? i : w - i) / (double) w;                              // whole, broken off slanting, or only a wall of it left
                t[layer][x] = (int) (kind == 0 ? h : kind == 1 ? h * (1 - p * .7) : kind == 2 ? p < .3 ? h : h * .3 : h * (.6 + .4 * Math.abs(p - .5))) - (kind == 0 ? 0 : r.nextInt(9));
            }
            if (r.nextInt(3) == 0) x += 2 + r.nextInt(7);
        }
        skyline = t;
        List<double[]> burns = new ArrayList<>();
        for (int x = 8; x < wide; x += 16 + r.nextInt(58)) burns.add(new double[] {x, 5 + r.nextDouble() * r.nextDouble() * 24, r.nextDouble() * 9, r.nextInt(900)});
        burns.removeIf(f -> Math.abs(f[0] - heap) < 34);
        fires = burns;
        cut = true;
    }

    private static int last, heap, seenFrom;
    private static int[][] skyline = new int[3][0];
    private static List<double[]> fires = new ArrayList<>();                                // place, size, its own beat, when

    static void draw(Graphics g, int left, int top) {
        int wide = g.getClipWidth(), all = g.getClipHeight(), high = all - 28, now = time, ms = Math.max(0, Math.min(60, now - last));     // below it is the strip with his health
        seenFrom = left;
        last = now;
        if (!cut) { if (now > 50) cut(g, wide, high, high); else { box(g, 0xFFFFFF, 0, 0, wide, high); return; } }
        // behind them the sky burns, and other houses stand there, broken off
        for (int y = 0; y < high; y += 2) { double p = y / (double) high; box(g, rgb(34 + 190 * p * p, 12 + 74 * p * p, 22 + 6 * p), 0, y, wide, 2); }
        int[] dark = {0x6A2A1C, 0x40191A, 0x1E0F16};
        for (int layer = 0; layer < 3; layer++) {
            int[] t = skyline[layer];
            for (int i = 0; i < t.length; i++) if (t[i] > 0) box(g, dark[layer], i * 2, high - t[i] - 14, 2, t[i] + 14);
            for (int i = 2; i < t.length - 2; i += 4) for (int h = 12; h < Math.min(t[i], t[i + 1]) - 8; h += 11) {        // windows: most are dark, some burn
                int n = (i * 31 + h * 17 + layer * 7) % 23;
                if (n < 3) box(g, now / 90 % 5 == n ? 0xFFC040 : 0xE87018, i * 2, high - h - 14, 3, 5);
                else if (n < 8 && layer > 0) box(g, layer == 1 ? 0x2C1114 : 0x35181C, i * 2, high - h - 14, 3, 5);
            }
        }
        for (double[] f : fires) if (f[1] > 11 && now > 1500 + f[3]) for (int i = 0; i < 11; i++) {           // smoke goes up from the large ones
            double p = (i + now % 420 / 420.0) / 11, up = p * (90 + f[1] * 7), live = Math.min(1, (now - 1500 - f[3]) / 1600.0);
            if (p > live) break;
            blob(g, p < .25 ? 0x3A1C16 : p < .6 ? 0x30181A : 0x2A141A, f[0] + 9 * Math.sin(now / 700.0 + i * .9 + f[2]) * p + 26 * p * p, high - pile(f[0]) - f[1] - up, (4 + f[1] * .55 * (.5 + p)) * (p > .85 ? (1 - p) / .15 : 1));
        }
        // the level itself, in pieces
        double f = ms / 1000.0;
        for (Block b : blocks) {
            double dx = 0, dy = 0;
            if (now < b.from) { if (now > 120) { dx = (now / 35 + b.from) % 3 - 1; dy = (now / 50 + b.from) % 2; } }
            else if (!b.down) {
                b.vy += 640 * f;
                b.y += b.vy * f;
                b.x += b.vx * f;
                b.turn += b.spin * f;
                if (b.y + SIZE / 2.0 > b.rests) { b.down = true; b.y = b.rests - SIZE / 2.0; }
            }
            g.hang(b.p, b.x + dx + Math.sin(b.turn) * SIZE / 2, b.y + SIZE / 2.0 + dy - Math.cos(b.turn) * SIZE / 2, b.p.getWidth() / (double) g.detail(), b.p.getHeight() / (double) g.detail(), b.turn);
        }
        // dust where it comes down, and fire in it
        for (int i = 0; i < wide / 11; i++) {                                              // the dust cloud rolls up and settles again
            double at = i * 11 + 4 * Math.sin(i * 2.7), t = (now - 900 - Math.abs(at - heap) * 2.6 - i * 37 % 200) / 1500.0;
            if (t <= 0 || t >= 1) continue;
            blob(g, i % 3 == 0 ? 0x8A6A60 : i % 3 == 1 ? 0x75574F : 0x614642, at + 8 * Math.sin(now / 300.0 + i), high - pile(at) * .7 - 40 * t * (.4 + i * 29 % 60 / 60.0), (15 + i * 17 % 13) * Math.sin(Math.PI * t));
        }
        for (double[] b : fires) {
            double grown = Math.max(0, Math.min(1, (now - 1300 - b[3]) / 800.0));
            if (grown > 0) fire(g, b[0], high - pile(b[0]) * .75, b[1] * grown, b[2], now);
        }
        for (int[] b : blasts) {
            int age = now - b[2];
            if (age < 0 || age > 620) continue;
            double p = age / 620.0, r = b[3] * Math.sqrt(p), x = b[0] * wide / 1000.0, y = b[1] * high / 1000.0;
            if (p < .25) blob(g, 0xFFFFE8, x, y, r * 1.3);
            int[] colours = {p > .55 ? 0x2E1C1A : 0x7A2410, p > .75 ? 0x3A2420 : 0xC83A10, 0xFF8A1C, 0xFFE27A};
            double[] ends = {1.01, .85, .62, .42};
            for (int c = 0; c < 4; c++) if (p < ends[c]) for (int i = 0; i < 11; i++) {       // balls of fire that roll out of one another, each in its own direction
                double a = i * 2.4 + b[0] * .37, out = (.25 + (i * 37 + b[0]) % 60 / 80.0) * r * (1 - c * .2), large = r * (.3 + (i * 53 + b[1]) % 40 / 130.0) * (1 - c * .19) * Math.min(1, (ends[c] - p) / ends[c] * 1.8);
                blob(g, colours[c], x + Math.cos(a) * out, y + Math.sin(a) * out * .85 - 20 * p, large);
            }
        }
        hero(g, px - left, py - top, high - (int) pile(heap) - 2, now);
        // the people
        Man speaks = null;
        for (Man m : men) {
            if (now < 900) break;
            m.x += m.speed * f;
            double x = m.speed > 0 ? m.x : wide + m.x;
            if (m.speed > 0 && x > wide + 30) m.x = -30; else if (m.speed < 0 && x < -30) m.x = 30;
            man(g, m, (int) x, high - 1 - (int) (m.far * 9), now);
            if (m.says >= 0 && now > m.at && now < m.at + 900) speaks = m;
        }
        if (now > 700) {                                                                   // he has all the time in the world
            double in = Math.min(1, (now - 700) / 900.0);
            int x = wide / 2 + (int) (46 * Math.sin(now / 900.0)), y = (int) (-30 + (high * .42 + 30) * in * (2 - in) + 5 * Math.sin(now / 240.0));
            Game.drawThing(g, "m", GLIDER, x, y);
            Game.drawThing(g, "m", BOSS, x, y);
            String words = now < 1700 ? null : now < 3300 ? "HA HA HA HA!" : now < 5400 ? "LOOK AT YOUR CITY!" : null;
            if (words != null) Bubble.draw(g, words, x, y - 72, now - (now < 3300 ? 1700 : 3300));
        }
        if (speaks != null) Bubble.draw(g, SCREAMS[speaks.says], (int) (speaks.speed > 0 ? speaks.x : wide + speaks.x), high - 40, now - speaks.at);
        if (now > 4300) Goblin.line(g, "THE CITY IS LOST", 46);
        if (now < 420 && (now > 250 ? now / 40 % 2 == 0 : true)) for (int row = now > 200 ? 1 : 0; row < all; row += now > 200 ? 3 : 1) box(g, now < 120 ? 0xFFFFFF : 0xFFE2A8, 0, row, wide, 1);
        if (now > ENDS - 500) for (int row = 0; row < all; row++) if (row % 8 < (now - ENDS + 500) / 50) box(g, 0x000000, 0, row, wide, 1);
    }

    private static final double[] FALLS = {0, 0, -22,   8, 14, 20, 34,   14, -58,  -8, -56,   8, 0,  -6, 2,   1, -1, 1, 1,   4, 2.5, .95},
            STANDS = {0, 0, -24,   6, 10, 14, 10,   12, -20,  -10, -20,   8, 0,  -8, 0,   -1, -1, 1, 1,   4, 2.5, .95},
            LOOKS = {0, -4, -12,   2, 2, 0, -22,   7, -10,  -9, -10,   5, -1,  2, -1,   -1, -1, 1, 1,   4, 2.5, .95},
            GRIEVES = {0, -6, -10,   16, 30, 46, 84,   9, -5,  4, -4,   5, -1,  2, -1,   -1, -1, 1, 1,   4, 2.5, .95};

    /** The roof goes from under him. On his knees in what is left of it he looks up at it once, and then his head sinks: he did not save them. */
    private static void hero(Graphics g, double x, double y, int floor, int now) {
        x += (heap - x) * Math.max(0, Math.min(1, (now - 750) / 500.0));
        double t = Math.max(0, (now - 750) / 1000.0), at = Math.min(floor, y + 330 * t * t);
        if (now < 750) { Puppet.draw(g, STANDS, x + now / 40 % 2, y, side, 229, 116, true, true); return; }
        if (at < floor) { Body.turned(g, FALLS, x, at - 24, 0, -24, side, side * t * 4.5, 229, 116); return; }
        double down = Math.sqrt(Math.max(0, floor - y) / 330) * 1000 + 750;
        double sinks = Math.max(0, Math.min(1, (now - down - 1300) / 900)), sobs = sinks == 1 ? Math.abs(Math.sin(now / 130.0)) * Math.max(0, Math.sin(now / 520.0)) : 0;
        sinks = sinks * sinks * (3 - 2 * sinks);
        double[] v = new double[LOOKS.length];
        for (int i = 0; i < v.length; i++) v[i] = LOOKS[i] + (GRIEVES[i] - LOOKS[i]) * sinks;
        v[5] += 5 * sobs;
        v[6] += 4 * sobs;
        Puppet.draw(g, v, x, floor, side, 229, 116, true, true);
    }

    /** Tongues of fire that lick up side by side, dark red outside and bright inside. */
    private static void fire(Graphics g, double x, double y, double size, double beat, int now) {
        int[] colour = {0xA82A0C, 0xF06A14, 0xFFC848};
        for (int c = 0; c < 3; c++) for (int i = -2; i <= 2; i++) {
            double tall = size * (1.5 - Math.abs(i) * .42) * (1 - c * .3) * (.72 + .28 * Math.sin(now / 75.0 + i * 1.9 + beat + c)), w = size * .34 * (1 - c * .28), at = x + i * size * .34 * (1 - c * .25);
            for (int row = 0; row < tall; row += 2) {
                double p = row / tall, half = w * Math.sqrt(1 - p) * (p < .2 ? .7 + 1.5 * p : 1);
                g.setColor(colour[c]);
                g.fillRect((int) (at - half + 2.5 * p * Math.sin(now / 110.0 + row * .25 + i + beat)), (int) (y - row), Math.max(1, (int) (2 * half)), 2);
            }
        }
    }

    /** Somebody from the street, with his arms in the air. */
    private static void man(Graphics g, Man m, int x, int y, int now) {
        int step = (int) (now / 85 + m.far * 10) % 4, up = step % 2, way = m.speed > 0 ? 1 : -1;
        int[] front = {6, 2, -4, 1}, back = {-5, 1, 5, 2};
        y -= up;
        leg(g, 0x20222C, x, y - 11, x + way * front[step], y + up);
        leg(g, 0x2C303C, x, y - 11, x + way * back[step], y + up);
        box(g, m.cloth, x - 3, y - 20, 7, 10);
        if (m.skirt) { box(g, m.cloth, x - 4, y - 11, 9, 3); box(g, m.cloth, x - 5, y - 8, 11, 2); }
        int wave = (int) (2 * Math.sin(now / 60.0 + m.far * 9));
        leg(g, m.cloth, x - 3, y - 18, x - 6, y - 23);
        leg(g, m.cloth, x + 3, y - 18, x + 6, y - 23);
        leg(g, m.skin, x - 6, y - 23, x - 5 + wave, y - 29);
        leg(g, m.skin, x + 6, y - 23, x + 5 - wave, y - 29);
        box(g, m.skin, x - 2, y - 26, 5, 6);
        box(g, m.hair, x - 3, y - 28, 7, 3);
        if (m.skirt) box(g, m.hair, x - 3 - (way > 0 ? 1 : -5), y - 26, 2, 6);
        box(g, 0x501010, x + (way > 0 ? 1 : -1), y - 23, 2, 2);                                // the mouth wide open
    }

    private static void leg(Graphics g, int colour, int x, int y, int toX, int toY) {
        g.setColor(colour);
        int n = Math.max(1, Math.max(Math.abs(toX - x), Math.abs(toY - y)));
        for (int i = 0; i <= n; i++) g.fillRect(x + (toX - x) * i / n, y + (toY - y) * i / n, 2, 2);
    }

    private static int rgb(double r, double g, double b) { return (int) r << 16 | (int) g << 8 | (int) b; }
    private static void box(Graphics g, int colour, int x, int y, int wide, int high) { g.setColor(colour); g.fillRect(x, y, wide, high); }
    private static void blob(Graphics g, int colour, double x, double y, double r) {
        g.setColor(colour);
        for (int row = (int) -r; row <= r; row += 2) { int w = (int) Math.sqrt(Math.max(0, r * r - row * row)); if (w > 0) g.fillRect((int) x - w, (int) y + row, 2 * w, 2); }
    }
}
