package javax.microedition.lcdui;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;

public class Image {
    final BufferedImage pixels;
    private final boolean made;           // an empty picture the game draws into itself
    private BufferedImage keyCopy;        // the same picture with the player's own buttons on it
    private String keyCopyFor;
    private final java.util.HashMap<String, BufferedImage> keyCopies = new java.util.HashMap<>();      // several buttons show in one picture
    private Boolean hasButtons;
    private String name;                  // the picture's file name in the textures folder ("" = none)
    private BufferedImage big;            // its enhanced version, at "bigScale" times the size
    private int bigScale, bigStamp;

    /** What to draw: the picture, or (button hints) its copy that shows the player's own buttons. */
    BufferedImage shown() {
        if (hasButtons == null) hasButtons = !made && pc.KeyArt.showsButtons(pixels);
        if (!hasButtons) {
            if (pc.Troopers.dyes(this)) return pc.Troopers.copy(pixels, pixels, 1);
            int much = made ? 0 : pc.Blood.on(pixels);
            if (much == 0) return pixels;
            if (bloodMuch != much || bloody == null) { bloody = pc.Blood.copy(pixels, pixels, 1, much); bloodMuch = much; }
            return bloody;
        }
        String now = pc.Input.hintStamp() + (pixels.getWidth() == 52 ? pc.Prompts.buttonShown() : "");
        if (!now.equals(keyCopyFor)) {
            if (!keyCopies.containsKey(now)) {
                if (keyCopies.size() > 20) keyCopies.clear();
                keyCopies.put(now, pc.Input.hintKind().equals("original") ? null : pc.KeyArt.pcVersion(pixels));
            }
            keyCopy = keyCopies.get(now);
            keyCopyFor = now;
        }
        return keyCopy == null ? pixels : keyCopy;
    }

    /**
     * Enhanced graphics: this picture's version from the textures folder, exactly "scale" times
     * as large, or null when there is none (the original is then drawn enlarged).
     */
    BufferedImage big(int scale) {
        if (scale <= 1 || made) return null;
        int stamp = pc.Textures.stamp();
        if (bigScale != scale || bigStamp != stamp) {
            bigScale = scale;
            bigStamp = stamp;
            big = null;
            bigSolid = null;
            solidParts.clear();
            if (name == null) name = pc.Textures.nameOf(pixels);
            if (!name.isEmpty()) big = pc.Textures.enhanced(name, pixels, scale);
        }
        if (big != null && pc.Troopers.dyes(this)) return pc.Troopers.copy(pixels, big, scale);
        int much = big == null ? 0 : pc.Blood.on(pixels);
        if (much > 0) {
            if (bloodyBigMuch != much || bloodyOf != big) { bloodyBig = pc.Blood.copy(pixels, big, scale, much); bloodyBigMuch = much; bloodyOf = big; }
            return bloodyBig;
        }
        // a picture of buttons shows the player's own buttons instead (unless hints are the phone's)
        return big != null && shown() != pixels ? null : big;
    }

    private BufferedImage bloody, bloodyBig, bloodyOf;       // Spider-Man in the black suit after many blows (see pc.Blood)
    private int bloodMuch, bloodyBigMuch;

    private BufferedImage bigSolid;       // the enhanced version without its see-through layer
    private final java.util.HashMap<Long, Boolean> solidParts = new java.util.HashMap<>();

    /**
     * Enhanced graphics, for speed: when the piece (sx, sy, sw, sh in the game's pixels) of the
     * enhanced picture has no see-through pixel at all (walls, floors, backgrounds), the same
     * picture without a see-through layer, which is drawn about three times as fast. Else null.
     * Call after big(scale) gave a picture.
     */
    BufferedImage solidPiece(int sx, int sy, int sw, int sh) {
        BufferedImage b = big;
        if (b == null || sw <= 0 || sh <= 0 || pc.Troopers.dyes(this) || pc.Blood.on(pixels) > 0) return null;
        long key = ((long) sx << 48) ^ ((long) sy << 32) ^ ((long) sw << 16) ^ sh;
        Boolean known = solidParts.get(key);
        if (known == null) {
            int s = bigScale, x = sx * s, y = sy * s, w = sw * s, h = sh * s;
            boolean solid = x >= 0 && y >= 0 && x + w <= b.getWidth() && y + h <= b.getHeight();
            if (solid) {
                int[] p = b.getRGB(x, y, w, h, null, 0, w);
                for (int c : p) if ((c >>> 24) != 255) { solid = false; break; }
            }
            if (solidParts.size() > 20000) solidParts.clear();
            solidParts.put(key, known = solid);
        }
        if (!known) return null;
        if (bigSolid == null) {
            bigSolid = new BufferedImage(b.getWidth(), b.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = bigSolid.createGraphics();
            g.drawImage(b, 0, 0, null);
            g.dispose();
        }
        return bigSolid;
    }

    private Image(BufferedImage b, boolean made) { pixels = b; this.made = made; }

    public static Image createImage(int w, int h) {
        BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = b.createGraphics();
        g.setColor(java.awt.Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return new Image(b, true);
    }

    public static Image createImage(byte[] data, int off, int len) {
        try {
            return decode(new ByteArrayInputStream(data, off, len));
        } catch (IOException e) {
            throw new IllegalArgumentException(e);
        }
    }

    public static Image createImage(String name) throws IOException {
        InputStream in = pc.Home.gameResource(name);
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
        return new Image(b, true);
    }

    private static Image decode(InputStream in) throws IOException {
        BufferedImage b = ImageIO.read(in);
        if (b == null) throw new IOException("unreadable image");
        return new Image(b, false);
    }

    public Graphics getGraphics() {
        return new Graphics(pixels.createGraphics(), getWidth(), getHeight());
    }
    public int getWidth() { return pixels.getWidth(); }
    public int getHeight() { return pixels.getHeight(); }
}
