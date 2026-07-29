package game.view;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Image-utility class supplied by the course, using only standard JDK APIs.
 * This is the one and only graphics primitive the view layer is allowed to
 * draw with (no other graphics library, per the course rules).
 *
 * <p>A few additions beyond the given library, all needed by the renderer,
 * since the given library only loads/composites/labels images and has no
 * shape-drawing or blank-canvas support: {@link #copy()} (a fresh canvas is
 * needed every frame, since {@link #drawOn} mutates its target in place),
 * {@link #drawRect} (selection highlight outline), {@link #fillRect} (panel
 * backgrounds), {@link #blank} (start a scene from a solid color instead
 * of a file), {@link #textWidth} (measure before drawing, so captions can
 * be centred instead of positioned by a hand-tuned pixel offset), and
 * {@link #fillRoundRect}/{@link #drawRoundRect} (card surfaces - a square
 * corner is the one thing {@link #fillRect} cannot round off).
 */
public class Img {

    private BufferedImage img;

    /* ----------- load & optional resize ----------- */
    public Img read(String path,
                    Dimension targetSize,
                    boolean keepAspect,
                    Object interpolation /*ignored*/) {

        try {
            img = ImageIO.read(new File(path));
        } catch (IOException e) {
            throw new IllegalArgumentException("Cannot load image: " + path);
        }
        if (img == null) throw new IllegalArgumentException("Unsupported image: " + path);

        if (targetSize != null) {
            int tw = targetSize.width, th = targetSize.height;
            int w = img.getWidth(), h = img.getHeight();

            int nw, nh;
            if (keepAspect) {
                double s = Math.min(tw / (double) w, th / (double) h);
                nw = (int) Math.round(w * s);
                nh = (int) Math.round(h * s);
            } else { nw = tw; nh = th; }

            BufferedImage dst = new BufferedImage(
                    nw, nh,
                    img.getColorModel().hasAlpha()
                            ? BufferedImage.TYPE_INT_ARGB
                            : BufferedImage.TYPE_INT_RGB);

            Graphics2D g = dst.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                               RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(img, 0, 0, nw, nh, null);
            g.dispose();
            img = dst;
        }
        return this;
    }

    public Img read(String path) { return read(path, null, false, null); }

    /* ----------- draw this image onto another ----------- */
    public void drawOn(Img other, int x, int y) {
        if (img == null || other.img == null)
            throw new IllegalStateException("Both images must be loaded.");

        if (x + img.getWidth()  > other.img.getWidth()
         || y + img.getHeight() > other.img.getHeight())
            throw new IllegalArgumentException("Patch exceeds destination bounds.");

        Graphics2D g = other.img.createGraphics();
        g.setComposite(AlphaComposite.SrcOver);
        g.drawImage(img, x, y, null);
        g.dispose();
    }

    /* ----------- annotate with text ----------- */
    public void putText(String txt, int x, int y, float fontSize,
                        Color color, int thickness /*unused in Java2D*/) {

        if (img == null) throw new IllegalStateException("Image not loaded.");

        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                           RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(color);
        g.setFont(img.getGraphics().getFont().deriveFont(fontSize * 12));
        g.drawString(txt, x, y);
        g.dispose();
    }

    /* ----------- display in a Swing window ----------- */
    public void show() {
        if (img == null) throw new IllegalStateException("Image not loaded.");

        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Image");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.add(new JLabel(new ImageIcon(img)));
            f.pack();
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }

    /* ----------- access (optional) ----------- */
    public BufferedImage get() { return img; }

    /* ----------- added: outline rectangle (selection highlight) ----------- */
    public void drawRect(int x, int y, int width, int height, Color color, int thickness) {
        if (img == null) throw new IllegalStateException("Image not loaded.");

        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        g.setStroke(new BasicStroke(thickness));
        g.drawRect(x, y, width, height);
        g.dispose();
    }

    /* ----------- added: filled rectangle (panel/header backgrounds) ----------- */
    public void fillRect(int x, int y, int width, int height, Color color) {
        if (img == null) throw new IllegalStateException("Image not loaded.");

        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(x, y, width, height);
        g.dispose();
    }

    /* ----------- added: blank canvas, for compositing a scene from scratch ----------- */
    public static Img blank(int width, int height, Color background) {
        BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        g.setColor(background);
        g.fillRect(0, 0, width, height);
        g.dispose();

        Img result = new Img();
        result.img = canvas;
        return result;
    }

    /* ----------- added: rounded surfaces (cards, pills, dots) ----------- */
    /** Filled rectangle with rounded corners; {@code arc} is the corner diameter. */
    public void fillRoundRect(int x, int y, int width, int height, int arc, Color color) {
        if (img == null) throw new IllegalStateException("Image not loaded.");

        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        g.fillRoundRect(x, y, width, height, arc, arc);
        g.dispose();
    }

    /** Outline of {@link #fillRoundRect}, for card borders. */
    public void drawRoundRect(int x, int y, int width, int height, int arc, Color color, int thickness) {
        if (img == null) throw new IllegalStateException("Image not loaded.");

        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(color);
        g.setStroke(new BasicStroke(thickness));
        g.drawRoundRect(x, y, width, height, arc, arc);
        g.dispose();
    }

    /* ----------- added: measure text, so a caption can be centred exactly ----------- */
    /** Width in pixels that {@link #putText} would occupy for {@code txt} at {@code fontSize}. */
    public int textWidth(String txt, float fontSize) {
        if (img == null) throw new IllegalStateException("Image not loaded.");

        Graphics2D g = img.createGraphics();
        // Same derivation putText uses, so the measurement matches what gets drawn.
        g.setFont(img.getGraphics().getFont().deriveFont(fontSize * 12));
        int width = g.getFontMetrics().stringWidth(txt);
        g.dispose();
        return width;
    }

    /* ----------- added: independent copy, so drawOn never accumulates across frames ----------- */
    public Img copy() {
        if (img == null) throw new IllegalStateException("Image not loaded.");

        BufferedImage copy = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(img, 0, 0, null);
        g.dispose();

        Img result = new Img();
        result.img = copy;
        return result;
    }
}
