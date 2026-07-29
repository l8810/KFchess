package game.view;

import game.config.GameConfig;
import game.engine.GameSnapshot;
import game.model.PieceColor;
import game.model.PieceKind;
import game.model.PieceState;
import org.junit.Test;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Board rendering: pieces, the selection highlight, cooldown curtains and the game-over card. */
public class ImgRendererTest {

    private static final int CELL = GameConfig.CELL_SIZE;

    private final ImgRenderer renderer = new ImgRenderer(TestAssets.loader(), CELL);

    @Test
    public void rendersACanvasTheSizeOfTheBoard() {
        BufferedImage image = renderer.render(snapshot(Collections.emptyList(), null, null, false, null)).get();

        assertEquals(8 * CELL, image.getWidth());
        assertEquals(8 * CELL, image.getHeight());
    }

    @Test
    public void anEmptyBoardRendersExactlyTheBoardBackground() {
        BufferedImage rendered = renderer.render(snapshot(Collections.emptyList(), null, null, false, null)).get();

        assertTrue("nothing should be drawn over a piece-free, unselected board",
            Pixels.identical(rendered, TestAssets.loader().freshBoardCanvas().get()));
    }

    @Test
    public void aPieceIsDrawnInsideItsOwnCell() {
        GameSnapshot snapshot = snapshot(
            Collections.singletonList(piece(PieceKind.ROOK, PieceColor.WHITE, 3, 5, PieceState.IDLE, 0)),
            null, null, false, null);

        BufferedImage rendered = renderer.render(snapshot).get();

        Rectangle changed = changedBounds(rendered, TestAssets.loader().freshBoardCanvas().get());
        assertTrue("something should have been drawn", changed != null);
        assertTrue("the piece must stay within its cell",
            new Rectangle(5 * CELL, 3 * CELL, CELL, CELL).contains(changed));
    }

    /**
     * The outline is stroked with antialiasing on, so it feathers about a pixel past the
     * cell edge. What matters is that it stays out of the neighbouring cells' interiors.
     */
    @Test
    public void theSelectionHighlightTouchesOnlyTheSelectedCell() {
        GameSnapshot plain = snapshot(Collections.emptyList(), null, null, false, null);
        GameSnapshot selected = snapshot(Collections.emptyList(), 6, 3, false, null);

        Rectangle changed = changedBounds(renderer.render(selected).get(), renderer.render(plain).get());

        assertTrue("the highlight should have drawn something", changed != null);
        Rectangle cellWithFeather = new Rectangle(3 * CELL - 2, 6 * CELL - 2, CELL + 4, CELL + 4);
        assertTrue("the highlight must not bleed into neighbouring cells",
            cellWithFeather.contains(changed));
    }

    /**
     * The cooldown curtain is the only cue that a piece cannot be moved yet. Asserted on the
     * strip above the sprite: a piece is inset inside its cell, so those rows are board
     * background unless a curtain is covering them - which keeps this test about the overlay
     * rather than about which animation frame the state happens to be showing.
     */
    @Test
    public void aRestingPieceIsCoveredByACooldownCurtain() {
        BufferedImage resting = renderCell(PieceState.LONG_REST, 0);

        assertTrue("a fresh rest should cover the top of the cell", topStripIsCovered(resting));
    }

    @Test
    public void anIdlePieceHasNoCurtain() {
        assertFalse("an idle piece must be freely movable and unmarked", topStripIsCovered(renderCell(PieceState.IDLE, 0)));
    }

    @Test
    public void anExpiredCooldownDrawsNoCurtainAtAll() {
        BufferedImage expired = renderCell(PieceState.LONG_REST, GameConfig.LONG_REST_MS * 2);

        assertFalse("once the rest elapses the curtain must be gone", topStripIsCovered(expired));
    }

    @Test
    public void aShortRestGetsACurtainThatClearsOnItsOwnShorterTimer() {
        assertTrue(topStripIsCovered(renderCell(PieceState.SHORT_REST, 0)));
        assertFalse(topStripIsCovered(renderCell(PieceState.SHORT_REST, GameConfig.SHORT_REST_MS + 100)));
    }

    /**
     * Compares elapsed times that all land on the same animation frame (the long_rest clip
     * loops over 5 frames at 6fps, so 166ms x {6,11,16,21} all show frame 1) - what is left
     * between the renders is the curtain alone, which must shrink as the timer runs down.
     */
    @Test
    public void theCooldownCurtainDrainsAsTheRestElapses() {
        assertSameSpriteFrame(996, 1826, 2656, 3486);
        BufferedImage noCurtain = renderCell(PieceState.LONG_REST, 3486);

        int early = countDifferences(renderCell(PieceState.LONG_REST, 996), noCurtain);
        int middle = countDifferences(renderCell(PieceState.LONG_REST, 1826), noCurtain);
        int late = countDifferences(renderCell(PieceState.LONG_REST, 2656), noCurtain);

        assertTrue("the curtain should shrink over time: " + early + " > " + middle + " > " + late,
            early > middle && middle > late && late > 0);
    }

    @Test
    public void theGameOverCardIsDrawnOverTheWholeBoard() {
        GameSnapshot playing = snapshot(Collections.emptyList(), null, null, false, null);
        GameSnapshot finished = snapshot(Collections.emptyList(), null, null, true, PieceColor.WHITE);

        Rectangle changed = changedBounds(renderer.render(finished).get(), renderer.render(playing).get());

        assertTrue(changed != null);
        assertTrue("the dim layer should cover the board", changed.width > 7 * CELL);
    }

    @Test
    public void aDrawAndAWinLookDifferent() {
        BufferedImage whiteWins = renderer.render(
            snapshot(Collections.emptyList(), null, null, true, PieceColor.WHITE)).get();
        BufferedImage drawn = renderer.render(
            snapshot(Collections.emptyList(), null, null, true, null)).get();

        assertTrue(countDifferences(whiteWins, drawn) > 0);
    }

    // ---------- helpers ----------

    private static final int TEST_ROW = 4;
    private static final int TEST_COL = 4;

    /** One white pawn at {@link #TEST_ROW}/{@link #TEST_COL} in the given state, on an otherwise empty board. */
    private BufferedImage renderCell(PieceState state, long elapsed) {
        return renderer.render(snapshot(
            Collections.singletonList(piece(PieceKind.PAWN, PieceColor.WHITE, TEST_ROW, TEST_COL, state, elapsed)),
            null, null, false, null)).get();
    }

    /**
     * True when the rows above the sprite differ from the bare board - i.e. an overlay is
     * covering them. The sprite is centred in the cell and never reaches these rows.
     */
    private static boolean topStripIsCovered(BufferedImage rendered) {
        int inset = (CELL - TestAssets.loader().getPieceSize()) / 2;
        Rectangle strip = new Rectangle(TEST_COL * CELL, TEST_ROW * CELL, CELL, inset);
        return Pixels.differsInside(rendered, TestAssets.loader().freshBoardCanvas().get(), strip);
    }

    /** Guards the premise of the drain test: these elapsed times must all show one frame. */
    private static void assertSameSpriteFrame(long... elapsedTimes) {
        BufferedImage first = TestAssets.loader()
            .frameFor(PieceKind.PAWN, PieceColor.WHITE, PieceState.LONG_REST, elapsedTimes[0]).get();
        for (long elapsed : elapsedTimes) {
            BufferedImage other = TestAssets.loader()
                .frameFor(PieceKind.PAWN, PieceColor.WHITE, PieceState.LONG_REST, elapsed).get();
            assertEquals("elapsed " + elapsed + " no longer lands on the same animation frame - "
                + "the sprite pack's frame rate or frame count changed", 0, countDifferences(first, other));
        }
    }

    private static GameSnapshot.PieceView piece(PieceKind kind, PieceColor color, int row, int col,
                                                 PieceState state, long elapsed) {
        return new GameSnapshot.PieceView(
            kind + "-" + color + "-" + row + col, kind, color, col * CELL, row * CELL, state, elapsed);
    }

    private static GameSnapshot snapshot(List<GameSnapshot.PieceView> pieces, Integer selectedRow,
                                          Integer selectedCol, boolean gameOver, PieceColor winner) {
        return new GameSnapshot(8, 8, pieces, selectedRow, selectedCol, gameOver, winner, 0, 0,
            Arrays.asList());
    }

    private static Rectangle changedBounds(BufferedImage a, BufferedImage b) {
        return Pixels.changedBounds(a, b);
    }

    private static int countDifferences(BufferedImage a, BufferedImage b) {
        return Pixels.countDifferences(a, b);
    }
}
