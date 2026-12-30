package domain;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Mutable board state backed by a hexagram graph.
 * Validates basic placement constraints (bounds, occupancy, duplicates) without game-specific move rules.
 */
public class Board {

    private final Map<Players, Set<Cell>> playerToCells = new HashMap<>();
    private final Map<Cell, Players> cellToPlayer = new HashMap<>();
    private final Graph graph;
    private final int hexagonRadius;

    /** Creates a board of the given radius with initial piece positions per player. */
    public Board(int hexagonRadius, Map<Players, Set<Cell>> startCellsPositions) {
        Objects.requireNonNull(startCellsPositions);
        graph = new Graph(hexagonRadius);
        this.hexagonRadius = hexagonRadius;

        startCellsPositions.forEach((player, cells) -> {
            for (var cell : cells) {
                if (!graph.containsKey(cell)) {
                    throw new IllegalArgumentException("Cell " + cell + " is not in hexagram graph");
                }
                if (cellToPlayer.containsKey(cell)) {
                    throw new IllegalArgumentException(
                            "Cell " + cell + " is already occupied by " + cellToPlayer.get(cell));
                }
                cellToPlayer.put(cell, player);
            }
            this.playerToCells.put(player, new HashSet<>(cells));
        });
    }

    /** Creates an independent copy of another board sharing its immutable graph. */
    public Board(Board other) {
        Objects.requireNonNull(other);
        this.graph = other.graph;
        this.hexagonRadius = other.hexagonRadius;
        other.playerToCells.forEach((player, cells) -> this.playerToCells.put(player, new HashSet<>(cells)));
        this.cellToPlayer.putAll(other.cellToPlayer);
    }

    /** Returns the six triangular corner rays for a board of the given radius. */
    public static List<Set<Cell>> getRays(int hexagonRadius) {
        return Graph.getEquilateralTriangles(hexagonRadius);
    }

    /** Moves a piece from {@code src} to an empty cell {@code trg} under the given player. */
    public void move(Players player, Cell src, Cell trg) {
        Objects.requireNonNull(src);
        Objects.requireNonNull(trg);

        if (!graph.containsKey(src) || !cellToPlayer.containsKey(src)) {
            throw new IllegalArgumentException(src.toString());
        }
        if (!graph.containsKey(trg)) {
            throw new IllegalArgumentException(trg.toString());
        }
        if (src.equals(trg)) {
            throw new IllegalArgumentException(src.toString() + trg);
        }

        if (cellToPlayer.containsKey(trg)) {
            throw new IllegalArgumentException(trg.toString());
        }

        playerToCells.get(player).remove(src);
        playerToCells.get(player).add(trg);
        cellToPlayer.remove(src);
        cellToPlayer.put(trg, player);
    }

    /** Moves a piece using the given {@link Move}. */
    public void move(Players player, Move move) {
        Objects.requireNonNull(move);
        move(player, move.src(), move.trg());
    }

    /** Returns the six triangular corner rays of this board. */
    public List<Set<Cell>> getRays() {
        return Graph.getEquilateralTriangles(this.hexagonRadius);
    }

    /** Returns the player occupying {@code cell}, or empty if unoccupied. */
    public Optional<Players> getPlayerFromCell(Cell cell) {
        Objects.requireNonNull(cell);
        return cellToPlayer.get(cell) == null ? Optional.empty() : Optional.of(cellToPlayer.get(cell));
    }

    /** Returns an unmodifiable snapshot of the given player's cells. */
    public Set<Cell> getCellsFromPlayer(Players player) {
        Objects.requireNonNull(player);
        return Set.copyOf(playerToCells.get(player));
    }

    /** Returns an unmodifiable snapshot of all players' occupied cells. */
    public Map<Players, Set<Cell>> getPlayersCells() {
        return playerToCells.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> Set.copyOf(entry.getValue())));
    }

    /** Returns adjacent cells (distance 1) on the board graph. */
    public Set<Cell> getNeighbours(Cell cell) {
        Objects.requireNonNull(cell);
        return graph.getNeighbours(cell);
    }

    /** Returns cells at graph distance 2 from {@code cell}. */
    public Set<Cell> getSecondOrderNeighbours(Cell cell) {
        Objects.requireNonNull(cell);
        return graph.getSecondOrderNeighbours(cell);
    }

    /** Returns the central hexagon radius of this board. */
    public int getHexagonRadius() {
        return graph.HEXAGON_RADIUS;
    }

    /** Returns the center cell {@code (0, 0)}. */
    public Cell getAdamCell() {
        return graph.getAdamCell();
    }
}
