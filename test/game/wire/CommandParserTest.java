package game.wire;

import game.model.PieceColor;
import game.model.PieceKind;
import game.model.Position;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CommandParserTest {

    @Test
    public void parsesTheSlideStyleMoveToken() {
        ClientCommand command = CommandParser.parse("WQe2e5", 8);
        assertTrue(command instanceof MoveCommand);
        MoveCommand move = (MoveCommand) command;
        assertEquals(PieceColor.WHITE, move.getColor());
        assertEquals(PieceKind.QUEEN, move.getKind());
        assertEquals(new Position(6, 4), move.getFrom());
        assertEquals(new Position(3, 4), move.getTo());
    }

    @Test
    public void moveTokenIsCaseInsensitive() {
        ClientCommand command = CommandParser.parse("wqe2e5", 8);
        assertTrue(command instanceof MoveCommand);
    }

    @Test
    public void blackKnightMoveToken() {
        ClientCommand command = CommandParser.parse("BNb8c6", 8);
        MoveCommand move = (MoveCommand) command;
        assertEquals(PieceColor.BLACK, move.getColor());
        assertEquals(PieceKind.KNIGHT, move.getKind());
    }

    @Test
    public void garbageLineIsUnknownNotAnException() {
        ClientCommand command = CommandParser.parse("not a real command", 8);
        assertTrue(command instanceof UnknownCommand);
    }

    @Test
    public void malformedRankIsUnknown() {
        ClientCommand command = CommandParser.parse("we9e9", 8);
        assertTrue(command instanceof UnknownCommand);
    }

    @Test
    public void emptyLineIsUnknown() {
        ClientCommand command = CommandParser.parse("   ", 8);
        assertTrue(command instanceof UnknownCommand);
    }

    @Test
    public void parsesLoginWithUsernameOnly() {
        ClientCommand command = CommandParser.parse("LOGIN alice", 8);
        assertTrue(command instanceof LoginCommand);
        LoginCommand login = (LoginCommand) command;
        assertEquals("alice", login.getUsername());
        assertEquals(null, login.getPassword());
    }

    @Test
    public void parsesLoginWithUsernameAndPassword() {
        ClientCommand command = CommandParser.parse("LOGIN alice secret", 8);
        LoginCommand login = (LoginCommand) command;
        assertEquals("alice", login.getUsername());
        assertEquals("secret", login.getPassword());
    }

    @Test
    public void parsesRegister() {
        ClientCommand command = CommandParser.parse("REGISTER bob hunter2", 8);
        assertTrue(command instanceof RegisterCommand);
        RegisterCommand register = (RegisterCommand) command;
        assertEquals("bob", register.getUsername());
        assertEquals("hunter2", register.getPassword());
    }

    @Test
    public void parsesKeywordOnlyCommands() {
        assertTrue(CommandParser.parse("PLAY", 8) instanceof PlayCommand);
        assertTrue(CommandParser.parse("CANCEL_PLAY", 8) instanceof CancelPlayCommand);
        assertTrue(CommandParser.parse("LEAVE_ROOM", 8) instanceof LeaveRoomCommand);
        assertTrue(CommandParser.parse("RESIGN", 8) instanceof ResignCommand);
    }

    @Test
    public void parsesCreateAndJoinRoom() {
        ClientCommand create = CommandParser.parse("CREATE_ROOM myroom", 8);
        assertTrue(create instanceof CreateRoomCommand);
        assertEquals("myroom", ((CreateRoomCommand) create).getName());

        ClientCommand join = CommandParser.parse("JOIN_ROOM abc123", 8);
        assertTrue(join instanceof JoinRoomCommand);
        assertEquals("abc123", ((JoinRoomCommand) join).getRoomId());
    }

    @Test
    public void unknownKeywordIsUnknownCommand() {
        ClientCommand command = CommandParser.parse("FOOBAR 1 2 3", 8);
        assertTrue(command instanceof UnknownCommand);
    }
}
