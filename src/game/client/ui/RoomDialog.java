package game.client.ui;

import game.client.KfChessClient;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Frame;

/**
 * "Room" button's dialog: a room-code field plus Create/Join/Cancel buttons. Only sends
 * the command and closes - {@link HomeWindow} already reacts to whatever {@code
 * RoomJoinedMessage} comes back (the same listener that handles matchmaking and
 * reconnect), so there's exactly one place that transitions into the game window.
 */
public final class RoomDialog {

    private final JDialog dialog;

    public RoomDialog(KfChessClient client) {
        dialog = new JDialog((Frame) null, "Room", true);

        JPanel page = Styles.page(new JPanel(new BorderLayout()));
        page.setBorder(BorderFactory.createEmptyBorder(22, 22, 22, 22));

        JPanel card = Styles.card(new JPanel(), 20);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel heading = Styles.title(new JLabel("Play a friend"));
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(heading);
        card.add(Box.createVerticalStrut(6));

        JLabel hint = Styles.muted(new JLabel("Create a room, or enter a code to join."));
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);
        // A few pixels of slack: JLabel's preferred width rounds a hair short of what the
        // antialiased string actually needs, which clips the last character after pack().
        hint.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
        card.add(hint);
        card.add(Box.createVerticalStrut(16));

        JTextField roomField = Styles.field(new JTextField(18));
        roomField.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(roomField);
        card.add(Box.createVerticalStrut(16));

        JPanel buttons = Styles.page(new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)));
        buttons.setOpaque(false);
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton createButton = Styles.primary(new JButton("Create"));
        JButton joinButton = Styles.secondary(new JButton("Join"));
        JButton cancelButton = Styles.secondary(new JButton("Cancel"));
        buttons.add(cancelButton);
        buttons.add(joinButton);
        buttons.add(createButton);
        card.add(buttons);

        createButton.addActionListener(e -> {
            String name = roomField.getText().trim();
            client.sendCommand("CREATE_ROOM " + (name.isEmpty() ? "room" : name));
            dialog.dispose();
        });
        joinButton.addActionListener(e -> {
            String roomId = roomField.getText().trim();
            if (!roomId.isEmpty()) client.sendCommand("JOIN_ROOM " + roomId);
            dialog.dispose();
        });
        cancelButton.addActionListener(e -> dialog.dispose());

        page.add(card, BorderLayout.CENTER);
        dialog.setContentPane(page);
        dialog.pack();
        dialog.setLocationRelativeTo(null);
    }

    public void showDialog() {
        dialog.setVisible(true);
    }
}
