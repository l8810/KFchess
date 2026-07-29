package game.client.ui;

import game.client.KfChessClient;
import game.wire.ErrorMessage;

import javax.swing.Timer;

/**
 * Shows server rejections in the game banner. The client used to drop {@link ErrorMessage}
 * on the floor, so a refused command - wrong colour, a piece still resting, an illegal
 * destination - looked exactly like a click that never registered.
 *
 * <p>Each message clears itself after a few seconds via {@link GameBanner#clearIfShowing},
 * because the banner is shared with the game start/end captions and a stale complaint
 * should not sit over the board.
 */
public final class ServerErrorReporter {

    private static final int VISIBLE_MS = 3000;

    private final GameBanner banner;

    public ServerErrorReporter(GameBanner banner) {
        this.banner = banner;
    }

    public void register(KfChessClient client) {
        client.addListener(message -> {
            if (!(message instanceof ErrorMessage error)) return;
            String text = describe(error.getReason());
            banner.setBannerText(text);

            Timer expiry = new Timer(VISIBLE_MS, e -> banner.clearIfShowing(text));
            expiry.setRepeats(false);
            expiry.start();
        });
    }

    /**
     * Wire reasons are snake_case tokens meant for logs. Anything unmapped still reaches
     * the player with its raw token attached rather than being swallowed - an unhelpful
     * message beats no message when a command is being refused.
     */
    static String describe(String reason) {
        if (reason == null) return "Move refused";
        switch (reason) {
            case "wrong_color":          return "That is not your piece";
            case "viewer_cannot_move":   return "You are watching this game, not playing it";
            case "motion_in_progress":   return "That piece is still moving or resting";
            case "illegal_piece_move":   return "That piece cannot move there";
            case "friendly_destination": return "One of your own pieces is already there";
            case "empty_source":         return "There is no piece on that square";
            case "outside_board":        return "That square is off the board";
            case "game_over":            return "The game is over";
            case "not_in_room":          return "You are not in a game";
            case "room_not_found":       return "No room with that code";
            case "not_authenticated":    return "You are not logged in";
            default:                     return "Command refused (" + reason + ")";
        }
    }
}
