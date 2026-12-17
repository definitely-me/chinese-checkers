package domain;

import java.util.*;
import java.util.stream.Collectors;

public class Board {

    private final Map<Players, Set<Cell>> playerToCells = new HashMap<>();
    private final Map<Cell, Players> cellToPlayer = new HashMap<>();
    private final Graph graph;
    private final int hexagonRadius;

    public Board(int hexagonRadius, Map<Players, Set<Cell>> startCellsPositions) {
        Objects.requireNonNull(startCellsPositions);
        graph = new Graph(hexagonRadius);
        this.hexagonRadius = hexagonRadius;

        startCellsPositions.forEach((player, cells) -> {
            for (var cell : cells) {
                if (!graph.containsKey(cell)) {
                    throw new IllegalArgumentException("Cell " + cell + " is not in hexagram graph");
                }
                cellToPlayer.put(cell, player);
            }
            this.playerToCells.put(player, new HashSet<>(cells));
        });
    }

    public Board(Board other) {
        Objects.requireNonNull(other);
        this.graph = other.graph;
        this.hexagonRadius = other.hexagonRadius;
        other.playerToCells.forEach((player, cells) -> this.playerToCells.put(player, new HashSet<>(cells)));
        this.cellToPlayer.putAll(other.cellToPlayer);
    }

    public static List<Set<Cell>> getRays(int hexagonRadius) {
        return Graph.getEquilateralTriangles(hexagonRadius);
    }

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

    public void move(Players player, Move move) {
        Objects.requireNonNull(move);
        move(player, move.src(), move.trg());
    }

    public List<Set<Cell>> getRays() {
        return Graph.getEquilateralTriangles(this.hexagonRadius);
    }

    public Optional<Players> getPlayerFromCell(Cell cell) {
        Objects.requireNonNull(cell);
        return cellToPlayer.get(cell) == null ? Optional.empty() : Optional.of(cellToPlayer.get(cell));
    }

    public Set<Cell> getCellsFromPlayer(Players player) {
        Objects.requireNonNull(player);
        return Set.copyOf(playerToCells.get(player));
    }

    public Map<Players, Set<Cell>> getPlayersCells() {
        return playerToCells.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> Set.copyOf(entry.getValue())));
    }

    public Set<Cell> getNeighbours(Cell cell) {
        Objects.requireNonNull(cell);
        return graph.getNeighbours(cell);
    }

    public Set<Cell> getSecondOrderNeighbours(Cell cell) {
        Objects.requireNonNull(cell);
        Set<Cell> neighbours = this.getNeighbours(cell);
        Set<Cell> result = new HashSet<>();
        for (var neighbour : neighbours) {
            Set<Cell> secondOrderNeighbours = this.getNeighbours(neighbour);
            result.addAll(secondOrderNeighbours);
        }
        result.remove(cell);
        result.removeAll(neighbours);
        return result;
    }

    public int getHexagonRadius() {
        return graph.HEXAGON_RADIUS;
    }

    public Cell getAdamCell() {
        return graph.getAdamCell();
    }
}
