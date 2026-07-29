package game.client.ui;

import game.client.KfChessClient;
import game.view.Theme;
import game.wire.GameStartedMessage;
import game.wire.MatchFoundMessage;
import game.wire.NoMatchMessage;
import game.wire.RoomCreatedMessage;
import game.wire.RoomJoinedMessage;
import game.wire.ServerMessage;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.function.BiConsumer;

/**
 * Post-login home screen: shows the player's rating and offers a Play button
 * (ELO-ranged matchmaking) and a Room button (create/join by id, see {@code RoomDialog}).
 */
public final class HomeWindow {

    private static final int BUTTON_WIDTH = 240;

    private final JFrame frame;
    private final JLabel statusLabel;
    private final JButton playButton;

    /** Set once we've created a room and are waiting for an opponent; consumed when {@link GameStartedMessage} arrives. */
    private String createdRoomId;

    /** {@code onEnterRoom} receives (roomId, role) once a game is ready to display. */
    public HomeWindow(KfChessClient client, String username, int rating,
                       BiConsumer<String, String> onEnterRoom, Runnable onRoomButtonClicked) {
        frame = new JFrame("Kung Fu Chess");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel page = Styles.page(new JPanel(new BorderLayout()));
        page.setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        JPanel card = Styles.card(new JPanel(), 26);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel wordmark = Styles.muted(new JLabel("KUNG FU CHESS"));
        wordmark.setForeground(Theme.ACCENT);
        wordmark.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(wordmark);
        card.add(Box.createVerticalStrut(14));

        JLabel name = Styles.title(new JLabel(username));
        name.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(name);
        card.add(Box.createVerticalStrut(4));

        JLabel ratingLabel = Styles.muted(new JLabel("Rating " + rating));
        ratingLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(ratingLabel);
        card.add(Box.createVerticalStrut(22));

        playButton = sized(Styles.primary(new JButton("Play")));
        card.add(playButton);
        card.add(Box.createVerticalStrut(10));

        JButton roomButton = sized(Styles.secondary(new JButton("Room")));
        card.add(roomButton);
        card.add(Box.createVerticalStrut(18));

        statusLabel = Styles.muted(new JLabel(" "));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(statusLabel);

        playButton.addActionListener(e -> {
            statusLabel.setText("Searching for an opponent (up to 60s)...");
            playButton.setEnabled(false);
            client.sendCommand("PLAY");
        });
        roomButton.addActionListener(e -> onRoomButtonClicked.run());

        client.addListener(message -> handleMessage(message, onEnterRoom));

        page.add(card, BorderLayout.CENTER);
        frame.setContentPane(page);
        frame.pack();
        frame.setLocationRelativeTo(null);
    }

    /** Pins both buttons to one width so the stack reads as a column, not two odd shapes. */
    private static JButton sized(JButton button) {
        Dimension size = new Dimension(BUTTON_WIDTH, button.getPreferredSize().height);
        button.setPreferredSize(size);
        button.setMaximumSize(size);
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        return button;
    }

    private void handleMessage(ServerMessage message, BiConsumer<String, String> onEnterRoom) {
        if (message instanceof MatchFoundMessage matchFound) {
            SwingUtilities.invokeLater(() -> {
                frame.dispose();
                onEnterRoom.accept(matchFound.getRoomId(), matchFound.getColor());
            });
        } else if (message instanceof RoomCreatedMessage roomCreated) {
            // We're the creator (seated White, alone): show the id to hand to the
            // opponent and wait here - GameStartedMessage is what moves us into the
            // game window, once they actually join.
            SwingUtilities.invokeLater(() -> {
                createdRoomId = roomCreated.getRoomId();
                statusLabel.setText("Room " + createdRoomId + " - share this code, waiting for opponent...");
            });
        } else if (message instanceof GameStartedMessage) {
            if (createdRoomId != null) {
                SwingUtilities.invokeLater(() -> {
                    frame.dispose();
                    onEnterRoom.accept(createdRoomId, "WHITE");
                });
            }
        } else if (message instanceof RoomJoinedMessage roomJoined) {
            // Unprompted (not a reply to a Room-button click, which handles its own dialog):
            // this is the server resuming us into a room we disconnected from.
            SwingUtilities.invokeLater(() -> {
                frame.dispose();
                onEnterRoom.accept(roomJoined.getRoomId(), roomJoined.getRole());
            });
        } else if (message instanceof NoMatchMessage noMatch) {
            SwingUtilities.invokeLater(() -> {
                statusLabel.setText("No match found (" + noMatch.getReason() + "). Try again.");
                playButton.setEnabled(true);
            });
        }
    }

    public void show() {
        frame.setVisible(true);
    }
}
