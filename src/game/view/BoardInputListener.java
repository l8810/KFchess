package game.view;

import game.input.Controller;

import javax.swing.SwingUtilities;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Forwards pixel clicks to {@link Controller}. Decides nothing about
 * selection or move legality - only translates from the panel's own pixel
 * space to the board's pixel space (the board may be drawn offset inside a
 * larger scene, e.g. next to side panels), which {@link Controller} expects.
 *
 * <p>Left-click selects/moves; right-click jumps the clicked piece in place.
 */
public final class BoardInputListener extends MouseAdapter {

    private final Controller controller;
    private final int boardOriginX;
    private final int boardOriginY;
    private final Runnable onInputHandled;

    public BoardInputListener(Controller controller, int boardOriginX, int boardOriginY, Runnable onInputHandled) {
        this.controller = controller;
        this.boardOriginX = boardOriginX;
        this.boardOriginY = boardOriginY;
        this.onInputHandled = onInputHandled;
    }

    @Override
    public void mousePressed(MouseEvent e) {
        int x = e.getX() - boardOriginX;
        int y = e.getY() - boardOriginY;
        if (SwingUtilities.isRightMouseButton(e)) {
            controller.jump(x, y);
        } else {
            controller.click(x, y);
        }
        onInputHandled.run();
    }
}
