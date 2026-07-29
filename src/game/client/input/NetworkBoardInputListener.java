package game.client.input;

import javax.swing.SwingUtilities;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Client-side counterpart to {@code game.view.BoardInputListener}: same pixel-offset
 * translation, but forwards to {@link NetworkController} instead of {@code
 * game.input.Controller}. Kept as a separate small class rather than changing
 * {@code BoardInputListener}'s constructor to accept an interface, since that file
 * is exercised by the existing offline demo ({@code GuiMain}) and there's no need to
 * touch it for this new, unrelated concern.
 *
 * <p>Left-click selects/moves; right-click jumps the clicked piece in place.
 */
public final class NetworkBoardInputListener extends MouseAdapter {

    private final NetworkController controller;
    private final int boardOriginX;
    private final int boardOriginY;
    private final Runnable onInputHandled;
    private final double scale;

    public NetworkBoardInputListener(NetworkController controller, int boardOriginX, int boardOriginY, Runnable onInputHandled) {
        this(controller, boardOriginX, boardOriginY, onInputHandled, 1.0);
    }

    /**
     * {@code scale} must match the one given to the {@code BoardPanel} being listened to.
     * The panel draws the scene shrunk by that factor, so a click arrives in scaled screen
     * pixels while {@code boardOrigin*} - and everything downstream, including the snapshot
     * coordinates {@link NetworkController} compares against - is in unscaled scene pixels.
     */
    public NetworkBoardInputListener(NetworkController controller, int boardOriginX, int boardOriginY,
                                      Runnable onInputHandled, double scale) {
        this.controller = controller;
        this.boardOriginX = boardOriginX;
        this.boardOriginY = boardOriginY;
        this.onInputHandled = onInputHandled;
        this.scale = scale;
    }

    @Override
    public void mousePressed(MouseEvent e) {
        int x = (int) Math.round(e.getX() / scale) - boardOriginX;
        int y = (int) Math.round(e.getY() / scale) - boardOriginY;
        if (SwingUtilities.isRightMouseButton(e)) {
            controller.jump(x, y);
        } else {
            controller.click(x, y);
        }
        onInputHandled.run();
    }
}
