# Chinese Checkers

Backend engine, AI bots, HTTP/WebSocket server, and web client for Chinese Checkers (2, 3, 4, or 6 players). Built with Java 21, Maven, Javalin, Jackson, JUnit 5, and ArchUnit.

## Rules Implemented

The board is a hexagram: a central hexagon of radius `r` plus six triangular corner rays. Players move in turn order. On each turn a piece either moves to one adjacent cell or jumps over one occupied cell (own or opponent) any number of times in a chain. Steps and jumps cannot be combined. The first player to fill the opposite ray with their own pieces wins. Foreign corner rays (neither start nor target) cannot be entered.

## Architecture

The codebase is split into four packages under `src/main/java`. Package rules are checked by `ArchitectureTests` using ArchUnit.

- `domain` depends only on `domain` and `java`.
- `exception` depends only on `exception` and `java`.
- `engine` depends on `engine`, `domain`, `exception`, Jackson annotations, and `java`.
- `app` connects the engine to HTTP and WebSocket routes.
- No cyclic dependencies between packages are allowed.

### `domain`

Contains the board model and basic types:

- `Cell` — axial coordinate `(x, y)` with `diff` and `normalizeDiff`.
- `Move` and `UndirectedMove` — directed move with `reverse()`, and a direction-independent wrapper (`equals`/`hashCode`) used by the bot to detect repeated moves.
- `CardinalDirections` and `Players` — enums defining the six hex directions and player identifiers.
- `Graph` (package-private) — builds the hexagram graph, corner triangles, and caches first-order and second-order neighbours. Validates `hexagonRadius >= 1`.
- `Board` — mutable piece storage on top of `Graph`. Rejects out-of-board cells, duplicate occupied cells in the constructor, moving from an empty cell, moving to an occupied cell, and moving to the same cell. Does not check game rules.

### `engine`

Contains game rules, setup, bots, and the public session facade. `Engine`, `Setup`, `SetupFactory`, and `Bot` are package-private; external callers use `Session`, `Config`, and `Snapshot`.

- `Config` — validated game creation parameters (`playersQuantity` in `{2, 3, 4, 6}`, `hexagonRadius >= 1`, `bots.size() <= playersQuantity`).
- `Setup` and `SetupFactory` — `Setup` is an internal immutable container with defensive copies. `SetupFactory` builds it from a `Config` (assigning corner rays and placing bots at the end of the turn order) or restores it from a `Snapshot`.
- `Engine` — enforces Chinese Checkers rules: turn order, piece ownership, foreign ray blocking, step moves, and BFS search for chained jumps. Checks the win condition after each move and stops accepting board changes once a winner is set.
- `Bot` and `BotIntelligence` — recursive search with backtracking on the board. Evaluates moves using distance to the farthest cell of the target ray weighted by `aggro`, a Lorentzian repeat-move penalty backed by `movesTimeline` and `time`, ray entry/exit modifiers, and a `1000.0` win bonus checked before the depth exit. Levels: `POTATO` (depth 1), `SMARTASS` (depth 2, `aggro=1.5`, `futureConfidence=0.5`), `SKYNET` (depth 3, `aggro=1.8`, `futureConfidence=0.5`).
- `Session` — public entry point combining `Engine`, `Bot` instances, and a `Consumer<Snapshot>` callback. Runs consecutive bot turns inside `startCycle()` and emits a snapshot after each move, wrapping callback errors in `SessionException`.
- `Snapshot` — immutable JSON model shared with the web client. External input enters through `@JsonCreator static Snapshot fromJson(...)`, which checks required fields, radius, player count and uniqueness, `currentPlayer`, `bots`, opposite non-overlapping rays in `playersSetups`, board bounds, foreign rays, piece counts, cell collisions, and winner validity. Internal snapshots from `Engine` and `Session` use a private trusted constructor to skip repeated validation.

### `exception`

All domain-facing failures extend `ReasonableException` and carry an enum reason implementing `Reasonable`: `ConfigException`, `SnapshotException`, `EngineException`, `SessionException`, and `ServiceException`.

### `app`

`Service` starts a Javalin server on port 8080 and serves static files from `src/main/resources/public`. Routes:

- `WS /game` — pushes snapshots to the connected client (and sends the current snapshot on reconnect).
- `GET /health` — health check.
- `POST /start/config` — starts a session from `Config`.
- `POST /start/snapshot` — starts or restores a session from `Snapshot`.
- `POST /move` — executes a human move and returns the winner if any.
- `POST /snapshot` — returns the current snapshot.

Mutating routes are guarded by an `AtomicBoolean` lock (`withLock`) to prevent concurrent moves while bots are running. `withBots` triggers `session.startCycle()` after game start and after each move. Exceptions map to HTTP statuses (`400` for config, snapshot, and engine errors; `409` for lock and session-state errors; `502` for callback delivery failures). Exceptions thrown inside Jackson `@JsonCreator` are unwrapped from `ValueInstantiationException`.

## Move Validation Layers

1. `Graph` — valid board radius and cell existence.
2. `Board` — cell bounds, empty target, non-empty source, non-identical `src`/`trg`, no duplicate placements at construction.
3. `Engine` — turn ownership, piece ownership, foreign rays, and reachability by step or jump chain.

External inputs are validated separately at construction (`Config` and `Snapshot.fromJson`) so invalid instances are never passed into the engine.

## Tests

Located under `src/test/java`:

- `ArchitectureTests` — ArchUnit package boundary and cycle checks.
- `domain/GraphTests` — node count formula and neighbour degree distribution.
- `domain/BoardTests` — valid moves, invalid bounds/occupancy/same-cell moves, duplicate cells in constructor.
- `engine/ConfigTests` — valid and invalid player counts, radii, and bot lists.
- `engine/SetupTests` — rule-based checks for `fromConfig` (2, 3, 4, 6 players) and JSON round-trip (`setup -> snapshot -> JSON -> snapshot -> setup`).
- `engine/EngineTests` — all five `EngineExceptionReasons`, step and turn order, single and chain jumps, snapshot isolation, winning move, and move after win.
- `engine/SnapshotTests` — valid snapshot and negative cases for every `SnapshotExceptionReasons` entry.
- `engine/SessionTests` — bot cycle stopping on human turn, early return when a winner exists, and `CALLBACK_FAILED` wrapping.
- `engine/BotTests` — 100 random mid-game boards per matchup (`POTATO vs POTATO`, `POTATO vs SMARTASS`, `SMARTASS vs SKYNET`) checking for cycles (limit 300 moves) and a 0.75 win-rate threshold.
