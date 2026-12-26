package javax.microedition.lcdui;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.image.BufferedImage;

/**
 * What the game draws with. The game always works in its own pixels (352 or wider x 416).
 * With enhanced graphics the screen behind it has 2 to 4 times as many pixels each way
 * ("scale"); everything the game draws is enlarged by that, and a picture that has an enhanced
 * version (see pc.Textures) is drawn from it in full detail.
 */
public class Graphics {
    private static final int HCENTER = 1, VCENTER = 2, RIGHT = 8, BOTTOM = 32, BASELINE = 64;

    private final Graphics2D g;
    private final int w, h;                       // in game pixels
    private final boolean screen;                 // the game's screen, not an off-screen picture
    private final int scale;                      // real pixels for one game pixel
    private final BufferedImage target;           // the screen's own picture (null off screen)
    private int tx, ty;
    private Rectangle clip;                       // in surface coordinates (game pixels)
    private Font font = Font.getFont(0, 0, 0);
    private int tiles;                            // see getClipX

    Graphics(Graphics2D g, int w, int h) { this(g, w, h, 1, null); }

    Graphics(Graphics2D g, int w, int h, int scale, BufferedImage target) {
        this.g = g; this.w = w; this.h = h; this.screen = target != null;
        this.scale = Math.max(1, scale); this.target = target;
        if (this.scale > 1) g.scale(this.scale, this.scale);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        clip = new Rectangle(0, 0, w, h);
        g.setClip(clip);
        g.setColor(Color.BLACK);
    }

    public void setColor(int rgb) { tiles = 0; g.setColor(new Color(rgb)); }
    public int getColor() { return g.getColor().getRGB() & 0xFFFFFF; }

    public void translate(int x, int y) {
        boolean afterTiles = tiles == 4 && x < 0;
        tiles = 0;
        tx += x; ty += y; g.translate(x, y);
        if (afterTiles) fillSides(tx - x);
    }
    public int getTranslateX() { return tx; }
    public int getTranslateY() { return ty; }

    public void setClip(int x, int y, int cw, int ch) {
        tiles = 0;
        clip = new Rectangle(x + tx, y + ty, Math.max(0, cw), Math.max(0, ch))
                .intersection(new Rectangle(0, 0, w, h));
        if (clip.width < 0) clip.width = 0;
        if (clip.height < 0) clip.height = 0;
        g.setClip(x, y, Math.max(0, cw), Math.max(0, ch));
    }

    // The game's level drawing asks for these four in exactly this order and draws its tiles.
    // Then it draws the level's objects (which starts by asking for the first one again) and
    // moves the drawing origin back. That is how the end of the level's tiles is known here:
    // the sides are filled in right after the tiles (see fillSides).
    public int getClipX() {
        if (screen) {
            if (tiles == 4 && tx > 0) fillSides(tx);
            tiles = 1;
        }
        return clip.x - tx;
    }
    public int getClipWidth() { if (screen) tiles = tiles == 1 ? 2 : 0; return clip.width; }
    public int getClipY() { if (screen) tiles = tiles == 2 ? 3 : 0; return clip.y - ty; }
    public int getClipHeight() { if (screen) tiles = tiles == 3 ? 4 : 0; return clip.height; }

    /**
     * A level narrower than a wide screen sits in the middle, and the game draws nothing beside
     * it. Right after the level's tiles are drawn (before the player, enemies and the bars), the
     * level's own edges are carried on into both sides as in a mirror, falling into shadow.
     */
    private void fillSides(int left) {
        int level = pc.GameLoader.narrowLevel();
        if (!screen || level <= 0 || left <= 0 || left + level > w + 1) return;
        int s = scale, a = left * s, b = Math.min(w, left + level) * s, full = w * s, high = h * s;
        Graphics2D d = target.createGraphics();
        try {
            d.setClip(0, clip.y * s, full, clip.height * s);
            d.setColor(Color.BLACK);
            if (a > 0) {
                int n = Math.min(a, b - a);
                if (n < a) d.fillRect(0, 0, a - n, high);
                d.drawImage(target, a, 0, a - n, high, a, 0, a + n, high, null);
                d.setPaint(new GradientPaint(a, 0, new Color(0, 0, 0, 35), a - Math.max(n, 1), 0, new Color(0, 0, 0, 215)));
                d.fillRect(0, 0, a, high);
            }
            if (b < full) {
                int n = Math.min(full - b, b - a);
                if (b + n < full) d.fillRect(b + n, 0, full - b - n, high);
                d.drawImage(target, b, 0, b + n, high, b, 0, b - n, high, null);
                d.setPaint(new GradientPaint(b, 0, new Color(0, 0, 0, 35), b + Math.max(n, 1), 0, new Color(0, 0, 0, 215)));
                d.fillRect(b, 0, full - b, high);
            }
        } finally {
            d.dispose();
        }
    }

    public void fillRect(int x, int y, int rw, int rh) {
        tiles = 0;
        if (rw > 0 && rh > 0) g.fillRect(x, y, rw, rh);
    }
    public void drawRect(int x, int y, int rw, int rh) {
        tiles = 0;
        if (rw < 0 || rh < 0) return;
        if (scale == 1) { g.drawRect(x, y, rw, rh); return; }
        g.fillRect(x, y, rw + 1, 1);
        g.fillRect(x, y + rh, rw + 1, 1);
        g.fillRect(x, y, 1, rh + 1);
        g.fillRect(x + rw, y, 1, rh + 1);
    }
    public void drawLine(int x1, int y1, int x2, int y2) {
        tiles = 0;
        if (scale == 1) { g.drawLine(x1, y1, x2, y2); return; }
        // enlarged: a line stays made of whole game pixels
        if (y1 == y2) { g.fillRect(Math.min(x1, x2), y1, Math.abs(x2 - x1) + 1, 1); return; }
        if (x1 == x2) { g.fillRect(x1, Math.min(y1, y2), 1, Math.abs(y2 - y1) + 1); return; }
        int dx = Math.abs(x2 - x1), dy = Math.abs(y2 - y1), sx = x1 < x2 ? 1 : -1, sy = y1 < y2 ? 1 : -1, err = dx - dy;
        for (int guard = 0; guard < 4000; guard++) {
            g.fillRect(x1, y1, 1, 1);
            if (x1 == x2 && y1 == y2) break;
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x1 += sx; }
            if (e2 < dx) { err += dx; y1 += sy; }
        }
    }
    public void drawArc(int x, int y, int aw, int ah, int start, int arc) {
        tiles = 0;
        if (aw < 0 || ah < 0) return;
        if (scale == 1) g.drawArc(x, y, aw, ah, start, arc);
        else g.draw(new Arc2D.Double(x + 0.5, y + 0.5, aw, ah, start, arc, Arc2D.OPEN));
    }

    public void setFont(Font f) { font = f; }
    public Font getFont() { return font; }

    public void drawChars(char[] data, int off, int len, int x, int y, int anchor) {
        tiles = 0;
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

    /** A picture of any size, for the new moves (pc.Moves): hung by the middle of its top, size in game pixels, turned around that point. */
    public void hang(BufferedImage picture, double x, double y, double wide, double high, double turn) {
        tiles = 0;
        Graphics2D q = (Graphics2D) g.create();
        q.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        q.translate(x, y);
        q.rotate(turn);
        q.translate(-wide / 2, 0);
        q.scale(wide / picture.getWidth(), high / picture.getHeight());
        q.drawImage(picture, 0, 0, null);
        q.dispose();
    }

    /** The same, mirrored left to right, or upside down, in its place. */
    public void hang(BufferedImage picture, double x, double y, double wide, double high, double turn, boolean mirrored, boolean over) {
        tiles = 0;
        Graphics2D q = (Graphics2D) g.create();
        q.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        q.translate(x, y);
        q.rotate(turn);
        q.translate(mirrored ? wide / 2 : -wide / 2, over ? high : 0);
        q.scale((mirrored ? -wide : wide) / picture.getWidth(), (over ? -high : high) / picture.getHeight());
        q.drawImage(picture, 0, 0, null);
        q.dispose();
    }

    /** Is this the game's screen, not a picture beside it? */
    public boolean onScreen() { return screen; }

    /** A copy of a piece of the picture as it is now (place and size in game pixels), to be put down elsewhere; null = there is none. */
    public BufferedImage take(int x, int y, int wide, int high) {
        if (target == null || x < 0 || y < 0 || (x + wide) * scale > target.getWidth() || (y + high) * scale > target.getHeight()) return null;
        BufferedImage b = new BufferedImage(wide * scale, high * scale, BufferedImage.TYPE_INT_RGB);
        Graphics2D q = b.createGraphics();
        q.drawImage(target, -x * scale, -y * scale, null);
        q.dispose();
        return b;
    }

    /** Such a piece, put there as it is, or mirrored; "wide" of it, in game pixels. */
    public void lay(BufferedImage piece, int x, int y, int wide, boolean mirrored) {
        tiles = 0;
        int high = piece.getHeight() / scale, w = wide * scale;
        if (mirrored) g.drawImage(piece, x + wide, y, x, y + high, 0, 0, w, piece.getHeight(), null);
        else g.drawImage(piece, x, y, x + wide, y + high, 0, 0, w, piece.getHeight(), null);
    }

    /** Real pixels for one game pixel. */
    public int detail() { return scale; }

    /** A picture of its own, so many game pixels large, see-through, in the detail of this one: for what is drawn turned afterwards. */
    public BufferedImage render(int wide, int high, java.util.function.Consumer<Graphics> what) {
        BufferedImage b = new BufferedImage(Math.max(1, wide * scale), Math.max(1, high * scale), BufferedImage.TYPE_INT_ARGB);
        Graphics2D q = b.createGraphics();
        what.accept(new Graphics(q, wide, high, scale, null));
        q.dispose();
        return b;
    }

    public void drawImage(Image img, int x, int y, int anchor) {
        tiles = 0;
        x = anchorX(x, img.getWidth(), anchor);
        y = anchorY(y, img.getHeight(), anchor);
        piece(g, img, x, y, 0, 0, img.getWidth(), img.getHeight());
    }

    /** One piece of a picture, from its enhanced version when there is one. */
    private void piece(Graphics2D to, Image src, int x, int y, int sx, int sy, int sw, int sh) {
        BufferedImage big = src.big(scale);
        if (big != null) {
            int s = scale;
            BufferedImage solid = src.solidPiece(sx, sy, sw, sh);
            if (solid != null) big = solid;
            to.drawImage(big, x, y, x + sw, y + sh, sx * s, sy * s, (sx + sw) * s, (sy + sh) * s, null);
        } else {
            to.drawImage(src.shown(), x, y, x + sw, y + sh, sx, sy, sx + sw, sy + sh, null);
        }
    }

    /** Draws part of a sprite sheet, optionally mirrored or rotated. */
    public void drawRegion(Image src, int sx, int sy, int sw, int sh,
                           int transform, int x, int y, int anchor) {
        boolean turned = transform >= 4;          // 90 or 270 degrees swaps width and height
        int dw = turned ? sh : sw, dh = turned ? sw : sh;
        x = anchorX(x, dw, anchor);
        y = anchorY(y, dh, anchor);
        if (screen && w != Window.ORIGINAL_W && transform == 0) {
            int extra = w - Window.ORIGINAL_W, iw = src.getWidth(), ih = src.getHeight();
            if (iw == Window.ORIGINAL_W && ih == 390) {
                // The main menu picture is exactly one phone screen wide. It is drawn from a
                // picture as wide as the screen (pc.WideMenu): the original in the middle, the
                // scene carried on at both sides. The game draws it in pieces; a piece that
                // touches the picture's left or right edge also brings that side with it.
                BufferedImage wide = pc.WideMenu.of(src.pixels, w);
                int left = extra / 2;
                int from = sx <= 0 ? 0 : left + sx;
                int to = sx + sw >= iw ? w : left + sx + sw;
                int x0 = x - sx;                                  // where the wide picture starts
                BufferedImage own = scale > 1 ? pc.Textures.wideMenu(w, ih, scale) : null;
                if (own != null) {                                // the player's own wide picture, in full detail
                    int s = scale;
                    g.drawImage(own, x0 + from, y, x0 + to, y + sh, from * s, sy * s, to * s, (sy + sh) * s, null);
                    return;
                }
                g.drawImage(wide, x0 + from, y, x0 + to, y + sh, from, sy, to, sy + sh, null);
                if (src.big(scale) != null) piece(g, src, x0 + left + sx, y, sx, sy, sw, sh);
                return;
            } else if (iw == 490 && ih == 28 && y + ty >= h - 28) {
                // The status bar under the level is built from pieces that add up to 352
                // (red suit and black suit use different pieces of the same sizes).
                if (sw == 53 && sh == 28 && x == 299) {
                    x += extra;                   // its right end (with "menu") goes to the edge
                } else if (sw == 116 && sh == 9 && x == 183) {
                    // the plain middle piece is repeated up to that right end
                    java.awt.Shape clip = g.getClip();
                    g.clipRect(-tx, y, w - 53, sh);
                    for (int at = x; at < w - 53; at += sw) piece(g, src, at, y, sx, sy, sw, sh);
                    g.setClip(clip);
                    return;
                }
            }
        }
        if (transform == 0) {
            piece(g, src, x, y, sx, sy, sw, sh);
            return;
        }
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
        piece(copy, src, 0, 0, sx, sy, sw, sh);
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
