package javax.microedition.lcdui;

import java.awt.FontMetrics;
import java.awt.image.BufferedImage;

public class Font {
    final java.awt.Font awt;
    private final FontMetrics metrics;

    private Font(int style, int size) {
        int s = java.awt.Font.PLAIN;
        if ((style & 1) != 0) s |= java.awt.Font.BOLD;
        if ((style & 2) != 0) s |= java.awt.Font.ITALIC;
        int points = size == 8 ? 14 : size == 16 ? 22 : 18;   // small, large, medium
        awt = new java.awt.Font(java.awt.Font.SANS_SERIF, s, points);
        metrics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB)
                .createGraphics().getFontMetrics(awt);
    }

    public static Font getFont(int face, int style, int size) { return new Font(style, size); }

    public int getHeight() { return metrics.getHeight(); }
    public int getBaselinePosition() { return metrics.getAscent(); }
    public int charsWidth(char[] data, int off, int len) { return metrics.charsWidth(data, off, len); }
}
