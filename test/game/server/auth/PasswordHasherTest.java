package game.server.auth;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class PasswordHasherTest {

    @Test
    public void samePasswordAndSaltProduceTheSameHash() {
        String salt = PasswordHasher.generateSalt();
        assertEquals(PasswordHasher.hash("hunter2", salt), PasswordHasher.hash("hunter2", salt));
    }

    @Test
    public void sameSameSaltDifferentPasswordProducesDifferentHash() {
        String salt = PasswordHasher.generateSalt();
        assertNotEquals(PasswordHasher.hash("hunter2", salt), PasswordHasher.hash("hunter3", salt));
    }

    @Test
    public void samePasswordDifferentSaltProducesDifferentHash() {
        String saltA = PasswordHasher.generateSalt();
        String saltB = PasswordHasher.generateSalt();
        assertNotEquals(saltA, saltB);
        assertNotEquals(PasswordHasher.hash("hunter2", saltA), PasswordHasher.hash("hunter2", saltB));
    }

    @Test
    public void verifyAcceptsTheRightPasswordAndRejectsAWrongOne() {
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash("hunter2", salt);
        assertTrue(PasswordHasher.verify("hunter2", salt, hash));
        assertFalse(PasswordHasher.verify("wrong", salt, hash));
    }

    @Test
    public void hashNeverEqualsThePlaintextPassword() {
        String salt = PasswordHasher.generateSalt();
        assertNotEquals("hunter2", PasswordHasher.hash("hunter2", salt));
    }
}
