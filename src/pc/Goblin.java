package pc;

import java.util.ArrayList;
import java.util.List;
import javax.microedition.lcdui.Graphics;

/**
 * The goblins. The glider is always under his feet: it is never taken from him and he never leaves it. He throws razor
 * bats, two of them when he is hurt: they turn, follow Spider-Man and cut the web he hangs on, and can be thrown back.
 * Whoever stays too close and only hits is grabbed. He slips away from a blow now and then and rams with the glider, he cuts
 * a web or pulls Spider-Man in by it, and while he flies from one place to the other fire comes out of the glider when one
 * does not expect it. When he is losing he
 * sets a bomb somewhere in the city: a minute from then on.
 */
final class Goblin implements Bosses.Boss {
    private static final int CLOCK = 908, OPEN = 2200;
    private static int time() { return (int) Difficulty.by(120000, 80000, 50000); }                 // so long the bomb in the city ticks

    /** A razor bat in the air. */
    private static final class Bat { double x, y, vx, vy, turn; int age; boolean mine, gone, around; }                                                     // around: it flies past him first and comes from behind
    private Bat lasso;                                                                     // on his web, round over his head and back
    private int lassoTime, early;
    private double lassoFrom, lassoTurns, lassoFar, lassoHigh;
    private static final int SHOOTS = 120, ROUNDS = 470;
    private int strikes;                                                                   // so long until he can strike a bat away again
    private boolean pincer;

    private final List<Bat> bats = new ArrayList<>();
    private final Flame flame = new Flame();
    private int level, fireIn, open, batIn, more, aims, close, calm, grabs, bomb, blasts;
    private boolean begun;
    private int slips = -1, slipSide, slipIn, rams = -1, ramWay, ramX, pulls = -1, pullX, lastDoing, strafeIn, row;         // out of the way; the glider as a ram; Spider-Man on his own web
    private boolean ramHit, webSeen;
    private int dive = -1, throwsLeft, throwIn, lastAttack = -1, chargeIn = 5000;           // the glider as a ram through the air; his own bombs on the way
    private double diveX, diveY, diveGoX, diveGoY;
    private static final int HOWLS = 520, AIMS = 400, SWOOPS = 820, READY = 460, WEBBED = 1500;
    private double toDiveX, toDiveY, endDiveX, lean;                                       // where his swoop goes through, and where it ends; how he lies in the air
    private boolean turned;                                                                // he has come back once with the glider
    private int stops = -1;                                                                // he brakes after it
    private int rear = -1, settles, rearSide = 1, rearFrom;                                // for the fire the glider's nose comes up and he crouches over it: so long already; so long until he stands again; which way; his picture before
    private double rearDown;                                                               // how far down the fire goes, seen from where he looks
    private static final int REARS = 220, SETTLES = 180;

    // ---- his hands: blows one after the other, out of the game's own pictures of him: picture, how long, 1 = it hits, 2 = and knocks him down
    private static final int[][] ROWS = {
            {8, 400, 0, 9, 60, 1, 10, 110, 0, 19, 70, 0, 54, 110, 0, 57, 50, 1, 58, 120, 0, 61, 60, 0, 62, 230, 0, 64, 60, 2, 65, 260, 0},                 // claws, a kick, and low around into a kick
            {53, 380, 0, 56, 50, 0, 57, 50, 1, 58, 110, 0, 8, 150, 0, 9, 60, 1, 10, 110, 0, 55, 150, 0, 59, 50, 2, 60, 240, 0},                            // a kick, claws, a kick to the head
            {61, 390, 0, 9, 60, 1, 10, 80, 0, 8, 130, 0, 9, 50, 1, 10, 80, 0, 54, 110, 0, 57, 50, 1, 58, 90, 0, 62, 210, 0, 59, 60, 2, 60, 260, 0}};      // only when he is losing
    private int fights = -1, fightRow, fightAt, fightStep, fightIn = 3000, slash, slashUp;
    private boolean landed, posed, flown;
    private boolean leads;
    private int fightX, fightY;
    private int comes;                                                                     // so long he tries to get beside him on the glider, to use his hands

    /** The game shows him again as he is. */
    private void shows() throws ReflectiveOperationException { if (posed) { posed = false; int mood = Bosses.moods()[0]; if (mood != 5 && mood != 4) Game.run("m", Moves.doing(0)); } }
    private boolean swooping() throws ReflectiveOperationException { return dive >= HOWLS && Bosses.moods()[0] == 2; }

    /** Close to him and on the same roof: not only fire and bombs. The first one is slow enough to get away from, or to hit him first. */
    private boolean fights(int ms, int mood, int px, int py, int x, int y, boolean free) throws ReflectiveOperationException {
        slash = Math.max(0, slash - ms);
        boolean there = comes > 0 && mood == 2 && Math.abs(px - x) < 46 && Math.abs(py - y) < 12, stands = mood == 1 || mood == 3 || there || flown && mood == 2 && tangled <= 0;
        if (fights < 0) {
            fightIn -= ms;
            if (comes > 0 && ((comes -= ms) <= 0 || mood != 2)) comes = 0;
            if (there) fightIn = 0;
            if (!stands || !free || fightIn > 0 || grace > 0 || open > 0 || grabs >= 0 || slips >= 0 || rams >= 0 || stops >= 0 || flame.on() || Math.abs(px - x) > 70 || Math.abs(py - y) > 16 || Symbiote.lies()) return false;
            boolean hurt = Bosses.part(100) < 50;
            int was = fightRow;
            do fightRow = Bosses.random.nextInt(hurt ? 3 : 2); while (hurt && fightRow == was);
            fightIn = Difficulty.pause((hurt ? 3400 : 4600) + Bosses.random.nextInt(2600));
            fights = fightStep = fightAt = 0;
            landed = false;
            flown = mood == 2;
            fightX = x;
            fightY = py;
            comes = 0;
            aims = -1; more = 0; throwsLeft = 0;
            posed = true;
            Game.run("g", 8);
        }
        if (!stands) { fights = -1; posed = false; if (mood == 2) Game.run("m", Moves.doing(0)); return false; }      // hit first, or webbed
        int[] row = ROWS[fightRow];
        if (flown) { y = fightY; if (Math.abs(x - fightX) < 30) x = fightX; put(x, y); }      // the glider stays where it is, whatever the game does with it
        int way = px >= x ? 1 : -1;
        Moves.waits(0, 500);
        fights += ms;
        fightAt += ms;
        boolean winds = row[fightStep + 2] == 0 && fightStep + 5 < row.length && row[fightStep + 5] > 0;
        if (winds) {                                                                       // he steps after him while he draws back
            facing(way);
            int to = x + (Math.abs(px - x) > 36 ? way : 0) * Math.max(1, ms * 13 / 100);
            if (fightStep > 0 && room(to, y) && (flown || Moves.ground(to, y))) put(to);
        }
        fightX = Bosses.x();
        if (flown) { Game.setNum("aC", fightX); Game.setNum("aD", y + 60); }
        while (fightStep >= 0 && fightAt >= row[fightStep + 1]) {
            fightAt -= row[fightStep + 1];
            fightStep += 3;
            if (fightStep >= row.length) { ends(); return true; }
            if (row[fightStep + 2] > 0 && blow(row[fightStep + 2] == 2, px, py, Bosses.x(), y)) return true;
        }
        return true;
    }

    private void ends() throws ReflectiveOperationException {
        fights = -1;
        shows();
        if (!landed) {                                                                     // all of it into the air: now it is Spider-Man's turn
            open = 1000;
            if (flown) { stuck = 900; diveX = Bosses.x(); diveY = Bosses.y(); }
        }
        grace = Math.max(grace, 1300);
    }

    private boolean blow(boolean last, int px, int py, int x, int y) throws ReflectiveOperationException {
        int side = Moves.looksRight(0) ? 1 : -1, far = (px - x) * side, doing = Game.num("aX", 0);
        Game.run("g", 7);
        if (picture() == 9) slash = 130;
        slashUp = last ? 1 : 0;
        if (far < -14 || far > 60 || Math.abs(py - y) > 30 || Flips.dodges() || doing >= 45 && doing <= 49 || doing == 40 && last && fightRow > 0) return false;       // (who crouches: the kick goes over him)
        landed = true;
        Game.run("g", 9);
        Game.run("x", last ? 260 : 110);
        Air.mark(px - side * 6, py - 34);
        if (last) { grace = 2200; Moves.knock(58, x); return false; }
        Moves.reel(27);
        return false;
    }

    /** The picture of him now, when it is not the game's own (-1 = the game's). */
    private int picture() throws ReflectiveOperationException {
        if (fights >= 0) return ROWS[fightRow][Math.min(fightStep, ROWS[fightRow].length - 3)];
        if (stops >= 0) return stops < 90 ? 28 : 29;
        if (rams >= 0) return rams < READY ? rams < 160 ? 28 : 29 : 38 + rams / 70 % 4;
        if (swooping()) return 38 + dive / 70 % 4;
        if (rear >= 0 && dive < 0) { int mood = Bosses.moods()[0]; if (mood != 4 && mood != 5) return 26; }
        return -1;
    }
    private int hover, seen, homeX, homeY, sideUp = 1, turnsIn, tangled, tiedX, tiedY, grace, waits = 6000;                            // in the air near him; in Spider-Man's web; a while without tricks
    private int holds = -1, sort, heldX, heldY, height, breaks;                             // he has him: 1 = blows on the glider, 2 = his suplex thrown back at him
    private static final int SPARE = 909, LIFT = 450, OVER = 420, DIVE = 190;

    @Override public void begin(int level) {
        lasso = null;
        early = 0;
        hover = seen = tangled = 0; holds = -1; grace = 2000;
        dive = -1; throwsLeft = 0; lastAttack = -1; chargeIn = 5000;
        fights = stops = rear = -1; fightIn = 2500; comes = 0; flown = leads = false; slash = 0; posed = turned = false;
        slips = rams = pulls = -1; slipIn = 2500; strafeIn = 900; row = 0; lastDoing = 0; webSeen = false;
        this.level = level;
        bats.clear();
        flame.stop();
        fireIn = 4500; open = 0; batIn = 7000; more = 0; aims = -1; close = 0; calm = 0; grabs = -1; bomb = -1; blasts = 0;
        begun = false;
        Screams.ready();
    }

    @Override public boolean busy() { return pulls >= 0 || holds >= 0 || lasso != null; }
    @Override public boolean warns() {
        if (rams >= 0 || dive >= 0 || grabs >= 0 || aims >= 0 || fights >= 0 && fights < 420 || flame.warns()) return true;
        for (Bat b : bats) if (!b.mine && Math.hypot(b.x - Game.num("bb", 0), b.y - Game.num("bc", 0)) < 110) return true;
        return false;
    }
    @Override public int[] slams() { return new int[] {23, 20}; }

    @Override public double hit(int lost, int state) throws ReflectiveOperationException {
        int way = Bosses.moods()[0] == 5 ? 0 : 1;
        if (state == 1 && Math.abs(Game.num("bb", 0) - Bosses.x()) < 70) { close++; calm = 0; }
        if (close >= Difficulty.by(6, 4, 3) && grabs < 0 && way >= 0 && !Bosses.beaten()) {
            close = 0;
            grabs = 0;
            Bosses.say("TOO CLOSE!");
        }
        if (slips >= 0 && state == 1) return 0;                                            // he was not there any more
        return (level == 10 ? .75 : .6) * Difficulty.by(1.4, 1.15, 1) * (open > 0 ? 1.6 : 1);                             // he takes more than his men do; after his own bat has hit him he is open
    }

    /** Can he be there? Nothing solid, and inside the level. */
    private static boolean room(int x, int y) throws ReflectiveOperationException {
        return x > Game.num("au", 0) + 20 && x < Game.num("av", 1 << 20) - 20 && !Moves.solid(x, y - 10) && !Moves.solid(x, y - 40) && !Moves.solid(x - 20, y - 26) && !Moves.solid(x + 20, y - 26);
    }

    private static void put(int x) throws ReflectiveOperationException { ((short[]) Moves.in("k", short[].class).get(null))[0] = (short) x; }
    private static void put(int x, int y) throws ReflectiveOperationException { put(x); ((short[]) Moves.in("l", short[].class).get(null))[0] = (short) y; }

    /**
     * The fire comes out of the thrusters under the glider. So he leans back first and its nose comes up, until the underside
     * points at Spider-Man: that is the warning. While it burns he holds on behind it, and it follows the fire.
     */
    private void rears(int ms, int mood) throws ReflectiveOperationException {
        if (rear >= 0 && (mood == 4 || mood == 5 || holds >= 0 || fights >= 0 || rams >= 0 || stops >= 0 || dive >= 0)) { rear = -1; return; }      // hit, or another move of his: its own pictures
        if (flame.on()) {
            if (rear < 0) {
                rear = 0;
                rearDown = 0;
                rearFrom = posed ? -1 : Art.frame(Moves.bossClock());
                if (rearFrom < 0 || rearFrom > 79) rearFrom = mood == 2 ? 74 : 0;
            }
            rear += ms;
            settles = SETTLES;
            double c = Math.cos(flame.angle());
            if (Math.abs(c) > .25) rearSide = c > 0 ? 1 : -1;
            double down = Math.atan2(Math.sin(flame.angle()), rearSide * c);
            rearDown += (Math.max(-.35, Math.min(.95, down)) - rearDown) * Math.min(1, ms / 90.0);
            facing(rearSide);
        } else if (rear >= 0 && (settles -= ms) <= 0) rear = -1;
    }

    /** How far the glider's nose dips for the fire (it stands a little raised by itself): its front and its top turn towards Spider-Man below. */
    private double dips() { return Math.max(-.15, Math.min(.45, rearDown * .5)); }

    /** Where the fire leaves the glider: its front tip, never its underside. */
    private double[] nozzle(int x, int y) {
        double up = Math.min(1, Math.max(0, rear) / (double) REARS), turn = rearSide * dips(), c = Math.cos(turn), s = Math.sin(turn), tx = rearSide * 14, ty = -9;      // the tip, from where it turns
        double fx = x + tx * c - ty * s, fy = y + 8 + tx * s + ty * c, sx = x + rearSide * 16, sy = y + 2;
        return new double[] {sx + (fx - sx) * up, sy + (fy - sy) * up};
    }

    /** Crouched forward over its raised nose, aiming along it. */
    private void reared(Graphics g, int x, int y) {
        int side = rearSide;
        double q = flame.on() ? Math.min(1, rear / (double) REARS) : Math.max(0, settles / (double) SETTLES);
        if (q < 1) {                                                                       // on the way there, and back: as he stood, the nose rising under him while he bends over it
            double up = q * q * (3 - 2 * q);
            boolean apart = rearFrom < 26 || rearFrom > 49;                                // the glider is not in his picture
            if (apart) Sprite.about(g, Sprite.GOBLIN, 45, x, y, side, -side * .4 * up, 0, 3);
            Sprite.about(g, Sprite.GOBLIN, rearFrom, x + side * 2 * up, y + 2 * up, side, side * (apart ? .2 : -.15) * up, 0, 3);
            return;
        }
        boolean burns = flame.burns();
        int own = burns ? 39 + rear / 80 % 3 : 26 + rear / 120 % 2;                          // in the fire the thruster behind him holds against it
        int kick = burns ? rear / 60 % 2 : 0;
        Sprite.about(g, Sprite.GOBLIN, own, x - side * kick, y, side, side * dips(), 0, 8);
    }

    /** Between two of his places he stays in the air for a while, near Spider-Man: he has to be reached there, or webbed. */
    private void hovers(int ms, int mood, int px, int py, int x, int y) throws ReflectiveOperationException {
        boolean flies = mood == 2 && Moves.doing(0) == 10;
        if (tangled > 0) {
            tangled -= ms;
            if (mood != 2 || tangled <= 0) {                                                // cut to pieces with the blades of his arms
                tangled = 0;
                if (mood == 2) { torn = 320; Game.run("g", 9); Game.run("x", 120); Bosses.say("ENOUGH!"); grace = 900; }
            }
            else {
                int shake = tangled < 700 ? tangled / 45 % 2 * 3 : tangled / 220 % 2;
                put(tiedX + shake, tiedY + (int) (3 * Math.sin(tangled / 160.0)));
                Game.setNum("aC", tiedX);
                Game.setNum("aD", tiedY + 60);                                             // (there would be the end of his flight)
                return;
            }
        }
        if (mood == 2 && Moves.doing(0) == 17) {                                           // a web ball has hit him on the way
            Game.run("m", 10);
            tangled = WEBBED;
            open = WEBBED + 300;
            tiedX = x;
            tiedY = y;
            if (hover <= 0 && level == 3) { homeX = Game.num("aC", x); homeY = Game.num("aD", y); hover = 1; }
            seen = 2;
            flame.stop();
            aims = dive = -1;
            throwsLeft = 0;
            Bosses.say("A LITTLE WEB?");
            return;
        }
        if (level != 3) {                                                                  // on his way he comes down to him, and flies on when it is over
            if (mood != 2) { if (comes > 0) comes = 0; leads = false; return; }
            if (fights >= 0) return;
            if (comes > 0) {
                if (!leads) { leads = true; homeX = Game.num("aC", x); homeY = Game.num("aD", y); }
                Game.setNum("aC", px + (x >= px ? 1 : -1) * 38);
                Game.setNum("aD", py - 1);
            } else if (leads) { leads = false; Game.setNum("aC", homeX); Game.setNum("aD", homeY); }
            return;
        }
        if (mood != 3) waits = 4500 + Bosses.random.nextInt(4000);
        else if ((waits -= ms) < 0 && open <= 0 && slips < 0 && rams < 0 && aims < 0 && !flame.on() && grabs < 0) {      // long enough up on his roof: he comes
            waits = 6000;
            Bosses.moods()[0] = 2;
            Game.setNum("aM", 0);
            Game.setNum("aN", 0);
            int next = 1 - Game.num("aB", 0);
            Game.setNum("aB", next);
            Game.setNum("aC", ((short[]) Moves.in("b", short[].class).get(null))[next]);
            Game.setNum("aD", ((short[]) Moves.in("c", short[].class).get(null))[next]);
            Game.run("m", 18);
            return;
        }
        if (mood != 2) { seen = 0; hover = 0; return; }
        if (!flies) return;
        if (seen == 0) {                                                                   // he has just started
            seen = 1;
            homeX = Game.num("aC", x);
            homeY = Game.num("aD", y);
            hover = Bosses.random.nextInt(100) < Difficulty.by(40, 60, 70) ? 4200 + Bosses.random.nextInt(3600) : 0;
            sideUp = x >= px ? 1 : -1;
            turnsIn = 2200;
            strafeIn = Difficulty.pause(1300 + Bosses.random.nextInt(900));
        }
        if (hover <= 0) { if (seen == 2) { seen = 1; Game.setNum("aC", homeX); Game.setNum("aD", homeY); } return; }
        if (fights >= 0) return;
        boolean strikes = dive >= 0 || aims >= 0 || flame.on() || throwsLeft > 0 || comes > 0;
        if (hover > ms || !strikes) hover -= ms;                                           // he finishes what he has begun
        if (!strikes && (turnsIn -= ms) < 0) { turnsIn = 1700 + Bosses.random.nextInt(1800); sideUp = -sideUp; }
        int tx = Math.max(Game.num("au", 0) + 30, Math.min(Game.num("av", 1 << 20) - 30, px + sideUp * 112)), ty = py - 78 + (int) (10 * Math.sin(hover / 300.0));
        for (int n = 0; n < 5 && !room(tx, ty); n++) ty -= 22;
        ty = Math.max(70, ty);
        if (comes > 0) { tx = px + (x >= px ? 1 : -1) * 38; ty = py - 1; }
        if (hover <= 0) { tx = homeX; ty = homeY; seen = 2; }
        else if (Math.abs(tx - x) + Math.abs(ty - y) < 6) ty = y + 7;                        // never quite there: then he would land
        Game.setNum("aC", tx);
        Game.setNum("aD", ty);
    }

    /** While he flies: the fire, his bombs, the razor bats or the glider itself, as it pleases him, but never twice the same. */
    private void attacks(int px, int py, int x, int y) throws ReflectiveOperationException {
        boolean line = Moves.line(px, py, x, y);
        double far = Math.hypot(px - x, py - 26 - y);
        if (!line || far > 330) { strafeIn = 350; return; }
        int which;
        do {
            int luck = Bosses.random.nextInt(100);
            which = luck < 25 ? 0 : luck < 46 ? 1 : luck < 63 ? 2 : luck < 80 ? 3 : 4;
        } while (which == lastAttack || which == 4 && (level == 3 && hover < 1500 || !Venom.stands() || !room(px + (x >= px ? 38 : -38), py - 1)) || which == 0 && far > Flame.REACH + 20 || which == 3 && (far > 250 || y > py - 30));
        lastAttack = which;
        strafeIn = Difficulty.pause(1500 + Bosses.random.nextInt(1500) - (Bosses.part(100) < 50 ? 300 : 0));
        if (which == 0) {
            flame.sweeps(px, py, x + (px >= x ? 22 : -22), y - 4, Bosses.random);
            if (Bosses.random.nextBoolean()) sideUp = -sideUp;                             // and flies over him with it
        } else if (which == 1) {
            throwsLeft = 1 + Bosses.random.nextInt(Bosses.part(100) < 50 ? 3 : 2);
            throwIn = 260;
        } else if (which == 2) {
            aims = 0;
            more = Bosses.random.nextInt(3) == 0 ? 1 : 0;
            pincer = more > 0;
            batIn = 6000;
        } else if (which == 4) {
            comes = level == 3 ? 2600 : 3600;
            if (Bosses.random.nextBoolean()) Bosses.say("LET'S DANCE!");
        } else {
            dive = 0;
            startX = x;
            startY = y;
            ramHit = false;
            Game.run("g", 8);
            if (Bosses.random.nextBoolean()) Bosses.say("HERE I COME!");
        }
    }

    /** Straight at him with the blades out. Who is not there any more sees him scrape over the roof, and has him open. */
    private void dives(int ms, int px, int py, int x, int y, boolean free) throws ReflectiveOperationException {
        int before = dive;
        dive += ms;
        facing(diveGoX == 0 || dive < HOWLS ? px >= x ? 1 : -1 : diveGoX > 0 ? 1 : -1);
        if (dive < HOWLS) {                                                                // back and up a little, and the engine howls
            if (dive < AIMS || before < AIMS) {
                toDiveX = px;
                toDiveY = py - 6;
                endDiveX = Math.max(Game.num("au", 0) + 34, Math.min(Game.num("av", 1 << 20) - 34, 2 * toDiveX - startX));
                double far = Math.max(1, Math.hypot(toDiveX - startX, toDiveY - startY));
                diveGoX = (toDiveX - startX) / far;
                diveGoY = (toDiveY - startY) / far;
            }
            double back = 18 * Math.sin(Math.PI / 2 * dive / HOWLS);
            put((int) (startX - (diveGoX >= 0 ? 1 : -1) * back), (int) (startY - back * .6) + dive / 40 % 2);
            return;
        }
        if (before < HOWLS) { Game.run("g", 7); diveX = Bosses.x(); diveY = Bosses.y(); startX = diveX; startY = diveY; }
        double p = Math.min(1, (dive - HOWLS) / (double) SWOOPS), q = p * .55 + p * p * (3 - 2 * p) * .45, wasX = diveX, wasY = diveY;   // down, through where he stood, and up on the other side
        double cx = 2 * toDiveX - (startX + endDiveX) / 2, cy = 2 * toDiveY - startY;
        diveX = (1 - q) * (1 - q) * startX + 2 * q * (1 - q) * cx + q * q * endDiveX;
        diveY = (1 - q) * (1 - q) * startY + 2 * q * (1 - q) * cy + q * q * startY;
        double went = Math.hypot(diveX - wasX, diveY - wasY);
        if (went > .5) { diveGoX = (diveX - wasX) / went; diveGoY = (diveY - wasY) / went; }
        lean += (Math.max(-.75, Math.min(.75, Math.atan2(diveGoY, Math.abs(diveGoX) + .01) * .8)) - lean) * Math.min(1, ms / 70.0);
        int toX = (int) diveX, toY = (int) diveY;
        boolean hits = !ramHit && Math.abs(px - toX) < 30 && toY > py - 62 && toY < py + 22;
        if (hits && !Moves.safe() && !Symbiote.lies()) {
            ramHit = true;
            dive = -1;
            shows();
            put(toX, toY);
            Game.run("g", 9);
            Game.run("x", 240);
            Bosses.say("HA HA HA!");
            if (free && Venom.stands() && Bosses.random.nextInt(100) < 50) { takesHim(1, diveGoX > 0 ? 1 : -1, toX, py); return; }
            grace = 2500;
            Moves.knock(85, toX - (int) (diveGoX * 20));
            return;
        }
        boolean stops = Moves.solid(toX, toY - 8) || Moves.solid(toX + (diveGoX > 0 ? 24 : -24), toY - 20);
        if (stops) {                                                                       // into the roof, or a wall
            dive = -1;
            shows();
            int floor = toY / 22 * 22;
            if (Moves.ground(toX, floor)) { toY = floor; Moves.dust(toX, floor); }
            toX -= (int) (diveGoX * 12);
            put(toX, toY);
            spark(toX + (diveGoX > 0 ? 20 : -20), toY - 4);
            Game.run("g", 9);
            Game.run("x", 160);
            stuck = 1300;
            open = 1300;
            diveX = toX;
            diveY = toY;
            return;
        }
        put(toX, toY);
        if (p < 1) return;
        dive = -1;                                                                         // he is past him, and up again: for a moment he has no eyes for him
        open = 1100;
        sideUp = endDiveX > toDiveX ? 1 : -1;
        turnsIn = 1800;
        shows();
    }
    private int stuck, torn;
    private double startX, startY;

    private static void facing(int way) throws ReflectiveOperationException { ((short[]) Moves.in("r", short[].class).get(null))[0] = (short) (way > 0 ? 0 : 2); }

    /** He has him: up with the glider, two blows on the way, and down; or over backwards with him, head first. */
    private void carries(int ms) throws ReflectiveOperationException {
        int before = holds;
        holds += ms;
        Moves.waits(0, 600);
        int side = ramWay, up = LIFT + (sort == 1 ? 520 : 0), down = up + OVER * (sort == 2 ? 1 : 0), end = down + DIVE;
        if (Game.num("aX", 0) != Venom.HELD && Game.num("aX", 0) != 19 || Moves.mood(0) == 4) { let(); return; }
        Body.hold();
        double lift = Math.min(1, holds / (double) LIFT), fall = Math.max(0, Math.min(1, (holds - down) / (double) DIVE));
        lift = lift * lift * (3 - 2 * lift);
        int gy = (int) Math.round(heldY - height * lift * (1 - fall * fall) - (sort == 2 ? 46 * fall * fall : 0)), gx = heldX;
        put(gx, gy);
        Moves.place(gx + side * (sort == 1 ? 20 : 6), sort == 1 ? gy - 6 : (int) (gy + 10));
        if (sort == 1) {
            Prompts.offer("Break free", Prompts.ACTION);
            if (Buttons.hands() && holds < up) {
                Buttons.handsUsed();
                if (++breaks >= 4) {
                    Game.run("g", 9);
                    Game.run("p", 20);
                    open = OPEN;
                    let();
                    return;
                }
            }
            for (int at : new int[] {LIFT + 60, LIFT + 290}) if (before < at && holds >= at) { Game.run("g", 9); Game.run("x", 90); Air.mark(gx + side * 24, gy - 40); Game.setNum("aY", Math.max(1, Game.num("aY", 0) - 22)); }
        }
        if (holds < end) return;
        int floor = heldY;
        put(heldX, heldY);
        holds = -1;
        grace = 4000;
        calm = 0; close = 0;
        Moves.place(heldX + side * (sort == 1 ? 24 : 34), floor);
        Moves.dust(heldX + side * 24, floor);
        Game.run("x", 420);
        Game.run("g", 9);
        Game.setFlag("R", false);
        Moves.knock(sort == 1 ? 55 : 110, heldX);
        if (sort == 1) { throwsLeft = 1; throwIn = 900; }                                  // and one of his bombs after him
    }

    private void let() throws ReflectiveOperationException {
        holds = -1;
        grace = 3000;
        put(heldX, heldY);
        Game.run("l", 19);
        Game.setNum("bk", 19);
    }

    private void takesHim(int how, int way, int x, int y) throws ReflectiveOperationException {
        holds = 0;
        sort = how;
        ramWay = way;
        heldX = x;
        heldY = y;
        breaks = 0;
        height = how == 1 ? 84 : 118;
        while (height > 24 && (Moves.solid(x, y - height - 50) || Moves.solid(x + way * 20, y - height - 50))) height -= 11;
        rams = slips = -1;
        grabs = -1;
        aims = -1;
        flame.stop();
        Moves.noWeb();
        Game.setFlag("R", false);
        Body.hold();
        if (how == 2) { Game.startClock(SPARE, 12288, 0); Art.still(SPARE, 23); }
        Game.run("g", 8);
    }

    /** What he has learned: he slips away from a blow and rams, and he does not let himself be webbed every time. */
    private void tricks(int ms, int mood, int px, int py, int x, int y, boolean free) throws ReflectiveOperationException {
        int doing = Game.num("aX", 0), part = Bosses.part(100);
        boolean blow = (doing == 38 || doing == 36 || doing == 26 || doing == 30) && doing != lastDoing, web = Game.flag("Z", false);
        lastDoing = doing;
        slipIn -= ms;
        grace = Math.max(0, grace - ms);
        if (holds >= 0) { carries(ms); return; }
        if (pulls >= 0) { pull(ms, px, py, x, y); return; }
        if (slips >= 0) {
            int before = slips;
            slips += ms;
            int to = x + slipSide * (Math.min(260, slips) - Math.min(260, before)) * 92 / 260;
            if (room(to, y)) put(to);
            Moves.waits(0, 400);
            if (slips > 260 && mood == 2) { slips = -1; return; }                           // up there he only gets out of the way
            if (slips > 260) { slips = -1; rams = 0; ramWay = -slipSide; ramX = Bosses.x(); ramHit = false; Game.run("g", 8); }
            return;
        }
        if (stops >= 0) {                                                                  // the glider brakes, and perhaps he turns round with it
            int before = stops;
            stops += ms;
            Moves.waits(0, 400);
            if (mood == 5 || mood == 4) { stops = -1; posed = false; return; }
            int to = x + ramWay * (int) Math.round(22 * (Math.sqrt(Math.min(1, stops / 260.0)) - Math.sqrt(Math.min(1, before / 260.0))));
            if (room(to, y)) put(to);
            if (stops < 260) return;
            stops = -1;
            if (!ramHit && !turned && part < 55 && Math.abs(py - y) < 60 && Bosses.random.nextInt(100) < 60) {
                turned = true;
                rams = 120;
                ramWay = px >= x ? 1 : -1;
                ramX = Bosses.x();
                Game.run("g", 8);
                return;
            }
            turned = false;
            if (!ramHit) open = 900;
            shows();
            return;
        }
        if (rams >= 0) {
            int before = rams;
            rams += ms;
            posed = true;
            Moves.waits(0, 400);
            if (mood == 5 || mood == 4) { rams = -1; posed = false; return; }
            facing(ramWay);
            if (rams < READY) {                                                            // back a little, low over the glider, and the engine howls: jump
                int to = ramX - (int) (ramWay * 18 * Math.sin(Math.PI / 2 * rams / READY));
                if (room(to, y)) put(to);
                return;
            }
            if (before < READY) { Game.run("g", 7); Moves.dust(x - ramWay * 20, y); }
            int to = x + (int) Math.round(ramWay * ms * Math.min(.82, .3 + (rams - READY) / 420.0));       // faster and faster
            if (!room(to, y) || Math.abs(to - ramX) > 235) { rams = -1; stops = 0; return; }
            put(to);
            if (!ramHit && Math.abs(px - to) < 30 && Math.abs(py - y) < 26 && !Moves.safe() && !Symbiote.lies()) { ramHit = true; Game.run("g", 9); Game.run("x", 200); Bosses.say("HA HA HA!"); if (free && Bosses.random.nextInt(100) < 55) { takesHim(1, ramWay, to, y); return; } grace = 2500; Moves.knock(65, to); }
            return;
        }
        if ((mood == 1 || mood == 3) && free && open <= 0 && Buttons.finisher && Buttons.hits() < 4 && !Input.upHeld() && !Moves.downHeld() && Venom.stands() | Buttons.hits() > 0 && Math.abs(px - x) < 62 && Math.abs(py - y) < 14 && !Hurl.beside()) {
            Buttons.used();                                                                // a suplex, on him? He has a glider
            Bosses.say("MY TURN!");
            takesHim(2, px >= x ? 1 : -1, x, y);
            return;
        }
        if (fights(ms, mood, px, py, x, y, free)) return;
        if (mood == 2 && slipIn < 0 && tangled <= 0 && Combos.strikes() && Combos.since() > 150) {
            slipIn = 3500;
            int way = x >= px ? 1 : -1;
            if (Bosses.random.nextInt(100) < 30 && room(x + way * 92, y)) { slips = 0; slipSide = way; Combos.misses(); Bosses.say("TOO SLOW!"); }
            return;
        }
        if ((mood == 1 || mood == 3) && free && open <= 0 && grace <= 0 && grabs < 0 && aims < 0 && !flame.on() && bats.isEmpty() && Math.abs(py - y) < 20 && Math.abs(px - x) > 56 && Math.abs(px - x) < 215 && Moves.line(px, py, x, y) && (chargeIn -= ms) < 0) {
            chargeIn = Difficulty.pause(5500 + Bosses.random.nextInt(4000));                                 // the blades out, and at him with the glider
            rams = 0;
            ramWay = px >= x ? 1 : -1;
            ramX = x;
            ramHit = false;
            Game.run("g", 8);
            if (Bosses.random.nextBoolean()) Bosses.say("HERE I COME!");
            return;
        }
        if (free && dive < 0 && bats.isEmpty() && !(Moves.air(doing) && warns()) && (mood == 2 || mood == 6 || mood == 7) && Game.num("ak", 0) > 2 && fights < 0 && Math.hypot(px - x, py - y) < 235 && Math.hypot(px - x, py - y) > 62 && Math.abs(px - x) > 20 && Moves.line(px, py, x, y) && (Venom.stands() || Moves.air(doing) || doing == 13)) {
            Prompts.offer("Web strike", Prompts.FINISH);
            if (Buttons.finisher) { Combos.strikesUp(); return; }
        }
        if (mood == 1 && blow && slipIn < 0 && grace <= 0 && open <= 0 && Math.abs(px - x) < 78 && Math.abs(py - y) < 30) {
            row++;
            int way = x >= px ? 1 : -1;
            if (Bosses.random.nextInt(100) < (22 + row * 12 + (part < 50 ? 15 : 0)) * Difficulty.by(.4, .8, 1) && room(x + way * 92, y)) {
                slips = 0; slipSide = way; slipIn = 3800; row = 0; grabs = -1; aims = -1;
                flame.stop();
                Bosses.say(Bosses.random.nextBoolean() ? "TOO SLOW!" : "MISSED ME!");
                return;
            }
        }
        if (!web) webSeen = false;
        else if (!webSeen && (mood == 1 || mood == 3 || mood == 2 && tangled <= 0) && grace <= 0 && open <= 0 && Math.abs(Game.num("bz", 0) - x) < 80 && Math.abs(Game.num("bA", 0) - y + 26) < 60) {
            webSeen = true;
            int luck = Bosses.random.nextInt(100);
            if (luck < (mood == 2 ? 25 : 32)) {                                                               // cut, and a bat for it
                Game.setFlag("Z", false);
                Game.setFlag("X", false);
                spark(Game.num("bz", 0), Game.num("bA", 0));
                Game.run("g", 9);
                if (bats.isEmpty()) { aims = 220; more = 0; batIn = 6000; }
                Bosses.say("IS THAT ALL?");
            } else if (luck < 54 && mood != 2 && Venom.stands() | doing == 23 | doing == 24 && Math.abs(py - y) < 60 && Math.abs(px - x) > 60 && Moves.line(px, py, x, y)) {
                Game.setFlag("Z", false);
                Game.setFlag("X", false);
                pulls = 0;
                pullX = px;
                flame.stop();
                Bosses.say("COME HERE!");
                Fury.face(x >= px ? 1 : -1);
                Body.hold();
                Game.run("g", 7);
            }
        }
    }

    /** He has caught the web and pulls: who hits him in time gets away. */
    private void pull(int ms, int px, int py, int x, int y) throws ReflectiveOperationException {
        pulls += ms;
        Moves.waits(0, 500);
        if (Game.num("aX", 0) != Venom.HELD && Game.num("aX", 0) != 19) { pulls = -1; return; }
        Body.hold();
        double p = Math.max(0, Math.min(1, (pulls - 220) / 420.0));
        int side = x >= pullX ? 1 : -1;
        Moves.place((int) (pullX + (x - side * 22 - pullX) * p * p), py);
        Prompts.offer("Kick him", Prompts.ACTION);
        if (Buttons.hands() && p > .25) {
            Buttons.handsUsed();
            pulls = -1;
            open = OPEN;
            Game.run("g", 9);
            Game.run("p", 30);
            Moves.waits(0, 900);
            Body.follow(side);
            return;
        }
        if (p < 1) return;
        pulls = -1;
        grace = 4000;
        Bosses.punish("COME HERE!");
    }

    @Override public void step(int ms, boolean free) throws ReflectiveOperationException {
        if (!begun) { begun = true; Game.startClock(CLOCK, 12288, 0); Art.still(CLOCK, 45); }
        int mood = Bosses.moods()[0], px = Game.num("bb", 0), py = Game.num("bc", 0), x = Bosses.x(), y = Bosses.y();
        strikes = Math.max(0, strikes - ms);
        early = Math.max(0, early - ms);
        rears(ms, mood);
        carried(mood, x, y);
        if (Bosses.beaten() || mood == 4) { rear = -1; bomb = -1; grabs = -1; aims = -1; slips = rams = pulls = holds = -1; tangled = 0; bats.clear(); flame.stop(); return; }
        bomb(ms);
        if (Ruin.on()) return;
        hovers(ms, mood, px, py, x, y);
        tricks(ms, mood, px, py, x, y, free);
        torn = Math.max(0, torn - ms);
        if (pulls >= 0 || holds >= 0) return;
        if (fights < 0 && rams < 0 && stops < 0 && dive < 0 && rear < 0) shows();
        x = Bosses.x();
        for (int i = 0; i < bats.size(); i++) fly(bats.get(i), ms);
        bats.removeIf(b -> b.gone);
        if (lasso != null && !bats.contains(lasso)) lasso = null;
        boolean ready = mood == 1 || mood == 3;
        int way = px >= x ? 1 : -1;
        boolean flies = mood == 2 || mood == 6 || mood == 7;
        if (stuck > 0) {
            stuck = mood == 2 ? stuck - ms : 0;
            if (stuck > 0) put((int) diveX, (int) diveY - (stuck / 90 % 2));
        }
        if (dive >= 0) {
            if (mood != 2 || tangled > 0) { dive = -1; shows(); }
            else { open = Math.max(0, open - ms); dives(ms, px, py, x, Bosses.y(), free); return; }
        }
        if (throwsLeft > 0) {
            if (mood == 4 || mood == 5 || tangled > 0) throwsLeft = 0;
            else if ((throwIn -= ms) < 0) {
                throwsLeft--;
                throwIn = 480;
                Game.launch(x + way * 14, y - 36, px, py - 4, 5);
                Game.run("g", 7);
            }
        }
        if (mood == 2 && level == 3 && tangled <= 0 && (hover > 0 || flame.on())) facing(way);
        if (flame.on() && flame.wild()) {
            if (mood == 4 || mood == 5) flame.stop();
            else { double[] at = nozzle(x, y); flame.step(ms, at[0], at[1], px, py, Moves.safe() || Symbiote.lies()); }
        } else if (flies && tangled <= 0 && stuck <= 0 && throwsLeft <= 0 && grace <= 0 && aims < 0 && comes <= 0 && fights < 0 && bats.isEmpty() && (strafeIn -= ms) < 0) {      // on the way, when it pleases him
            attacks(px, py, x, y);
        } else if (flame.on()) {
            if (!ready || slips >= 0 || rams >= 0) flame.stop();                            // hit, or he flies off: it goes out
            else {
                Moves.waits(0, 300);
                double[] at = nozzle(x, y);
                flame.step(ms, at[0], at[1], px, py, Moves.safe() || Symbiote.lies());
            }
        } else if ((fireIn -= ms) < 0 && ready && aims < 0 && slips < 0 && rams < 0 && bats.isEmpty() && grabs < 0 && open <= 0 && free && !Symbiote.lies() && Flame.fits(x, y, px, py) && Moves.line(px, py, x, y)) {
            fireIn = Difficulty.pause(6500 + Bosses.random.nextInt(3000) - (Bosses.part(100) < 50 ? 2000 : 0));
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
        if (flame.on() || slips >= 0 || rams >= 0 || stops >= 0 || fights >= 0) return;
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
                if (pincer && more == 0) { b.around = true; b.vx *= 1.5; b.vy = -170; }
                bats.add(b);
                Game.run("g", 7);
                if (more > 0) { more--; aims = pincer ? 400 : 240; }                         // the second one right behind it
                else pincer = false;
            }
        } else if ((batIn -= ms) < 0 && ready && grace <= 0 && bats.isEmpty() && open <= 0) {
            boolean hurt = Bosses.part(100) < 50;
            batIn = Difficulty.pause(7000 + Bosses.random.nextInt(3500) - (hurt ? 2000 : 0));
            more = Bosses.random.nextInt(100) < (hurt ? 85 : 40) ? 1 : 0;
            pincer = more > 0 && Bosses.random.nextInt(100) < 45;
            aims = 0;
        }
    }

    /** The game lets him stand beside his glider when he is thrown back: it follows him at once. */
    private void carried(int mood, int x, int y) throws ReflectiveOperationException {
        if (!Game.flag("L", false)) return;
        int picture = Art.frame(Moves.bossClock());
        Game.setNum("aK", x);
        if (rear >= 0) Game.setNum("aL", -400);                                              // it is in his own picture then: the game's glider is out of sight
        else if (level != 10 || mood != 3) Game.setNum("aL", y - (picture == 50 ? 16 : picture == 51 ? 5 : 0));   // it leaps with him; hanging in the air it carries him up and down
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
        if (b == lasso) { swings(b, ms, px, Game.num("bc", 0), x); return; }
        int tx = b.mine ? x : px, ty = b.mine ? y : py;
        if (b.around) {                                                                    // over his head to the other side
            int beyond = px >= x ? 1 : -1;
            if (beyond * (b.x - px) > 70 || b.age > 1500) b.around = false;
            tx = px + beyond * 130;
            ty = py - 72;
        }
        double far = Math.max(1, Math.hypot(tx - b.x, ty - b.y)), speed = b.mine ? 430 : 185 + Math.min(90, b.age / 25.0), bend = (b.mine ? 9 : b.around ? 5 : 2.3) * ms / 1000;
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
            Game.run("g", 9);                                                              // his own bats do not hurt him, they only throw him off his balance
            open = OPEN;                                                                   // for a moment he is hurt more easily
            aims = -1;
            more = 0;
            Moves.waits(0, 1000);
            return;
        }
        if (hangs && b.y < py - 8 && Math.abs(b.x - px) < 26 && b.y > py - 130) {            // through the web
            Game.run("g", 9);
            spark((int) b.x, (int) b.y);
            Flips.cut();
            return;
        }
        int doing = Game.num("aX", 0);
        boolean blow = doing == 38 || doing == 36 || doing == 26 || doing == 30 || Air.busy();
        if (far < 50 && blow && strikes <= 0 && b.age > 180 && (b.x - px) * (Game.flag("U", false) ? 1 : -1) > -8) {      // struck away with his fist; the next one comes too soon for that
            strikes = 1500;
            spark((int) b.x, (int) b.y);
            Game.run("g", 9);
            b.gone = true;
            return;
        }
        if (far < 24 && !Moves.safe() && (!Bosses.busy() || lasso != null)) {
            if (lasso != null) { lasso.gone = true; lasso = null; }                          // the second one: he had both hands full
            Game.run("g", 9);
            Moves.reel(70);
            b.gone = true;
            return;
        }
        if (far < 90 && b.age > 180 && strikes <= 0 && !b.around && Venom.stands()) Prompts.offer("Strike it away", Prompts.ACTION);
        boolean asks = Buttons.web && Input.upHeld();
        if (asks && far < 260 && strikes <= 0 && Input.ownWeb() && Venom.stands()) { Buttons.used(); early = 700; }      // a little too soon: he waits for it
        if (far < 160 && b.age > 180 && strikes <= 0 && !b.around && Input.ownWeb() && (Venom.stands() || Game.num("aX", 0) == 23 || Game.num("aX", 0) == 24)) {
            Prompts.offer("Throw it back", Prompts.UP, Moves.webButton());
            if (asks || early > 0) {
                Buttons.used();
                early = 0;
                lasso = b;
                lassoTime = 0;
                strikes = 1100;
                Moves.noWeb();
                Fury.face(b.x >= px ? 1 : -1);
                Game.run("g", 7);
                Body.hold();
            }
        }
    }

    /** The web catches it, it goes round over his head, and he lets go when it points at the Goblin. */
    private void swings(Bat b, int ms, int px, int feet, int x) throws ReflectiveOperationException {
        if (Game.num("aX", 0) != Venom.HELD) { lasso = null; b.gone = true; return; }
        Body.hold();
        int before = lassoTime, middle = feet - 62;
        lassoTime += ms;
        if (lassoTime < SHOOTS) { b.x += b.vx * ms / 2500; b.y += b.vy * ms / 2500; return; }    // it is nearly there anyway
        if (before < SHOOTS) {
            Game.run("g", 8);
            lassoFrom = Math.atan2((b.y - middle) / .45, b.x - px);
            lassoFar = Math.max(30, Math.hypot(b.x - px, (b.y - middle) / .45));
            int way = b.x >= px ? -1 : 1;                                                   // first up and over him
            double to = x >= px ? 0 : Math.PI, turn = way * (to - lassoFrom);
            while (turn < Math.PI * 1.5) turn += Math.PI * 2;
            lassoTurns = way * turn;
        }
        double p = Math.min(1, (lassoTime - SHOOTS) / (double) ROUNDS), q = p * p * (1.6 - .6 * p), a = lassoFrom + lassoTurns * q, r = lassoFar + (66 - lassoFar) * Math.min(1, p * 3);
        b.x = px + r * Math.cos(a);
        b.y = middle + r * .45 * Math.sin(a);
        if (p < 1) return;
        int side = x >= px ? 1 : -1;
        lasso = null;
        b.mine = true;
        b.age = 0;
        b.vx = side * 430;
        b.vy = 0;
        Game.run("g", 7);
        Fury.face(side);
        Body.follow(side);
    }

    // ---- the bomb -------------------------------------------------------------------------------------------------

    private void bomb(int ms) throws ReflectiveOperationException {
        if (bomb < 0) {
            if (blasts == 0 && Bosses.part(100) < 65) { bomb = time(); Bosses.say("BEAT ME, OR THEY DIE!"); Game.run("g", 10); }
            return;
        }
        int before = bomb;
        bomb -= ms;
        if (bomb < 10000 && before / 1000 != bomb / 1000) Game.run("g", 8);
        if (bomb > 0) return;
        bomb = -1;                                                                         // the houses fall, and the mission is lost
        blasts = 1;
        bats.clear();
        flame.stop();
        lasso = null;
        dive = rams = slips = pulls = holds = aims = grabs = -1;
        Ruin.begins();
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
            if (holds >= 0 && sort == 2) { Art.hide(Moves.bossClock()); return; }           // he turns over: drawn by hand
            int own = picture();
            if (own >= 0) {                                                                // his blows and his dash: the game's pictures, but in an order of their own
                int x = Bosses.x() - left, y = Bosses.y() - top, side = Moves.looksRight(0) ? 1 : -1;
                Art.hide(Moves.bossClock());
                posed = true;
                if (fights >= 0) { Game.drawThing(g, "m", CLOCK, x, y); Sprite.stands(g, Sprite.GOBLIN, own, x, y, side); return; }
                if (rear >= 0 && rams < 0 && stops < 0 && dive < 0) { reared(g, x, y); return; }
                boolean fast = rams >= READY || dive >= HOWLS;
                double dx = dive >= 0 ? diveGoX : ramWay, dy = dive >= 0 ? diveGoY : 0, turn = dive >= 0 ? side * lean : fast ? ramWay * .12 : stops >= 0 ? -ramWay * .16 : -ramWay * .1, middle = y + Sprite.middle(g, Sprite.GOBLIN, own, side);
                if (fast) for (int n = 3; n > 0; n--) Sprite.ghost(g, Sprite.GOBLIN, own, x - dx * n * 17, middle - dy * n * 17, side, turn);
                Sprite.at(g, Sprite.GOBLIN, own, x, middle, side, turn);
                return;
            }
            if (!shown()) Game.drawThing(g, "m", CLOCK, Bosses.x() - left, Bosses.y() - top);
        } catch (ReflectiveOperationException | RuntimeException e) { /* not drawn */ }
    }

    @Override public void draw(Graphics g, int left, int top) {
        try {
            int x = Bosses.x() - left, y = Bosses.y() - top, side = Game.num("bb", 0) >= Bosses.x() ? 1 : -1;
            if (aims >= 0) razor(g, x + side * 12, y - 46, aims * .02);
            flame.draw(g, left, top);
            if (holds >= 0) held(g, x, y);
            if (tangled > 0) {                                                             // his arms in web; the glider stays free, and carries him
                double grown = Math.min(1, (WEBBED - tangled) / 160.0);
                for (int n = 0; n < 2; n++) Webs.put(g, Webs.WRAP, x + (n % 2 == 0 ? -1 : 2), y - 16 - n * 7, (n % 2 == 0 ? .8 : -.75) * grown, .6 * grown, 0);
            }
            if (torn > 0) for (int i = 0; i < 10; i++) {                                    // the pieces of it
                double p = 1 - torn / 320.0, a = i * .63, r = 10 + 40 * p;
                int size = i % 3 == 0 ? 3 : 2;
                box(g, i % 2 == 0 ? 0xFFFFFF : 0xB8C4D0, (int) (x + Math.cos(a) * r), (int) (y - 26 + Math.sin(a) * r * .7 + 26 * p * p), size + 2, size);
            }
            if (slash > 0 && slash < 131) slash(g, x, y, Moves.looksRight(0) ? 1 : -1);
            if (pulls >= 0) Body.pulled(g, Game.num("bb", 0) - left, Game.num("bc", 0) - top, x - (x + left >= pullX ? 8 : -8), y - 34);
            if (dive >= 0) blades(g, x, y);
            if (slips >= 0) for (int i = 0; i < 6; i++) box(g, i % 2 == 0 ? 0xB8FFC8 : 0x3CC86A, x - slipSide * (26 + i * 7) - (slipSide > 0 ? 18 : 0), y - 48 + i * 9, 18, 1);
            if (rams >= 0 || stops >= 0) {                                                  // the blades at the front, and what they strike out of the roof
                int bx = x + ramWay * 26, out = stops >= 0 ? Math.max(0, 14 - stops / 16) : Math.min(14, rams / 20), t = rams >= 0 ? rams : stops;
                for (int n = 0; n < 2; n++) for (int i = 0; i < out; i++) { box(g, 0xDCE6EE, bx + ramWay * i, y - 2 + n * 5 + i / 5, 1, Math.max(1, 3 - i / 5)); box(g, 0x6C7C8C, bx + ramWay * i, y + n * 5 + 1, 1, 1); }
                if (rams >= READY || stops >= 0) for (int i = 0; i < 9; i++) {
                    int k = (i * 37 + t) % 60;
                    box(g, k < 16 ? 0xFFF8D0 : k < 36 ? 0xFFC040 : 0xE06018, bx - ramWay * k, y + 5 - (i * 23 + t / 9) % 5 - k * (i % 4) / 9, k < 30 ? 3 : 2, 1);
                }
            }
            Bat held = lasso;
            if (held != null) {
                int px = Game.num("bb", 0) - left, feet = Game.num("bc", 0) - top;
                double tx = held.x - left - px, ty = held.y - top - feet, out = Math.min(1, lassoTime / (double) SHOOTS);
                double ax = tx, ay = ty;
                if (Math.abs(ax) > 60) { ay = (ay + 42) * 60 / Math.abs(ax) - 42; ax = Math.signum(ax) * 60; }
                int[] hand = Body.swings(g, px, feet, ax, ay, out < 1 ? .2 : Math.min(1, .4 + (lassoTime - SHOOTS) / (double) ROUNDS), false);
                Webs.shot(g, hand[0], hand[1], (int) (held.x - left), (int) (held.y - top), out);
            }
            for (Bat b : bats) {
                for (int i = 3; i > 0; i--) box(g, i == 1 ? 0xB8FFC8 : i == 2 ? 0x3CC86A : 0x14602E, (int) (b.x - b.vx * i * .035 - left) - 2, (int) (b.y - b.vy * i * .035 - top) - 1, 5 - i, 4 - i);
                razor(g, (int) (b.x - left), (int) (b.y - top), b.turn);
            }
            if (bomb >= 0) clock(g);

        } catch (ReflectiveOperationException | RuntimeException e) { bats.clear(); flame.stop(); }
    }

    /** The blades of the glider towards him, and behind it lines when it comes. */
    private void blades(Graphics g, int x, int y) throws ReflectiveOperationException {
        double out = Math.min(18, dive / 14.0), nx = -diveGoY, ny = diveGoX, fx = x + diveGoX * 26, fy = y - 2 + diveGoY * 18;
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < out; i++) {
            int bx = (int) (fx + diveGoX * i + nx * side * (6 - i * .2)), by = (int) (fy + diveGoY * i + ny * side * (6 - i * .2)), w = Math.max(1, 4 - i / 5);
            box(g, 0x6C7C8C, bx, by + 1, w, w);
            box(g, 0xDCE6EE, bx, by, w, Math.max(1, w - 1));
        }
        int tx = (int) (fx + diveGoX * out), ty = (int) (fy + diveGoY * out);
        if (dive / 60 % 2 == 0) { box(g, 0xFFF4C0, tx - 1, ty - 6, 2, 12); box(g, 0xFFF4C0, tx - 6, ty - 1, 12, 2); }
        if (dive < HOWLS) {                                                                // where he will come down
            double cx = 2 * toDiveX - (startX + endDiveX) / 2, cy = 2 * toDiveY - startY, ox = x - Bosses.x(), oy = y - Bosses.y();
            for (int i = 2; i < 16; i++) if ((i + 30 - dive / 60) % 3 == 0) {
                double q = i / 24.0;
                box(g, dive > AIMS ? 0xFF5A3C : 0x3CC86A, (int) (ox + (1 - q) * (1 - q) * startX + 2 * q * (1 - q) * cx + q * q * endDiveX), (int) (oy + (1 - q) * (1 - q) * startY + 2 * q * (1 - q) * cy + q * q * startY), 3, 3);
            }
            return;
        }
    }

    /** Four claws through the air, or the way his foot took. */
    private void slash(Graphics g, int x, int y, int side) {
        double p = 1 - slash / 130.0;
        for (int pass = 0; pass < 2; pass++) for (int n = 0; n < 3; n++) for (int i = 0; i < 90; i++) {        // three claws: three thin crescents, light inside, thin at both ends
            double q = i / 89.0, s = (q - p + .4) / .75;
            if (s < 0 || s > 1) continue;
            double a = slashUp > 0 ? 1.1 - 2.3 * q : -1.2 + 2.1 * q, r = 30 + n * 6, wide = 2.6 * Math.sin(Math.PI * s) * (n == 1 ? 1 : .75) + (pass == 0 ? 1 : 0);
            if (wide < .8) continue;
            box(g, pass == 0 ? 0x2E8F5C : 0xE8FFF0, (int) (x + side * (8 + Math.cos(a) * r) - wide / 2), (int) (y - 34 + Math.sin(a) * r * .8 - wide / 2), (int) Math.ceil(wide), (int) Math.ceil(wide));
        }
    }

    private static final double[] LIMP = {0, 0, -22,   8, 14, 20, 34,   14, -58,  -8, -56,   8, 0,  -6, 2,   1, -1, 1, 1,   4, 2.5, .95};

    /** Spider-Man in his hands. */
    private void held(Graphics g, int x, int y) {
        int side = ramWay;
        if (sort == 1) {
            double hit = Math.max(Math.exp(-Math.max(0, holds - LIFT - 60) / 70.0) * (holds > LIFT + 60 ? 1 : 0), Math.exp(-Math.max(0, holds - LIFT - 290) / 70.0) * (holds > LIFT + 290 ? 1 : 0));
            double kicks = Math.sin(holds / 55.0) * 5;
            double[] v = {0, 0, -22,  -10 - 24 * hit, -16 - 30 * hit, -22 - 34 * hit, -30 - 20 * hit,   -14, -44,  -10, -38,   8 + kicks, -2, -4 - kicks, 2,   1, 1, 1, 1,   4, 2.5, .95};
            Puppet.draw(g, v, x + side * 20, y - 6, -side, 229, 116, true, true);
            return;
        }
        double over = Math.max(0, Math.min(1, (holds - LIFT) / (double) OVER)), turn = -side * over * over * (3 - 2 * over) * Math.PI;
        java.awt.image.BufferedImage p = g.render(BOX, BOX, on -> {                          // glider, Goblin and the one he holds, all in one, around his belly
            Game.drawThing(on, "m", CLOCK, BOX / 2, BOX / 2 + 26);
            Puppet.draw(on, LIMP, BOX / 2.0 + side * 14, BOX / 2.0 + 20, side, 229, 116, true, true);
            Game.drawThing(on, "m", SPARE, BOX / 2, BOX / 2 + 26);
        });
        g.hang(p, x + Math.sin(turn) * BOX / 2, y - 26 - Math.cos(turn) * BOX / 2, BOX, BOX, turn);
    }

    private static final int BOX = 170;

    static void line(Graphics g, String text, int y) {
        Game.lettering(16);
        int w = Game.textWidth(text), x = (g.getClipWidth() - w) / 2;
        Game.write(g, text, x, y, 20);
    }

    /** The time that is left, at the top in the middle: black plate, the blues of the game's own frames, his pumpkin. */
    private void clock(Graphics g) {
        boolean last = bomb < 15000, lit = last && bomb / 250 % 2 == 0;
        int seconds = (bomb + 999) / 1000, middle = g.getClipWidth() / 2, x = middle - 46, y = 30, full = time();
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
