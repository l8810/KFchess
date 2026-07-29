package game.server.auth;

import game.server.db.Database;
import game.server.db.UserRecord;
import game.server.db.UserRepository;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Registration and login against a real temporary SQLite file, same approach as
 * {@link game.server.db.UserRepositoryTest} - the hashing and the storage are the
 * point here, so stubbing the repository would test almost nothing.
 */
public class AuthServiceTest {

    private File dbFile;
    private UserRepository repository;
    private AuthService auth;

    @Before
    public void setUp() throws IOException {
        dbFile = File.createTempFile("kfchess-auth-test-", ".db");
        dbFile.delete(); // Database.init() must create it fresh.
        Database database = new Database(dbFile.getPath());
        database.init();
        repository = new UserRepository(database);
        auth = new AuthService(repository);
    }

    @After
    public void tearDown() {
        dbFile.delete();
    }

    @Test
    public void registerCreatesAnAccountAtTheStartingRating() {
        AuthResult result = auth.register("alice", "secret");

        assertTrue(result.isSuccess());
        assertEquals("alice", result.getUsername());
        assertEquals(1200, result.getRating());
        assertNull(result.getReason());
    }

    @Test
    public void registerRejectsAUsernameThatAlreadyExists() {
        auth.register("alice", "secret");

        AuthResult result = auth.register("alice", "another");

        assertFalse(result.isSuccess());
        assertEquals("username_taken", result.getReason());
    }

    @Test
    public void registerRejectsMissingCredentials() {
        assertEquals("missing_credentials", auth.register(null, "secret").getReason());
        assertEquals("missing_credentials", auth.register("", "secret").getReason());
        assertEquals("missing_credentials", auth.register("alice", null).getReason());
        assertEquals("missing_credentials", auth.register("alice", "").getReason());
    }

    /** The whole reason PasswordHasher exists: what lands in the database must not be readable. */
    @Test
    public void registerStoresASaltedHashRatherThanThePassword() {
        auth.register("alice", "secret");

        Optional<UserRecord> stored = repository.findByUsername("alice");

        assertTrue(stored.isPresent());
        assertNotEquals("secret", stored.get().getPasswordHash());
        assertFalse(stored.get().getSalt().isEmpty());
        assertEquals(PasswordHasher.hash("secret", stored.get().getSalt()), stored.get().getPasswordHash());
    }

    /** Two accounts sharing a password must not share a hash, or one leak would expose both. */
    @Test
    public void twoUsersWithTheSamePasswordGetDifferentHashes() {
        auth.register("alice", "same");
        auth.register("bob", "same");

        String aliceHash = repository.findByUsername("alice").get().getPasswordHash();
        String bobHash = repository.findByUsername("bob").get().getPasswordHash();

        assertNotEquals(aliceHash, bobHash);
    }

    @Test
    public void loginSucceedsWithTheCorrectPassword() {
        auth.register("alice", "secret");

        AuthResult result = auth.login("alice", "secret");

        assertTrue(result.isSuccess());
        assertEquals("alice", result.getUsername());
        assertEquals(1200, result.getRating());
    }

    @Test
    public void loginRejectsTheWrongPassword() {
        auth.register("alice", "secret");

        AuthResult result = auth.login("alice", "wrong");

        assertFalse(result.isSuccess());
        assertEquals("wrong_password", result.getReason());
    }

    @Test
    public void loginRejectsAnUnknownUsername() {
        AuthResult result = auth.login("nobody", "secret");

        assertFalse(result.isSuccess());
        assertEquals("unknown_username", result.getReason());
    }

    @Test
    public void loginRejectsMissingCredentials() {
        assertEquals("missing_credentials", auth.login(null, "secret").getReason());
        assertEquals("missing_credentials", auth.login("", "secret").getReason());
        assertEquals("missing_credentials", auth.login("alice", null).getReason());
        assertEquals("missing_credentials", auth.login("alice", "").getReason());
    }

    @Test
    public void loginReportsTheRatingAsItStandsAfterAGame() {
        auth.register("alice", "secret");
        repository.updateRating("alice", 1284);

        assertEquals(1284, auth.login("alice", "secret").getRating());
    }

    @Test
    public void usernamesAreCaseSensitive() {
        auth.register("alice", "secret");

        assertEquals("unknown_username", auth.login("Alice", "secret").getReason());
    }
}
