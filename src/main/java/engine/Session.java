package engine;

import domain.Cell;
import domain.Move;
import domain.Players;

import java.util.Map;
import java.util.Optional;

public class Session {

    private final Engine engine;
    private final Map<Players, Bot> bots;

    public Session(Config config) {
        Setup setup = SetupFactory.setup(config);
        this.engine = new Engine(setup);
        this.bots = setup.bots();
    }

    public Optional<Players> move(Cell src, Cell trg) {
        Optional<Players> winner = engine.move(src, trg);
        if (winner.isPresent()) {
            return winner;
        }

        Players currentPlayer = engine.getCurrentPlayer();
        while (bots.containsKey(currentPlayer)) {
            Bot currBot = bots.get(currentPlayer);
            Move botMove = currBot.move(engine.getSetup());
            winner = engine.move(botMove.src(), botMove.trg());
            if (winner.isPresent()) {
                return winner;
            }
            currentPlayer = engine.getCurrentPlayer();
        }
        return winner;
    }

    public Snapshot getSnapshot() {
        return engine.getSnapshot();
    }

    public Setup getSetup() {
        return engine.getSetup();
    }
}
