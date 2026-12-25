package pc;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FileDialog;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.concurrent.CountDownLatch;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * The window the program opens with: it shows which game file will be played, lets the player
 * choose it (the phone game's .jar), and starts the game with Play (or Enter).
 */
public final class StartWindow {
    private StartWindow() { }

    public static final int W = 760, H = 400;                        // the shape of the wide main menu picture

    private static final Color TOP = new Color(9, 16, 38), BOTTOM = new Color(24, 52, 110), RED = new Color(200, 24, 30),
            SOFT = new Color(176, 190, 220), GOOD = new Color(120, 220, 140), WARN = new Color(255, 196, 90);

    /** What the window shows; kept apart from the window so it can be drawn without one (checks). */
    public static final class View extends JPanel {
        File game;
        String wrong;                         // what was wrong with the last file chosen
        final JButton choose = button("Choose game file...", false), play = button("Play", true);

        public View(File game) {
            this.game = game;
            setLayout(null);
            setPreferredSize(new Dimension(W, H));
            play.setBounds(W - 300, 262, 300, 34);                                   // as in the game's menu: the rows at the right, under the sign
            choose.setBounds(W - 300, 298, 300, 34);
            add(choose);
            add(play);
            refresh();
        }

        void refresh() {
            play.setEnabled(game != null);
            repaint();
        }

        /** Takes the file when it is the game; else says what is wrong and keeps the one before. */
        public void chosen(File f) {
            String p = GameFile.problem(f);
            if (p == null) { game = f; wrong = null; } else wrong = p;
            refresh();
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            BufferedImage wall = wallpaper();
            if (wall != null) {                                                          // the enhanced game's own main menu: the black suit in the rain
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                double k = Math.max(getWidth() / (double) wall.getWidth(), getHeight() / (double) wall.getHeight());
                int w = (int) Math.ceil(wall.getWidth() * k), h = (int) Math.ceil(wall.getHeight() * k);
                g.drawImage(wall, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
            } else {
                g.setPaint(new GradientPaint(0, 0, Color.BLACK, 0, H, new Color(58, 84, 130)));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Color.WHITE);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD | Font.ITALIC, 38));
                g.drawString("SM3", W - 40 - g.getFontMetrics().stringWidth("SM3"), 150);
            }
            g.setPaint(new GradientPaint(0, H - 130, new Color(0, 0, 0, 0), 0, H - 40, new Color(0, 0, 0, 190)));   // the game's menu grows dark towards the bottom
            g.fillRect(0, H - 130, W, 130);
            g.setColor(Color.BLACK);                                                      // and its bar at the foot: what the keys do
            g.fillRect(0, H - 24, W, 24);
            g.setColor(new Color(255, 255, 255, 70));
            g.fillRect(0, H - 25, W, 1);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            g.setColor(Color.WHITE);
            g.drawString("Enter: Play", 10, H - 8);
            String v = "PC version " + Home.VERSION;
            g.drawString(v, W - 10 - g.getFontMetrics().stringWidth(v), H - 8);

            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD | Font.ITALIC, 12));
            g.setColor(SOFT);
            g.drawString("GAME FILE", 16, H - 92);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            g.setColor(game != null ? Color.WHITE : SOFT);
            String path = game != null ? game.getAbsolutePath() : "No game file chosen yet";
            g.drawString(shorten(path, g.getFontMetrics(), W - 330), 16, H - 74);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            String line1, line2 = "";
            if (wrong != null) {
                g.setColor(WARN);
                line1 = wrong;
                line2 = game != null ? "The file above is still the one that will be played." : "";
            } else if (game == null) {
                g.setColor(WARN);
                line1 = "Choose the Spider-Man 3 phone game: a .jar file (352 x 416 version).";
                line2 = "Put it beside SM3.exe as game.jar and it is found by itself.";
            } else if (!GameFile.usualVersion(game)) {
                g.setColor(WARN);
                line1 = "This is another version of the game than this PC version was made for";
                line2 = "(352 x 416, 1.0.6). It may not work properly.";
            } else {
                g.setColor(GOOD);
                line1 = "Ready to play.";
            }
            g.drawString(shorten(line1, g.getFontMetrics(), W - 330), 16, H - 54);
            g.setColor(SOFT);
            if (!line2.isEmpty()) g.drawString(shorten(line2, g.getFontMetrics(), W - 330), 16, H - 38);
            g.dispose();
        }
    }

    private static BufferedImage wall;
    private static boolean looked;

    /** The wide main menu picture of the enhanced graphics, when the textures folder has one. */
    static BufferedImage wallpaper() {
        if (looked) return wall;
        looked = true;
        try {
            File[] all = Textures.folder().listFiles();
            if (all != null) for (File f : all) {
                String n = f.getName().toLowerCase();
                if (f.isFile() && n.startsWith("main menu") && n.endsWith(".png")) { wall = javax.imageio.ImageIO.read(f); break; }
            }
        } catch (Exception | LinkageError e) { wall = null; }
        return wall;
    }

    /** The path with its middle left out when it is too long for the space. */
    static String shorten(String s, FontMetrics m, int room) {
        if (m.stringWidth(s) <= room) return s;
        int keep = s.length() - 4;
        while (keep > 8) {
            int head = keep / 3;
            String t = s.substring(0, head) + " ... " + s.substring(s.length() - (keep - head));
            if (m.stringWidth(t) <= room) return t;
            keep -= 2;
        }
        return s.substring(0, 8) + " ...";
    }

    /** A button in the window's own look (the main one is red). */
    static JButton button(String text, boolean main) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                boolean on = isEnabled(), over = getModel().isRollover() || isFocusOwner(), down = getModel().isPressed();
                int w = getWidth(), h = getHeight();
                if (over && on) {                                                         // the chosen row: the game's slanted blue bar, out to the edge
                    g.setColor(down ? new Color(8, 50, 130) : new Color(14, 74, 170));
                    g.fillPolygon(new int[] {h / 2 + 20, w, w, 20}, new int[] {2, 2, h - 2, h - 2}, 4);
                }
                g.setFont(getFont());
                FontMetrics m = g.getFontMetrics();
                String text = getText().toUpperCase();
                int tx = w - 16 - m.stringWidth(text), ty = (h + m.getAscent() - m.getDescent()) / 2;
                g.setColor(new Color(0, 0, 0, 170));
                g.drawString(text, tx + 1, ty + 1);
                g.setColor(on ? Color.WHITE : new Color(255, 255, 255, 110));
                g.drawString(text, tx, ty);                g.dispose();
            }
        };
        b.setFont(new Font(Font.SANS_SERIF, Font.BOLD | Font.ITALIC, 17));
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** A picture of the window's contents (used by automated checks: no window is opened). */
    public static BufferedImage picture(File game, File tried) {
        View v = new View(game);
        if (tried != null) v.chosen(tried);
        v.setSize(W, H);
        BufferedImage b = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = b.createGraphics();
        v.paint(g);
        g.dispose();
        return b;
    }

    /**
     * Opens the window and waits. Returns the game file to play (also remembered for the next
     * start), or null when the player closed the window.
     */
    public static File ask(File found) throws Exception {
        File[] result = new File[1];
        CountDownLatch done = new CountDownLatch(1);
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("SM3");
            View view = new View(found);
            BufferedImage icon = GameFile.icon(found);
            if (icon == null) {
                try {
                    File own = new File(Textures.folder(), "icon.png");
                    if (own.isFile()) icon = javax.imageio.ImageIO.read(own);
                } catch (Exception e) {
                    // the usual icon then
                }
            }
            if (icon != null) frame.setIconImage(icon);
            frame.setContentPane(view);
            frame.setResizable(false);
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) { frame.dispose(); done.countDown(); }
            });
            view.choose.addActionListener(e -> {
                FileDialog d = new FileDialog(frame, "Choose the Spider-Man 3 game file (.jar)", FileDialog.LOAD);
                d.setFile("*.jar;*.zip");
                if (view.game != null && view.game.getParentFile() != null) d.setDirectory(view.game.getParentFile().getPath());
                d.setVisible(true);
                if (d.getFile() != null) view.chosen(new File(d.getDirectory(), d.getFile()));
                (view.game != null ? view.play : view.choose).requestFocusInWindow();
            });
            Runnable play = () -> {
                if (view.game == null) return;
                result[0] = view.game;
                frame.dispose();
                done.countDown();
            };
            view.play.addActionListener(e -> play.run());
            view.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "play");
            view.getActionMap().put("play", new javax.swing.AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) {
                    if (view.game != null) play.run(); else view.choose.doClick();
                }
            });
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            (view.game != null ? view.play : view.choose).requestFocusInWindow();
        });
        done.await();
        if (result[0] != null) GameFile.remember(result[0]);
        return result[0];
    }
}