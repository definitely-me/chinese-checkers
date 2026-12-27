package engine;

import domain.Cell;
import domain.Players;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

class BotTests {
    private static final Random r = new Random();
    private static final int HEXAGON_RADIUS = 4;
    private static final int BOARDS_TESTED = 100;
    private static final int MOVES_QUANTITY = 100;
    private static final int CYCLE_FLAG_TRIGGERED = 1000;

    private Snapshot generateValidSnapshot(Config config, int movesQuantity) {
        Setup setup = SetupFactory.fromConfig(config);
        Engine engine = new Engine(setup);
        Map<Players, BotIntelligence> botIntelligences = setup.bots().entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey, e -> e.getValue().intelligence()));

        while (movesQuantity > 0) {
            List<AvailablePath> paths = engine.getAvailablePaths(engine.getCurrentPlayer()).stream()
                    .filter(p -> !p.targets().isEmpty())
                    .toList();
            int randomPathIndex = r.nextInt(paths.size());
            AvailablePath randomPath = paths.get(randomPathIndex);
            int randomCellIndex = r.nextInt(randomPath.targets().size());
            Cell randomCell = randomPath.targets().stream()
                    .skip(randomCellIndex)
                    .findFirst()
                    .orElseThrow();
            engine.move(randomPath.cell(), randomCell);
            movesQuantity--;
        }
        return new Snapshot(engine.getSnapshot(), botIntelligences);
    }

    @Test
    void testMediumAndHardBots() {
        Config config = new Config(2, HEXAGON_RADIUS, List.of(BotIntelligence.POTATO, BotIntelligence.SMARTASS));
        int cnt = 0;
        while (cnt < BOARDS_TESTED) {

            AtomicInteger moves = new AtomicInteger();

            Snapshot snapshot = generateValidSnapshot(config, MOVES_QUANTITY);
            Session session = new Session(snapshot, s -> {
                moves.incrementAndGet();
                if (moves.get() > CYCLE_FLAG_TRIGGERED) {
                    Assertions.fail("Bots in cycle");
                }
            });
            session.startCycle();
            cnt++;
        }
    }
}
