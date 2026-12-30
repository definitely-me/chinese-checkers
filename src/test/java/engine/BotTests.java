package engine;

import domain.Cell;
import domain.Players;
import org.junit.jupiter.api.*;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

class BotTests {
    private final int seed = ThreadLocalRandom.current().nextInt();
    private final Random r = new Random();
    private static final int HEXAGON_RADIUS = 4;
    private static final int BOARDS_TESTED = 50;
    private static final int MOVES_QUANTITY = 100;
    private static final int CYCLE_FLAG_TRIGGERED = 300;

    @BeforeEach
    void setUp() {
        r.setSeed(seed);
    }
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
    void testOnlyBotsBoards() {
        List<Config> configs = List.of(
                new Config(2, HEXAGON_RADIUS, List.of(BotIntelligence.POTATO, BotIntelligence.POTATO)),
                new Config(2, HEXAGON_RADIUS, List.of(BotIntelligence.POTATO, BotIntelligence.SMARTASS)),
                new Config(2, HEXAGON_RADIUS, List.of(BotIntelligence.SMARTASS, BotIntelligence.SKYNET)));
        System.out.println("Seed: " + seed);

        for (Config config : configs) {
            int cnt = 0;
            int strongerWins = 0;
            Map<Integer, Integer> movess = new HashMap<>();
            while (cnt < BOARDS_TESTED) {
                AtomicInteger moves = new AtomicInteger();
                Snapshot snapshot = generateValidSnapshot(config, MOVES_QUANTITY);
                Session session = new Session(snapshot, s -> {
                    moves.incrementAndGet();
                    if (moves.get() > CYCLE_FLAG_TRIGGERED) {
                        Assertions.fail("Bots in cycle");
                    }
                });
                Optional<Players> winner = session.startCycle();
                if (winner.isPresent()) {
                    strongerWins = config.bots().getLast() == snapshot.getBots().get(winner.get()) ? strongerWins + 1 : strongerWins;
                }
                cnt++;
                movess.put(cnt, moves.get());
            }
            Assertions.assertTrue((double) strongerWins / BOARDS_TESTED >= 0.75, "Stronger bot is not enough strong");
            double avgMoves = movess.values().stream()
                    .mapToDouble(Number::doubleValue)
                    .average()
                    .orElse(0);
            System.out.printf(
                    "%s VS %s%n%s as a strongest won %d times%nAvg moves both made: %.2f%n%n",
                    config.bots().getFirst(),
                    config.bots().getLast(),
                    config.bots().getLast(),
                    strongerWins,
                    avgMoves
            );

        }
    }
}
