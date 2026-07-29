package game.view;

import org.junit.Before;
import org.junit.Test;

import java.awt.GraphicsEnvironment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeFalse;

/**
 * The display-only scale factor. Skipped on a headless JVM, where there is no screen to
 * measure - the production call is only ever made from a client that already has a window.
 */
public class DisplayScaleTest {

    @Before
    public void requireAScreen() {
        assumeFalse("no display available", GraphicsEnvironment.isHeadless());
    }

    /** Upscaling would only soften the sprites, so a big screen still shows the authored size. */
    @Test
    public void neverUpscalesPastTheAuthoredSize() {
        assertEquals(1.0, DisplayScale.fitToScreen(10, 10, 0, 0), 0.0001);
    }

    @Test
    public void shrinksASceneLargerThanTheScreen() {
        double scale = DisplayScale.fitToScreen(100_000, 100_000, 0, 0);

        assertTrue(scale > 0);
        assertTrue(scale < 1.0);
    }

    @Test
    public void reservingWindowChromeNeverProducesANonPositiveScale() {
        double scale = DisplayScale.fitToScreen(1316, 914, 1_000_000, 1_000_000);

        assertTrue("chrome larger than the screen must still leave a usable factor", scale > 0);
    }

    @Test
    public void aTallerSceneScalesAtLeastAsMuchAsAShorterOne() {
        double shortScene = DisplayScale.fitToScreen(1316, 914, 24, 90);
        double tallScene = DisplayScale.fitToScreen(1316, 3000, 24, 90);

        assertTrue(tallScene <= shortScene);
    }
}
