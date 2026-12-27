package engine;

import domain.Board;
import domain.Cell;
import domain.Players;

import java.util.*;
import java.util.stream.Collectors;

class SetupFactory {

    private static final Map<Integer, List<Integer>> RAY_INDEXES =
            Map.of(2, List.of(0, 3), 3, List.of(0, 2, 4), 4, List.of(0, 1, 3, 4), 6, List.of(0, 1, 2, 3, 4, 5));

    private SetupFactory() {}

    static Setup fromConfig(Config config) {
        Objects.requireNonNull(config);

        List<Set<Cell>> equilateralTriangles = Board.getRays(config.hexagonRadius());
        int playersQuantity = config.playersQuantity();
        List<Integer> activeRays = RAY_INDEXES.get(playersQuantity);
        Players[] players = Players.values();
        List<BotIntelligence> bots = config.bots();

        Map<Players, Set<Cell>> startCells = new HashMap<>();
        List<Players> turnOrder = new ArrayList<>(activeRays.size());

        for (int i = 0; i < activeRays.size(); i++) {
            int ray = activeRays.get(i);
            Players player = players[i];
            startCells.put(player, equilateralTriangles.get(ray));
            turnOrder.add(player);
        }

        Map<Players, PlayerSetup> playersSetups = new HashMap<>();
        int raysCount = equilateralTriangles.size();
        for (int i = 0; i < activeRays.size(); i++) {
            int ray = activeRays.get(i);
            Players player = players[i];
            Set<Cell> cells = startCells.get(player);

            Set<Cell> targetCells;
            int targetRay = getMirrorRay(ray, raysCount);
            targetCells = equilateralTriangles.get(targetRay);
            playersSetups.put(player, new PlayerSetup(cells, targetCells));
        }

        Map<Players, Bot> botsMap = new HashMap<>();
        int botIndex = playersQuantity - bots.size();
        for (int i = 0; i < bots.size(); i++) {
            botsMap.put(players[i + botIndex], new Bot(bots.get(i), players[i + botIndex]));
        }

        Board board = new Board(config.hexagonRadius(), startCells);
        return new Setup(playersSetups, board, turnOrder, botsMap);
    }

    static Setup fromSnapshot(Snapshot snapshot) {
        Objects.requireNonNull(snapshot);

        List<Players> turnOrder = snapshot.getTurnOrder();
        int currentPlayerIndex = turnOrder.indexOf(snapshot.getCurrentPlayer());
        Board board = new Board(snapshot.getHexagonRadius(), snapshot.getPlayerToCells());
        Map<Players, Bot> bots = snapshot.getBots().entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, e -> new Bot(e.getValue(), e.getKey())));

        return new Setup(snapshot.getPlayersSetups(), board, turnOrder, currentPlayerIndex, bots, snapshot.getWinner());
    }

    private static int getMirrorRay(int ray, int raysCount) {
        return (ray + raysCount / 2) % raysCount;
    }
}
