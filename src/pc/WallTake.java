package pc;

import javax.microedition.lcdui.Graphics;

/**
 * The wall takedown. He clings to a wall just under a roof's edge, and a man stands up there who has not noticed him:
 * a web in the face, a pull over the edge, and the man hangs from the edge in a cocoon (the black suit slams him against
 * the wall and leaves him stuck to it). He stays on the wall. Whoever sees it happen is alert, as with every other web-up.
 */
final class WallTake {
    private WallTake() { }

    private static final int SHOT = 170, OVER = 420, DOWN = 600, ENDS = 760;
    private static int time = -1, who, way, edgeX, edgeY, fromX, rest;
    private static double ex, ey;
    private static boolean black;

    static boolean busy() { return time >= 0; }
    static boolean drawing() { return time >= 0; }
    static void clear() { time = -1; }

    /** On a wall, not under a ceiling. */
    private static boolean onWall() { return Game.flag("R", false) && !Game.flag("S", false); }

    /** The one on the roof above him, near the edge, who looks for nobody. */
    private static int above(int px, int py) throws ReflectiveOperationException {
        int best = -1;
        for (int i = 0; i < Moves.count(); i++) {
            int dx = Moves.placeX(i) - px, up = py - Moves.placeY(i);
            if (!Moves.canWeb(i) || !Moves.standing(i) || Moves.strong(i) || Chiefs.is(i) || Alarm.alerted(i) || up < 4 || up > 96 || Math.abs(dx) > 74) continue;
            if (best < 0 || Math.abs(dx) < Math.abs(Moves.placeX(best) - px)) best = i;
        }
        return best;
    }

    static void step(int ms) throws ReflectiveOperationException {
        rest = Math.max(0, rest - ms);
        if (time >= 0) { go(ms); return; }
        if (rest > 0 || !onWall() || !Input.ownWeb() || !Art.ready() || Game.num("ak", 0) < 2 || Moves.boss() || !Skills.has(Skills.WALL_TAKEDOWN)) return;
        int px = Game.num("bb", 0), py = Game.num("bc", 0), i = above(px, py);
        if (i < 0) return;
        Prompts.offer("Wall takedown", Prompts.FINISH);
        if (!Buttons.finisher) return;
        Buttons.used();
        who = Moves.clockOf(i);
        fromX = Moves.placeX(i);
        way = fromX >= px ? 1 : -1;                                                         // the roof is on this side of him
        edgeX = px - way * 6;                                                               // out over the edge, clear of the wall
        edgeY = Moves.placeY(i);
        ex = fromX;
        ey = edgeY;
        black = Moves.black();
        time = 0;
        Game.run("g", 7);
    }

    private static void go(int ms) throws ReflectiveOperationException {
        int was = time;
        time += ms;
        int i = Troopers.find(who);
        if (i < 0 || !Moves.alive(i)) { time = -1; return; }
        if (was < SHOT && time >= SHOT) { Game.run("e", i, 17); Game.run("g", 8); }           // it has him by the face
        if (time >= SHOT) {
            double over = Combos.soft(Math.min(1, (time - SHOT) / (double) (OVER - SHOT))), down = Combos.soft(Math.max(0, Math.min(1, (time - OVER) / (double) (DOWN - OVER))));
            ex = fromX + (edgeX - fromX) * over;
            ey = edgeY - 10 * Math.sin(Math.PI * over) + 30 * down;
            Moves.drag(i, (int) Math.round(ex), (int) Math.round(ey));
            Moves.waits(i, 600);
            Art.still(who, (time < OVER ? 99 : 102) + (Moves.kind(i) == 2 ? 17 : 0));
        }
        if (was < DOWN && time >= DOWN) {
            Game.run("x", black ? 240 : 100);
            if (black) { Blood.splash(edgeX, edgeY + 20, -way, 8, edgeY + 60); Moves.webToWall(i, edgeX, edgeY + 54, edgeX + way * 8, way); }
            else Moves.hangFromEdge(i, edgeX, edgeY);
        }
        if (time < ENDS) return;
        time = -1;
        rest = 700;
    }

    static void draw(Graphics g, int left, int top) {
        if (time < 0 || time >= DOWN) return;
        int hx = Game.num("bb", 0) - left - way * 4, hy = Game.num("bc", 0) - top - 34, tx = (int) ex - left, ty = (int) ey - top - 40;
        if (time < SHOT) { Webs.shot(g, hx, hy, tx, ty, time / (double) SHOT); return; }
        Webs.string(g, hx, hy, tx, ty);
        Webs.string(g, hx, hy + 3, tx, ty + 3);
        g.setColor(0xF4F6FF);                                                               // the web over his face
        g.fillRect(tx - 6, ty - 5, 12, 10);
        g.setColor(0xC8CCE0);
        g.drawLine(tx - 6, ty - 1, tx + 5, ty - 1);
        g.drawLine(tx - 2, ty - 5, tx - 2, ty + 4);
    }
}