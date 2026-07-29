package game.view;

import game.engine.GameSnapshot;

import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.Supplier;

/** Swing surface that just displays whatever {@link Renderer} draws. No game logic here. */
public final class BoardPanel extends JPanel {

    private final Renderer renderer;
    private final Supplier<GameSnapshot> snapshotSupplier;
    private final double scale;

    public BoardPanel(Renderer renderer, Supplier<GameSnapshot> snapshotSupplier, int pixelWidth, int pixelHeight) {
        this(renderer, snapshotSupplier, pixelWidth, pixelHeight, 1.0);
    }

    /**
     * {@code scale} shrinks the rendered scene on its way to the screen - see
     * {@link DisplayScale}. The {@code pixel*} arguments stay the scene's own
     * (unscaled) size, so callers keep passing the renderer's canvas dimensions and
     * only this class knows the on-screen size.
     *
     * <p>Mouse coordinates then arrive in scaled space: an input listener has to divide
     * by the same factor before comparing them against unscaled scene offsets.
     */
    public BoardPanel(Renderer renderer, Supplier<GameSnapshot> snapshotSupplier,
                       int pixelWidth, int pixelHeight, double scale) {
        this.renderer = renderer;
        this.snapshotSupplier = snapshotSupplier;
        this.scale = scale;
        setPreferredSize(new Dimension(
            (int) Math.round(pixelWidth * scale), (int) Math.round(pixelHeight * scale)));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Img frame = renderer.render(snapshotSupplier.get());
        if (scale == 1.0) {
            g.drawImage(frame.get(), 0, 0, null);
            return;
        }
        Graphics2D scaled = (Graphics2D) g.create();
        scaled.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        scaled.drawImage(frame.get(), 0, 0, getWidth(), getHeight(), null);
        scaled.dispose();
    }
}
