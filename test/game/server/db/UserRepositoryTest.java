package game.server.db;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Exercises a real temporary SQLite file end-to-end (sqlite-jdbc is embedded, no
 * server needed) - deleted again in {@link #tearDown}.
 */
public class UserRepositoryTest {

    private File dbFile;
    private UserRepository repository;

    @Before
    public void setUp() throws IOException {
        dbFile = File.createTempFile("kfchess-test-", ".db");
        dbFile.delete(); // Database.init() must create it fresh.
        Database database = new Database(dbFile.getPath());
        database.init();
        repository = new UserRepository(database);
    }

    @After
    public void tearDown() {
        dbFile.delete();
    }

    @Test
    public void findByUsernameReturnsEmptyForAnUnknownUser() {
        assertFalse(repository.findByUsername("nobody").isPresent());
    }

    @Test
    public void createThenFindRoundTrips() {
        repository.createUser("alice", "hash123", "salt456");

        Optional<UserRecord> found = repository.findByUsername("alice");

        assertTrue(found.isPresent());
        assertEquals("alice", found.get().getUsername());
        assertEquals("hash123", found.get().getPasswordHash());
        assertEquals("salt456", found.get().getSalt());
        assertEquals(1200, found.get().getRating());
    }

    @Test
    public void updateRatingPersists() {
        repository.createUser("bob", "hash", "salt");

        repository.updateRating("bob", 1350);

        assertEquals(1350, repository.findByUsername("bob").get().getRating());
    }

    @Test
    public void recordGameDoesNotThrow() {
        repository.createUser("white_player", "h", "s");
        repository.createUser("black_player", "h", "s");

        repository.recordGame("room1", "white_player", "black_player", "white_player",
            "king_captured", 1200, 1200, 1216, 1184);
    }
}
