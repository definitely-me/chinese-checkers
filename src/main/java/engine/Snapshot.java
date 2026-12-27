package engine;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import domain.Cell;
import domain.Players;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class Snapshot {

    private final int hexagonRadius;
    private final Players currentPlayer;
    private final List<Players> turnOrder;
    private final Map<Players, BotIntelligence> bots;
    private final Map<Players, PlayerSetup> playersSetups;
    private final Map<Players, Set<Cell>> playerToCells;
    private final List<AvailablePath> availablePaths;
    private final Players winner;

    Snapshot(
            int hexagonRadius,
            Players currentPlayer,
            List<Players> turnOrder,
            Map<Players, PlayerSetup> playersSetups,
            Map<Players, Set<Cell>> playerToCells,
            List<AvailablePath> availablePaths,
            Players winner) {
        this(hexagonRadius, currentPlayer, turnOrder, Map.of(), playersSetups, playerToCells, availablePaths, winner);
    }

    Snapshot(Snapshot snapshot, Map<Players, BotIntelligence> bots) {
        this(
                snapshot.hexagonRadius,
                snapshot.currentPlayer,
                snapshot.turnOrder,
                bots,
                snapshot.playersSetups,
                snapshot.playerToCells,
                snapshot.availablePaths,
                snapshot.winner);
    }

    @JsonCreator
    Snapshot(
            @JsonProperty("hexagonRadius") int hexagonRadius,
            @JsonProperty("currentPlayer") Players currentPlayer,
            @JsonProperty("turnOrder") List<Players> turnOrder,
            @JsonProperty("bots") Map<Players, BotIntelligence> bots,
            @JsonProperty("playersSetups") Map<Players, PlayerSetup> playersSetups,
            @JsonProperty("playerToCells") Map<Players, Set<Cell>> playerToCells,
            @JsonProperty("availablePaths") List<AvailablePath> availablePaths,
            @JsonProperty("winner") Players winner) {
        Objects.requireNonNull(currentPlayer);
        Objects.requireNonNull(playerToCells);
        Objects.requireNonNull(bots);
        Objects.requireNonNull(playersSetups);

        this.hexagonRadius = hexagonRadius;
        this.currentPlayer = currentPlayer;
        this.turnOrder = List.copyOf(turnOrder);
        this.bots = Map.copyOf(bots);
        this.playersSetups = Map.copyOf(playersSetups);
        this.playerToCells = copyCellsMap(playerToCells);
        this.availablePaths = availablePaths == null ? List.of() : List.copyOf(availablePaths);
        this.winner = winner;
    }

    private static <K> Map<K, Set<Cell>> copyCellsMap(Map<K, Set<Cell>> source) {
        return source.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, e -> Set.copyOf(e.getValue())));
    }

    public int getHexagonRadius() {
        return hexagonRadius;
    }

    public Players getCurrentPlayer() {
        return currentPlayer;
    }

    public List<Players> getTurnOrder() {
        return turnOrder;
    }

    public Map<Players, BotIntelligence> getBots() {
        return bots;
    }

    public Map<Players, PlayerSetup> getPlayersSetups() {
        return playersSetups;
    }

    public Map<Players, Set<Cell>> getPlayerToCells() {
        return playerToCells;
    }

    public List<AvailablePath> getAvailablePaths() {
        return availablePaths;
    }

    public Players getWinner() {
        return winner;
    }
}
