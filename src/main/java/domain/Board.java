package domain;

import java.util.*;

public class Board {

    private final Map<Players, Set<Cell>> playerToCells = new HashMap<>();
    private final Map<Cell, Players> cellToPlayer = new HashMap<>();
    private final Graph graph;

    public Board(int hexagonRadius, Map<Players, Set<Cell>> startCellsPositions) {
        Objects.requireNonNull(startCellsPositions);
        graph = new Graph(hexagonRadius);

        startCellsPositions.forEach((player, cells) -> {
                    for (var cell : cells) {
                        if (!graph.containsKey(cell)) {
                            throw new IllegalArgumentException("Cell " + cell + " is not in hexagram graph");
                        }
                        cellToPlayer.put(cell, player);
                    }
                    this.playerToCells.put(player, new HashSet<>(cells));
                }
        );
    }

    public void move(Players player, Cell src, Cell trg) {
        Objects.requireNonNull(src);
        Objects.requireNonNull(trg);

        if (!graph.containsKey(src) || !cellToPlayer.containsKey(src)) {
            throw new BoardException(BoardExceptionReasons.EMPTY_SOURCE, src.toString());
        }
        if (!graph.containsKey(trg)) {
            throw new BoardException(BoardExceptionReasons.EMPTY_TARGET, trg.toString());
        }
        if (src.equals(trg)) {
            throw new BoardException(BoardExceptionReasons.SAME_CELL, src + trg.toString());
        }

        if (cellToPlayer.containsKey(trg)) {
            throw new BoardException(BoardExceptionReasons.CELL_OCCUPIED, trg.toString());
        }

        playerToCells.get(player).remove(src);
        playerToCells.get(player).add(trg);
        cellToPlayer.remove(src);
        cellToPlayer.put(trg, player);
    }

    public static List<Set<Cell>> getRays(int hexagonRadius) {
        return Graph.getEquilateralTriangles(hexagonRadius);
    }

    public Optional<Players> getPlayerFromCell(Cell cell) {
        Objects.requireNonNull(cell);
        return cellToPlayer.get(cell) == null ? Optional.empty() : Optional.of(cellToPlayer.get(cell));
    }

    public Set<Cell> getCellsFromPlayerCopy(Players player) {
        Objects.requireNonNull(player);
        return new HashSet<>(playerToCells.get(player));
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

}
