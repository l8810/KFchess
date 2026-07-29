package game.view;

import java.util.List;

/** A sequence of frames for one piece state, played back at a fixed frame rate. */
final class AnimationClip {

    private final List<Img> frames;
    private final int frameDurationMillis;
    private final boolean loop;

    AnimationClip(List<Img> frames, int framesPerSecond, boolean loop) {
        if (frames.isEmpty()) throw new IllegalArgumentException("Animation clip needs at least one frame");
        this.frames = frames;
        this.frameDurationMillis = Math.max(1, 1000 / Math.max(1, framesPerSecond));
        this.loop = loop;
    }

    /** Picks the frame to show after {@code elapsedMillis} of playback (looping or clamped to the last frame). */
    Img frameAt(long elapsedMillis) {
        long index = Math.max(0, elapsedMillis) / frameDurationMillis;
        int frameIndex = loop ? (int) (index % frames.size()) : (int) Math.min(index, frames.size() - 1);
        return frames.get(frameIndex);
    }
}
