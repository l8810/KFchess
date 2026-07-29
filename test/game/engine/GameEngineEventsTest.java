package game.engine;

import game.bus.EventBus;
import game.io.BoardParser;
import game.model.Board;
import game.model.PieceColor;
import game.model.PieceKind;
import game.model.Position;
import game.realtime.RealTimeArbiter;
import game.rules.PieceRuleRegistry;
import game.rules.RuleEngine;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Regression coverage for the Layer-1 EventBus refactor: replays the same
 * king-capture scenario {@code GameEngineTest.checksGameOverBeforeValidation}
 * uses, and asserts both that the right events fire and that {@link GameEngine}'s
 * existing public getters still report the same end state as before the refactor.
 */
public class GameEngineEventsTest {

    @Test
    public void publishesMoveCapturedAndEndedEventsAndKeepsSnapshotConsistent() {
        Board board = BoardParser.parse(Arrays.asList("wR . bK", ". . .", ". . ."));
        EventBus bus = new EventBus();
        GameEngine engine = new GameEngine(
            board, new RuleEngine(PieceRuleRegistry.standard()), new RealTimeArbiter(board), bus);

        List<MoveAcceptedEvent> movesSeen = new ArrayList<>();
        List<PieceCapturedEvent> capturesSeen = new ArrayList<>();
        List<GameEndedEvent> endsSeen = new ArrayList<>();
        List<GameStartedEvent> startsSeen = new ArrayList<>();
        bus.subscribe(MoveAcceptedEvent.class, movesSeen::add);
        bus.subscribe(PieceCapturedEvent.class, capturesSeen::add);
        bus.subscribe(GameEndedEvent.class, endsSeen::add);
        bus.subscribe(GameStartedEvent.class, startsSeen::add);

        engine.start();
        engine.requestMove(new Position(0, 0), new Position(0, 2));
        engine.wait(2000);

        assertEquals(1, startsSeen.size());
        assertEquals(1, movesSeen.size());
        assertEquals(PieceColor.WHITE, movesSeen.get(0).getEntry().getColor());

        assertEquals(1, capturesSeen.size());
        assertEquals(PieceColor.WHITE, capturesSeen.get(0).getCapturingColor());
        assertEquals(PieceKind.KING, capturesSeen.get(0).getCapturedKind());

        assertEquals(1, endsSeen.size());
        assertEquals(PieceColor.WHITE, endsSeen.get(0).getWinner());

        GameSnapshot snapshot = engine.snapshot();
        assertTrue(engine.isGameOver());
        assertTrue(snapshot.isGameOver());
        assertEquals(PieceColor.WHITE, snapshot.getWinner());
        assertEquals(1, snapshot.getMoves().size());
    }

    @Test
    public void threeArgConstructorStillWorksWithoutAnExplicitBus() {
        Board board = BoardParser.parse(Arrays.asList(
            "bR bN bB bQ bK bB bN bR",
            "bP bP bP bP bP bP bP bP",
            ". . . . . . . .",
            ". . . . . . . .",
            ". . . . . . . .",
            ". . . . . . . .",
            "wP wP wP wP wP wP wP wP",
            "wR wN wB wQ wK wB wN wR"
        ));
        GameEngine engine = new GameEngine(board, new RuleEngine(PieceRuleRegistry.standard()), new RealTimeArbiter(board));

        MoveResult result = engine.requestMove(new Position(6, 0), new Position(5, 0));

        assertTrue(result.isAccepted());
        assertFalse(engine.isGameOver());
        assertNotNull(engine.getEventBus());
    }
}
