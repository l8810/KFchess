package game.client.ui;

import game.view.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

/**
 * Status strip shown above the board: game start/end text (Layer 1's
 * {@code AnimationTriggerSubscriber} hook), a disconnect auto-resign countdown (Layer 6),
 * or a rejected-command explanation ({@link ServerErrorReporter}).
 * {@link #setBannerText} is safe to call from any thread.
 */
public final class GameBanner extends JLabel {

    public GameBanner() {
        super(" ", SwingConstants.CENTER);
        setFont(Styles.BANNER);
        setForeground(Theme.ACCENT_WARM);
        setOpaque(true);
        setBackground(Theme.SURFACE);
        setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
    }

    public void setBannerText(String text) {
        SwingUtilities.invokeLater(() -> setText(text == null || text.isEmpty() ? " " : text));
    }

    /**
     * Blanks the banner only if {@code text} is still the thing being shown, so a
     * message that expires on a timer ({@link ServerErrorReporter}) cannot wipe out a
     * later and more important one - "White Wins!", say, that landed in the meantime.
     */
    public void clearIfShowing(String text) {
        SwingUtilities.invokeLater(() -> {
            if (getText().equals(text)) setText(" ");
        });
    }
}
