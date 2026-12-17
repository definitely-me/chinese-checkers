package engine;

import domain.Board;
import domain.Cell;
import domain.Players;

import java.util.*;

class GameSetupFactory {

    private static final Map<Integer, List<Integer>> RAY_INDEXES = Map.of(2, List.of(0, 3), 3, List.of(0, 2, 4), 4, List.of(0, 1, 3, 4), 6, List.of(0, 1, 2, 3, 4, 5));

    private GameSetupFactory() {
    }

    static GameSetup setup(GameConfig config) {
        Objects.requireNonNull(config);

        List<Set<Cell>> equilateralTriangles = Board.getRays(config.hexagonRadius());
        List<Integer> activeRays = RAY_INDEXES.get(config.playersQuantity());
        Players[] players = Players.values();
        Map<Players, BotIntelligence> bots = config.bots();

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
        bots.forEach((player, intelligence) -> botsMap.put(player, new Bot(intelligence, player)));

        Board board = new Board(config.hexagonRadius(), startCells);
        return new GameSetup(playersSetups, board, turnOrder, botsMap);
    }

    private static int getMirrorRay(int ray, int raysCount) {
        return (ray + raysCount / 2) % raysCount;
    }


}
