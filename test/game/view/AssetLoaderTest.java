package game.view;

import game.config.GameConfig;
import game.model.PieceColor;
import game.model.PieceKind;
import game.model.PieceState;
import org.junit.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Loading the real sprite pack from {@code assets/} - no stand-in images. */
public class AssetLoaderTest {

    private static final Color BACKDROP = new Color(0xFF, 0x00, 0xFF);

    @Test
    public void everyPieceKindColorAndStateHasALoadedFrame() {
        AssetLoader assets = TestAssets.loader();

        for (PieceKind kind : PieceKind.values()) {
            for (PieceColor color : PieceColor.values()) {
                for (PieceState state : new PieceState[] {
                        PieceState.IDLE, PieceState.MOVING, PieceState.JUMPING,
                        PieceState.SHORT_REST, PieceState.LONG_REST }) {
                    assertNotNull(kind + "/" + color + "/" + state, assets.frameFor(kind, color, state, 0));
                }
            }
        }
    }

    /**
     * The checklist's "transparent piece images draw correctly": a sprite composited onto a
     * coloured canvas must leave the canvas showing around the piece rather than stamping an
     * opaque rectangle over it.
     */
    @Test
    public void pieceFramesCompositeWithTransparencyRatherThanAsOpaqueBoxes() {
        AssetLoader assets = TestAssets.loader();
        Img frame = assets.frameFor(PieceKind.KING, PieceColor.WHITE, PieceState.IDLE, 0);
        int size = assets.getPieceSize();
        Img canvas = Img.blank(size, size, BACKDROP);

        frame.drawOn(canvas, 0, 0);

        assertEquals("the frame's corner is padding and must stay fully transparent",
            BACKDROP.getRGB(), canvas.get().getRGB(0, 0));
        assertTrue("the piece itself must actually paint something", anyPixelDiffers(canvas.get(), BACKDROP));
    }

    @Test
    public void framesArePaddedToAUniformSizeSoAnimationDoesNotJitter() {
        AssetLoader assets = TestAssets.loader();
        int size = assets.getPieceSize();

        for (PieceState state : new PieceState[] { PieceState.IDLE, PieceState.MOVING, PieceState.JUMPING }) {
            for (long elapsed : new long[] { 0, 150, 400, 900 }) {
                BufferedImage frame = assets.frameFor(PieceKind.PAWN, PieceColor.BLACK, state, elapsed).get();
                assertEquals(size, frame.getWidth());
                assertEquals(size, frame.getHeight());
            }
        }
    }

    @Test
    public void piecesAreDrawnSmallerThanACellSoNeighboursDoNotTouch() {
        assertTrue(TestAssets.loader().getPieceSize() < GameConfig.CELL_SIZE);
    }

    /** The animation the checklist asks about: the frame shown has to change as time passes. */
    @Test
    public void aMovingPieceCyclesThroughDifferentFramesOverTime() {
        AssetLoader assets = TestAssets.loader();

        BufferedImage first = assets.frameFor(PieceKind.QUEEN, PieceColor.WHITE, PieceState.MOVING, 0).get();
        boolean sawADifferentFrame = false;
        for (long elapsed = 50; elapsed <= 2000; elapsed += 50) {
            BufferedImage later = assets.frameFor(PieceKind.QUEEN, PieceColor.WHITE, PieceState.MOVING, elapsed).get();
            if (!pixelsEqual(first, later)) {
                sawADifferentFrame = true;
                break;
            }
        }

        assertTrue("a moving piece should not be a single static frame", sawADifferentFrame);
    }

    @Test
    public void freshBoardCanvasIsANewCopyEachTime() {
        AssetLoader assets = TestAssets.loader();

        Img first = assets.freshBoardCanvas();
        int before = first.get().getRGB(5, 5);
        first.fillRect(0, 0, 20, 20, BACKDROP);

        assertEquals("drawing on one frame must not leak into the next",
            before, assets.freshBoardCanvas().get().getRGB(5, 5));
    }

    @Test
    public void boardCanvasIsSizedToTheWholeBoard() {
        BufferedImage board = TestAssets.loader().freshBoardCanvas().get();

        assertEquals(TestAssets.BOARD_CELLS * GameConfig.CELL_SIZE, board.getWidth());
        assertEquals(TestAssets.BOARD_CELLS * GameConfig.CELL_SIZE, board.getHeight());
    }

    @Test(expected = IllegalStateException.class)
    public void aStateWithNoLoadedClipFailsLoudly() {
        TestAssets.loader().frameFor(PieceKind.KING, PieceColor.WHITE, PieceState.CAPTURED, 0);
    }

    /** The config is read before the sprites, so a wrong root surfaces as a config failure. */
    @Test(expected = IllegalStateException.class)
    public void aMissingSpriteFolderIsReported() {
        new AssetLoader("assets/images/board.png", "assets/images/not-a-real-folder", 8, 8, GameConfig.CELL_SIZE);
    }

    private static boolean anyPixelDiffers(BufferedImage image, Color background) {
        return Pixels.anyPixelDiffersFrom(image, background.getRGB());
    }

    private static boolean pixelsEqual(BufferedImage a, BufferedImage b) {
        return Pixels.identical(a, b);
    }
}
