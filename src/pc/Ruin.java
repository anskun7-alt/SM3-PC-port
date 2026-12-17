package pc;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.microedition.lcdui.Graphics;

/**
 * The Goblin's bomb has gone off: the houses around him come down, stone by stone, the street burns, one hears people
 * scream, and the Goblin hangs above it and laughs. Spider-Man falls with the roof, head over heels, and stays lying; at the
 * end he is on his knees, with his head down: the game's own picture of him when he is beaten, seen from near. Then the
 * mission is lost. What falls is the picture of the level itself, cut into blocks at the moment of the blast.
 */
final class Ruin {
    private Ruin() { }

    private static final int SIZE = 30, ENDS = 8600, ZOOMS = 1900, BOSS = 911, GLIDER = 912;

    private static final class Block { BufferedImage p; double x, y, vx, vy, turn, spin, rests; int from; boolean down; }

    private static volatile int time = -1;
    private static boolean cut;
    private static int px, py, side;
    private static List<Block> blocks = new ArrayList<>();
    private static List<int[]> blasts = new ArrayList<>();                                   // place, when, how large

    static boolean on() { return time >= 0; }
    static void afresh() { time = -1; blocks = new ArrayList<>(); lost = false; shot = null; Screams.stop(); }
    private static boolean lost;
    private static BufferedImage shot;                                                      // him on his knees, for the screen that says so
    private static int lands, hits;                                                        // when he strikes the rubble

    static void begins() throws ReflectiveOperationException {
        Random r = new Random();
        time = 0;
        cut = false;
        px = Game.num("bb", 0);
        py = Game.num("bc", 0);
        side = Game.flag("U", false) ? 1 : -1;
        lost = says = false;
        shot = null;
        lands = hits = 0;
        Screams.start();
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
        lost = true;
        Moves.reel(4000);
        time = -1;
    }

    /** How high the rubble lies there, with the heap in which he kneels. */
    private static double pile(double x) {
        double d = (x - heap) / 62;
        return Math.max(6, 20 + 11 * Math.sin(x * .031 + 1) + 8 * Math.sin(x * .083) + 6 * Math.sin(x * .19 + 2)) + 34 * Math.exp(-d * d);
    }

    private static void cut(Graphics g, int wide, int high, int floor) {
        Random r = new Random(5);
        heap = Math.max(150, Math.min(wide - 150, px - seenFrom));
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
        int near = lands > 0 ? lands + 2500 : ENDS;                                         // from then on one goes up to him
        if (now > 700) {                                                                   // he has all the time in the world
            double in = Math.min(1, (now - 700) / 900.0);
            int x = wide / 2 + (int) (46 * Math.sin(now / 900.0)), y = (int) (-30 + (high * .42 + 30) * in * (2 - in) + 5 * Math.sin(now / 240.0));
            Game.drawThing(g, "m", GLIDER, x, y);
            Game.drawThing(g, "m", BOSS, x, y);
            if (now > near - 300) y -= (int) ((now - near + 300) * .16);
            String words = now < 1700 ? null : now < 3000 ? "HA HA HA HA!" : now < near ? "LOOK AT YOUR CITY!" : null;
            if (words != null) Bubble.draw(g, words, x, y - 72, now - (now < 3000 ? 1700 : 3000));
        }
        if (now > near) closer(g, wide, high, high - (int) pile(heap) - 2, (now - near) / (double) ZOOMS);
        if (now > near + 900) Goblin.line(g, "THE CITY IS LOST", 46);
        if (now < 420 && (now > 250 ? now / 40 % 2 == 0 : true)) for (int row = now > 200 ? 1 : 0; row < all; row += now > 200 ? 3 : 1) box(g, now < 120 ? 0xFFFFFF : 0xFFE2A8, 0, row, wide, 1);
        if (now > ENDS - 500) whole(g, wide, all, () -> { for (int row = 0; row < all; row++) if (row % 8 < (now - ENDS + 500) / 50) box(g, 0x000000, 0, row, wide, 1); });
    }

    private static final int[] OVER = {213, 80, 214, 90, 212, 80}, AFTER = {215, 1150, 236, 750, 224, 100};

    /** The roof goes from under him: he turns over and over, strikes the rubble, is thrown up again and stays lying. Then he drags himself up, as far as his knees. */
    private static void hero(Graphics g, double x, double y, int floor, int now) {
        double t = Math.max(0, (now - 700) / 1000.0), whole = Math.sqrt(Math.max(30, floor - y + 60) / 400), at = y - 60 * Math.sin(Math.PI * Math.min(1, t / whole / .5) * .5) + (floor - y + 60) * t * t / whole / whole;      // the blast throws him up first
        x += (heap - x) * Math.min(1, t / whole);
        if (now < 700) { Sprite.stands(g, Sprite.HIM, now < 300 ? 211 : 210, x + now / 40 % 2, y, side); return; }
        if (t < whole) { Sprite.at(g, Sprite.HIM, Sprite.of(OVER, now % 250), x, Math.min(at, floor) - 26, side, -side * t * 9); return; }
        if (lands == 0) { lands = now; bang(x, floor, 900); }
        int since = now - lands;
        if (since < 430) {                                                                 // up once more, half over, and down on his back
            double p = since / 430.0;
            Sprite.at(g, Sprite.HIM, p < .55 ? 214 : 213, x - side * 16 * p, floor - 14 - 34 * Math.sin(Math.PI * p), side, -side * (.5 + p * 1.2));
            puff(g, x, floor, since / 620.0, 1);
            return;
        }
        if (hits == 0) { hits = 1; bang(x, floor, 350); }
        x -= side * 16;
        int picture = Sprite.of(AFTER, since - 430);
        double shakes = picture == 236 ? Math.sin(now / 45.0) * .8 : 0;
        if (picture == 224) x += side * 10;
        Sprite.stands(g, Sprite.HIM, picture, x + shakes, floor + (picture == 215 ? -3 : 0), picture == 224 ? side : side);
        if (since < 620) puff(g, x, floor, since / 620.0, 1);
        if (since < 1000) puff(g, x, floor, (since - 430) / 570.0, .6);
    }

    private static void bang(double x, int floor, int hard) { Game.run("x", hard); Game.run("g", 9); }

    /** What he strikes out of the rubble: dust to both sides, and stones. */
    private static void puff(Graphics g, double x, int floor, double p, double large) {
        if (p <= 0 || p >= 1) return;
        for (int i = 0; i < 14; i++) {
            int way = i % 2 == 0 ? 1 : -1;
            double out = way * (8 + i * 4.2) * large * Math.sqrt(p) * 1.5, up = (6 + i * 7 % 12) * large * Math.sin(Math.PI * p);
            blob(g, i % 3 == 0 ? 0xA08478 : i % 3 == 1 ? 0x846A60 : 0x6A524C, x + out, floor - up, (3 + i % 4 * 1.6) * large * (1 - p * p) * 1.4);
            box(g, 0x3A2A28, (int) (x + out * 1.7), (int) (floor - 70 * large * p * (1 - p) * (1 + i % 3 * .7) * 1.6), 3, 3);
        }
    }

    /** Up to him, until only he is left in the picture, and the fires behind him. */
    private static void closer(Graphics g, int wide, int high, int floor, double p) {
        p = Math.min(1, p);
        p = p * p * (3 - 2 * p);
        BufferedImage all = g.take(0, 0, wide, high);
        if (all == null) return;
        int down = high + (int) (28 * Math.min(1, p * 3));
        double times = 1 + 2.4 * p, w = wide / times, h = down / times, midX = wide / 2.0 + (heap - side * 6 - wide / 2.0) * Math.min(1, p * 1.25), midY = high / 2.0 + (floor - 20 - high / 2.0) * Math.min(1, p * 1.25);
        int s = all.getWidth() / wide, cw = (int) (w * s), ch = (int) (h * s), cx = (int) Math.max(0, Math.min(all.getWidth() - cw, (midX - w / 2) * s)), cy = (int) Math.max(0, Math.min(all.getHeight() - ch, (midY - h / 2) * s));
        BufferedImage piece = all.getSubimage(cx, cy, cw, ch);
        if (p >= 1 && shot == null) shot = piece;
        whole(g, wide, down, () -> g.hang(piece, wide / 2.0, 0, wide, down, 0));
    }

    /** Draws something over the whole picture, but not over the spider that looks up out of the bar at the bottom. */
    private static void whole(Graphics g, int wide, int high, Runnable draws) {
        int all = g.getClipHeight(), top = all - 20;                                          // it is a ball of 31, with its middle 12 below the edge
        g.setClip(0, 0, wide, Math.min(high, top));
        draws.run();
        for (int y = top; y < high; y += 2) {
            int half = (int) Math.sqrt(Math.max(0, 32 * 32 - (all + 12 - y) * (all + 12 - y)));
            g.setClip(0, y, 41 - half, 2);
            draws.run();
            g.setClip(41 + half, y, wide - 41 - half, 2);
            draws.run();
        }
        g.setClip(0, 0, wide, all);
    }

    /** The screen on which the game says that he was defeated: instead of the little piece of the level, him in the rubble. */
    static void over(Graphics g) {
        int wide = g.getClipWidth(), high = g.getClipHeight(), h = (int) (high * .58), w = Math.min(wide - 40, h * 2), y = (int) (high * .34), from = says ? high * 31 / 100 : 0;      // above it the game writes it
        whole(g, wide, high, () -> box(g, 0x000000, 0, from, wide, high - from));
        if (says) box(g, 0x000000, 0, 0, wide, high * 22 / 100);
        if (shot == null) return;
        int ph = shot.getHeight(), pw = Math.min(shot.getWidth(), ph * w / h);
        g.hang(shot.getSubimage((shot.getWidth() - pw) / 2, 0, pw, ph), wide / 2.0, y, w, h, 0);
    }

    /** Until the game goes on to something else. */
    static boolean lost() {
        if (!lost) return false;
        int closes = Game.num("U", 0);                                                      // the game closes the picture around him: 1, 2, 3, and 4 is black
        if (closes >= 2) says = true;
        else if (says || !Game.playing()) { lost = says = false; shot = null; }
        return lost;
    }
    private static boolean says;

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

    private static int rgb(double r, double g, double b) { return (int) r << 16 | (int) g << 8 | (int) b; }
    private static void box(Graphics g, int colour, int x, int y, int wide, int high) { g.setColor(colour); g.fillRect(x, y, wide, high); }
    private static void blob(Graphics g, int colour, double x, double y, double r) {
        g.setColor(colour);
        for (int row = (int) -r; row <= r; row += 2) { int w = (int) Math.sqrt(Math.max(0, r * r - row * row)); if (w > 0) g.fillRect((int) x - w, (int) y + row, 2 * w, 2); }
    }
}
