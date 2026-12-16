package pc;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * The cocoon an enemy hangs in. "cocoon.png" in the textures folder is used when it is there
 * (upright, the thread at the top, see-through around it, any size); otherwise the game's own threads are drawn around him (see Webs).
 */
final class Cocoon {
    private Cocoon() { }

    /** Its size in game pixels. */
    static final int WIDE = 30, HIGH = 62;
    private static final int DETAIL = 4;
    private static BufferedImage picture;
    private static int stamp = -1;

    static synchronized BufferedImage picture() {
        if (stamp != Textures.stamp()) {
            stamp = Textures.stamp();
            picture = own();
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

}
