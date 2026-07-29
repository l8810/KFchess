package game.view;

import javax.swing.JComponent;
import javax.swing.JFrame;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;

/**
 * Thin JFrame host for the board panel. Knows nothing about the game itself.
 *
 * <p>Takes a {@link JComponent} rather than a {@link BoardPanel} specifically -
 * every existing caller passes a {@code BoardPanel} (which is-a {@code JComponent},
 * so this is a backward-compatible widening) - so a networked client can instead
 * pass a small composite panel (banner label above the board) without this class
 * needing to know that concept exists.
 */
public final class GameWindow {

    private final JFrame frame;

    public GameWindow(String title, JComponent panel) {
        this(title, panel, 0);
    }

    /** {@code cascadeOffset} nudges the window sideways, so a second window (e.g. the Observer) doesn't land exactly on top of the first. */
    public GameWindow(String title, JComponent panel, int cascadeOffset) {
        frame = new JFrame(title);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);
        frame.add(panel);
        frame.pack();

        // Anchored near the screen's top instead of vertically centered: on a
        // shorter screen, centering an oversized window pushes its bottom rows
        // (white's pieces) off-screen just as much as its top - pinning near
        // the top keeps as much of the board visible as the screen allows.
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int x = usable.x + Math.max(0, (usable.width - frame.getWidth()) / 2) + cascadeOffset;
        int y = usable.y + 10;
        frame.setLocation(x, y);
    }

    public void show() {
        frame.setVisible(true);
    }
}
