package pc;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.microedition.lcdui.Graphics;

/**
 * What stands in the street is a weapon too: benches, crates, dustbins, phones, mail boxes, bus signs, skips and the
 * hot dog cart. With the takedown button he webs the one beside him, swings it over his head and hurls it at the next
 * man. It breaks on the first thing it meets, and the game counts it as broken by him. Cameras stay: the story needs them.
 */
final class Hurl {
    private Hurl() { }

    private static final int NEAR = 78, AIMS = 340, FAR = 400;                                 // game pixels
    private static final int WEB = 130, PULL = 300, SWING = 620, AT_HAND = 46, FAST = 470, SIZE = 120;           // first he pulls it to him, then it goes over his head
    private static final String SETS = "IKJLOMNPQ";                                            // the game's pictures of each kind
    private static final int[] HALF = {17, 33, 31, 38, 22, 25, 24, 20, 24, 4}, HARD = {60, 70, 50, 100, 60, 100, 70, 45, 60, 70};
    private static final int CRATE = 4;                                                        // wood: the only thing that does not ring
    private static final int LID = 9, LID_FAST = 560, BOUNCES = 3, APART = 430;                // the cover of a manhole: it flies flat and on from one man to the next
    private static int thing = -1, kind, look, time, side, startX, startY, floor;
    private static double x, y, turn, up;
    private static boolean flies, drops;
    private static Object round;
    private static BufferedImage picture;

    static boolean busy() { return thing >= 0 && !flies; }
    static boolean drawing() { return thing >= 0; }
    static void afresh() { clear(); lids.clear(); holes.clear(); }
    static void clear() { thing = -1; flies = slung = false; picture = null; }
    private static final List<int[]> lids = new ArrayList<>(), holes = new ArrayList<>();      // place, 0 = whole, 1 = broken
    private static int[] lid;
    private static int bounces, low;                                                           // low: how far away the one is whom he slams it onto, 0 = it is thrown
    private static final java.util.Set<Integer> hits = new java.util.HashSet<>();

    private static short[] shorts(String n) throws ReflectiveOperationException { return (short[]) Moves.in(n, short[].class).get(null); }
    private static byte[] bytes(String n) throws ReflectiveOperationException { return (byte[]) Moves.in(n, byte[].class).get(null); }

    private static boolean asked;
    /** At the end of a row of blows: the one beside him, at once. */
    static void now() { asked = true; }

    /** Is there something he would pick up from where he stands? (The takedown button is for that then.) */
    static boolean beside() throws ReflectiveOperationException {
        int px = Game.num("bb", 0), py = Game.num("bc", 0);
        if (nearest(px, py) >= 0) return true;
        for (int[] l : lids) if (l[2] == 0 && Math.abs(l[1] - py) < 12 && Math.abs(l[0] - px) < 46) return true;
        return false;
    }

    /** free = nothing else is going on and no other move wants the button. */
    static void step(int ms, boolean free) throws ReflectiveOperationException {
        leap(ms);
        if (slung) { sling(ms); return; }
        if (round != Moves.round()) { round = Moves.round(); clear(); cover(); }
        if (thing >= 0) { if (flies) fly(ms); else swing(ms); return; }
        if (!free || Game.num("ak", 0) < 2 || !Input.ownWeb() || !Venom.stands() && !asked || Buttons.hits() > 0 && !asked || Rods.wants()) { asked = false; return; }
        boolean now = asked;
        asked = false;
        int px = Game.num("bb", 0), py = Game.num("bc", 0), best = nearest(px, py);
        lid = null;
        int least = best < 0 ? 46 : Math.abs(shorts("M")[best] - px);
        for (int[] l : lids) if (l[2] == 0 && Math.abs(l[1] - py) < 12 && Math.abs(l[0] - px) < least) { lid = l; least = Math.abs(l[0] - px); best = 0; }
        if (best < 0) return;
        int way = Moves.way() != 0 ? Moves.way() : target(px, py);
        boolean someone = way != 0 && target(px, py) != 0;
        if (way == 0) way = Game.flag("U", false) ? 1 : -1;                                    // nobody there: he may throw it all the same, but is not told to
        if (!now && (!Buttons.finisher || Input.upHeld() || Moves.downHeld())) { if (someone) Prompts.offer("Throw the " + (lid != null ? "manhole cover" : name(bytes("q")[best])), Prompts.FINISH); return; }
        Buttons.used();
        short[] tx = shorts("M"), ty = shorts("N");
        thing = best;
        kind = lid != null ? LID : bytes("q")[best];
        look = lid != null ? 0 : shorts("L")[best];
        hits.clear();
        bounces = 0;
        side = way;
        time = 0;
        flies = drops = false;
        picture = null;
        x = startX = lid != null ? lid[0] : tx[best];
        floor = py;
        startY = lid != null ? lid[1] + 8 : ty[best];
        y = startY - HALF[kind];
        turn = 0;
        if (lid != null) { lids.remove(lid); holes.add(lid); Moves.dust(lid[0], lid[1] + 6); Game.run("g", 9); } else ty[best] = -400;                                                                       // the game draws it no more: it is on the web
        low = 0;
        for (int i = 0; i < Moves.people(); i++) {
            int dx = way * (Moves.placeX(i) - px);
            if (Moves.alive(i) && (Moves.standing(i) || i == 0 && Moves.boss()) && dx > 0 && dx < 88 && Math.abs(Moves.placeY(i) - py) < 30 && (low == 0 || dx < low)) low = dx;
        }
        Fury.face(way);
        Moves.noWeb();
        Game.run("l", Venom.HELD);
        Game.setNum("bk", 0);
        Game.run("g", 7);
    }

    private static String name(int k) { return new String[] {"bench", "phone", "bus sign", "hot dog cart", "crate", "skip", "mail box", "dustbin", "thing"}[k]; }

    /** Does one stand beside him, with someone to throw it at? */
    static boolean near() throws ReflectiveOperationException {
        int px = Game.num("bb", 0), py = Game.num("bc", 0);
        return Venom.stands() && nearest(px, py) >= 0 && target(px, py) != 0;
    }

    private static int nearest(int px, int py) throws ReflectiveOperationException {
        short[] tx = shorts("M"), ty = shorts("N");
        byte[] kinds = bytes("q"), state = bytes("r");
        if (tx == null || ty == null || kinds == null || state == null) return -1;
        int best = -1, least = NEAR;
        for (int i = 0, n = Math.min(Game.num("bW", 0), tx.length); i < n; i++) {
            int far = Math.abs(tx[i] - px);
            if (state[i] != 0 || kinds[i] < 0 || kinds[i] > 8 || far >= least || Math.abs(ty[i] - py) > 42) continue;
            least = far;
            best = i;
        }
        return best;
    }

    /** The side of the nearest man he could hit, or 0. */
    private static int target(int px, int py) throws ReflectiveOperationException {
        int way = 0, least = 1 << 20, close = 0, lies = nearest(px, py), own = lies < 0 ? 0 : shorts("M")[lies] >= px ? 1 : -1;
        for (int i = 0; i < Moves.people(); i++) {
            int dx = Moves.placeX(i) - px, far = Math.abs(dx) + (dx * own > 0 ? AIMS : 0);   // it comes over his head: rather the one on the other side, where it comes down first
            if (!Moves.alive(i) || !Moves.standing(i) && !(i == 0 && Moves.boss()) || Math.abs(dx) >= AIMS || far >= least || Math.abs(Moves.placeY(i) - py) > 48 || Math.abs(dx) < 24) continue;
            if (!Moves.open(px, Moves.placeX(i), py)) continue;
            if (Math.abs(dx) < 56) { if (close == 0) close = dx > 0 ? 1 : -1; continue; }          // right beside him: the throw would go over his head
            least = far;
            way = dx > 0 ? 1 : -1;
        }
        return close != 0 && way * own > 0 && close == -own ? close : way != 0 ? way : close;
    }

    /** Off the floor, once around over his head, and away. */
    private static void swing(int ms) throws ReflectiveOperationException {
        time += ms;
        int px = Game.num("bb", 0), py = Game.num("bc", 0);
        if (Game.ask("h", false) || Game.num("aX", 0) != Venom.HELD) { breaks(); return; }     // he was hit: it falls
        Body.hold();
        Moves.place(px, py);
        if (time < WEB) return;
        // off its place, in a low bow to the ground beside him: never over his own body
        int own = Math.abs(startX - px) < 26 ? -side : startX >= px ? 1 : -1, close = (int) Body.inside(px, py - 40, px + own * AT_HAND, 18);
        double lies = py - HALF[kind];
        double pull = Math.min(1, (time - WEB) / (double) PULL), slides = pull * pull * (3 - 2 * pull);
        if (pull < 1) {
            x = startX + (close - startX) * slides;
            y = startY - HALF[kind] + (lies - startY + HALF[kind]) * slides - (kind == LID ? 5 : 14) * Math.sin(pull * Math.PI);
            turn = -own * .3 * Math.sin(pull * Math.PI);
            return;
        }
        double part = Math.min(1, (time - WEB - PULL) / (double) SWING), soft = part * part * (3 - 2 * part);
        // from where it stood, up behind him, over his head and forward
        double from = Math.atan2(py - 34 - lies, close - px), start = side > 0 ? from : Math.PI - from;
        while (start > Math.PI) start -= 2 * Math.PI;
        while (start < -Math.PI / 2 - .2) start += 2 * Math.PI;
        double angle = start < Math.PI / 2 ? start + (Math.PI * 2 - start + .15) * soft : start - (start - .15) * soft;
        double reach = Math.hypot(close - px, py - 34 - lies), far = reach + (62 - reach) * Math.min(1, part * 2);
        if (low > 0) {                                                                         // he stands close: over his head and down on him, like a hammer
            double end = start < Math.PI / 2 ? Math.PI * 2 - .12 : -.12;
            angle = start < Math.PI / 2 ? start + (end - start) * soft : start + (end - start) * soft;
            far = reach + (Math.max(52, low) - reach) * Math.min(1, part * 2);
        }
        double nx = px + side * Math.cos(angle) * far, ny = py - 34 - Math.sin(angle) * far;
        x = nx;
        x = Body.inside(px, py - 40, nx, kind == LID ? 14 : 18);                               // not through a wall, and not through the ceiling
        y = Body.below(x, py - 34, Math.min(ny, py - HALF[kind] + 2), HALF[kind]);                                                 // not through the floor
        turn = side * soft * 2.4;
        if (part < 1) return;
        if (low > 0) {
            Game.run("g", 9);
            Body.follow(side);
            flies = true;
            strike();
            return;
        }
        flies = true;
        time = 0;
        for (int i = 0; i < Moves.people(); i++) {                                             // someone between him and the thing: it hits him first
            int dx = side * (Moves.placeX(i) - px);
            if (Moves.alive(i) && Moves.standing(i) && dx > 8 && dx < side * (x - px) && Math.abs(Moves.placeY(i) - py) < 30) { x = Moves.placeX(i); y = py - 34; break; }
        }
        up = kind == LID ? 0 : -40;
        if (kind == LID) y = py - 30;
        Game.run("g", 7);
        Body.follow(side);
    }

    private static void fly(int ms) throws ReflectiveOperationException {
        time += ms;
        if (kind == LID) { spin(ms); return; }
        up += .36 * ms;
        turn += side * ms * (drops ? .004 : .009);
        for (int left = drops ? 0 : Math.max(1, FAST * ms / 1000); left > 0; left -= 8) {
            x += side * Math.min(8, left);
            for (int i = 0; i < Moves.people(); i++) {
                boolean boss = i == 0 && Moves.boss();
                if (!Moves.alive(i) || !boss && !Moves.standing(i) || Math.abs(Moves.placeX(i) - x) > 24 || Math.abs(Moves.placeY(i) - 28 - y) > 46) continue;
                strike();
                return;
            }
            if (Moves.solid((int) x + side * 14, (int) y) || Moves.outside(x + side * 14)) { breaks(); return; }   // a wall, or the edge of the level
        }
        y += up * ms / 1000;
        int ground = Bodies.floor((int) x, (int) y - 10);
        if (ground > 0 && y > ground - HALF[kind] / 2.0 || !drops && (Math.abs(x - startX) > FAR || time > 1700) || time > 4000) breaks();
    }

    /** Everyone within reach of it goes down; the first gets the most. */
    private static void strike() throws ReflectiveOperationException {
        int first = HARD[kind];
        Game.run("x", 200);
        for (int i = 0; i < Moves.people(); i++) {
            boolean boss = i == 0 && Moves.boss();
            if (!Moves.alive(i) || !boss && !Moves.standing(i) || Math.abs(Moves.placeX(i) - x) > 40 || Math.abs(Moves.placeY(i) - 28 - y) > 50) continue;
            if (boss) Game.run("p", 30);
            else {
                Moves.look(i, -side);
                Game.run("e", i, 38);
                Game.run("g", i, first);
                Blood.splash(Moves.placeX(i), Moves.placeY(i) - 34, side, 6, Moves.placeY(i));
            }
            first = first * 2 / 3;
        }
        breaks();
    }

    /** It goes to pieces on the floor below, the way the game breaks it. */
    private static void breaks() throws ReflectiveOperationException {
        if (kind == LID) { falls(); return; }
        x = inLevel(x);
        int i = thing, ground = Bodies.floor((int) x, (int) y - 10);
        boolean held = !flies && Game.num("aX", 0) == Venom.HELD;
        if (!drops && ground > 0 && ground - HALF[kind] - y > 26) {                             // nothing stays in the air: it comes down first
            drops = flies = true;
            slung = false;
            time = 0;
            up = 0;
            if (held) Game.run("l", 0);
            return;
        }
        drops = false;
        thing = -1;
        flies = false;
        picture = null;
        shorts("M")[i] = (short) Math.round(x);
        shorts("N")[i] = (short) (ground > 0 ? ground : floor);
        Game.run("n", i, 4);
        Moves.dust((int) x, shorts("N")[i]);
        if (held) Game.run("l", 0);
        if (kind != CRATE) Bosses.ring((int) x);                                               // metal on the street rings: Venom hates it
    }

    /** Well inside the level: what lies at its very edge cannot be reached or seen. */
    private static double inLevel(double at) throws ReflectiveOperationException { return Math.max(24, Math.min(Moves.right() - 24, at)); }

    static void draw(Graphics g, int left, int top) {
        if (thing < 0) return;
        if (slung) {
            int sx = (int) x - left, sy = (int) y - top;
            int[] hands = Body.slings(g, meX - left, meY - top, side, sx, sy);
            Webs.shot(g, hands[0], hands[1], sx, sy, time / (double) WEB);
        }
        if (kind == LID) { throwsLid(g, left, top); return; }
        if (picture == null) {
            try { picture = g.render(SIZE, SIZE, on -> Game.drawThing(on, SETS.substring(kind, kind + 1), look, SIZE / 2, SIZE / 2 + HALF[kind])); }
            catch (RuntimeException e) { return; }
        }
        double sx = x - left, sy = y - top;
        if (!flies && !slung) {
            int mx = Game.num("bb", 0) - left, feet = Game.num("bc", 0) - top;
            holds(g, mx, feet, sx, sy);
        }
        g.hang(picture, sx + Math.sin(turn) * SIZE / 2, sy - Math.cos(turn) * SIZE / 2, SIZE, SIZE, turn);
    }

    /** He shoots the web at it, leans back and hauls it in, and swings it: the web goes from his hand to the thing all the time. */
    private static void holds(Graphics g, int mx, int feet, double sx, double sy) {
        double part = Math.max(0, (time - WEB) / (double) (PULL + SWING)), off = sx - mx;
        if (time < WEB + PULL * .6 && Math.abs(off) < 26) off = (off < 0 || off == 0 && side > 0 ? -1 : 1) * 26;       // it stands right behind him: he turns to it
        int[] hand = Body.swings(g, mx, feet, off, sy - feet, part > 0 ? Math.min(1, .6 + part) : Math.min(.4, time / 200.0), false);
        Webs.shot(g, hand[0], hand[1], (int) sx, (int) (sy + (part <= 0 ? 4 : 0)), time / (double) WEB);
    }

    // ---- manhole covers -----------------------------------------------------------------------------------

    /** Covers in the street: on the lowest floor of the level, well apart, with nothing standing on them. */
    private static void cover() throws ReflectiveOperationException {
        lids.clear();
        holes.clear();
        if (Game.num("ak", 0) < 2 || Moves.boss() && Game.num("aA", 0) != 2) return;                 // the roofs have none
        List<int[]> floors = Troopers.floors(44, 88);
        int low = 0;
        for (int[] f : floors) low = Math.max(low, f[1]);
        if (low < (Moves.rows() - 5) * 22) return;                                                   // that is no street
        short[] tx = shorts("M"), ty = shorts("N");
        int last = -APART, n = tx == null ? 0 : Math.min(Game.num("bW", 0), tx.length);
        for (int[] f : floors) {
            if (f[1] != low || f[0] - last < APART) continue;
            boolean taken = false;
            for (int i = 0; i < n; i++) taken |= Math.abs(tx[i] - f[0]) < 70 && Math.abs(ty[i] - low) < 60;
            if (taken) continue;
            lids.add(new int[] {f[0], low, 0});
            last = f[0];
        }
    }

    private static boolean drawn;                                                              // once in every picture, under all people

    static void fresh() { drawn = false; }

    static void under(Graphics g) {
        if (drawn) return;
        drawn = true;
        int left = Game.num("ac", 0), top = Game.num("ad", 0);
        if (street()) drawStreet(g, left, top);
        Moves.drawFloor(g, left, top);
        Bosses.under(g, left, top);
        Foes.under(g, left, top);
    }

    static boolean street() { return !lids.isEmpty() || !holes.isEmpty(); }

    /** A bench, a crate ... in the way of someone who flies: it goes to pieces. */
    static boolean smash(int x, int y, int way) throws ReflectiveOperationException {
        short[] tx = shorts("M"), ty = shorts("N");
        byte[] kinds = bytes("q"), state = bytes("r");
        if (tx == null || kinds == null || state == null) return false;
        for (int i = 0, n = Math.min(Game.num("bW", 0), tx.length); i < n; i++) {
            if (state[i] != 0 || kinds[i] < 0 || kinds[i] > 8 || Math.abs(tx[i] - x) > 22 || Math.abs(ty[i] - y) > 42) continue;
            Game.run("n", i, 4);
            Game.run("g", 9);
            Moves.dust(tx[i], ty[i]);
            return true;
        }
        return false;
    }

    /** Through the air, flat and spinning, from one man to the next. */
    private static void spin(int ms) throws ReflectiveOperationException {
        turn += ms * .02;
        for (int left = Math.max(1, LID_FAST * ms / 1000); left > 0; left -= 8) {
            x += side * Math.min(8, left);
            if (Moves.outside(x + side * 10)) { falls(); return; }                                    // the edge of the level stops it
            smash((int) x, floor, side);
            for (int i = 0; i < Moves.people(); i++) {
                boolean boss = i == 0 && Moves.boss();
                int who = boss ? -1 : Moves.clockOf(i);
                if (hits.contains(who) || !Moves.alive(i) || !boss && !Moves.standing(i) || Math.abs(Moves.placeX(i) - x) > 20 || Math.abs(Moves.placeY(i) - 28 - y) > 40) continue;
                hits.add(who);
                Game.run("g", 9);
                if (boss) Game.run("p", 30);
                else {
                    Moves.look(i, -side);
                    Game.run("e", i, 38);
                    Game.run("g", i, HARD[LID]);
                    Blood.splash(Moves.placeX(i), Moves.placeY(i) - 34, side, 7, Moves.placeY(i));
                }
                int next = onward();
                if (++bounces >= BOUNCES || next == 0) { breaks(); return; }
                side = next;
                startX = (int) x;
                break;
            }
            if (Moves.solid((int) x + side * 14, (int) y) || Moves.outside(x + side * 14)) { breaks(); return; }   // a wall, or the edge of the level
        }
        if (Math.abs(x - startX) > FAR || time > 2500) breaks();
    }

    /** The side of the next one it can reach from here, or 0. */
    private static int onward() throws ReflectiveOperationException {
        int way = 0, least = 260;
        for (int i = 0; i < Moves.people(); i++) {
            boolean boss = i == 0 && Moves.boss();
            int dx = (int) (Moves.placeX(i) - x);
            if (hits.contains(boss ? -1 : Moves.clockOf(i)) || !Moves.alive(i) || !boss && !Moves.standing(i) || Math.abs(dx) >= least || Math.abs(Moves.placeY(i) - floor) > 30 || !Moves.open((int) x, Moves.placeX(i), floor)) continue;
            least = Math.abs(dx);
            way = dx >= 0 ? 1 : -1;
        }
        return way;
    }

    /** It comes down and bursts in two. */
    private static void falls() throws ReflectiveOperationException {
        boolean held = !flies && Game.num("aX", 0) == Venom.HELD;
        x = inLevel(x);
        int ground = Bodies.floor((int) x, (int) y - 10);
        thing = -1;
        flies = false;
        lids.add(new int[] {(int) x, ground > 0 ? ground : floor, 1});
        Moves.dust((int) x, ground > 0 ? ground : floor);
        Game.run("g", 9);
        Bosses.ring((int) x);
        if (held) Game.run("l", 0);
    }

    private static final int WIDE = 17;

    /** The cover seen from the side and a little from above. high: half its height on the screen. */
    private static void iron(Graphics g, int x, int y, int wide, int high, int thick) {
        int[] colours = {0x15131C, 0x6E6A7C, 0x46434F};
        for (int pass = 0; pass < 3; pass++) {
            int w = wide - pass * 2, h = Math.max(1, high - pass);
            for (int dy = -h; dy <= h + (pass == 0 ? thick : 0); dy++) {
                double part = Math.min(1, Math.abs(Math.min(dy, h)) / (h + .5));
                int half = (int) Math.round(w * Math.sqrt(1 - part * part));
                g.setColor(colours[pass]);
                g.fillRect(x - half, y + dy, half * 2 + 1, 1);
            }
        }
        g.setColor(0x8C889C);
        for (int i = -2; i <= 2; i++) g.fillRect(x + i * wide / 4 - 1, y - (i % 2 == 0 ? high / 3 : 0), Math.max(2, wide / 7), 1);
        g.setColor(0x24222B);
        if (high > 2) for (int i = -1; i <= 1; i++) g.fillRect(x + i * wide / 3 - 1, y + high / 3, Math.max(2, wide / 7), 1);
    }

    static void drawStreet(Graphics g, int left, int top) {
        for (int[] h : holes) {                                                                      // the open hole
            int x = h[0] - left, y = h[1] - top + 9;
            if (x < -40 || x > 1200) continue;
            for (int dy = -5; dy <= 5; dy++) {
                int half = (int) Math.round(WIDE * Math.sqrt(1 - dy * dy / 30.0));
                g.setColor(dy < -2 ? 0x3A3244 : 0x05040A);
                g.fillRect(x - half, y + dy, half * 2 + 1, 1);
            }
        }
        for (int[] l : lids) {
            int x = l[0] - left, y = l[1] - top + 9;
            if (x < -40 || x > 1200) continue;
            if (l[2] == 0) { iron(g, x, y, WIDE, 5, 1); continue; }
            int high = g.getClipHeight(), wide = g.getClipWidth();                                   // two halves, one a little further
            if (x > 0) { g.setClip(0, 0, x, high); iron(g, x - 3, y, WIDE, 5, 1); }
            if (x < wide) { g.setClip(Math.max(0, x), 0, wide - Math.max(0, x), high); iron(g, x + 4, y + 2, WIDE, 4, 1); }
            g.setClip(0, 0, wide, high);
        }
    }

    private static void throwsLid(Graphics g, int left, int top) {
        int sx = (int) x - left, sy = (int) y - top;
        double tilt = flies ? Math.sin(turn * 1.7) * 2 : Math.abs(Math.sin(turn * 2)) * 6;
        if (!flies) {
            if (slung) {                                                                             // it hangs across the web: flat below him, on its edge beside him
                if (picture == null) picture = g.render(SIZE, SIZE, on -> iron(on, SIZE / 2, SIZE / 2, WIDE, 6, 1));
                double lean = time < WEB ? 0 : -side * angle;
                g.hang(picture, sx + Math.sin(lean) * SIZE / 2, sy - Math.cos(lean) * SIZE / 2, SIZE, SIZE, lean);
                return;
            }
            int mx = Game.num("bb", 0) - left, feet = Game.num("bc", 0) - top;
            holds(g, mx, feet, sx, sy);
        } else {
            for (int i = 3; i > 0; i--) { g.setColor(i == 1 ? 0xC8C4D8 : 0x8A869A); g.fillRect(sx - side * (WIDE + i * 7) - 3, sy - 1 + i % 2 * 2, 8, 1); }
        }
        iron(g, sx, sy, WIDE, 3 + (int) Math.abs(tilt), 1);
    }

    // ---- the sling: in the leap (a direction twice) ----------------------------------------------------------

    private static final int LEAPS = 13, FROM = 40, UNTIL = 760, SLINGS = 200, ROPE = 60;
    private static int leapt = 9999, lastState, meY0;
    private static boolean slung;
    private static double meX, meY, meUp, angle, spin, rope, slack;

    /** The nearest bench, crate or cover he could take along from there, with someone on that side to sling it at; -1 = none (lid is set too). deep: how far below him it may stand. */
    private static int pick(int px, int py, int way, int deep) throws ReflectiveOperationException {
        short[] tx = shorts("M"), ty = shorts("N");
        byte[] kinds = bytes("q"), state = bytes("r");
        int best = -1, least = SLINGS;
        lid = null;
        for (int i = 0, n = tx == null ? 0 : Math.min(Game.num("bW", 0), tx.length); i < n; i++) {
            int far = (int) Math.hypot(tx[i] - px, (ty[i] - py) / 2.0);
            if (state[i] != 0 || kinds[i] < 0 || kinds[i] > 8 || far >= least || ty[i] < py - 50 || ty[i] > py + deep || !Moves.open(px, tx[i], Math.min(py, ty[i]))) continue;
            least = far;
            best = i;
        }
        for (int[] l : lids) {
            int far = (int) Math.hypot(l[0] - px, (l[1] - py) / 2.0);
            if (l[2] == 0 && far < least && l[1] >= py - 50 && l[1] <= py + deep) { least = far; lid = l; best = 0; }
        }
        if (best < 0) return -1;
        for (int i = 0; i < Moves.people(); i++) {
            int dx = way * (Moves.placeX(i) - px);
            if (Moves.alive(i) && (Moves.standing(i) || i == 0 && Moves.boss()) && dx > 30 && dx < AIMS + 80 && Math.abs(Moves.placeY(i) - (lid != null ? lid[1] : ty[best])) < 60) return best;
        }
        lid = null;
        return -1;
    }

    /** For the lesson: is there something near him now that he could sling at someone? */
    static boolean slings() throws ReflectiveOperationException {
        if (Game.num("ak", 0) < 2 || !Venom.stands()) return false;
        boolean yes = pick(Game.num("bb", 0), Game.num("bc", 0), Game.flag("U", false) ? 1 : -1, 60) >= 0;
        lid = null;
        return yes;
    }

    /** Does he leap now, or hang on a wall, with something near to take along and someone ahead? */
    private static void leap(int ms) throws ReflectiveOperationException {
        int now = Game.num("aX", 0);
        if (now == LEAPS && lastState != LEAPS) leapt = 0; else if (leapt < 9999) leapt += ms;
        lastState = now;
        boolean wall = Body.hangs() && !Game.flag("S", false) && !Moves.busy();                     // from a wall he flips off it, and takes the thing along
        if (slung || thing >= 0 || !wall && (leapt < FROM || leapt > UNTIL || now != LEAPS && now != 19 && now != 71 && now != 8 && now != 10) || !Input.ownWeb() || Game.num("ak", 0) < 2 || Sense.danger()) return;
        int px = Game.num("bb", 0), py = Game.num("bc", 0), way = wall ? (Game.flag("T", false) ? 1 : -1) : Game.flag("U", false) ? 1 : -1, best = pick(px, py, way, wall ? 190 : 60);
        if (best < 0) return;
        short[] tx = shorts("M"), ty = shorts("N");
        byte[] kinds = bytes("q");
        Prompts.offer((wall ? "Flip and sling the " : "Sling the ") + (lid != null ? "manhole cover" : name(kinds[best])), Moves.webButton());
        if (!Buttons.web) { lid = null; return; }
        Buttons.used();
        if (wall) { Game.setFlag("R", false); px += way * 6; }
        drops = false;
        thing = best;
        kind = lid != null ? LID : kinds[best];
        look = lid != null ? 0 : shorts("L")[best];
        hits.clear();
        bounces = low = 0;
        side = way;
        picture = null;
        flies = false;
        floor = lid != null ? lid[1] : ty[best];
        x = startX = lid != null ? lid[0] : tx[best];
        startY = lid != null ? lid[1] + 8 : ty[best];
        y = startY - HALF[kind];
        turn = 0;
        if (lid != null) { lids.remove(lid); holes.add(lid); Moves.dust(lid[0], lid[1] + 6); } else ty[best] = -400;
        slung = true;
        time = 0;
        meX = px;
        meY = py;
        meUp = wall ? -250 : -235;
        angle = Math.atan2(side * (x - px), y - (py - 34));                                        // 0 = straight below his hands, forwards is more
        rope = slack = Math.hypot(x - px, y - (py - 34));
        spin = 2.5;
        Fury.face(side);
        Body.hold();
        Game.run("g", 7);
    }

    /** He flies on; the thing hangs on his web, falls, is torn along and comes up before him: there he lets go. */
    private static void sling(int ms) throws ReflectiveOperationException {
        time += ms;
        int now = Game.num("aX", 0);
        if (now != Venom.HELD && now != 19 && now != 6) { slung = false; breaks(); return; }                // 19 = falls: the game says so because nothing is under him
        Body.hold();
        double s = ms / 1000.0, nx = Body.inside(meX, meY - 30, meX + side * 250 * s, 16);
        meUp += 560 * s;
        double ny = meY + meUp * s;
        if (meUp < 0 && Moves.solid((int) nx, (int) (ny - 54))) { meUp = 0; ny = meY; }
        int ground = Moves.floorBelow((int) nx, (int) meY - 12);
        boolean lands = meUp > 0 && ground > 0 && ny >= ground;
        if (lands) ny = ground;
        meX = nx;
        meY = ny;
        Moves.place((int) Math.round(meX), (int) Math.round(meY));
        if (time < WEB) return;
        rope += (ROPE - rope) * Math.min(1, s * 7);
        spin += (-Math.sin(angle) * 900 / rope + 34) * s;                                          // its weight, and his speed
        spin = Math.max(-4, Math.min(10, spin));
        angle += spin * s;
        x = Body.inside(meX, meY - 34, meX + side * Math.sin(angle) * rope, kind == LID ? 12 : 16);
        y = Math.min(meY - 34 + Math.cos(angle) * rope, (ground > 0 ? ground : floor) - HALF[kind]);
        turn = -side * angle * .8;
        for (int i = 0; i < Moves.people(); i++) {                                                  // already on the way round it hits whoever it meets
            boolean boss = i == 0 && Moves.boss();
            if (Moves.alive(i) && (boss || Moves.standing(i)) && spin > 3 && angle > .5 && side * (Moves.placeX(i) - meX) > 14 && Math.abs(Moves.placeX(i) - x) < 26 && Math.abs(Moves.placeY(i) - 28 - y) < 44) { go(); return; }
        }
        double loop = angle % (Math.PI * 2);
        if (spin > 2 && loop > 1.15 && loop < 2 || time > 1700 || lands && time > 1100) go();
    }

    private static void go() throws ReflectiveOperationException {
        slung = false;
        flies = true;
        time = 0;
        startX = (int) x;
        up = -150;
        if (kind == LID) y = Math.min(y, floor - 30);
        Game.run("g", 7);
        boolean air = Moves.floorBelow((int) meX, (int) meY - 12) - meY > 6;
        if (air) { Game.run("l", 19); Game.setNum("bk", 19); } else Body.follow(side);
    }
}
