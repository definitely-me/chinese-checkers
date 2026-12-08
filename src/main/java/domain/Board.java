package domain;

import java.util.*;

public class Board {

    private final Map<Players, List<Cell>> playerToCells = new HashMap<>();
    private final Map<Cell, Players> cellToPlayer = new HashMap<>();
    private final Graph graph;

    Board(int hexagonRadius, Map<Players, Set<Cell>> startCellsPositions) {
        graph = new Graph(hexagonRadius);

        startCellsPositions.forEach((player, cells) -> {
                    for (var cell : cells) {
                        if (!graph.containsKey(cell)) {
                            throw new IllegalArgumentException("Cell " + cell + " is not in hexagram graph");
                        }
                        cellToPlayer.put(cell, player);
                    }
                    this.playerToCells.put(player, new ArrayList<>(cells));
                }
        );
    }

    public void move(Players player, Cell src, Cell trg) {
        Objects.requireNonNull(src);
        Objects.requireNonNull(trg);

        if (!graph.containsKey(src)) {
            throw new BoardException(BoardExceptionReasons.EMPTY_SOURCE, src.toString());
        }
        if (!playerToCells.get(player).contains(src)) {
            throw new BoardException(BoardExceptionReasons.NOT_YOUR_PIECE, src.toString());

        }
        if (!graph.containsKey(trg)) {
            throw new BoardException(BoardExceptionReasons.EMPTY_TARGET, trg.toString());
        }
        if (src.equals(trg)) {
            throw new BoardException(BoardExceptionReasons.SAME_CELL, src.toString() + trg.toString());
        }

        if (cellToPlayer.containsKey(trg)) {
            throw new BoardException(BoardExceptionReasons.CELL_OCCUPIED, trg.toString());
        }

        playerToCells.get(player).remove(src);
        playerToCells.get(player).add(trg);
        cellToPlayer.remove(src);
        cellToPlayer.put(trg, player);
    }

    public Players getPlayerFromCell(Cell cell) {
        Objects.requireNonNull(cell, cell.toString());
        return cellToPlayer.get(cell);
    }

    public List<Cell> getCellsFromPlayer(Players player) {
        Objects.requireNonNull(player, player.toString());
        return playerToCells.get(player);
    }

}
