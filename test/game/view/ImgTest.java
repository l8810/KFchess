package game.view;

import org.junit.Test;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.image.BufferedImage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** The single drawing primitive the whole view layer is built on. */
public class ImgTest {

    private static final Color RED = new Color(0xFF, 0x00, 0x00);
    private static final Color BLUE = new Color(0x00, 0x00, 0xFF);

    @Test
    public void blankProducesACanvasOfTheRequestedSizeAndColor() {
        Img img = Img.blank(40, 25, RED);

        assertEquals(40, img.get().getWidth());
        assertEquals(25, img.get().getHeight());
        assertEquals(RED.getRGB(), img.get().getRGB(0, 0));
        assertEquals(RED.getRGB(), img.get().getRGB(39, 24));
    }

    @Test
    public void fillRectPaintsOnlyInsideItsBounds() {
        Img img = Img.blank(20, 20, RED);

        img.fillRect(5, 5, 10, 10, BLUE);

        assertEquals(BLUE.getRGB(), img.get().getRGB(5, 5));
        assertEquals(BLUE.getRGB(), img.get().getRGB(14, 14));
        assertEquals(RED.getRGB(), img.get().getRGB(4, 5));
        assertEquals(RED.getRGB(), img.get().getRGB(15, 15));
    }

    @Test
    public void drawRectOutlinesWithoutFilling() {
        Img img = Img.blank(20, 20, RED);

        img.drawRect(2, 2, 10, 10, BLUE, 1);

        assertEquals(BLUE.getRGB(), img.get().getRGB(2, 2));
        assertEquals("the interior must stay untouched", RED.getRGB(), img.get().getRGB(7, 7));
    }

    /** Every frame starts from a copy; if copy aliased the source, frames would accumulate. */
    @Test
    public void copyIsIndependentOfTheOriginal() {
        Img original = Img.blank(10, 10, RED);

        Img copy = original.copy();
        copy.fillRect(0, 0, 10, 10, BLUE);

        assertEquals(RED.getRGB(), original.get().getRGB(5, 5));
        assertEquals(BLUE.getRGB(), copy.get().getRGB(5, 5));
    }

    @Test
    public void drawOnCompositesOneImageOntoAnother() {
        Img target = Img.blank(20, 20, RED);
        Img patch = Img.blank(5, 5, BLUE);

        patch.drawOn(target, 10, 10);

        assertEquals(BLUE.getRGB(), target.get().getRGB(12, 12));
        assertEquals(RED.getRGB(), target.get().getRGB(9, 9));
    }

    /** A patch that would run past the edge is rejected rather than silently clipped. */
    @Test
    public void drawOnRejectsAPatchThatDoesNotFit() {
        Img target = Img.blank(10, 10, RED);
        Img patch = Img.blank(5, 5, BLUE);

        try {
            patch.drawOn(target, 8, 8);
            fail("expected the out-of-bounds patch to be rejected");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("exceeds"));
        }
    }

    @Test
    public void textWidthGrowsWithTheStringAndTheFontSize() {
        Img img = Img.blank(200, 50, RED);

        int shortText = img.textWidth("a", 1.0f);
        int longText = img.textWidth("aaaaaaaa", 1.0f);
        int bigger = img.textWidth("a", 3.0f);

        assertTrue(longText > shortText);
        assertTrue(bigger > shortText);
    }

    @Test
    public void putTextMarksThePixelsItDrawsOver() {
        Img img = Img.blank(200, 50, RED);

        img.putText("HELLO", 10, 30, 2.0f, BLUE, 1);

        assertTrue("some pixel should have changed", differsFromBackground(img.get(), RED));
    }

    @Test
    public void roundRectsPaintTheirInteriorButLeaveTheCornerAlone() {
        Img img = Img.blank(40, 40, RED);

        img.fillRoundRect(0, 0, 40, 40, 20, BLUE);

        assertEquals(BLUE.getRGB(), img.get().getRGB(20, 20));
        assertEquals("a rounded corner should not be filled", RED.getRGB(), img.get().getRGB(0, 0));
    }

    @Test
    public void drawRoundRectOutlinesTheCard() {
        Img img = Img.blank(40, 40, RED);

        img.drawRoundRect(0, 0, 39, 39, 12, BLUE, 1);

        assertEquals(RED.getRGB(), img.get().getRGB(20, 20));
        assertTrue(differsFromBackground(img.get(), RED));
    }

    @Test
    public void readLoadsTheBoardImageAndRescalesIt() {
        Img board = new Img().read("assets/images/board.png", new Dimension(160, 160), false, null);

        assertEquals(160, board.get().getWidth());
        assertEquals(160, board.get().getHeight());
    }

    @Test(expected = IllegalArgumentException.class)
    public void readRejectsAMissingFile() {
        new Img().read("assets/images/definitely-not-here.png");
    }

    @Test
    public void operationsOnAnUnloadedImageFailLoudly() {
        try {
            new Img().fillRect(0, 0, 1, 1, RED);
            fail("expected an unloaded image to reject drawing");
        } catch (IllegalStateException expected) {
            assertNotEquals("", expected.getMessage());
        }
    }

    private static boolean differsFromBackground(BufferedImage image, Color background) {
        return Pixels.anyPixelDiffersFrom(image, background.getRGB());
    }
}
