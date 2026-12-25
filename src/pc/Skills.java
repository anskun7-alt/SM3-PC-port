package pc;

/**
 * The skill tree (BALANCE_PLAN, sections 3 and 9). Three branches: Hands, Webs, Symbiote. Points come from the levels he
 * has reached; a skill is bought with them in the pause menu, under SKILLS. All of them together cost 43 points and a
 * whole play-through gives 34, so about four fifths can be had and the player has to choose.
 * What a skill's moves do and how they are done stands in one place only: the guide to the moves (PcMenu.MOVES). Here is
 * whose they are, what they cost, and the small picture of each: in the guide, in the tree beside it, and on the screen.
 * With NEW MOVES off there are no new moves at all, and no tree.
 */
final class Skills {
    private Skills() { }

    static final int STING = 0, FLIP_KICK = 1, SWEEP = 2, SLIDE = 3, AIR_FLIPS = 4, BITE = 5, MAXIMUM = 6,
            YANK = 7, OVER_BACK = 8, YANK_KICK = 9, WEB_STRIKE = 10, WALL_TAKEDOWN = 11, SENSE_DODGE = 12, BLAST = 13, TWO = 14,
            SPIKES = 15, SNARE = 16, DEADLY_STING = 17, BURST = 18, RAGE = 19, COUNT = 20;
    static final String[] BRANCHES = {"HANDS", "WEBS", "SYMBIOTE"};
    static final String[] NAME = {"SPIDER STING", "FLIP KICK", "LEG SWEEP", "SLIDE THROUGH", "AIR FLIPS AND ROLLS", "SPIDER BITE", "MAXIMUM SPIDER",
        "WEB YANK", "OVER HIS BACK", "KICK HIM UP", "WEB STRIKE", "WALL TAKEDOWN", "SPIDER-SENSE DODGE", "WEB BLAST", "TWO AT ONCE",
        "VENOM SPIKES", "LEG SNARE", "DEADLY STING", "SPIKE BURST", "RAGE"};
    /** The moves of the guide that each skill opens (their names there). */
    private static final String[][] OPENS = {{"SPIDER STING"}, {"FLIP KICK"}, {"LEG SWEEP"}, {"SLIDE THROUGH"}, {"SIDE TWIST", "FRONT FLIP", "BACKFLIP", "LAYOUT", "DIVE ROLL", "GROUND ROLL"}, {"SPIDER BITE"}, {"MAXIMUM SPIDER"},
        {"WEB YANK"}, {"OVER HIS BACK"}, {"KICK HIM UP"}, {"WEB STRIKE"}, {"WALL TAKEDOWN"}, {"SPIDER-SENSE"}, {"WEB BLAST"}, {"TWO AT ONCE"},
        {"VENOM SPIKES"}, {"LEG SNARE"}, {"DEADLY STING"}, {"SPIKE BURST", "SPIKES ALL AROUND"}, {"RAGE"}};
    /** The colour of each branch. */
    static final int[] COLOUR = {0xF0584A, 0x8CC8FF, 0xB684F4};
    /** A small picture for each, nine dots by nine. */
    private static final String[][] ICON = {
        {"....#....", "...###...", "..#####..", ".#######.", "...###...", "...###...", "..#####..", "..#####..", "...###..."},      // sting: a fist going up
        {".#####...", "#.....#..", "#.....#..", "#.....#..", "#...#####", "#....###.", "......#..", ".........", "........."},      // flip kick: over and back
        {"....##...", "....##...", "...###...", "..####...", ".##.##...", "##...###.", ".......##", ".........", "#########"},      // sweep: a leg low over the ground
        {".##...##.", ".##...##.", ".##...##.", ".........", ".....#...", "......#..", "########.", "......#..", ".....#..."},      // slide: through between two legs
        {"..####.#.", ".#....##.", "#....###.", "#........", "#.......#", "#.......#", ".#.....#.", "..#####..", "........."},      // flips: once around
        {"...###...", "..#####..", "..#####..", "...###...", "...###...", ".#######.", "..#####..", "...###...", "....#...."},      // bite: a fist coming down
        {"....#....", "...###...", "...###...", "#########", ".#######.", "..#####..", ".###.###.", ".##...##.", "#.......#"},      // maximum: a star
        {".........", "...#.....", "..#......", ".#.......", "#########", ".#.......", "..#......", "...#.....", "........."},      // yank: to you
        {"..#####..", ".#.....#.", "#.......#", "#......##", ".......#.", "...##....", "...##....", "...##....", "...##...."},      // over his back
        {"....#####", "......###", ".....#.##", "....#...#", "...#.....", "..#......", ".#.......", "#........", "........."},      // kick him up
        {".........", ".#...#...", "..#...#..", "...#...#.", "....#...#", "...#...#.", "..#...#..", ".#...#...", "........."},      // web strike: fast, forward
        {"......###", "......###", "..#...###", "..#...###", "..#...###", "#####.###", ".###..###", "..#...###", "......###"},      // wall takedown: down the wall
        {"#...#...#", ".#..#..#.", ".........", "...###...", "..#####..", "..#####..", "...###...", ".........", "........."},      // spider-sense
        {"#...#...#", ".#.###.#.", "..#.#.#..", ".##.#.##.", "#########", ".##.#.##.", "..#.#.#..", ".#.###.#.", "#...#...#"},      // blast: a web
        {".........", ".........", "..#...#..", ".#.....#.", "####.####", ".#.....#.", "..#...#..", ".........", "........."},      // two at once
        {"....#....", "....#....", ".#.###.#.", ".#.###.#.", "#########", "#########", ".........", "#########", "........."},      // spikes out of the ground
        {".##...##.", ".##...##.", "#########", ".##...##.", "#########", ".##...##.", ".##...##.", "###..###.", "........."},      // snare: his legs tied
        {"....#....", "...###...", "..#####..", ".#######.", "..#.#.#..", "..#.#.#..", "..#.#.#..", "....#....", "....#...."},      // deadly sting
        {"#...#...#", ".#..#..#.", "..#...#..", ".........", "##.....##", ".........", "..#...#..", ".#..#..#.", "#...#...#"},      // burst: spikes all around
        {".........", "##.....##", "###...###", ".###.###.", "..##.##..", ".........", ".#.#.#.#.", ".#######.", "..#.#.#.."},      // rage: his eyes and teeth
    };
    static final int[] BRANCH = {0, 0, 0, 0, 0, 0, 0,  1, 1, 1, 1, 1, 1, 1, 1,  2, 2, 2, 2, 2};
    static final int[] COST =   {1, 1, 1, 2, 2, 2, 4,  1, 1, 2, 2, 2, 2, 3, 3,  2, 2, 3, 3, 4};

    private static final boolean TEST = Boolean.getBoolean("sm3.test");
    static boolean test() { return TEST; }

    static boolean has(int what) { return !Options.moves ? false : owned(what); }
    /** The skill a move of the guide belongs to; -1 = it needs none. */
    static int of(String move) {
        for (int i = 0; i < COUNT; i++) for (String m : OPENS[i]) if (m.equals(move)) return i;
        return -1;
    }

    /** 0 = he has it, 1 = the points for it are there, 2 = not yet. */
    static int state(int what) { return owned(what) ? 0 : left() >= COST[what] ? 1 : 2; }

    static void icon(javax.microedition.lcdui.Graphics g, int what, int x, int y, int dot, int colour) {
        g.setColor(colour);
        for (int r = 0; r < 9; r++) {
            String row = ICON[what][r];
            for (int c = 0; c < 9; c++) {
                if (row.charAt(c) != '#') continue;
                int run = 1;
                while (c + run < 9 && row.charAt(c + run) == '#') run++;
                g.fillRect(x + c * dot, y + r * dot, run * dot, dot);
                c += run - 1;
            }
        }
    }

    /** Its picture on a plate: full colour = he has it, framed = it can be bought, dark = not yet. Returns how large the plate is. */
    static int badge(javax.microedition.lcdui.Graphics g, int what, int x, int y, int dot, int state, boolean marked) {
        int size = 9 * dot + 2 * dot + 2, colour = COLOUR[BRANCH[what]];
        if (marked) { g.setColor(0xFFFFFF); g.fillRect(x - 2, y - 2, size + 4, size + 4); }
        g.setColor(state == 0 ? colour : state == 1 ? colour : 0x33405A);
        g.fillRect(x, y, size, size);
        if (state != 0) { g.setColor(state == 1 ? 0x101A30 : 0x0A1020); g.fillRect(x + 1, y + 1, size - 2, size - 2); }
        icon(g, what, x + dot + 1, y + dot + 1, dot, state == 0 ? 0x0A1020 : state == 1 ? colour : 0x4A566C);
        return size;
    }

    /** Something is shown at the top of the picture while he plays. */
    static boolean shown() {
        if (!Options.moves || !Options.skillsShown || Options.skills.trim().isEmpty()) return false;
        boolean black = Moves.black();
        for (int i = 0; i < COUNT; i++) if (owned(i) && (BRANCH[i] == 2) == black) return true;
        return false;
    }

    /** The skills he has, small, at the top left. Only those of the suit he wears: Spider-Man's (hands and webs) in the red one, the symbiote's in the black one. */
    static void draw(javax.microedition.lcdui.Graphics g) {
        if (!shown()) return;
        boolean black = Moves.black();
        int x = 8, y = 8, edge = Math.max(120, g.getClipWidth() - 170);
        for (int b = 0; b < 3; b++) {
            boolean any = false;
            for (int i = 0; i < COUNT; i++) {
                if (BRANCH[i] != b || !owned(i) || (b == 2) != black) continue;
                if (x + 13 > edge) { x = 8; y += 15; }
                g.setColor(0x05070E);
                g.fillRect(x - 1, y - 1, 13, 13);
                g.setColor(0x1A2030);
                g.fillRect(x, y, 11, 11);
                icon(g, i, x + 1, y + 1, 1, COLOUR[b]);
                x += 13;
                any = true;
            }
            if (any) x += 5;
        }
    }

    static boolean owned(int what) { return (" " + Options.skills + " ").contains(" " + what + " "); }

    /** Points earned so far: from the levels he has reached. */
    static int earned() {
        int r = Math.max(1, Options.reached);
        return 4 + 2 * (r - 1) + (r >= 7 ? 2 : 0) + (r >= 12 ? 2 : 0);
    }
    static int spent() { int n = 0; for (int i = 0; i < COUNT; i++) if (owned(i)) n += COST[i]; return n; }
    static int left() { return earned() - spent(); }

    /** Buys it if the points are there. */
    static boolean buy(int what) {
        if (owned(what) || left() < COST[what]) return false;
        Options.skills = (Options.skills + " " + what).trim();
        Options.save();
        return true;
    }

    static void all() { StringBuilder b = new StringBuilder(); for (int i = 0; i < COUNT; i++) b.append(i).append(' '); Options.skills = b.toString().trim(); Options.save(); }
    static void none() { Options.skills = ""; Options.save(); }

    private static int told = -1;

    /** Every frame: a new level reached means new points. */
    static void step() {
        int level = Game.num("ak", 0);
        if (level > Options.reached && level <= 14) { Options.reached = level; Options.save(); }
        if (told < 0) told = left();
    }

    /** A lesson about a move he has not bought is not given. */
    static boolean lessonOpen(String name) {
        switch (name) {
            case "blast": return has(BLAST);
            case "spikes": return has(SPIKES);
            case "burst": return has(BURST);
            case "rage": return has(RAGE);
            default: return true;
        }
    }
}