package engine;

import domain.Cell;
import domain.Move;
import domain.Players;

import java.util.Map;
import java.util.Optional;

public class GameSession {

    private final GameEngine engine;
    private final Map<Players, Bot> bots;

    public GameSession(GameConfig config) {
        GameSetup setup = GameSetupFactory.setup(config);
        this.engine = new GameEngine(setup);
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

    public GameSetup getSetup() {
        return engine.getSetup();
    }
}
