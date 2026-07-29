package game.wire;

import game.model.PieceColor;
import game.model.PieceKind;
import game.model.Position;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses one line of client input into a {@link ClientCommand}. Never throws -
 * anything unrecognized or malformed becomes an {@link UnknownCommand} so the
 * server can reply with an error instead of crashing the connection.
 *
 * <p>A move is the slide's bare 6-character token (e.g. "WQe2e5" = color + piece
 * letter + from-square + to-square), with no keyword. A jump is the same idea
 * with only one square (e.g. "WQe2" = color + piece letter + square). Every
 * other command is {@code KEYWORD arg arg...}.
 */
public final class CommandParser {

    private static final Pattern MOVE_PATTERN =
        Pattern.compile("^([wWbB])([kKqQrRbBnNpP])([a-hA-H][1-8])([a-hA-H][1-8])$");
    private static final Pattern JUMP_PATTERN =
        Pattern.compile("^([wWbB])([kKqQrRbBnNpP])([a-hA-H][1-8])$");

    private CommandParser() {}

    public static ClientCommand parse(String rawLine, int boardHeight) {
        String line = rawLine == null ? "" : rawLine.trim();
        if (line.isEmpty()) return new UnknownCommand(rawLine, "empty_command");

        Matcher moveMatch = MOVE_PATTERN.matcher(line);
        if (moveMatch.matches()) {
            return parseMove(rawLine, moveMatch, boardHeight);
        }

        Matcher jumpMatch = JUMP_PATTERN.matcher(line);
        if (jumpMatch.matches()) {
            return parseJump(rawLine, jumpMatch, boardHeight);
        }

        String[] parts = line.split("\\s+");
        String keyword = parts[0].toUpperCase(Locale.ROOT);
        switch (keyword) {
            case "LOGIN":
                if (parts.length == 2) return new LoginCommand(parts[1], null);
                if (parts.length >= 3) return new LoginCommand(parts[1], parts[2]);
                return new UnknownCommand(rawLine, "missing_args:LOGIN");
            case "REGISTER":
                if (parts.length >= 3) return new RegisterCommand(parts[1], parts[2]);
                return new UnknownCommand(rawLine, "missing_args:REGISTER");
            case "PLAY":
                return new PlayCommand();
            case "CANCEL_PLAY":
                return new CancelPlayCommand();
            case "CREATE_ROOM":
                if (parts.length >= 2) return new CreateRoomCommand(parts[1]);
                return new UnknownCommand(rawLine, "missing_args:CREATE_ROOM");
            case "JOIN_ROOM":
                if (parts.length >= 2) return new JoinRoomCommand(parts[1]);
                return new UnknownCommand(rawLine, "missing_args:JOIN_ROOM");
            case "LEAVE_ROOM":
                return new LeaveRoomCommand();
            case "RESIGN":
                return new ResignCommand();
            default:
                return new UnknownCommand(rawLine, "unknown_keyword:" + keyword);
        }
    }

    private static ClientCommand parseMove(String rawLine, Matcher moveMatch, int boardHeight) {
        try {
            PieceColor color = PieceColor.fromPrefix(Character.toLowerCase(moveMatch.group(1).charAt(0)));
            PieceKind kind = PieceKind.fromLetter(Character.toUpperCase(moveMatch.group(2).charAt(0)));
            Position from = SquareNotation.parse(moveMatch.group(3), boardHeight);
            Position to = SquareNotation.parse(moveMatch.group(4), boardHeight);
            return new MoveCommand(color, kind, from, to);
        } catch (IllegalArgumentException e) {
            return new UnknownCommand(rawLine, "bad_move_token");
        }
    }

    private static ClientCommand parseJump(String rawLine, Matcher jumpMatch, int boardHeight) {
        try {
            PieceColor color = PieceColor.fromPrefix(Character.toLowerCase(jumpMatch.group(1).charAt(0)));
            PieceKind kind = PieceKind.fromLetter(Character.toUpperCase(jumpMatch.group(2).charAt(0)));
            Position at = SquareNotation.parse(jumpMatch.group(3), boardHeight);
            return new JumpCommand(color, kind, at);
        } catch (IllegalArgumentException e) {
            return new UnknownCommand(rawLine, "bad_jump_token");
        }
    }
}
