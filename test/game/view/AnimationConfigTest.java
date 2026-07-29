package game.view;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Reading frames_per_sec / is_loop out of the sprite pack's config.json files. */
public class AnimationConfigTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void readsTheRealConfigShippedWithTheSpritePack() {
        AnimationConfig config = AnimationConfig.load("assets/images/pieces/PW/states/idle/config.json");

        assertTrue("frames per second should be positive", config.framesPerSecond() > 0);
    }

    @Test
    public void readsBothFieldsRegardlessOfSpacingAndOrder() throws IOException {
        File file = write("{ \"graphics\" : { \"is_loop\":false ,  \"frames_per_sec\" :  24 } }");

        AnimationConfig config = AnimationConfig.load(file.getPath());

        assertEquals(24, config.framesPerSecond());
        assertEquals(false, config.isLoop());
    }

    @Test
    public void readsALoopingConfig() throws IOException {
        File file = write("{\"graphics\":{\"frames_per_sec\":6,\"is_loop\":true}}");

        AnimationConfig config = AnimationConfig.load(file.getPath());

        assertEquals(6, config.framesPerSecond());
        assertEquals(true, config.isLoop());
    }

    @Test(expected = IllegalStateException.class)
    public void aMissingFileIsReportedRatherThanReturningDefaults() {
        AnimationConfig.load("assets/images/pieces/PW/states/idle/no-such-config.json");
    }

    @Test(expected = IllegalStateException.class)
    public void aConfigMissingTheFieldsIsRejected() throws IOException {
        AnimationConfig.load(write("{\"graphics\":{}}").getPath());
    }

    private File write(String json) throws IOException {
        File file = folder.newFile();
        Files.writeString(file.toPath(), json);
        return file;
    }
}
