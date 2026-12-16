package pc;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * The cocoon an enemy hangs in. "cocoon.png" in the textures folder is used when it is there
 * (upright, the thread at the top, see-through around it, any size); otherwise this one is drawn.
 */
final class Cocoon {
    private Cocoon() { }

    /** Its size in game pixels. */
    static final int WIDE = 30, HIGH = 62;
    private static final int DETAIL = 4;
    private static BufferedImage picture;
    private static int stamp = -1;

    static synchronized BufferedImage picture() {
        if (picture == null || stamp != Textures.stamp()) {
            stamp = Textures.stamp();
            picture = own();
            if (picture == null) picture = drawn();
        }
        return picture;
    }

    private static BufferedImage own() {
        File f = new File(Textures.folder(), "cocoon.png");
        if (!f.isFile()) return null;
        try {
            BufferedImage in = ImageIO.read(f);
            if (in == null) return null;
            double fit = Math.min(1, Math.min(WIDE * 8.0 / in.getWidth(), HIGH * 8.0 / in.getHeight()));
            int w = Math.max(1, (int) (in.getWidth() * fit)), h = Math.max(1, (int) (in.getHeight() * fit));
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(in, 0, 0, w, h, null);
            g.dispose();
            return out;
        } catch (IOException | RuntimeException e) {
            Home.log("textures: cocoon.png could not be used", e);
            return null;
        }
    }

    /** A swollen bundle of thread: narrow at the top, wide at the shoulders (they hang head down). */
    private static BufferedImage drawn() {
        int w = WIDE * DETAIL, h = HIGH * DETAIL;
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double c = w / 2.0;
        Path2D.Double p = new Path2D.Double();
        p.moveTo(c - 3, 2);
        p.curveTo(c - 10, h * .12, c - w * .30, h * .20, c - w * .36, h * .40);
        p.curveTo(c - w * .48, h * .58, c - w * .46, h * .76, c - w * .30, h * .90);
        p.curveTo(c - w * .16, h * 1.0, c + w * .16, h * 1.0, c + w * .30, h * .90);
        p.curveTo(c + w * .46, h * .76, c + w * .48, h * .58, c + w * .36, h * .40);
        p.curveTo(c + w * .30, h * .20, c + 10, h * .12, c + 3, 2);
        p.closePath();
        g.setPaint(new RadialGradientPaint((float) (c - w * .12), (float) (h * .55), (float) (h * .52), new float[] {0f, .55f, 1f},
                new Color[] {new Color(0xF4F3F0), new Color(0xC9C8CC), new Color(0x77768A)}));
        g.fill(p);
        Shape before = g.getClip();
        g.clip(p);
        Random r = new Random(7);
        for (int i = 0; i < 46; i++) {                                // the threads wound around him
            double y = h * (.06 + .92 * i / 46.0) + r.nextInt(7) - 3, tilt = (i % 2 == 0 ? 1 : -1) * (8 + r.nextInt(20)), sag = 9 + r.nextInt(10);
            Path2D.Double q = new Path2D.Double();
            q.moveTo(0, y - tilt);
            q.quadTo(c, y + sag, w, y + tilt);
            g.setStroke(new BasicStroke(2.6f));
            g.setColor(new Color(70, 68, 92, 105));
            g.translate(0, 2);
            g.draw(q);
            g.translate(0, -2);
            g.setStroke(new BasicStroke(i % 5 == 0 ? 3.4f : 2f));
            g.setColor(new Color(255, 255, 255, i % 5 == 0 ? 235 : 150));
            g.draw(q);
        }
        g.setClip(before);
        g.setStroke(new BasicStroke(3f));
        g.setColor(new Color(0x4A4960));
        g.draw(p);
        g.dispose();
        return im;
    }
}