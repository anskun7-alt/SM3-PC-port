package javax.microedition.lcdui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

public class Image {
    final BufferedImage pixels;

    private Image(BufferedImage b) { pixels = b; }

    public static Image createImage(int w, int h) {
        BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = b.createGraphics();
        g.setColor(java.awt.Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return new Image(b);
    }

    public static Image createImage(byte[] data, int off, int len) {
        try {
            return decode(new ByteArrayInputStream(data, off, len));
        } catch (IOException e) {
            throw new IllegalArgumentException(e);
        }
    }

    public static Image createImage(String name) throws IOException {
        InputStream in = Image.class.getResourceAsStream(name);
        if (in == null) throw new IOException("missing " + name);
        try (InputStream s = in) {
            return decode(s);
        }
    }

    public static Image createRGBImage(int[] rgb, int w, int h, boolean alpha) {
        BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] copy = java.util.Arrays.copyOf(rgb, w * h);
        if (!alpha) for (int i = 0; i < copy.length; i++) copy[i] |= 0xFF000000;
        b.setRGB(0, 0, w, h, copy, 0, w);
        return new Image(b);
    }

    private static Image decode(InputStream in) throws IOException {
        BufferedImage b = ImageIO.read(in);
        if (b == null) throw new IOException("unreadable image");
        return new Image(b);
    }

    public Graphics getGraphics() {
        return new Graphics(pixels.createGraphics(), getWidth(), getHeight());
    }
    public int getWidth() { return pixels.getWidth(); }
    public int getHeight() { return pixels.getHeight(); }
}
