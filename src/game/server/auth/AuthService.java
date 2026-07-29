package game.server.auth;

import game.server.db.UserRecord;
import game.server.db.UserRepository;

import java.util.Optional;

/** Registration and login, backed by {@link UserRepository}. New accounts start at rating 1200. */
public final class AuthService {

    private final UserRepository users;

    public AuthService(UserRepository users) {
        this.users = users;
    }

    public AuthResult register(String username, String password) {
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            return AuthResult.failure("missing_credentials");
        }
        if (users.findByUsername(username).isPresent()) {
            return AuthResult.failure("username_taken");
        }
        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash(password, salt);
        UserRecord created = users.createUser(username, hash, salt);
        return AuthResult.success(created.getUsername(), created.getRating());
    }

    public AuthResult login(String username, String password) {
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            return AuthResult.failure("missing_credentials");
        }
        Optional<UserRecord> record = users.findByUsername(username);
        if (record.isEmpty()) return AuthResult.failure("unknown_username");
        UserRecord user = record.get();
        if (!PasswordHasher.verify(password, user.getSalt(), user.getPasswordHash())) {
            return AuthResult.failure("wrong_password");
        }
        return AuthResult.success(user.getUsername(), user.getRating());
    }
}
