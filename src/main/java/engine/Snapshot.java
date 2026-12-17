package engine;

import domain.Cell;
import domain.Players;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class Snapshot {

    private final int hexagonRadius;
    private final Players currentPlayer;
    private final List<Players> turnOrder;
    private final Set<Players> bots;
    private final Map<Players, PlayerSetup> playersSetups;
    private final Map<Cell, Set<Cell>> availablePaths;

    Snapshot(
            int hexagonRadius,
            Players currentPlayer,
            List<Players> turnOrder,
            Map<Players, PlayerSetup> playersSetups,
            Map<Cell, Set<Cell>> availablePaths) {
        this(hexagonRadius, currentPlayer, turnOrder, Set.of(), playersSetups, availablePaths);
    }

    Snapshot(Snapshot snapshot, Set<Players> bots) {
        this(
                snapshot.hexagonRadius,
                snapshot.currentPlayer,
                snapshot.turnOrder,
                bots,
                snapshot.playersSetups,
                snapshot.availablePaths);
    }

    Snapshot(
            int hexagonRadius,
            Players currentPlayer,
            List<Players> turnOrder,
            Set<Players> bots,
            Map<Players, PlayerSetup> playersSetups,
            Map<Cell, Set<Cell>> availablePaths) {
        this.hexagonRadius = hexagonRadius;
        this.currentPlayer = currentPlayer;
        this.turnOrder = List.copyOf(turnOrder);
        this.bots = Set.copyOf(bots);
        this.playersSetups = Map.copyOf(playersSetups);
        this.availablePaths = Map.copyOf(availablePaths);
    }

    int getHexagonRadius() {
        return hexagonRadius;
    }

    Players getCurrentPlayer() {
        return currentPlayer;
    }

    List<Players> getTurnOrder() {
        return turnOrder;
    }

    Set<Players> getBots() {
        return bots;
    }

    Map<Players, PlayerSetup> getPlayersSetups() {
        return playersSetups;
    }

    Map<Cell, Set<Cell>> getAvailablePaths() {
        return availablePaths;
    }

    private Map<Cell, Set<Cell>> copyCellsMap(Map<Cell, Set<Cell>> source) {
        return source.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> Set.copyOf(entry.getValue())));
    }
}
