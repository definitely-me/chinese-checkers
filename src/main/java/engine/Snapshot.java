package engine;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import domain.Board;
import domain.Cell;
import domain.Players;
import exception.SnapshotException;
import exception.SnapshotExceptionReasons;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Immutable serializable game state exchanged with the external API.
 * Incoming JSON is validated via {@link #fromJson}; internal snapshots use a trusted private constructor.
 */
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

    private Snapshot(
            int hexagonRadius,
            Players currentPlayer,
            List<Players> turnOrder,
            Map<Players, BotIntelligence> bots,
            Map<Players, PlayerSetup> playersSetups,
            Map<Players, Set<Cell>> playerToCells,
            List<AvailablePath> availablePaths,
            Players winner) {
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

    /** Deserializes and fully validates an external snapshot payload. */
    @JsonCreator
    public static Snapshot fromJson(
            @JsonProperty("hexagonRadius") int hexagonRadius,
            @JsonProperty("currentPlayer") Players currentPlayer,
            @JsonProperty("turnOrder") List<Players> turnOrder,
            @JsonProperty("bots") Map<Players, BotIntelligence> bots,
            @JsonProperty("playersSetups") Map<Players, PlayerSetup> playersSetups,
            @JsonProperty("playerToCells") Map<Players, Set<Cell>> playerToCells,
            @JsonProperty("availablePaths") List<AvailablePath> availablePaths,
            @JsonProperty("winner") Players winner) {
        if (currentPlayer == null) {
            throw new SnapshotException(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD, "currentPlayer");
        }
        if (turnOrder == null) {
            throw new SnapshotException(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD, "turnOrder");
        }
        if (bots == null) {
            throw new SnapshotException(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD, "bots");
        }
        if (playersSetups == null) {
            throw new SnapshotException(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD, "playersSetups");
        }
        if (playerToCells == null) {
            throw new SnapshotException(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD, "playerToCells");
        }

        if (hexagonRadius < 1) {
            throw new SnapshotException(SnapshotExceptionReasons.ILLEGAL_HEXAGON_RADIUS, String.valueOf(hexagonRadius));
        }

        int playersQuantity = turnOrder.size();
        if (playersQuantity < 2 || playersQuantity == 5 || playersQuantity > 6) {
            throw new SnapshotException(
                    SnapshotExceptionReasons.ILLEGAL_PLAYERS_QUANTITY, String.valueOf(playersQuantity));
        }
        Set<Players> players = new HashSet<>();
        for (Players player : turnOrder) {
            if (player == null) {
                throw new SnapshotException(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD, "turnOrder element");
            }
            if (!players.add(player)) {
                throw new SnapshotException(
                        SnapshotExceptionReasons.DUPLICATE_PLAYERS_IN_TURN_ORDER, turnOrder.toString());
            }
        }

        if (!players.contains(currentPlayer)) {
            throw new SnapshotException(
                    SnapshotExceptionReasons.CURRENT_PLAYER_NOT_IN_TURN_ORDER, currentPlayer.toString());
        }

        bots.forEach((player, intelligence) -> {
            if (player == null || intelligence == null) {
                throw new SnapshotException(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD, "bots entry");
            }
        });
        if (!players.containsAll(bots.keySet())) {
            throw new SnapshotException(
                    SnapshotExceptionReasons.INVALID_BOTS, bots.keySet().toString());
        }

        playersSetups.forEach((player, setup) -> {
            if (player == null || setup == null) {
                throw new SnapshotException(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD, "playersSetups entry");
            }
        });
        if (!playersSetups.keySet().equals(players)) {
            throw new SnapshotException(
                    SnapshotExceptionReasons.INVALID_PLAYER_SETUPS,
                    playersSetups.keySet().toString());
        }

        List<Set<Cell>> rays = Board.getRays(hexagonRadius);
        int raysCount = rays.size();
        Set<Cell> allRayCells = new HashSet<>();
        for (Set<Cell> ray : rays) {
            allRayCells.addAll(ray);
        }

        Set<Integer> usedHomeRays = new HashSet<>();
        for (Players player : turnOrder) {
            PlayerSetup setup = playersSetups.get(player);
            int homeRayIdx = rays.indexOf(setup.cells());
            int targetRayIdx = rays.indexOf(setup.targetCells());
            if (homeRayIdx == -1 || targetRayIdx != (homeRayIdx + raysCount / 2) % raysCount) {
                throw new SnapshotException(SnapshotExceptionReasons.INVALID_PLAYER_SETUPS, player.toString());
            }
            if (!usedHomeRays.add(homeRayIdx)) {
                throw new SnapshotException(SnapshotExceptionReasons.INVALID_PLAYER_SETUPS, player.toString());
            }
        }

        playerToCells.forEach((player, cells) -> {
            if (player == null || cells == null) {
                throw new SnapshotException(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD, "playerToCells entry");
            }
            for (Cell cell : cells) {
                if (cell == null) {
                    throw new SnapshotException(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD, "playerToCells cell");
                }
            }
        });
        if (!playerToCells.keySet().equals(players)) {
            throw new SnapshotException(
                    SnapshotExceptionReasons.INVALID_PLAYER_CELLS,
                    playerToCells.keySet().toString());
        }

        Set<Cell> occupied = new HashSet<>();
        for (Players player : turnOrder) {
            PlayerSetup setup = playersSetups.get(player);
            Set<Cell> cells = playerToCells.get(player);
            if (cells.size() != setup.cells().size()) {
                throw new SnapshotException(SnapshotExceptionReasons.INVALID_PLAYER_CELLS, player.toString());
            }
            for (Cell cell : cells) {
                boolean inHexagon = Math.abs(cell.x()) <= hexagonRadius
                        && Math.abs(cell.y()) <= hexagonRadius
                        && Math.abs(cell.x() + cell.y()) <= hexagonRadius;
                boolean inRay = allRayCells.contains(cell);
                if (!inHexagon && !inRay) {
                    throw new SnapshotException(SnapshotExceptionReasons.INVALID_PLAYER_CELLS, cell.toString());
                }
                if (inRay
                        && !setup.cells().contains(cell)
                        && !setup.targetCells().contains(cell)) {
                    throw new SnapshotException(SnapshotExceptionReasons.CELL_IN_FOREIGN_RAY, cell.toString());
                }
                if (!occupied.add(cell)) {
                    throw new SnapshotException(SnapshotExceptionReasons.DUPLICATE_CELL, cell.toString());
                }
            }
        }

        if (winner != null) {
            if (!players.contains(winner)) {
                throw new SnapshotException(SnapshotExceptionReasons.INVALID_WINNER, winner.toString());
            }
            Set<Cell> winnerTarget = playersSetups.get(winner).targetCells();
            boolean allTargetOccupied = occupied.containsAll(winnerTarget);
            boolean hasOwnPieceInTarget = playerToCells.get(winner).stream().anyMatch(winnerTarget::contains);
            if (!allTargetOccupied || !hasOwnPieceInTarget) {
                throw new SnapshotException(SnapshotExceptionReasons.INVALID_WINNER, winner.toString());
            }
        }

        return new Snapshot(
                hexagonRadius, currentPlayer, turnOrder, bots, playersSetups, playerToCells, availablePaths, winner);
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
