package game.server;

import game.server.db.UserRepository;

import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Owns every active {@link Room} in the process, keyed by room id. */
public final class RoomManager {

    private static final char[] ID_ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789".toCharArray();
    private static final int ID_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final Map<String, Room> rooms = new ConcurrentHashMap<>();
    private final RoomTickScheduler scheduler;
    private final UserRepository userRepository;

    public RoomManager(RoomTickScheduler scheduler, UserRepository userRepository) {
        this.scheduler = scheduler;
        this.userRepository = userRepository;
    }

    public Room createRoom(String name) {
        String id = generateUniqueId();
        Room room = new Room(id, name, scheduler, userRepository);
        rooms.put(id, room);
        return room;
    }

    public Room find(String roomId) {
        return rooms.get(roomId);
    }

    public void remove(String roomId) {
        rooms.remove(roomId);
    }

    private String generateUniqueId() {
        String id;
        do {
            StringBuilder sb = new StringBuilder(ID_LENGTH);
            for (int i = 0; i < ID_LENGTH; i++) sb.append(ID_ALPHABET[RANDOM.nextInt(ID_ALPHABET.length)]);
            id = sb.toString();
        } while (rooms.containsKey(id));
        return id;
    }
}
