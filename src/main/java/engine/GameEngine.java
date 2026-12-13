package engine;

import domain.Board;
import domain.Cell;
import domain.Players;

import java.util.*;
import java.util.stream.Collectors;

public class GameEngine {

    private final Board board;
    private final List<Players> turnOrder;
    private final Map<Players, PlayerSetup> playerSetups;
    private final Set<Cell> rays;

    private int currentPlayerIndex;
    private Players currentPlayer;

    public GameEngine(GameConfig config) {
        this(GameSetupFactory.setup(config));
    }

    public GameEngine(GameSetup gameSetup) {
        this.board = gameSetup.board();
        this.turnOrder = gameSetup.turnOrder();
        this.playerSetups = gameSetup.playerSetups();
        this.currentPlayerIndex = gameSetup.currentPlayerIndex();
        this.currentPlayer = turnOrder.get(currentPlayerIndex);
        this.rays = board.getRays().stream().
                flatMap(Collection::stream).
                collect(Collectors.toSet());
    }

    private void getNext() {
        int currentPlayerIndex = this.currentPlayerIndex;
        this.currentPlayerIndex = (currentPlayerIndex + 1) % this.turnOrder.size();
        this.currentPlayer = turnOrder.get(this.currentPlayerIndex);
    }

    private Optional<Players> decideWinner(Players player) {
        Set<Cell> target = playerSetups.get(player).targetCells();
        int defeatCellsCnt = 0;
        for (var cell : target) {
            Optional<Players> pieceOwner = board.getPlayerFromCell(cell);
            if (pieceOwner.isEmpty()) {
                return Optional.empty();
            }
            if (player.equals(pieceOwner.get()) ) {
                defeatCellsCnt++;
            }
        }
        return defeatCellsCnt > 0 ? Optional.of(player) : Optional.empty();
    }

    private boolean canJump(Cell src, Cell trg, Board board) {
        Cell normalizedVector = Cell.normalizeDiff(trg, src);
        Cell middle = new Cell(src.x() + normalizedVector.x(), src.y() + normalizedVector.y());
        Cell jumpTarget = new Cell(src.x() + 2 * normalizedVector.x(), src.y() + 2 * normalizedVector.y());

        return jumpTarget.equals(trg)
                && board.getNeighbours(src).contains(middle)
                && board.getPlayerFromCell(middle).isPresent()
                && board.getPlayerFromCell(trg).isEmpty();
    }

    private Set<Cell> getJumpPaths(Cell cell, Board board) {
        Set<Cell> paths = new HashSet<>();
        Queue<Cell> queue = new ArrayDeque<>();
        Set<Cell> visited = new HashSet<>();
        queue.add(cell);

        while (!queue.isEmpty()) {
            Cell current = queue.poll();
            visited.add(current);
            Set<Cell> neighbours = board.getSecondOrderNeighbours(current);
            Set<Cell> atomicPaths = neighbours.stream()
                    .filter(n -> canJump(current, n, board) && !visited.contains(n))
                    .collect(Collectors.toUnmodifiableSet());
            paths.addAll(atomicPaths);
            queue.addAll(atomicPaths);
        }
        return paths;
    }

    public Optional<Players> move(Cell src, Cell trg)  {
        if (src == null) {
            throw new GameEngineException(GameEngineExceptionReasons.NULL_SRC, "");
        }
        if (trg == null) {
            throw new GameEngineException(GameEngineExceptionReasons.NULL_TRG, "");
        }

        Optional<Players> pieceOwner = board.getPlayerFromCell(src);
        if (pieceOwner.isEmpty()) {
            throw new GameEngineException(GameEngineExceptionReasons.EMPTY_SRC, src.toString());
        }

        if (!pieceOwner.get().equals(currentPlayer)) {
            throw new GameEngineException(GameEngineExceptionReasons.NOT_YOUR_PIECE,
                    src + trg.toString());
        }

        PlayerSetup setup = playerSetups.get(currentPlayer);
        if (rays.contains(trg) && !setup.cells().contains(trg) && !setup.targetCells().contains(trg)) {
            throw new GameEngineException(GameEngineExceptionReasons.NOT_YOUR_RAY, src + trg.toString());
        }

        Set<Cell> jumpPaths = getJumpPaths(src, board);
        Set<Cell> neighbours = board.getNeighbours(src);

        if (!jumpPaths.contains(trg) && !neighbours.contains(trg)) {
            throw new GameEngineException(GameEngineExceptionReasons.CANNOT_MOVE,
                    "src: " + src + " trg: " + trg);
        }

        board.move(currentPlayer, src, trg);
        Players prevPlayer = this.currentPlayer;
        getNext();

        return decideWinner(prevPlayer);
    }

    public GameSetup getSnapshot() {
        return new GameSetup(playerSetups, board, turnOrder, currentPlayerIndex);
    }

}
