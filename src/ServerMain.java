import game.server.KfChessServer;
import game.server.RoomManager;
import game.server.RoomTickScheduler;
import game.server.auth.AuthService;
import game.server.db.Database;
import game.server.db.UserRepository;

/**
 * Networked server entry point. Pure wiring, same spirit as GuiMain/Main.java:
 * no game logic here, everything is delegated to game.server.*.
 */
public final class ServerMain {

    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;

        Database database = new Database(Database.DEFAULT_PATH);
        database.init();
        UserRepository users = new UserRepository(database);
        AuthService auth = new AuthService(users);

        RoomTickScheduler scheduler = new RoomTickScheduler();
        RoomManager rooms = new RoomManager(scheduler, users);
        KfChessServer server = new KfChessServer(port, rooms, auth);
        server.start();
        scheduler.scheduleAtFixedRate(server::runMatchmakingScan, 1000, 1000);

        System.out.println("KungFu Chess server listening on port " + port);
    }
}
