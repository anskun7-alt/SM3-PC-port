package javax.microedition.lcdui;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.microedition.midlet.MIDlet;
import javax.swing.*;

/** The PC window: scaling, fullscreen and keyboard. */
public final class Window {
    static final int W = 352, H = 416;           // the game's native screen
    static volatile Canvas current;

    private static final BufferedImage back = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
    private static final BufferedImage front = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
    private static final Map<Integer, Integer> held = new HashMap<>();
    private static JFrame frame;
    private static JPanel panel;
    private static boolean fullscreen;

    public static Graphics newGraphics() { return new Graphics(back.createGraphics(), W, H); }

    public static void present() {
        synchronized (front) {
            java.awt.Graphics2D g = front.createGraphics();
            g.drawImage(back, 0, 0, null);
            g.dispose();
        }
        if (panel != null) panel.repaint();
    }

    public static void open(MIDlet game) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            panel = new JPanel() {
                @Override protected void paintComponent(java.awt.Graphics g) {
                    g.setColor(Color.BLACK);
                    g.fillRect(0, 0, getWidth(), getHeight());
                    double fit = Math.min(getWidth() / (double) W, getHeight() / (double) H);
                    // whole-number scaling stays sharp; shrink only if the window is tiny
                    double s = fit >= 1 ? Math.floor(fit) : fit;
                    int w = (int) (W * s), h = (int) (H * s);
                    synchronized (front) {
                        g.drawImage(front, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
                    }
                }
            };
            panel.setPreferredSize(new Dimension(W * 2, H * 2));
            frame = new JFrame("Spider-Man 3");
            frame.setContentPane(panel);
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) {
                    game.quit();
                    System.exit(0);
                }
                @Override public void windowDeactivated(WindowEvent e) { releaseAll(); }
            });
            frame.addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_F11) { toggleFullscreen(); return; }
                    int code = phoneKey(e.getKeyCode());
                    Canvas c = current;
                    if (code == 0 || c == null) return;
                    if (held.put(e.getKeyCode(), code) == null) c.keyPressed(code);
                    else c.keyRepeated(code);
                }
                @Override public void keyReleased(KeyEvent e) {
                    Integer code = held.remove(e.getKeyCode());
                    if (code != null && current != null) current.keyReleased(code);
                }
            });
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    private static void releaseAll() {
        if (current != null) for (int code : held.values()) current.keyReleased(code);
        held.clear();
    }

    private static void toggleFullscreen() {
        releaseAll();
        fullscreen = !fullscreen;
        frame.dispose();
        frame.setUndecorated(fullscreen);
        frame.setExtendedState(fullscreen ? JFrame.MAXIMIZED_BOTH : JFrame.NORMAL);
        GraphicsDevice screen = frame.getGraphicsConfiguration().getDevice();
        screen.setFullScreenWindow(fullscreen ? frame : null);
        if (!fullscreen) { frame.pack(); frame.setLocationRelativeTo(null); }
        frame.setVisible(true);
        frame.requestFocus();
    }

    /** PC key -> the key code the phone would have sent. */
    private static int phoneKey(int k) {
        switch (k) {
            case KeyEvent.VK_UP:    case KeyEvent.VK_W: return -1;
            case KeyEvent.VK_DOWN:  case KeyEvent.VK_S: return -2;
            case KeyEvent.VK_LEFT:  case KeyEvent.VK_A: return -3;
            case KeyEvent.VK_RIGHT: case KeyEvent.VK_D: return -4;
            case KeyEvent.VK_ENTER: case KeyEvent.VK_SPACE: return -5;
            case KeyEvent.VK_Q:     case KeyEvent.VK_F1: return -6;  // left soft key
            case KeyEvent.VK_E:     case KeyEvent.VK_F2: return -7;  // right soft key
            case KeyEvent.VK_BACK_SPACE: return -8;
            case KeyEvent.VK_MINUS: case KeyEvent.VK_MULTIPLY: return '*';
            case KeyEvent.VK_EQUALS: case KeyEvent.VK_DIVIDE: return '#';
            default:
                if (k >= KeyEvent.VK_0 && k <= KeyEvent.VK_9) return '0' + k - KeyEvent.VK_0;
                if (k >= KeyEvent.VK_NUMPAD0 && k <= KeyEvent.VK_NUMPAD9) return '0' + k - KeyEvent.VK_NUMPAD0;
                return 0;
        }
    }
}
