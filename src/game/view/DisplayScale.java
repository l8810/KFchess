package game.view;

import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;

/**
 * Picks a display-only scale factor so the fixed-size scene fits the actual screen.
 *
 * <p>This is deliberately separate from {@code GameConfig.CELL_SIZE}. That constant is
 * the <em>wire</em> unit: {@code GameEngine} - which runs on the server - multiplies it
 * by a piece's cell to produce the pixel coordinates carried in every snapshot, and
 * {@code NetworkController} divides by it to turn a click back into a cell. Making it
 * screen-dependent would desynchronise a server that may have no screen at all from two
 * clients on differently-sized monitors. So the scene is still composed at cell size 100
 * and only the final image is scaled on the way to the display.
 */
public final class DisplayScale {

    private DisplayScale() {}

    /**
     * Largest factor at which {@code canvasWidth x canvasHeight} still fits the usable
     * screen area after {@code reserved*} pixels are set aside for window chrome.
     * Never exceeds 1.0 - on a large screen the scene is shown at its authored size
     * rather than stretched, which would only soften the sprites.
     */
    public static double fitToScreen(int canvasWidth, int canvasHeight, int reservedWidth, int reservedHeight) {
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        double availableWidth = Math.max(1, usable.width - reservedWidth);
        double availableHeight = Math.max(1, usable.height - reservedHeight);
        double scale = Math.min(availableWidth / canvasWidth, availableHeight / canvasHeight);
        return Math.min(1.0, scale);
    }
}
