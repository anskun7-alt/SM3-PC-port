package pc;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.awt.image.Raster;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.imageio.ImageIO;

/**
 * Enhanced graphics. The "textures" folder beside the game holds the player's own, more detailed
 * versions of the game's pictures, under the game's file names (RP13_02.png ...). A picture there
 * is shown instead of the game's own when Graphics is set to Enhanced.
 *
 * A file may be any size from the original up, as long as it has the original's shape; it is
 * brought to the size the screen is drawn at (2, 3 or 4 times the original). Larger than 4 times
 * is more than the screen can show and is shrunk. The game recolours some pictures by itself
 * (other colours for enemies, the black suit, the main menu's floor): the same change of colours
 * is made to the enhanced picture.
 *
 * Which of the game's pictures is which is known from pictures.txt (made from the game's own 56
 * pictures when the PC version is built): the game's pictures are told apart by their contents,
 * whatever colours the game gives them.
 */
public final class Textures {
    private Textures() { }

    /** The most detail the screen is ever drawn in. */
    public static final int MOST = 4;

    private static final class Known {
        String name;
        int w, h;
        int[] colours;                    // the picture's own colours, as in the game's file
    }

    private static final Map<Long, Known> byShape = new HashMap<>(), byColour = new HashMap<>();
    private static final Map<String, Known> byName = new HashMap<>();
    private static final Map<String, BufferedImage> files = new HashMap<>();     // loaded, at most MOST times
    private static final Map<String, String> problems = new TreeMap<>();
    private static volatile int stamp = 1;
    private static volatile int usable = -1;
    private static boolean indexRead;

    public static File folder() { return Home.file("textures", "sm3.textures"); }

    /** Changes whenever the folder has been looked through again. */
    public static int stamp() { return stamp; }

    /** How many usable pictures the folder holds (looked up once, and again after {@link #rescan}). */
    public static int count() {
        if (usable < 0) scan();
        return usable;
    }

    /** Looks through the folder afresh (the player may have added pictures). */
    public static synchronized void rescan() {
        files.clear();
        wideLooked = false;
        wideMade = null;
        scan();
        stamp++;
    }

    private static synchronized void index() {
        if (indexRead) return;
        indexRead = true;
        try (InputStream in = Textures.class.getResourceAsStream("pictures.txt")) {
            if (in == null) { Home.log("textures: the list of the game's pictures is missing"); return; }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                String[] p = line.trim().split("\\s+");
                if (p.length < 5 || line.startsWith("#")) continue;
                Known k = new Known();
                k.name = p[0];
                k.w = Integer.parseInt(p[1]);
                k.h = Integer.parseInt(p[2]);
                long shape = Long.parseUnsignedLong(p[3], 16), colour = Long.parseUnsignedLong(p[4], 16);
                if (p.length > 5) {
                    String[] c = p[5].split("\\.");
                    k.colours = new int[c.length];
                    for (int i = 0; i < c.length; i++) k.colours[i] = (int) Long.parseLong(c[i], 16);
                }
                if (shape != 0) byShape.putIfAbsent(shape, k);
                byColour.putIfAbsent(colour, k);
                byName.put(k.name.toLowerCase(), k);
            }
        } catch (IOException | RuntimeException e) {
            Home.log("textures: the list of the game's pictures could not be read", e);
        }
    }

    // ---- telling the game's pictures apart ---------------------------------------------------

    /** A number for a picture's contents that stays the same when only its colours are swapped. */
    public static long shapeKey(BufferedImage b) {
        if (!(b.getColorModel() instanceof IndexColorModel)) return 0;
        Raster r = b.getRaster();
        int w = b.getWidth(), h = b.getHeight();
        long k = start(w, h);
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            r.getSamples(0, y, w, 1, 0, row);
            for (int x = 0; x < w; x++) k = (k ^ row[x]) * 0x100000001B3L;
        }
        return k == 0 ? 1 : k;
    }

    /** A number for a picture's contents, colours included. */
    public static long colourKey(BufferedImage b) {
        int w = b.getWidth(), h = b.getHeight();
        long k = start(w, h);
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            b.getRGB(0, y, w, 1, row, 0, w);
            for (int x = 0; x < w; x++) {
                int c = (row[x] >>> 24) == 0 ? 0 : row[x];
                k = (k ^ (c & 0xFFFF)) * 0x100000001B3L;
                k = (k ^ (c >>> 16)) * 0x100000001B3L;
            }
        }
        return k == 0 ? 1 : k;
    }

    private static long start(int w, int h) {
        long k = 0xCBF29CE484222325L;
        k = (k ^ w) * 0x100000001B3L;
        return (k ^ h) * 0x100000001B3L;
    }

    /** The colours of a picture that keeps a list of them (null for any other picture). */
    public static int[] colours(BufferedImage b) {
        if (!(b.getColorModel() instanceof IndexColorModel)) return null;
        IndexColorModel m = (IndexColorModel) b.getColorModel();
        int[] c = new int[m.getMapSize()];
        m.getRGBs(c);
        return c;
    }

    /** The file name (without .png) of one of the game's pictures, or "" for any other picture. */
    public static String nameOf(BufferedImage game) {
        try {
            index();
            long shape = shapeKey(game);
            Known k = shape == 0 ? null : byShape.get(shape);
            if (k == null) k = byColour.get(colourKey(game));
            return k != null && k.w == game.getWidth() && k.h == game.getHeight() ? k.name : "";
        } catch (RuntimeException e) {
            return "";
        }
    }

    // ---- the folder --------------------------------------------------------------------------

    private static synchronized void scan() {
        index();
        problems.clear();
        present.clear();
        int good = 0;
        File dir = folder();
        File[] list = dir.isDirectory() ? dir.listFiles() : null;
        if (list != null) for (File f : list) {
            String n = f.getName();
            if (!f.isFile() || !n.toLowerCase().endsWith(".png")) continue;
            String base = n.substring(0, n.length() - 4);
            Known k = byName.get(base.toLowerCase());
            if (k == null && base.toLowerCase().startsWith("main menu")) continue;      // the wide main menu, see wideMenu
            if (k == null && base.equalsIgnoreCase("cocoon")) continue;                  // for the new moves, see Cocoon
            if (k == null) {
                problems.put(n, "is not one of the game's pictures (check the file name)");
                continue;
            }
            int[] size = size(f);
            if (size == null) problems.put(n, "could not be opened as a PNG picture");
            else if (wrongShape(size[0], size[1], k)) {
                problems.put(n, "has the wrong size: " + size[0] + " x " + size[1] + ". The game's picture is " + k.w + " x " + k.h
                        + "; use that, or 2, 3 or 4 times that (" + k.w * 4 + " x " + k.h * 4 + " at most)");
            } else {
                good++;
                present.add(k);
                if (size[0] > k.w * MOST) {
                    problems.put(n, "is larger than 4 times the original (" + k.w * 4 + " x " + k.h * 4
                            + "). It is used, made smaller: more than 4 times cannot be shown");
                }
            }
        }
        usable = good;
        writeProblems(dir);
        if (good > 0 && Options.enhanced) warm(new ArrayList<>(present));
    }

    private static final List<Known> present = new ArrayList<>();
    private static Thread warming;

    /** Reads the folder's pictures in the background, so none has to be waited for in mid-game. */
    private static void warm(List<Known> all) {
        if (warming != null && warming.isAlive()) return;
        warming = new Thread(() -> {
            for (Known k : all) {
                try {
                    synchronized (Textures.class) {
                        if (!files.containsKey(k.name)) files.put(k.name, load(k));
                    }
                    Thread.sleep(5);
                } catch (InterruptedException e) {
                    return;
                } catch (RuntimeException | OutOfMemoryError e) {
                    return;
                }
            }
        }, "textures");
        warming.setDaemon(true);
        warming.setPriority(Thread.MIN_PRIORITY);
        warming.start();
    }

    private static boolean wrongShape(int w, int h, Known k) {
        if (w < k.w || h < k.h) return true;
        // the same shape: the height that goes with this width, give or take a pixel of rounding
        double wanted = w * (double) k.h / k.w;
        return Math.abs(wanted - h) > Math.max(1.0, h * 0.01);
    }

    private static int[] size(File f) {
        try (javax.imageio.stream.ImageInputStream in = ImageIO.createImageInputStream(f)) {
            java.util.Iterator<javax.imageio.ImageReader> it = ImageIO.getImageReaders(in);
            if (!it.hasNext()) return null;
            javax.imageio.ImageReader r = it.next();
            try {
                r.setInput(in);
                return new int[] {r.getWidth(0), r.getHeight(0)};
            } finally {
                r.dispose();
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static void writeProblems(File dir) {
        if (!dir.isDirectory()) return;
        File out = new File(dir, "problems.txt");
        try {
            if (problems.isEmpty()) {
                Files.deleteIfExists(out.toPath());
                return;
            }
            List<String> lines = new ArrayList<>();
            lines.add("Enhanced graphics: pictures in this folder that need a look.");
            lines.add("(This file is written again every time the game starts; it goes away when nothing is wrong.)");
            lines.add("");
            for (Map.Entry<String, String> e : problems.entrySet()) lines.add(e.getKey() + "  " + e.getValue() + ".");
            Files.write(out.toPath(), lines, StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException e) {
            // no note then
        }
    }

    // ---- the enhanced picture ------------------------------------------------------------------

    /**
     * The folder's version of one of the game's pictures, exactly scale times the original's
     * size and in the colours the game is showing it in; null when the folder has none.
     */
    public static synchronized BufferedImage enhanced(String name, BufferedImage game, int scale) {
        try {
            index();
            Known k = byName.get(name.toLowerCase());
            if (k == null || count() == 0) return null;
            BufferedImage file = files.get(k.name);
            if (file == null && !files.containsKey(k.name)) {
                file = load(k);
                files.put(k.name, file);
            }
            if (file == null) return null;
            BufferedImage out = resize(file, k.w * scale, k.h * scale);
            int[] now = colours(game);
            if (k.colours != null && now != null && !Arrays.equals(now, k.colours)) out = recolour(out, k.colours, now);
            return keepShape(out, game, scale);
        } catch (RuntimeException | OutOfMemoryError e) {
            Home.log("textures: " + name + " could not be used", e);
            return null;
        }
    }

    private static BufferedImage load(Known k) {
        File f = new File(folder(), k.name + ".png");
        if (!f.isFile()) return null;
        try {
            BufferedImage in = ImageIO.read(f);
            if (in == null || wrongShape(in.getWidth(), in.getHeight(), k)) return null;
            BufferedImage full = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = full.createGraphics();
            g.drawImage(in, 0, 0, null);
            g.dispose();
            if (in.getWidth() > k.w) cleanEdges(full, keyOf(k));
            int w = Math.min(in.getWidth(), k.w * MOST), h = Math.min(in.getHeight(), k.h * MOST);
            return resize(full, w, h);
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /**
     * Nothing of the game's own picture may go missing. A redrawn picture is often a little
     * thinner than the original (thin strokes of letters, dark edges, the middle of a flash) or
     * leaves a gap where two pieces of a sheet meet. Wherever the game's picture is solid and the
     * redrawn one is see-through, the game's own picture shows through from underneath, enlarged
     * smoothly (so the blocky corners of the original stay rounded off). Where the game's picture
     * is see-through nothing is added: the redrawn picture never grows past the original.
     *
     * One thing is left as redrawn: an edge shade of quite another colour than the redrawn shape
     * beside it (the dark rim of the menu letters). Put back, it would sit as dark smudges around
     * a clean new edge.
     */
    static BufferedImage keepShape(BufferedImage big, BufferedImage game, int s) {
        int gw = game.getWidth(), gh = game.getHeight(), w = big.getWidth(), h = big.getHeight();
        if (s < 2 || w != gw * s || h != gh * s) return big;
        int[] g = game.getRGB(0, 0, gw, gh, null, 0, gw);
        int[] p = big.getRGB(0, 0, w, h, null, 0, w);
        int[] drawn = p.clone();
        boolean changed = false;
        for (int y = 0; y < h; y++) {
            int gy = y / s;
            double v = (y + 0.5) / s - 0.5;
            int y0 = (int) Math.floor(v);
            double fy = v - y0;
            for (int x = 0; x < w; x++) {
                int i = y * w + x, a = p[i] >>> 24;
                if (a >= 250 || (g[gy * gw + x / s] >>> 24) < 128) continue;
                double u = (x + 0.5) / s - 0.5;
                int x0 = (int) Math.floor(u);
                double fx = u - x0, sa = 0, sr = 0, sg = 0, sb = 0;
                for (int j = 0; j < 4; j++) {
                    double weight = ((j & 1) == 0 ? 1 - fx : fx) * ((j >> 1) == 0 ? 1 - fy : fy);
                    int xx = Math.max(0, Math.min(gw - 1, x0 + (j & 1))), yy = Math.max(0, Math.min(gh - 1, y0 + (j >> 1)));
                    int q = g[yy * gw + xx];
                    double qa = (q >>> 24) / 255.0 * weight;
                    sa += qa; sr += ((q >> 16) & 255) * qa; sg += ((q >> 8) & 255) * qa; sb += (q & 255) * qa;
                }
                double under = Math.max(0, Math.min(1, (sa - 0.5) * 4 + 0.5));      // a short, smooth edge
                if (under < 0.02) continue;
                // the redrawn shape close by: is this the same thing grown thinner, or another shade?
                long nr = 0, ng = 0, nb = 0, n = 0;
                for (int yy = Math.max(0, y - s); yy <= Math.min(h - 1, y + s); yy++) {
                    int row = yy * w;
                    for (int xx = Math.max(0, x - s); xx <= Math.min(w - 1, x + s); xx++) {
                        int q = drawn[row + xx];
                        if ((q >>> 24) < 200) continue;
                        nr += (q >> 16) & 255; ng += (q >> 8) & 255; nb += q & 255; n++;
                    }
                }
                if (n > 0) {
                    double far = Math.max(Math.abs(sr / sa - nr / (double) n),
                            Math.max(Math.abs(sg / sa - ng / (double) n), Math.abs(sb / sa - nb / (double) n)));
                    if (far > 64) continue;
                }
                double top = a / 255.0, both = top + under * (1 - top), low = under * (1 - top);
                int r = clamp(Math.round((((p[i] >> 16) & 255) * top + sr / sa * low) / both));
                int gr = clamp(Math.round((((p[i] >> 8) & 255) * top + sg / sa * low) / both));
                int b = clamp(Math.round(((p[i] & 255) * top + sb / sa * low) / both));
                p[i] = (clamp(Math.round(both * 255)) << 24) | (r << 16) | (gr << 8) | b;
                changed = true;
            }
        }
        if (!changed) return big;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, w, h, p, 0, w);
        return out;
    }

    /** The colour the game's file keeps under its see-through parts (bright pink in most), or -1. */
    private static int keyOf(Known k) {
        if (k.colours != null) for (int c : k.colours) if ((c >>> 24) == 0) return c & 0xFFFFFF;
        return -1;
    }

    /**
     * A redrawn picture is soft where a shape ends: its edge fades out over a few pixels. Tools
     * that enlarge pictures fade the colour as well, towards the colour the game's file keeps
     * under its see-through parts (bright pink), which shows as a pink line around every shape.
     * Here that colour is taken back out of the fading pixels, the fade is made shorter (so a
     * neighbouring shape on the sheet does not reach into this one), and the see-through pixels
     * next to a shape get the shape's colour, so nothing pink can come back when the picture is
     * later made smaller.
     */
    static void cleanEdges(BufferedImage img, int key) {
        int w = img.getWidth(), h = img.getHeight();
        int[] p = img.getRGB(0, 0, w, h, null, 0, w);
        boolean soft = false;
        for (int c : p) { int a = c >>> 24; if (a != 0 && a != 255) { soft = true; break; } }
        int solid = key >= 0 ? 128 : 250;          // from here up a pixel's colour can be trusted
        int kr = (key >> 16) & 255, kg = (key >> 8) & 255, kb = key & 255;
        if (soft && key >= 0) {
            for (int i = 0; i < p.length; i++) {
                int a = p[i] >>> 24;
                if (a == 0 || a == 255) continue;
                double t = Math.max(a, 64) / 255.0, back = 1 - t;       // shown colour = t x own + (1 - t) x key
                int r = clamp(Math.round((((p[i] >> 16) & 255) - back * kr) / t));
                int g = clamp(Math.round((((p[i] >> 8) & 255) - back * kg) / t));
                int b = clamp(Math.round(((p[i] & 255) - back * kb) / t));
                p[i] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }
        // soft and see-through pixels take the colour of the solid pixels around them (those were
        // never mixed with the key colour); where none is near, of the half-solid ones
        int[] out = p.clone();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x, a = p[i] >>> 24;
                if (a >= 250) continue;
                long sr = 0, sg = 0, sb = 0, n = 0, hr = 0, hg = 0, hb = 0, hn = 0;
                for (int yy = Math.max(0, y - 3); yy <= Math.min(h - 1, y + 3); yy++) {
                    int row = yy * w;
                    for (int xx = Math.max(0, x - 3); xx <= Math.min(w - 1, x + 3); xx++) {
                        int q = p[row + xx], qa = q >>> 24;
                        if (qa >= 250) {
                            int far = Math.max(Math.abs(xx - x), Math.abs(yy - y)), weight = 4 - far;
                            sr += ((q >> 16) & 255) * weight; sg += ((q >> 8) & 255) * weight; sb += (q & 255) * weight; n += weight;
                        } else if (qa >= solid && Math.abs(xx - x) <= 2 && Math.abs(yy - y) <= 2) {
                            hr += ((q >> 16) & 255) * qa; hg += ((q >> 8) & 255) * qa; hb += (q & 255) * qa; hn += qa;
                        }
                    }
                }
                if (n > 0) out[i] = (a << 24) | ((int) (sr / n) << 16) | ((int) (sg / n) << 8) | (int) (sb / n);
                else if (hn > 0 && a < solid) out[i] = (a << 24) | ((int) (hr / hn) << 16) | ((int) (hg / hn) << 8) | (int) (hb / hn);
                else if (a == 0) out[i] = 0;
            }
        }
        // a shorter fade: nearly gone becomes gone, nearly solid becomes solid
        if (soft) {
            for (int i = 0; i < out.length; i++) {
                int a = out[i] >>> 24;
                if (a == 0 || a == 255) continue;
                int now = Math.max(0, Math.min(255, (a - 48) * 255 / 128));
                out[i] = (now << 24) | (out[i] & 0xFFFFFF);
            }
        }
        img.setRGB(0, 0, w, h, out, 0, w);
    }

    private static int clamp(long v) { return (int) Math.max(0, Math.min(255, v)); }

    // ---- the wide main menu ---------------------------------------------------------------------

    private static BufferedImage wideFile, wideMade;
    private static boolean wideLooked;
    private static int wideW, wideScale;

    /**
     * The player's own wide main menu: a file in the folder whose name starts with "main menu"
     * (the one made beside the game's pictures is 740 x 390 game pixels, drawn 4 times larger).
     * Its middle is the game's menu picture. Returns it for a screen "w" game pixels wide and "h"
     * high at "scale", or null when there is no such file or the screen is wider than it shows.
     */
    public static synchronized BufferedImage wideMenu(int w, int h, int scale) {
        try {
            if (!wideLooked) {
                wideLooked = true;
                wideFile = null;
                File[] list = folder().isDirectory() ? folder().listFiles() : null;
                if (list != null) for (File f : list) {
                    String n = f.getName().toLowerCase();
                    if (f.isFile() && n.startsWith("main menu") && n.endsWith(".png")) { wideFile = ImageIO.read(f); break; }
                }
            }
            if (wideFile == null) return null;
            if (wideMade != null && wideW == w && wideScale == scale) return wideMade;
            double shows = wideFile.getWidth() * (double) h / wideFile.getHeight();      // game pixels across
            if (w > shows + 1) return null;
            int cut = (int) Math.min(wideFile.getWidth(), Math.round(wideFile.getWidth() * w / shows));
            BufferedImage part = wideFile.getSubimage((wideFile.getWidth() - cut) / 2, 0, cut, wideFile.getHeight());
            wideMade = resize(part, w * scale, h * scale);
            wideW = w;
            wideScale = scale;
            return wideMade;
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            Home.log("textures: the wide main menu picture could not be used", e);
            wideFile = null;
            return null;
        }
    }

    /** A copy of exactly w x h, with see-through parts kept see-through. */
    private static BufferedImage resize(BufferedImage in, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        if (in.getWidth() == w && in.getHeight() == h) {
            Graphics2D g = out.createGraphics();
            g.drawImage(in, 0, 0, null);
            g.dispose();
            return out;
        }
        BufferedImage from = in;
        // going down a lot: halve first, so no detail is simply skipped
        while (from.getWidth() >= 2 * w && from.getHeight() >= 2 * h) {
            BufferedImage half = new BufferedImage(from.getWidth() / 2, from.getHeight() / 2, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = half.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(from, 0, 0, half.getWidth(), half.getHeight(), null);
            g.dispose();
            from = half;
        }
        Graphics2D g = out.createGraphics();
        boolean whole = w % from.getWidth() == 0 && h % from.getHeight() == 0;      // 2x file shown at 4x: keep it crisp
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, whole
                ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(from, 0, 0, w, h, null);
        g.dispose();
        // edges of see-through parts stay clean: nearly see-through becomes fully see-through
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            out.getRGB(0, y, w, 1, row, 0, w);
            boolean changed = false;
            for (int x = 0; x < w; x++) {
                int a = row[x] >>> 24;
                if (a != 0 && a < 40) { row[x] = 0; changed = true; }
            }
            if (changed) out.setRGB(0, y, w, 1, row, 0, w);
        }
        return out;
    }

    /**
     * The game swapped this picture's colours ("was" -> "now", colour by colour). Every pixel of
     * the enhanced picture gets the change of the original colour it is closest to, so its
     * extra shading stays.
     */
    private static BufferedImage recolour(BufferedImage in, int[] was, int[] now) {
        int n = Math.min(was.length, now.length);
        int[] dr = new int[n], dg = new int[n], db = new int[n];
        boolean any = false;
        for (int i = 0; i < n; i++) {
            dr[i] = ((now[i] >> 16) & 255) - ((was[i] >> 16) & 255);
            dg[i] = ((now[i] >> 8) & 255) - ((was[i] >> 8) & 255);
            db[i] = (now[i] & 255) - (was[i] & 255);
            if ((was[i] >>> 24) != 0 && (dr[i] | dg[i] | db[i]) != 0) any = true;
        }
        if (!any) return in;
        // the closest original colour for every colour, in steps of 8 (32 x 32 x 32)
        byte[] closest = new byte[32768];
        for (int c = 0; c < 32768; c++) {
            int r = ((c >> 10) & 31) * 8 + 4, g = ((c >> 5) & 31) * 8 + 4, b = (c & 31) * 8 + 4, best = 0;
            long least = Long.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                if ((was[i] >>> 24) == 0) continue;
                long x = r - ((was[i] >> 16) & 255), y = g - ((was[i] >> 8) & 255), z = b - (was[i] & 255);
                long d = x * x + y * y + z * z;
                if (d < least) { least = d; best = i; }
            }
            closest[c] = (byte) best;
        }
        int w = in.getWidth(), h = in.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            in.getRGB(0, y, w, 1, row, 0, w);
            for (int x = 0; x < w; x++) {
                int p = row[x];
                if ((p >>> 24) == 0) continue;
                int r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
                int i = closest[((r >> 3) << 10) | ((g >> 3) << 5) | (b >> 3)] & 255;
                if (i >= n) continue;
                r = Math.max(0, Math.min(255, r + dr[i]));
                g = Math.max(0, Math.min(255, g + dg[i]));
                b = Math.max(0, Math.min(255, b + db[i]));
                row[x] = (p & 0xFF000000) | (r << 16) | (g << 8) | b;
            }
            out.setRGB(0, y, w, 1, row, 0, w);
        }
        return out;
    }

    /** One line of pictures.txt for one of the game's pictures (used when the PC version is built). */
    public static String describe(String name, BufferedImage b) {
        StringBuilder s = new StringBuilder(name).append(' ').append(b.getWidth()).append(' ').append(b.getHeight())
                .append(' ').append(Long.toHexString(shapeKey(b))).append(' ').append(Long.toHexString(colourKey(b)));
        int[] c = colours(b);
        if (c != null) {
            s.append(' ');
            for (int i = 0; i < c.length; i++) s.append(i == 0 ? "" : ".").append(Integer.toHexString(c[i]));
        }
        return s.toString();
    }

    /** Makes pictures.txt: java pc.Textures <folder of the game's pictures> <pictures.txt>. */
    public static void main(String[] a) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("# The game's own pictures: name, width, height, contents (colours aside), contents, colours.");
        File[] list = new File(a[0]).listFiles();
        if (list == null) throw new IOException("no folder " + a[0]);
        Arrays.sort(list);
        for (File f : list) {
            String n = f.getName();
            if (!n.toLowerCase().endsWith(".png")) continue;
            BufferedImage b = ImageIO.read(f);
            if (b != null) lines.add(describe(n.substring(0, n.length() - 4), b));
        }
        Files.write(new File(a[1]).toPath(), lines, StandardCharsets.UTF_8);
        System.out.println((lines.size() - 1) + " pictures listed");
    }
}
