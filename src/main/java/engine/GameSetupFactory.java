package engine;

import domain.Cell;
import domain.Players;
import domain.Board;
import domain.DomainFactory;

import java.util.*;

final class GameSetupFactory {

    private static final Map<Integer, List<Integer>> RAY_INDEXES = Map.of(
            2, List.of(0, 3),
            3, List.of(0, 2, 4),
            4, List.of(0, 1, 3, 4),
            6, List.of(0, 1, 2, 3, 4, 5)
    );

    private GameSetupFactory() {
    }

    static GameSetup setup(GameConfig config) {
        Objects.requireNonNull(config);

        List<Set<Cell>> equilateralTriangles = DomainFactory.getEquilateralTriangles(config.hexagonRadius());
        List<Integer> activeRays = RAY_INDEXES.get(config.playersQuantity());
        Players[] players = Players.values();

        Map<Players, Set<Cell>> startCells = new HashMap<>();
        Map<Integer, Players> rayToPlayer = new HashMap<>();
        List<Players> turnOrder = new ArrayList<>(activeRays.size());

        for (int i = 0; i < activeRays.size(); i++) {
            int ray = activeRays.get(i);
            Players player = players[i];
            startCells.put(player, equilateralTriangles.get(ray));
            rayToPlayer.put(ray, player);
            turnOrder.add(player);
        }

        Map<Players, PlayerSetup> playersSetups = new HashMap<>();
        int raysCount = equilateralTriangles.size();
        for (int i = 0; i < activeRays.size(); i++) {
            int ray = activeRays.get(i);
            Players player = players[i];
            Set<Cell> cells =  startCells.get(player);

            Set<Cell> targetCells;
            int targetRay = getMirrorRay(ray, raysCount);
            Players target = rayToPlayer.get(targetRay);

            targetCells = config.playersQuantity() == 3 ? equilateralTriangles.get(targetRay)
                    : startCells.get(target);

            playersSetups.put(player, new PlayerSetup(cells, targetCells, target));
        }

        Board board = DomainFactory.board(config.hexagonRadius(), startCells);
        return new GameSetup(playersSetups, board, turnOrder);
    }

    private static int getMirrorRay(int ray, int raysCount) {
        return (ray + raysCount / 2) % raysCount;
    }


}
