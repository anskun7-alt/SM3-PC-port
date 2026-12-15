package javax.microedition.lcdui;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;

public class Graphics {
    private static final int HCENTER = 1, VCENTER = 2, RIGHT = 8, BOTTOM = 32, BASELINE = 64;

    private final Graphics2D g;
    private final int w, h;
    private int tx, ty;
    private Rectangle clip;                       // in surface coordinates
    private Font font = Font.getFont(0, 0, 0);

    Graphics(Graphics2D g, int w, int h) {
        this.g = g; this.w = w; this.h = h;
        clip = new Rectangle(0, 0, w, h);
        g.setClip(clip);
        g.setColor(java.awt.Color.BLACK);
    }

    public void setColor(int rgb) { g.setColor(new java.awt.Color(rgb)); }

    public void translate(int x, int y) { tx += x; ty += y; g.translate(x, y); }
    public int getTranslateX() { return tx; }
    public int getTranslateY() { return ty; }

    public void setClip(int x, int y, int cw, int ch) {
        clip = new Rectangle(x + tx, y + ty, Math.max(0, cw), Math.max(0, ch))
                .intersection(new Rectangle(0, 0, w, h));
        if (clip.width < 0) clip.width = 0;
        if (clip.height < 0) clip.height = 0;
        g.setClip(x, y, Math.max(0, cw), Math.max(0, ch));
    }
    public int getClipX() { return clip.x - tx; }
    public int getClipY() { return clip.y - ty; }
    public int getClipWidth() { return clip.width; }
    public int getClipHeight() { return clip.height; }

    public void fillRect(int x, int y, int rw, int rh) {
        if (rw > 0 && rh > 0) g.fillRect(x, y, rw, rh);
    }
    public void drawRect(int x, int y, int rw, int rh) {
        if (rw >= 0 && rh >= 0) g.drawRect(x, y, rw, rh);
    }
    public void drawLine(int x1, int y1, int x2, int y2) { g.drawLine(x1, y1, x2, y2); }
    public void drawArc(int x, int y, int aw, int ah, int start, int arc) {
        if (aw >= 0 && ah >= 0) g.drawArc(x, y, aw, ah, start, arc);
    }

    public void setFont(Font f) { font = f; }
    public Font getFont() { return font; }

    public void drawChars(char[] data, int off, int len, int x, int y, int anchor) {
        int width = font.charsWidth(data, off, len);
        if ((anchor & HCENTER) != 0) x -= width / 2;
        if ((anchor & RIGHT) != 0) x -= width;
        if ((anchor & BASELINE) == 0) {
            if ((anchor & BOTTOM) != 0) y -= font.getHeight();
            y += font.getBaselinePosition();
        }
        g.setFont(font.awt);
        g.drawChars(data, off, len, x, y);
    }

    public void drawImage(Image img, int x, int y, int anchor) {
        x = anchorX(x, img.getWidth(), anchor);
        y = anchorY(y, img.getHeight(), anchor);
        g.drawImage(img.pixels, x, y, null);
    }

    /** Draws part of a sprite sheet, optionally mirrored or rotated. */
    public void drawRegion(Image src, int sx, int sy, int sw, int sh,
                           int transform, int x, int y, int anchor) {
        boolean turned = transform >= 4;          // 90 or 270 degrees swaps width and height
        int dw = turned ? sh : sw, dh = turned ? sw : sh;
        x = anchorX(x, dw, anchor);
        y = anchorY(y, dh, anchor);
        AffineTransform t = new AffineTransform();
        t.translate(x, y);
        switch (transform) {                      // matrices map source pixels to the screen
            case 1: t.concatenate(new AffineTransform( 1, 0, 0, -1, 0, sh)); break;  // mirror + 180
            case 2: t.concatenate(new AffineTransform(-1, 0, 0,  1, sw, 0)); break;  // mirror
            case 3: t.concatenate(new AffineTransform(-1, 0, 0, -1, sw, sh)); break; // 180
            case 4: t.concatenate(new AffineTransform( 0, 1, 1,  0, 0, 0)); break;   // mirror + 270
            case 5: t.concatenate(new AffineTransform( 0, 1, -1, 0, sh, 0)); break;  // 90
            case 6: t.concatenate(new AffineTransform( 0, -1, 1, 0, 0, sw)); break;  // 270
            case 7: t.concatenate(new AffineTransform( 0, -1, -1, 0, sh, sw)); break; // mirror + 90
            default: break;
        }
        Graphics2D copy = (Graphics2D) g.create();
        copy.transform(t);
        copy.drawImage(src.pixels, 0, 0, sw, sh, sx, sy, sx + sw, sy + sh, null);
        copy.dispose();
    }

    private static int anchorX(int x, int width, int anchor) {
        if ((anchor & HCENTER) != 0) return x - width / 2;
        if ((anchor & RIGHT) != 0) return x - width;
        return x;
    }
    private static int anchorY(int y, int height, int anchor) {
        if ((anchor & VCENTER) != 0) return y - height / 2;
        if ((anchor & BOTTOM) != 0) return y - height;
        return y;
    }
}
