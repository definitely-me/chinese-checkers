package engine;

import domain.Cell;
import domain.Move;
import domain.Players;
import exception.SessionException;
import exception.SessionExceptionReasons;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Public facade over {@link Engine} and {@link Bot} instances.
 * Coordinates human moves, bot turn loops, snapshot export, and state delivery via a callback.
 */
public class Session {

    private final Engine engine;
    private final Map<Players, Bot> bots;
    private final Consumer<Snapshot> callback;

    /** Starts a new session from a validated {@link Config}. */
    public Session(Config config, Consumer<Snapshot> callback) {
        this(SetupFactory.fromConfig(config), callback);
    }

    /** Restores a session from an existing {@link Snapshot}. */
    public Session(Snapshot snapshot, Consumer<Snapshot> callback) {
        this(SetupFactory.fromSnapshot(snapshot), callback);
    }

    Session(Setup setup, Consumer<Snapshot> callback) {
        this.engine = new Engine(setup);
        this.bots = setup.bots();
        this.callback = callback;
    }

    /** Executes a player move and emits the updated snapshot through the callback. */
    public Optional<Players> move(Cell src, Cell trg) {
        Optional<Players> winner = engine.move(src, trg);
        try {
            callback.accept(getSnapshot());
        } catch (Exception e) {
            throw new SessionException(SessionExceptionReasons.CALLBACK_FAILED, "");
        }

        return winner;
    }

    /** Runs consecutive bot turns until a human player's turn or a win, emitting a snapshot after each move. */
    public Optional<Players> startCycle() {
        Optional<Players> winner = engine.getWinner();
        if (winner.isPresent()) return winner;
        Players currentPlayer = engine.getCurrentPlayer();
        while (bots.containsKey(currentPlayer)) {
            Bot currBot = bots.get(currentPlayer);
            Move botMove = currBot.move(engine.getSetup());
            winner = engine.move(botMove.src(), botMove.trg());

            try {
                callback.accept(getSnapshot());
            } catch (Exception e) {
                throw new SessionException(SessionExceptionReasons.CALLBACK_FAILED, "");
            }

            if (winner.isPresent()) {
                return winner;
            }
            currentPlayer = engine.getCurrentPlayer();
        }
        return winner;
    }

    /** Returns the current immutable game snapshot including configured bots. */
    public Snapshot getSnapshot() {
        Map<Players, BotIntelligence> botIntelligences = bots.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey, e -> e.getValue().intelligence()));
        return new Snapshot(engine.getSnapshot(), botIntelligences);
    }
}
