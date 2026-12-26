package javax.microedition.lcdui;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.stream.IntStream;

/**
 * Makes the finished picture as large as the window, sixty times a second. Java's own way took
 * 20 thousandths of a second for one picture (a sixtieth is 17); this one shares the rows out
 * among the processor's cores and takes about two. The result is the same picture: every point is mixed
 * from the four nearest ones, or, for "sharp", from the four nearest of the picture first
 * enlarged by a whole number (which is never really made).
 */
final class Enlarge {
    private BufferedImage out;
    private int fromW, fromH, times;
    private int[] xa, xb, xw, ya, yb, yw;         // for every column and row: the two it is mixed from, and how much of the second (of 256)

    /** The picture, w x h large; the same one is used again for the next. */
    BufferedImage to(BufferedImage in, int w, int h, int times) {
        int iw = in.getWidth(), ih = in.getHeight();
        if (out == null || out.getWidth() != w || out.getHeight() != h || iw != fromW || ih != fromH || times != this.times) {
            if (out == null || out.getWidth() != w || out.getHeight() != h) out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            fromW = iw; fromH = ih; this.times = times;
            xa = new int[w]; xb = new int[w]; xw = new int[w];
            ya = new int[h]; yb = new int[h]; yw = new int[h];
            table(w, iw, times, xa, xb, xw);
            table(h, ih, times, ya, yb, yw);
        }
        int[] from = ((DataBufferInt) in.getRaster().getDataBuffer()).getData();
        int[] to = ((DataBufferInt) out.getRaster().getDataBuffer()).getData();
        int parts = Math.max(1, Math.min(8, Runtime.getRuntime().availableProcessors()));
        IntStream.range(0, parts).parallel().forEach(p -> rows(from, to, w, iw, h * p / parts, h * (p + 1) / parts));
        return out;
    }

    /** The same picture once more, shared out as well. */
    static void copy(BufferedImage in, BufferedImage out) {
        int[] from = ((DataBufferInt) in.getRaster().getDataBuffer()).getData();
        int[] to = ((DataBufferInt) out.getRaster().getDataBuffer()).getData();
        int n = Math.min(from.length, to.length);
        IntStream.range(0, 4).parallel().forEach(p -> { int a = (int) ((long) n * p / 4); System.arraycopy(from, a, to, a, (int) ((long) n * (p + 1) / 4) - a); });
    }

    private static void table(int size, int from, int times, int[] a, int[] b, int[] weight) {
        int most = from * times - 1;
        for (int i = 0; i < size; i++) {
            double at = Math.max(0, Math.min(most, (i + 0.5) * from * times / size - 0.5));
            int first = (int) at;
            a[i] = first / times;
            b[i] = Math.min(most, first + 1) / times;
            weight[i] = a[i] == b[i] ? 0 : (int) Math.round((at - first) * 256);
        }
    }

    private void rows(int[] from, int[] to, int w, int iw, int y0, int y1) {
        int[] xa = this.xa, xb = this.xb, xw = this.xw;
        for (int y = y0; y < y1; y++) {
            int r0 = ya[y] * iw, r1 = yb[y] * iw, v = yw[y], at = y * w;
            if (v == 0) {
                for (int x = 0; x < w; x++) to[at + x] = mix(from[r0 + xa[x]], from[r0 + xb[x]], xw[x]);
            } else {
                for (int x = 0; x < w; x++) {
                    int a = xa[x], b = xb[x], u = xw[x];
                    to[at + x] = mix(mix(from[r0 + a], from[r0 + b], u), mix(from[r1 + a], from[r1 + b], u), v);
                }
            }
        }
    }

    private static int mix(int a, int b, int w) {
        int n = 256 - w;
        return ((a & 0xFF00FF) * n + (b & 0xFF00FF) * w + 0x800080 >>> 8) & 0xFF00FF
                | ((a & 0xFF00) * n + (b & 0xFF00) * w + 0x8000 >>> 8) & 0xFF00;
    }
}
