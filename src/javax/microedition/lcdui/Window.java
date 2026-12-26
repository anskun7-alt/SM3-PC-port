package javax.microedition.lcdui;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.imageio.ImageIO;
import javax.microedition.midlet.MIDlet;
import javax.swing.*;

/** The PC window: picture shape, size, full screen, and the keyboard. */
public final class Window {
    /** The phone's own screen. The height never changes; the width can grow for wide monitors. */
    public static final int ORIGINAL_W = 352, H = 416, WIDEST = 1000;

    static int W = ORIGINAL_W;                    // the game's screen width in this run
    static volatile Canvas current;

    /** The game's screen object (null until the game has shown one). */
    public static Canvas canvas() { return current; }

    private static final Object lock = new Object();
    private static int scale = 1;                 // real pixels for one game pixel (more than 1: enhanced graphics)
    private static BufferedImage back = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
    private static BufferedImage front = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
    // three finished pictures take turns: one is shown, one may still be on its way into the window, one is being
    // finished. So neither the game nor the window ever waits for the other.
    private static BufferedImage spare, third, painting;
    private static final Enlarge enlarge = new Enlarge();
    private static int autoScale = Math.max(1, Math.min(pc.Textures.MOST, Integer.getInteger("sm3.detail", 2)));
    private static JFrame frame;
    private static JPanel panel;
    private static boolean fullscreen;
    private static volatile boolean inFront = true;
    private static volatile long quietUntil;      // the window is being rebuilt: its own comings and goings do not count

    /**
     * The game width for a picture shape: "auto" (this monitor), "original", a shape such as
     * "16:9", or a plain number of game pixels.
     */
    public static int widthFor(String mode) {
        mode = mode == null ? "auto" : mode.trim().toLowerCase();
        if (mode.equals("original") || mode.equals("phone")) return ORIGINAL_W;
        try {
            if (mode.matches("\\d+")) return limit(Integer.parseInt(mode));
            double shape;
            if (mode.matches("\\d+(\\.\\d+)?[:x/]\\d+(\\.\\d+)?")) {
                String[] p = mode.split("[:x/]");
                shape = Double.parseDouble(p[0]) / Double.parseDouble(p[1]);
            } else {
                if (GraphicsEnvironment.isHeadless()) return ORIGINAL_W;
                DisplayMode m = GraphicsEnvironment.getLocalGraphicsEnvironment()
                        .getDefaultScreenDevice().getDisplayMode();
                shape = m.getWidth() / (double) m.getHeight();
            }
            return limit((int) Math.round(H * shape));
        } catch (RuntimeException e) {
            return ORIGINAL_W;
        }
    }

    /** Never narrower than the phone, never absurdly wide, always an even number. */
    private static int limit(int w) {
        return Math.max(ORIGINAL_W, Math.min(WIDEST, (w + 1) / 2 * 2));
    }

    /** Call once, before the game starts. */
    public static void setWidth(int w) {
        synchronized (lock) {
            W = limit(w);
            scale = 1;
            back = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
            front = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
            spare = third = null;
        }
    }

    public static int width() { return W; }

    /** Wide screens only: told where the menu's right edge is (set by the launcher). */
    public static java.util.function.IntConsumer menuEdge = x -> { };

    /** Enhanced graphics: the screen is drawn with 2 to 4 times the pixels each way. */
    private static int wantedScale() {
        if (!pc.Options.enhanced || pc.Textures.count() == 0) return 1;
        int d = pc.Options.detail;
        return d >= 1 ? Math.min(pc.Textures.MOST, d) : autoScale;
    }

    /** Called by the game once for every frame it draws. */
    public static Graphics newGraphics() {
        if (W != ORIGINAL_W) menuEdge.accept(W);
        pc.PcMenu.before();                       // the PC settings live in the game's own menus
        pc.Input.frame();
        int want = wantedScale();
        synchronized (lock) {
            if (want != scale) {
                scale = want;
                back = new BufferedImage(W * want, H * want, BufferedImage.TYPE_INT_RGB);
                front = new BufferedImage(W * want, H * want, BufferedImage.TYPE_INT_RGB);
                spare = third = null;
            }
            return new Graphics(back.createGraphics(), W, H, scale, back);
        }
    }

    /** Pictures shown so far (used by automated checks to measure the pace). */
    public static volatile int frames;

    public static void present() {
        frames++;
        if (pc.PcMenu.active()) {
            java.awt.Graphics2D g2 = back.createGraphics();
            try { pc.PcMenu.after(new Graphics(g2, W, H, scale, back)); } finally { g2.dispose(); }
        }
        // a new move: its web and dust go on a copy, so the game's own picture stays as it drew it
        boolean move = pc.Moves.drawing(), buttons = pc.Prompts.drawing();
        BufferedImage next = free();
        Enlarge.copy(back, next);
        java.awt.Graphics2D g = next.createGraphics();
        if (move) pc.Moves.draw(new Graphics(g, W, H, scale, next));
        g.dispose();
        if (pc.Hud.drawing()) {
            g = next.createGraphics();
            pc.Hud.draw(new Graphics(g, W, H, scale, next));
            g.dispose();
        }
        if (buttons) {
            g = next.createGraphics();
            pc.Prompts.draw(new Graphics(g, W, H, scale, next));
            g.dispose();
        }
        pc.Prompts.giveBack();
        pc.Moves.drawn();
        if (pc.Moves.after != null) pc.Moves.after.run();
        pc.Pace.at(3);
        pc.GameLoader.beat();                     // the picture is done: it is shown exactly on its sixtieth
        synchronized (lock) {
            if (next == spare) spare = front; else third = front;
            front = next;
        }
        showNow();
        pc.Pace.at(0);
    }

    /** A picture to finish the next one in: neither the one shown nor the one on its way into the window. */
    private static BufferedImage free() {
        synchronized (lock) {
            int w = back.getWidth(), h = back.getHeight();
            if (spare == null || spare.getWidth() != w || spare.getHeight() != h) spare = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            if (spare != painting) return spare;
            if (third == null || third.getWidth() != w || third.getHeight() != h) third = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            return third;
        }
    }

    private static volatile String note;
    private static volatile long noteUntil;

    /**
     * For whoever makes the enhanced pictures (Ctrl+Alt+P, not in any menu): flips between the
     * enhanced and the original graphics at once, to compare them on the same spot. The choice
     * in Settings is not changed by it: nothing is saved.
     */
    public static void compareGraphics() {
        pc.Options.enhanced = !pc.Options.enhanced;
        note = !pc.Options.enhanced ? "ORIGINAL"
                : pc.Textures.count() == 0 ? "ENHANCED: no pictures in the textures folder" : "ENHANCED";
        noteUntil = System.currentTimeMillis() + 1500;
        if (panel != null) panel.repaint();
    }

    /** A short word in the corner of the window (which graphics are showing). */
    static void paintNote(java.awt.Graphics2D g, int pw, int ph) {
        String say = System.currentTimeMillis() > noteUntil ? null : note;
        if (say == null && pc.Pace.shown) say = pc.Pace.line();
        if (say == null) return;
        int size = Math.max(14, ph / 34);
        g.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, size));
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = g.getFontMetrics().stringWidth(say), pad = size / 2;
        g.setColor(new Color(0, 0, 0, 190));
        g.fillRect(pad, pad, w + 2 * pad, size + pad);
        g.setColor(Color.WHITE);
        g.drawString(say, 2 * pad, pad + size);
    }

    /** A copy of the picture the player sees now (used by automated checks, and by F12). */
    public static BufferedImage snapshot() {
        synchronized (lock) {
            BufferedImage copy = new BufferedImage(front.getWidth(), front.getHeight(), BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = copy.createGraphics();
            g.drawImage(front, 0, 0, null);
            g.dispose();
            return copy;
        }
    }

    /** Presses or releases one of the phone's buttons in the game. */
    public static void key(int phoneKey, boolean down) {
        Canvas c = current;
        if (c == null) return;
        if (down) c.keyPressed(phoneKey); else c.keyReleased(phoneKey);
    }

    /** A PC key went down or up (also used by automated checks, to press keys without a keyboard). */
    public static void pcKey(int pcKey, boolean down) { pc.Input.key(pcKey, down); }

    public static void repaint() {
        if (panel != null) panel.repaint();
    }

    /**
     * Draws the game picture as large as fits in pw x ph real pixels, keeping its shape.
     * Sharp: a whole-number size is drawn as it is; any other size is first enlarged by the next
     * whole number and then smoothed down, so pixels stay crisp and even instead of ragged.
     * Soft: simply smoothed.
     */
    static void paintScaled(java.awt.Graphics2D g, int pw, int ph) {
        double fit = Math.min(pw / (double) W, ph / (double) H);
        if (fit <= 0) return;
        if (fit >= 1 && Math.abs(fit - Math.rint(fit)) < 0.01) fit = Math.rint(fit);
        int w = Math.min(pw, (int) Math.round(W * fit)), h = Math.min(ph, (int) Math.round(H * fit));
        int x = (pw - w) / 2, y = (ph - h) / 2;
        BufferedImage pic;
        synchronized (lock) { pic = painting = front; }
        try {
            double f = w / (double) pic.getWidth();                 // how much the stored picture grows
            boolean whole = f >= 1 && Math.abs(f - Math.rint(f)) < 0.004;
            int times = !pc.Options.sharp || f < 1 ? 1 : whole ? (int) Math.rint(f) : (int) Math.ceil(f);
            BufferedImage large = enlarge.to(pic, w, h, times);
            java.awt.Graphics2D l = large.createGraphics();
            paintNote(l, w, h);
            l.dispose();
            g.drawImage(large, x, y, null);
            // only what the picture leaves free is black: the picture itself never flickers
            g.setColor(Color.BLACK);
            if (y > 0) g.fillRect(0, 0, pw, y);
            if (y + h < ph) g.fillRect(0, y + h, pw, ph - y - h);
            if (x > 0) g.fillRect(0, y, x, h);
            if (x + w < pw) g.fillRect(x + w, y, pw - x - w, h);
        } finally {
            synchronized (lock) { painting = null; }
        }
    }

    private static void fill(java.awt.Graphics g0, JPanel panel) {
            // work in real screen pixels, also when Windows display scaling is 125% / 150%
            long from = System.nanoTime();
            java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
            AffineTransform t = g.getTransform();
            int pw = (int) Math.round(panel.getWidth() * t.getScaleX());
            int ph = (int) Math.round(panel.getHeight() * t.getScaleY());
            g.setTransform(AffineTransform.getTranslateInstance(
                    t.getTranslateX(), t.getTranslateY()));
            paintScaled(g, pw, ph);
            g.dispose();
            pc.Pace.painted(from);
    }

    private static final java.util.concurrent.atomic.AtomicBoolean asked = new java.util.concurrent.atomic.AtomicBoolean();

    /** The new picture goes straight into the window: Swing's own way makes one more copy of it first, and takes its time. */
    private static void showNow() {
        if (panel == null || !asked.compareAndSet(false, true)) return;
        SwingUtilities.invokeLater(() -> {
            asked.set(false);
            java.awt.Graphics g = panel.isShowing() ? panel.getGraphics() : null;
            if (g == null) return;
            try { fill(g, panel); } finally { g.dispose(); }
        });
    }

    public static void open(MIDlet game) throws Exception {
        pc.Pace.steady();
        SwingUtilities.invokeAndWait(() -> {
            panel = new JPanel() {
                @Override protected void paintComponent(java.awt.Graphics g0) { Window.fill(g0, this); }
            };
            panel.setBackground(Color.BLACK);
            panel.setPreferredSize(windowSize(null));
            frame = new JFrame("SM3");
            try (java.io.InputStream in = pc.Home.gameResource("icon.png")) {
                if (in != null) frame.setIconImage(ImageIO.read(in));
            } catch (java.io.IOException | RuntimeException e) {
                // the usual icon then
            }
            frame.setContentPane(panel);
            frame.setBackground(Color.BLACK);
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) {
                    try { game.quit(); } catch (RuntimeException | Error ignored) { }
                    System.exit(0);
                }
                // another window comes in front: the game pauses itself, as for a phone call
                @Override public void windowDeactivated(WindowEvent e) { inFront(false); }
                @Override public void windowActivated(WindowEvent e) { inFront(true); }
                @Override public void windowIconified(WindowEvent e) { inFront(false); }
                @Override public void windowDeiconified(WindowEvent e) { inFront(true); }
            });
            frame.addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent e) {
                    int k = e.getKeyCode();
                    if (k == KeyEvent.VK_F11 || (k == KeyEvent.VK_ENTER && e.isAltDown())) {
                        setFullscreen(!fullscreen);
                        return;
                    }
                    if (k == KeyEvent.VK_F10) { pc.Pace.shown = !pc.Pace.shown; e.consume(); return; }
                    if (k == KeyEvent.VK_F12) { savePicture(); return; }
                    if (k == KeyEvent.VK_P && e.isControlDown() && e.isAltDown()) { compareGraphics(); return; }
                    if (k == KeyEvent.VK_T && e.isControlDown() && e.isShiftDown()) { pc.Input.secret(); return; }
                    if (pc.Tester.key(k)) return;
                    if (e.isAltDown() && k != KeyEvent.VK_ALT) return;          // Alt+Tab and friends are Windows' own
                    pc.Held.heard(k, true);
                    pc.Input.key(k, true);
                }
                @Override public void keyReleased(KeyEvent e) {
                    pc.Held.heard(e.getKeyCode(), false);
                    pc.Input.key(e.getKeyCode(), false);
                }
            });
            frame.setFocusTraversalKeysEnabled(false);                          // Tab is a key like any other
            GraphicsConfiguration gc = frame.getGraphicsConfiguration();
            if (gc != null && pc.Options.detail == 0 && System.getProperty("sm3.detail") == null) {
                double real = gc.getBounds().height * gc.getDefaultTransform().getScaleY();
                autoScale = (int) Math.max(2, Math.min(pc.Textures.MOST, Math.ceil(real / H - 0.05)));
            }
            frame.pack();
            frame.setLocationRelativeTo(null);
            quietUntil = System.currentTimeMillis() + 1500;
            frame.setVisible(true);
            if (pc.Options.fullScreen) toggleFullscreen();        // as it was left last time
        });
    }

    /**
     * The window's size for the size chosen in the options: "fit" is the largest whole-number
     * enlargement that leaves room for the taskbar and title bar; 1280x720 and the like are that
     * many real pixels (never more than the monitor has room for).
     */
    private static Dimension windowSize(GraphicsConfiguration of) {
        GraphicsConfiguration gc = of != null ? of : GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice().getDefaultConfiguration();
        AffineTransform t = gc.getDefaultTransform();
        double realW = gc.getBounds().width * t.getScaleX();
        double realH = gc.getBounds().height * t.getScaleY();
        double roomW = realW * 0.96, roomH = realH * 0.88;
        String size = pc.Options.window;
        if (size.matches("\\d+x\\d+")) {
            String[] p = size.split("x");
            double w = Integer.parseInt(p[0]), h = Integer.parseInt(p[1]);
            double shrink = Math.min(1.0, Math.min(roomW / w, roomH / h));
            return new Dimension((int) Math.ceil(w * shrink / t.getScaleX()), (int) Math.ceil(h * shrink / t.getScaleY()));
        }
        int times = (int) Math.max(1, Math.floor(Math.min(roomW / W, roomH / H)));
        return new Dimension((int) Math.ceil(W * times / t.getScaleX()),
                (int) Math.ceil(H * times / t.getScaleY()));
    }

    /** The window takes the size chosen in the options (not while it is full screen). */
    public static void resize() {
        if (frame == null) return;
        SwingUtilities.invokeLater(() -> {
            if (fullscreen) return;
            GraphicsConfiguration gc = frame.getGraphicsConfiguration();
            panel.setPreferredSize(windowSize(gc));
            frame.pack();
            Rectangle b = gc.getBounds();
            frame.setLocation(b.x + Math.max(0, (b.width - frame.getWidth()) / 2), b.y + Math.max(0, (b.height - frame.getHeight()) / 2));
        });
    }

    /**
     * The window went behind another, or came back. Behind: every key is let go and the game is
     * told it is hidden, which makes it stop its sound and pause itself (as for a phone call).
     * Also used by automated checks.
     */
    public static void inFront(boolean now) {
        pc.Input.releaseAll();                    // a key let go while another window has the keyboard is never heard
        if (System.currentTimeMillis() < quietUntil) return;
        Canvas c = current;
        if (c == null || now == inFront) return;
        inFront = now;
        try {
            if (now) { c.shown = true; c.showNotify(); }
            else { c.hideNotify(); c.shown = false; }
        } catch (RuntimeException e) {
            c.shown = true;
        }
    }

    /** Full screen on or off, remembered for the next start (also F11 and Alt+Enter). */
    public static void setFullscreen(boolean on) {
        pc.Options.fullScreen = on;
        pc.Options.save();
        if (frame == null || on == fullscreen) return;
        if (SwingUtilities.isEventDispatchThread()) toggleFullscreen();
        else SwingUtilities.invokeLater(() -> { if (pc.Options.fullScreen != fullscreen) toggleFullscreen(); });
    }

    private static void toggleFullscreen() {
        quietUntil = System.currentTimeMillis() + 1500;
        pc.Input.releaseAll();
        fullscreen = !fullscreen;
        GraphicsDevice screen = frame.getGraphicsConfiguration().getDevice();   // the monitor the window is on
        frame.dispose();
        frame.setUndecorated(fullscreen);
        frame.setExtendedState(fullscreen ? JFrame.MAXIMIZED_BOTH : JFrame.NORMAL);
        screen.setFullScreenWindow(fullscreen ? frame : null);
        if (!fullscreen) {
            panel.setPreferredSize(windowSize(screen.getDefaultConfiguration()));
            frame.pack();
            frame.setLocationRelativeTo(null);
        }
        // full screen: no mouse pointer over the game
        panel.setCursor(fullscreen ? Toolkit.getDefaultToolkit().createCustomCursor(
                new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), new Point(0, 0), "none") : Cursor.getDefaultCursor());
        frame.setVisible(true);
        frame.requestFocus();
    }

    /** F12: the picture on screen is saved as a PNG file in the "screenshots" folder beside the game. */
    private static void savePicture() {
        BufferedImage pic = snapshot();
        Thread t = new Thread(() -> {
            try {
                File dir = new File(pc.Home.dir(), "screenshots");
                dir.mkdirs();
                String name = "SM3 " + new SimpleDateFormat("yyyy-MM-dd HH.mm.ss").format(new Date());
                File f = new File(dir, name + ".png");
                for (int n = 2; f.exists(); n++) f = new File(dir, name + " (" + n + ").png");
                ImageIO.write(pic, "png", f);
            } catch (java.io.IOException | RuntimeException e) {
                pc.Home.log("screenshot: could not be saved", e);
            }
        }, "screenshot");
        t.setDaemon(true);
        t.start();
    }
}
