package game.view;

import game.config.GameConfig;
import game.engine.GameSnapshot;
import game.engine.MoveLogEntry;
import game.model.PieceColor;
import org.junit.Test;

import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The full window picture: title bar, a player card per side, coordinates, and the board inside them. */
public class GameSceneRendererTest {

    private static final int CELL = GameConfig.CELL_SIZE;

    private final GameSceneRenderer scene = newScene("Black Player", "White Player");

    private static GameSceneRenderer newScene(String blackName, String whiteName) {
        return new GameSceneRenderer(
            new ImgRenderer(TestAssets.loader(), CELL), 8, 8, CELL, blackName, whiteName);
    }

    @Test
    public void theCanvasIsWiderThanTheBoardToFitACardOnEachSide() {
        int boardWidth = 8 * CELL;

        assertTrue(scene.getCanvasWidth() > boardWidth);
        assertTrue("room for the left card", scene.getBoardOriginX() > 0);
        assertTrue("room for the right card",
            scene.getCanvasWidth() - (scene.getBoardOriginX() + boardWidth) > 0);
    }

    @Test
    public void renderProducesAnImageOfTheReportedCanvasSize() {
        BufferedImage image = scene.render(emptySnapshot()).get();

        assertEquals(scene.getCanvasWidth(), image.getWidth());
        assertEquals(scene.getCanvasHeight(), image.getHeight());
    }

    /** Input handling converts clicks using these offsets, so they must match where the board is drawn. */
    @Test
    public void theBoardIsDrawnExactlyAtTheReportedOrigin() {
        BufferedImage rendered = scene.render(emptySnapshot()).get();
        BufferedImage board = TestAssets.loader().freshBoardCanvas().get();

        for (int y = 0; y < board.getHeight(); y += 37) {
            for (int x = 0; x < board.getWidth(); x += 37) {
                assertEquals("board pixel " + x + "," + y + " is not at the reported origin",
                    board.getRGB(x, y),
                    rendered.getRGB(scene.getBoardOriginX() + x, scene.getBoardOriginY() + y));
            }
        }
    }

    @Test
    public void theBoardOriginLeavesRoomForTheTitleBarAndTheLeftCard() {
        assertTrue(scene.getBoardOriginX() > 0);
        assertTrue(scene.getBoardOriginY() > 0);
        assertTrue(scene.getCanvasHeight() > scene.getBoardOriginY() + 8 * CELL);
    }

    @Test
    public void differentPlayerNamesProduceADifferentPicture() {
        BufferedImage a = newScene("Black Player", "White Player").render(emptySnapshot()).get();
        BufferedImage b = newScene("player_two", "player_one").render(emptySnapshot()).get();

        assertTrue(differenceCount(a, b) > 0);
    }

    @Test
    public void theCapturedScoreIsShownForEachSide() {
        BufferedImage nothingTaken = scene.render(emptySnapshot()).get();
        BufferedImage whiteAhead = scene.render(snapshotWith(5, 0, Collections.emptyList())).get();
        BufferedImage blackAhead = scene.render(snapshotWith(0, 5, Collections.emptyList())).get();

        assertTrue(differenceCount(whiteAhead, nothingTaken) > 0);
        assertTrue("each side's score is drawn on its own card",
            differenceCount(whiteAhead, blackAhead) > 0);
    }

    @Test
    public void theMoveLogIsDrawnOnTheCards() {
        List<MoveLogEntry> moves = Arrays.asList(
            new MoveLogEntry(PieceColor.WHITE, "e4", 0),
            new MoveLogEntry(PieceColor.BLACK, "e5", 2000),
            new MoveLogEntry(PieceColor.WHITE, "Nf3", 2500));

        BufferedImage withMoves = scene.render(snapshotWith(0, 0, moves)).get();

        assertTrue(differenceCount(withMoves, scene.render(emptySnapshot()).get()) > 0);
    }

    /** Only the moving side's own rows belong on its card. */
    @Test
    public void eachCardShowsOnlyItsOwnColoursMoves() {
        BufferedImage whiteOnly = scene.render(snapshotWith(0, 0,
            Collections.singletonList(new MoveLogEntry(PieceColor.WHITE, "e4", 0)))).get();
        BufferedImage blackOnly = scene.render(snapshotWith(0, 0,
            Collections.singletonList(new MoveLogEntry(PieceColor.BLACK, "e5", 0)))).get();

        assertTrue(differenceCount(whiteOnly, blackOnly) > 0);
    }

    /** A long game must not spill rows past the bottom of the card. */
    @Test
    public void aLongMoveLogStillFitsInsideTheCanvas() {
        MoveLogEntry[] many = new MoveLogEntry[120];
        for (int i = 0; i < many.length; i++) {
            many[i] = new MoveLogEntry(PieceColor.WHITE, "e" + (i % 8 + 1), i * 1000);
        }

        BufferedImage image = scene.render(snapshotWith(0, 0, Arrays.asList(many))).get();

        assertEquals(scene.getCanvasHeight(), image.getHeight());
    }

    @Test
    public void aGameOverSnapshotStillRendersTheWholeScene() {
        GameSnapshot finished = new GameSnapshot(8, 8, Collections.emptyList(), null, null,
            true, PieceColor.BLACK, 3, 9, Collections.emptyList());

        BufferedImage image = scene.render(finished).get();

        assertEquals(scene.getCanvasWidth(), image.getWidth());
        assertTrue(differenceCount(image, scene.render(emptySnapshot()).get()) > 0);
    }

    private static GameSnapshot emptySnapshot() {
        return snapshotWith(0, 0, Collections.emptyList());
    }

    private static GameSnapshot snapshotWith(int whiteScore, int blackScore, List<MoveLogEntry> moves) {
        return new GameSnapshot(8, 8, Collections.emptyList(), null, null, false, null,
            whiteScore, blackScore, moves);
    }

    private static int differenceCount(BufferedImage a, BufferedImage b) {
        return Pixels.countDifferences(a, b);
    }
}
