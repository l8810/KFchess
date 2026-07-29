# Kung Fu Chess

A real-time chess variant with **no turns**. Both players move at the same time,
pieces travel across the board over real time instead of teleporting, and every
piece needs to rest before it can act again. Includes a Swing client, an
authoritative WebSocket server with accounts, matchmaking and ELO ratings, and a
headless text-protocol mode.

![The game window: the board flanked by a card per player with captured count and a timestamped move log. The gold square is the current selection; the cyan curtains over f7 and e4 are cooldowns draining as those pieces rest.](docs/screenshot.png)

## How it differs from chess

| | Chess | Kung Fu Chess |
|---|---|---|
| Turns | Alternating | None - both sides move whenever they want |
| Movement | Instant | 1000 ms per cell travelled (a diagonal step counts as one cell) |
| After moving | - | The piece rests 3000 ms before it can act again |
| Cooldown state | - | A piece must be idle to start a move or a jump |

* **Occupancy changes only on arrival.** A moving piece stays logically on its
  source cell until it lands, so two pieces really can race for the same square.
* **Jump.** A piece can jump in place, staying airborne for 1000 ms and then
  resting 2000 ms. Any enemy piece that arrives at that cell while it is airborne
  is destroyed instead of capturing it.
* **Promotion.** A pawn reaching the far rank becomes a queen.
* **The game ends** when a king is captured, on resignation, or when a
  disconnected player fails to return within 20 seconds.

Timings live in one place - [`GameConfig`](src/game/config/GameConfig.java).

## Requirements

* **JDK 17 or newer** (the sources use `java.util.HexFormat`). Developed against
  Temurin JDK 21.
* No Maven or Gradle. Every dependency is vendored in [`lib/`](lib): Java-WebSocket,
  Gson, SQLite JDBC, SLF4J, JUnit 4, JaCoCo.

## Build

```
build.bat
```

Equivalent to `javac -d bin -cp "lib/*" @sources.txt`. Compiled classes land in
`bin/`, which is not tracked in git - run this once after cloning.

## Run

### Networked: server plus two clients

```
run-demo.bat
```

Starts a server on port 8080 and opens two client windows. To do it by hand:

```
java -cp "bin;lib/*" ServerMain 8080
java -cp "bin;lib/*" ClientMain localhost 8080
```

Each client registers or logs in **in the console**, then gets a Home screen with
two ways into a game: **Play** joins the matchmaking queue, or **Room** creates a
room and shows an id to share (a second player joins by that id; anyone joining
after the two seats are taken becomes a read-only viewer).

### Offline GUI, no server

```
java -cp "bin;lib/*" GuiMain "Black Player" "White Player"
```

Opens a playable window plus a second read-only observer window mirroring the
same live game.

### Headless text protocol

```
java -cp "bin;lib/*" Main < script.txt
```

Reads a `Board:` section followed by a `Commands:` section supporting
`click <x> <y>`, `jump <x> <y>`, `wait <ms>` and `print board`, and writes board
snapshots to stdout. This is the mode the integration tests drive.

## Tests

```
run-tests.bat
```

Builds, then runs the full JUnit 4 suite - **271 tests** across 39 classes,
covering the rules, the real-time arbiter, the engine, the wire protocol, the
board parser/printer, matchmaking, authorization, disconnect handling, password
hashing, the user repository, ELO, and the rendering layer.

## Architecture

The server is authoritative. A client never advances the game itself: it sends
commands and renders the snapshots the server pushes back at ~33 fps. Every
command passes [`Room.authorize`](src/game/server/Room.java) - checking room
membership, seat, and that a move's claimed color matches that seat - before it
can reach the engine.

| Package | Responsibility |
|---|---|
| [`game.model`](src/game/model) | Board, Piece, Position and the color/kind/state enums |
| [`game.rules`](src/game/rules) | Per-piece legal-move rules behind a `RuleEngine` |
| [`game.realtime`](src/game/realtime) | `RealTimeArbiter`: motions, jump windows, rest timers, simulated time |
| [`game.engine`](src/game/engine) | `GameEngine` facade, snapshots, move log, score, game events |
| [`game.bus`](src/game/bus) | Small in-process `EventBus` |
| [`game.io`](src/game/io) | Board text parsing and printing |
| [`game.input`](src/game/input) | Pixel-to-cell mapping and click handling |
| [`game.wire`](src/game/wire) | Line protocol: client commands, server messages, codec |
| [`game.server`](src/game/server) | WebSocket endpoint, rooms, sessions, matchmaking, auth, SQLite, ELO |
| [`game.client`](src/game/client) | Client networking, input and UI screens |
| [`game.view`](src/game/view) | Rendering, sprite loading, animation, game loop |
| [`game.audio`](src/game/audio) | Sound triggers driven off the event bus |
| [`game.texttests`](src/game/texttests) | Script runner for the text protocol |

Entry points: [`ServerMain`](src/ServerMain.java), [`ClientMain`](src/ClientMain.java),
[`GuiMain`](src/GuiMain.java), [`Main`](src/Main.java). Each is pure wiring - no
game logic.

## Data

The server creates a SQLite database at `data/kfchess.db` on first start, with a
`users` table (username, salted password hash, rating) and a `games` table (both
players, winner, end reason, ratings before and after). It is generated at
runtime and not tracked in git.

## Known limitations

* **Password hashing is salted SHA-256, single round** - not PBKDF2 or bcrypt.
  Plaintext storage was never an option, but this is not what a production system
  should use.
* **The transport is `ws://` without TLS**, so credentials are not encrypted in
  transit. Suitable for a local or LAN demo only.
* **One disconnect timer per room.** If both seats drop within the same 20-second
  window, the first countdown is replaced by the second.
* **The game window is fixed-size**, scaled down to fit screens smaller than its
  authored ~1276x886 canvas.
* **Helper scripts are Windows-only** (`.bat`). The `javac`/`java` commands above
  work anywhere - swap `;` for `:` in the classpath on Linux and macOS.
