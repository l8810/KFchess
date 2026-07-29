package game.view;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads just the two fields the renderer needs out of a sprite state's
 * config.json ("graphics.frames_per_sec", "graphics.is_loop"). Not a general
 * JSON parser: the config files have a small, fixed shape, so pulling in a
 * JSON library for two flat numbers would be overkill.
 */
final class AnimationConfig {

    private static final Pattern FRAMES_PER_SEC = Pattern.compile("\"frames_per_sec\"\\s*:\\s*(\\d+)");
    private static final Pattern IS_LOOP = Pattern.compile("\"is_loop\"\\s*:\\s*(true|false)");

    private final int framesPerSecond;
    private final boolean loop;

    private AnimationConfig(int framesPerSecond, boolean loop) {
        this.framesPerSecond = framesPerSecond;
        this.loop = loop;
    }

    int framesPerSecond() { return framesPerSecond; }
    boolean isLoop() { return loop; }

    static AnimationConfig load(String path) {
        String json;
        try {
            json = Files.readString(Path.of(path));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read animation config: " + path, e);
        }

        Matcher fpsMatcher = FRAMES_PER_SEC.matcher(json);
        Matcher loopMatcher = IS_LOOP.matcher(json);
        if (!fpsMatcher.find() || !loopMatcher.find()) {
            throw new IllegalStateException("Malformed animation config (expected graphics.frames_per_sec / is_loop): " + path);
        }
        return new AnimationConfig(Integer.parseInt(fpsMatcher.group(1)), Boolean.parseBoolean(loopMatcher.group(1)));
    }
}
