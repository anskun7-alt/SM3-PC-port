package pc;

import java.awt.image.BufferedImage;

/**
 * The main menu picture is exactly one phone screen wide (352). On a wide screen this makes a
 * picture as wide as the screen from it: the original stays sharp in the middle, and at both
 * sides the scene carries on, out of focus and falling into shadow, so there are no black bars.
 */
public final class WideMenu {
    private WideMenu() { }

    private static BufferedImage from, made;
    private static int madeWidth;

    /** The wide picture for this menu picture (made once and kept). */
    public static synchronized BufferedImage of(BufferedImage art, int width) {
        if (made == null || from != art || madeWidth != width) {
            made = build(art, width);
            from = art;
            madeWidth = width;
        }
        return made;
    }

    static BufferedImage build(BufferedImage art, int width) {
        int aw = art.getWidth(), h = art.getHeight(), left = (width - aw) / 2;
        int[] src = art.getRGB(0, 0, aw, h, null, 0, aw);

        // the big "3" would show up again as a pale smear at the side: paint floor over it first
        int[] plain = src.clone();
        for (int y = Math.min(h, 318); y < Math.min(h, 384); y++) {
            for (int x = 12; x < 142 && x + 130 < aw; x++) plain[y * aw + x] = src[y * aw + x + 130];
        }

        // the scene continued sideways as in a mirror
        int[] wide = new int[width * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < width; x++) {
                int sx = x - left;
                boolean inside = sx >= 0 && sx < aw;
                if (sx < 0) sx = -1 - sx;
                if (sx >= aw) sx = 2 * aw - 1 - sx;
                sx = Math.max(0, Math.min(aw - 1, sx));
                wide[y * width + x] = (inside ? src : plain)[y * aw + sx];
            }
        }
        int[] soft = blur(wide, width, h, 4), softer = blur(soft, width, h, 10), softest = blur(softer, width, h, 22);

        int[] out = wide.clone();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < width; x++) {
                int d = x < left ? left - x : x >= left + aw ? x - (left + aw) + 1 : 0;
                if (d == 0) continue;
                int i = y * width + x, c;
                if (d < 10) c = mix(wide[i], soft[i], d / 10.0);                 // out of focus,
                else if (d < 34) c = mix(soft[i], softer[i], (d - 10) / 24.0);   // more and more
                else if (d < 90) c = mix(softer[i], softest[i], (d - 34) / 56.0);
                else c = softest[i];
                double far = Math.min(1.0, d / (double) Math.max(1, left));
                double light = 1.0 - 0.62 * far * far * (3 - 2 * far);           // and into shadow
                out[i] = scale(c, light);
            }
        }
        BufferedImage img = new BufferedImage(width, h, BufferedImage.TYPE_INT_RGB);
        img.setRGB(0, 0, width, h, out, 0, width);
        return img;
    }

    /** Box blur, twice across and twice down (close to a smooth blur). */
    private static int[] blur(int[] in, int w, int h, int r) {
        int[] a = in.clone(), b = new int[in.length];
        for (int pass = 0; pass < 2; pass++) {
            line(a, b, w, h, r, true);
            line(b, a, w, h, r, false);
        }
        return a;
    }

    private static void line(int[] in, int[] out, int w, int h, int r, boolean across) {
        int n = across ? w : h, lines = across ? h : w, step = across ? 1 : w;
        for (int l = 0; l < lines; l++) {
            int base = across ? l * w : l;
            long sr = 0, sg = 0, sb = 0;
            for (int k = -r; k <= r; k++) {
                int c = in[base + Math.max(0, Math.min(n - 1, k)) * step];
                sr += (c >> 16) & 255; sg += (c >> 8) & 255; sb += c & 255;
            }
            int size = 2 * r + 1;
            for (int k = 0; k < n; k++) {
                out[base + k * step] = 0xFF000000 | ((int) (sr / size) << 16) | ((int) (sg / size) << 8) | (int) (sb / size);
                int add = in[base + Math.min(n - 1, k + r + 1) * step], drop = in[base + Math.max(0, k - r) * step];
                sr += ((add >> 16) & 255) - ((drop >> 16) & 255);
                sg += ((add >> 8) & 255) - ((drop >> 8) & 255);
                sb += (add & 255) - (drop & 255);
            }
        }
    }

    private static int mix(int a, int b, double t) {
        int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private static int scale(int c, double f) {
        int r = (int) (((c >> 16) & 255) * f), g = (int) (((c >> 8) & 255) * f), b = (int) ((c & 255) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
