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

public class Session {

    private final Engine engine;
    private final Map<Players, Bot> bots;
    private final Consumer<Snapshot> callback;

    public Session(Config config, Consumer<Snapshot> callback) {
        this(SetupFactory.fromConfig(config), callback);
    }

    public Session(Snapshot snapshot, Consumer<Snapshot> callback) {
        this(SetupFactory.fromSnapshot(snapshot), callback);
    }

    Session(Setup setup, Consumer<Snapshot> callback) {
        this.engine = new Engine(setup);
        this.bots = setup.bots();
        this.callback = callback;
    }

    public Optional<Players> move(Cell src, Cell trg) {
        Optional<Players> winner = engine.move(src, trg);
        try {
            callback.accept(getSnapshot());
        } catch (Exception e) {
            throw new SessionException(SessionExceptionReasons.CALLBACK_FAILED, "");
        }

        return winner;
    }

    Optional<Players> startCycle(Runnable runnable) {
        Optional<Players> winner = engine.getWinner();
        if (winner.isPresent()) return winner;

        Players currentPlayer = engine.getCurrentPlayer();
        while (bots.containsKey(currentPlayer)) {
            Bot currBot = bots.get(currentPlayer);
            Move botMove = currBot.move(engine.getSetup());
            winner = engine.move(botMove.src(), botMove.trg());
            runnable.run();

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

    public Optional<Players> startCycle() {
        return startCycle(() -> {});
    }

    public Snapshot getSnapshot() {
        Map<Players, BotIntelligence> botIntelligences = bots.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey, e -> e.getValue().intelligence()));
        return new Snapshot(engine.getSnapshot(), botIntelligences);
    }
}
