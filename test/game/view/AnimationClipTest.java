package game.view;

import org.junit.Test;

import java.awt.Color;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

/** Frame selection over time, with stand-in frames so the assertions are about the maths only. */
public class AnimationClipTest {

    private static final int FPS = 10; // 100ms per frame

    private final Img frame0 = Img.blank(1, 1, Color.RED);
    private final Img frame1 = Img.blank(1, 1, Color.GREEN);
    private final Img frame2 = Img.blank(1, 1, Color.BLUE);
    private final List<Img> frames = Arrays.asList(frame0, frame1, frame2);

    @Test
    public void startsOnTheFirstFrame() {
        assertSame(frame0, new AnimationClip(frames, FPS, true).frameAt(0));
    }

    @Test
    public void advancesOneFramePerFrameDuration() {
        AnimationClip clip = new AnimationClip(frames, FPS, true);

        assertSame(frame0, clip.frameAt(99));
        assertSame(frame1, clip.frameAt(100));
        assertSame(frame2, clip.frameAt(250));
    }

    @Test
    public void aLoopingClipWrapsAround() {
        AnimationClip clip = new AnimationClip(frames, FPS, true);

        assertSame(frame0, clip.frameAt(300));
        assertSame(frame1, clip.frameAt(400));
        assertSame(frame0, clip.frameAt(6000));
    }

    @Test
    public void aNonLoopingClipHoldsOnItsLastFrame() {
        AnimationClip clip = new AnimationClip(frames, FPS, false);

        assertSame(frame2, clip.frameAt(200));
        assertSame(frame2, clip.frameAt(5000));
        assertSame(frame2, clip.frameAt(Integer.MAX_VALUE));
    }

    /** Snapshots carry an elapsed time that can briefly read as negative around a state change. */
    @Test
    public void negativeElapsedTimeClampsToTheFirstFrame() {
        assertSame(frame0, new AnimationClip(frames, FPS, true).frameAt(-500));
    }

    @Test
    public void aSingleFrameClipAlwaysReturnsThatFrame() {
        AnimationClip clip = new AnimationClip(Collections.singletonList(frame0), FPS, true);

        assertSame(frame0, clip.frameAt(0));
        assertSame(frame0, clip.frameAt(99999));
    }

    /** A config claiming 0 fps must not divide by zero - it degrades to a 1000ms frame. */
    @Test
    public void aZeroFrameRateDoesNotDivideByZero() {
        AnimationClip clip = new AnimationClip(frames, 0, true);

        assertSame(frame0, clip.frameAt(0));
        assertSame(frame1, clip.frameAt(1000));
    }

    @Test
    public void aVeryHighFrameRateStillAdvances() {
        AnimationClip clip = new AnimationClip(frames, 5000, true);

        assertSame(frame1, clip.frameAt(1));
    }

    @Test(expected = IllegalArgumentException.class)
    public void aClipWithNoFramesIsRejected() {
        new AnimationClip(Collections.emptyList(), FPS, true);
    }

    @Test
    public void framesAreReturnedInOrderAcrossOneFullCycle() {
        AnimationClip clip = new AnimationClip(frames, FPS, true);

        assertEquals(Arrays.asList(frame0, frame1, frame2, frame0),
            Arrays.asList(clip.frameAt(0), clip.frameAt(100), clip.frameAt(200), clip.frameAt(300)));
    }
}
