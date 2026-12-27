package pc;

import java.nio.charset.StandardCharsets;

/**
 * The game's texts name the phone's buttons. Here they are rewritten for the thing in the
 * player's hands (keyboard, Xbox or PlayStation controller):
 *   - the round button's picture in any text becomes the name of its key or button
 *     ("press A to close");
 *   - "up" in a hint that means "jump" becomes the jump key or button ("Jump (S) and press S to
 *     swing"), because jump and up are two buttons on the PC. Where a hint is about up AND down
 *     (swing higher or lower), the arrows stay;
 *   - the Help page, which explains the controls in phone words ("Left Softkey", "press 2
 *     again"), names the keys or buttons chosen, and phone digits become the button they stood
 *     for (2 = up, 8 = down, 4 = left, 6 = right, 5 = action).
 * Everything else in the game's text is left as it is.
 *
 * In the text files a button is one character: 0xB1 action, 0xB2 up, 0xB3 down, 0xB4 left,
 * 0xB5 right. The game draws a small picture for each. Pages are separated by "[" and a new line,
 * and the Help page is the one that has both a button character and "|" (its line breaks). Its
 * parts are: menus, talk boxes, moving, fighting - with an empty line between them.
 */
final class HelpText {
    private HelpText() { }

    private static final char ACTION = '\u00B1', UP = '\u00B2', DOWN = '\u00B3', LEFT = '\u00B4', RIGHT = '\u00B5';
    private static final String END = "[\r\n";

    static byte[] rewrite(byte[] file) {
        String kind = Input.hintKind();
        if (kind.equals("original")) return file;
        boolean pad = !kind.equals("keyboard");
        String action = Input.label("action"), jump = Input.label("jump");
        boolean jumpIsUp = jump.isEmpty() || jump.equalsIgnoreCase("UP");

        String text = new String(file, StandardCharsets.ISO_8859_1);
        String[] pages = text.split("\\[\r\n", -1);
        String web = Input.ownWeb() ? Input.label("web") : "";
        if (!web.isEmpty() && pages.length > 278) {
            for (int i : new int[] {172, 235, 240, 267, 268, 278}) pages[i] = pages[i].replace(String.valueOf(ACTION), web);      // what these teach is the web
        }
        for (int i = 0; i < pages.length; i++) {
            String p = pages[i];
            if (p.indexOf('|') >= 0 && p.indexOf(ACTION) >= 0) pages[i] = help(p, pad, jumpIsUp ? null : jump);
            else if (!jumpIsUp && p.indexOf(UP) >= 0 && p.indexOf(DOWN) < 0) pages[i] = p.replace(String.valueOf(UP), jump);
        }
        text = String.join(END, pages);
        // everywhere ("press (o) to close"): the round button's picture becomes the key's name
        if (!action.isEmpty()) text = text.replace(String.valueOf(ACTION), action);
        return text.getBytes(StandardCharsets.ISO_8859_1);
    }

    /** "up" stays an arrow (the arrow keys work); a letter chosen for it is added: "up/W". */
    private static String withLetters(String head) {
        StringBuilder b = new StringBuilder();
        for (char ch : head.toCharArray()) {
            b.append(ch);
            String action = ch == UP ? "up" : ch == DOWN ? "down" : ch == LEFT ? "left" : ch == RIGHT ? "right" : null;
            if (action == null) continue;
            String key = Keys.name(action);
            if (!key.isEmpty() && !key.equalsIgnoreCase(action)) b.append('/').append(key);
        }
        return b.toString();
    }

    /** jump: the name of the jump key or button, or null when "up" is the jump (original keys). */
    private static String help(String page, boolean pad, String jump) {
        String select = Input.label("select"), pause = Input.label("back"), menuBack = Input.label("menu back");
        String[] lines = page.split("\\|", -1);
        int part = 0;                                              // 0 menus, 1 talk boxes, 2 moving, 3 fighting
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].isEmpty()) { part++; continue; }
            int colon = lines[i].indexOf(':');
            if (colon < 0) continue;                               // a heading
            String head = lines[i].substring(0, colon), rest = lines[i].substring(colon);
            String gap = head.endsWith(" ") ? " " : "";
            boolean jumpLine = part == 2 && jump != null && head.indexOf(UP) >= 0;
            if (head.contains("%3")) {                             // was "Right Softkey": back in menus, pause in the game
                String back = pad && !menuBack.isEmpty() && !menuBack.equals(pause) ? menuBack + " / " + pause : pause;
                if (!back.isEmpty()) head = back + gap;
            } else if (head.indexOf(ACTION) > 0) {                 // was "Left Softkey/OK/5": choose in menus
                String ok = pad ? (jump != null ? jump : String.valueOf(ACTION))
                                : select.isEmpty() ? String.valueOf(ACTION) : select + " / " + ACTION;
                head = ok + gap;
            } else {
                head = head.replaceAll("([\u00B1-\u00B5])/?[24568]", "$1");            // "up/2" -> "up"
                if (jumpLine) head = head.replace(String.valueOf(UP), jump);
                else if (!pad) head = withLetters(head);
            }
            rest = digit(rest, '2', jumpLine ? jump : String.valueOf(UP));
            rest = digit(rest, '8', String.valueOf(DOWN));
            rest = digit(rest, '4', String.valueOf(LEFT));
            rest = digit(rest, '6', String.valueOf(RIGHT));
            rest = digit(rest, '5', String.valueOf(ACTION));
            if (jumpLine && rest.contains("Crawl up when crawling on walls.")) {      // up climbs, not jump
                rest = rest.replace("Crawl up when crawling on walls.", "Jump off a wall when crawling.")
                        + "|" + UP + gap + ": Crawl up when crawling on walls.  Swing higher.";
            }
            lines[i] = head + rest;
            String web = Input.ownWeb() ? Input.label("web") : "";
            String[] says = rest.substring(1).trim().split("(?<=[.!])\\s+");
            if (part == 3 && head.indexOf(ACTION) >= 0 && !web.isEmpty() && says.length == 3) {      // "shoot webballs. Double tap: webline. Melee attacks ...": two buttons now
                lines[i] = head + ": " + says[2] + "|" + web + gap + ": " + says[0] + "  " + says[1];
            }
        }
        String all = String.join("|", lines);
        if (!Options.moves) return all;
        String w = Input.ownWeb() && !Input.label("web").isEmpty() ? Input.label("web") : String.valueOf(ACTION);
        String t = Input.ownWeb() && Input.padShown() && !Input.label("takedown").isEmpty() ? Input.label("takedown") : w;
        return all + "|" + DOWN + " + " + w + ": Slam down on an enemy when in the air.|"
                + DOWN + " + " + t + ": Black suit: ground pound on a dazed enemy in front of you.|"
                + t + ": Under a ceiling with an enemy below: ceiling takedown (red suit) or ceiling smash (black suit).  Red suit: wraps up a dazed enemy in front of you.|"
                + w + ": Catches rockets and bombs that fly at you and sends them back.|"
                + LEFT + " or " + RIGHT + " + " + w + ": Towards a webbed enemy: webs him to the next wall (black suit: smashes him into it).  Away from him: yanks him to you.|"
                + w + " twice, then " + LEFT + " or " + RIGHT + " away from him: Holds a webbed enemy on the web and throws him over your head, onto the ground behind you.|"
                + UP + " + " + w + ": Red suit: hangs a webbed enemy from a street lamp near him."
                + (Input.ownWeb() ? "|Combos: " + ACTION + ACTION + w + " web in the face.  " + ACTION + ACTION + ACTION + w + " to the next wall.  " + ACTION + ACTION + ACTION + ACTION + w + " over the head.|" + Input.label("web") + " and " + Input.label("takedown") + " together, in the air: Black suit: down to the floor, and venom spikes out of it.|" + UP + " + " + Input.label("takedown") + ": Black suit: pulls everyone in and bursts into spikes.|" + LEFT + " or " + RIGHT + " + " + Input.label("takedown") + ": Black suit, when the rage bar is full: blows that hit everyone around you." : "");
    }

    /** A phone digit standing alone ("press 2 again") becomes that button. */
    private static String digit(String s, char digit, String button) {
        return s.replaceAll("(?<![%\\d])" + digit + "(?!\\d)", java.util.regex.Matcher.quoteReplacement(button));
    }
}
