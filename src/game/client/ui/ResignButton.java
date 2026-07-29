package game.client.ui;

import game.client.KfChessClient;
import game.wire.GameEndedMessage;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * The game window's "Resign" control - the client-side sender for the {@code RESIGN}
 * command. The server has always understood it ({@code CommandParser} -> {@code
 * KfChessServer#handleResign} -> {@code Room#resign}); nothing was wired to send it.
 *
 * <p>Confirms before sending: resigning ends the game immediately with no undo, and
 * this button sits beside a board that gets clicked fast during play. Disables itself
 * once the game is over - the server ignores a late RESIGN anyway ({@code Room#resign}
 * returns unless the room is IN_PROGRESS), so this only avoids offering a dead control.
 *
 * <p>Only meaningful for a seated player; the caller omits it for a Viewer, who the
 * server would reject with {@code viewer_cannot_move}.
 */
public final class ResignButton extends JButton {

    public ResignButton(KfChessClient client) {
        super("Resign");
        Styles.secondary(this);

        addActionListener(e -> {
            int choice = JOptionPane.showConfirmDialog(
                this, "Resign this game?", "Resign", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) return;
            setEnabled(false);
            client.sendCommand("RESIGN");
        });

        // Covers both ways the game can end: our own resignation coming back as a
        // GameEndedMessage, and the opponent ending it (king capture, their resign).
        client.addListener(message -> {
            if (message instanceof GameEndedMessage) {
                SwingUtilities.invokeLater(() -> setEnabled(false));
            }
        });
    }
}
