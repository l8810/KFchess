package game.client.ui;

import game.client.KfChessClient;
import game.wire.LoginResultMessage;
import game.wire.ServerMessage;

import java.util.Scanner;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * Console-based login/registration, run before any Swing window opens (the course
 * spec calls for this to happen in a shell, not a GUI dialog). Offers to register a
 * new account when the typed username isn't found. Input is read via a plain
 * {@link Scanner} rather than {@link System#console()}: mixing Console and Scanner
 * reads against the same stdin within one process risks losing buffered input, and
 * this is a learning project where password masking isn't worth that risk.
 */
public final class LoginPrompt {

    private LoginPrompt() {}

    /** Blocks until login (or registration) succeeds. Returns the successful result (username + rating). */
    public static LoginResultMessage run(KfChessClient client, Scanner console) throws InterruptedException {
        while (true) {
            System.out.print("Username: ");
            String username = console.nextLine().trim();
            System.out.print("Password: ");
            String password = console.nextLine();

            client.sendCommand("LOGIN " + username + " " + password);
            LoginResultMessage result = await(client, LoginResultMessage.class);
            if (result.isSuccess()) {
                System.out.println("Logged in as " + result.getUsername() + " (rating " + result.getRating() + ")");
                return result;
            }

            if ("unknown_username".equals(result.getReason())) {
                LoginResultMessage created = tryRegister(client, console, username, password);
                if (created != null) return created;
                continue;
            }

            System.out.println("Login failed: " + result.getReason());
        }
    }

    private static LoginResultMessage tryRegister(KfChessClient client, Scanner console, String username, String password)
        throws InterruptedException {
        System.out.print("No account named '" + username + "' - create one? (y/n): ");
        if (!console.nextLine().trim().equalsIgnoreCase("y")) return null;

        client.sendCommand("REGISTER " + username + " " + password);
        LoginResultMessage result = await(client, LoginResultMessage.class);
        if (result.isSuccess()) {
            System.out.println("Account created. Logged in as " + result.getUsername()
                + " (rating " + result.getRating() + ")");
            return result;
        }
        System.out.println("Registration failed: " + result.getReason());
        return null;
    }

    private static <T extends ServerMessage> T await(KfChessClient client, Class<T> type) throws InterruptedException {
        BlockingQueue<T> queue = new ArrayBlockingQueue<>(1);
        client.addListener(message -> {
            if (type.isInstance(message)) queue.offer(type.cast(message));
        });
        return queue.take();
    }
}
