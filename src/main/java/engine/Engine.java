package engine;

import domain.Board;
import domain.Cell;
import domain.Move;
import domain.Players;
import exception.EngineException;
import exception.EngineExceptionReasons;

import java.util.*;
import java.util.stream.Collectors;

class Engine {

    private final Board board;
    private final List<Players> turnOrder;
    private final Map<Players, PlayerSetup> playerSetups;
    private final Set<Cell> rays;

    private int currentPlayerIndex;
    private Players currentPlayer;
    private Players winner;

    Engine(Setup gameSetup) {
        this.board = gameSetup.board();
        this.turnOrder = gameSetup.turnOrder();
        this.playerSetups = gameSetup.playerSetups();
        this.currentPlayerIndex = gameSetup.currentPlayerIndex();
        this.currentPlayer = turnOrder.get(currentPlayerIndex);
        this.rays = getAllRays(board);
        this.winner = gameSetup.winner();
    }

    static Set<Cell> getAllRays(Board board) {
        return board.getRays().stream().flatMap(Collection::stream).collect(Collectors.toUnmodifiableSet());
    }

    private static boolean canJump(Cell src, Cell trg, Board board) {
        Cell normalizedVector = Cell.normalizeDiff(trg, src);
        Cell middle = new Cell(src.x() + normalizedVector.x(), src.y() + normalizedVector.y());
        Cell jumpTarget = new Cell(src.x() + 2 * normalizedVector.x(), src.y() + 2 * normalizedVector.y());

        return jumpTarget.equals(trg)
                && board.getNeighbours(src).contains(middle)
                && board.getPlayerFromCell(middle).isPresent()
                && board.getPlayerFromCell(trg).isEmpty();
    }

    private static Set<Cell> getJumpPaths(Cell cell, Board board) {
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

    private static boolean isForeignRay(Cell trg, PlayerSetup setup, Set<Cell> rays) {
        return rays.contains(trg)
                && !setup.cells().contains(trg)
                && !setup.targetCells().contains(trg);
    }

    private static boolean checkTargetRules(
            Cell trg, Board board, PlayerSetup setup, Set<Cell> rays, boolean throwing) {
        if (isForeignRay(trg, setup, rays)) {
            if (throwing) {
                throw new EngineException(EngineExceptionReasons.NOT_YOUR_RAY, trg.toString());
            }
            return false;
        }

        if (board.getPlayerFromCell(trg).isPresent()) {
            if (throwing) {
                throw new EngineException(EngineExceptionReasons.TRG_ALREADY_OCCUPIED, trg.toString());
            }
            return false;
        }

        return true;
    }

    static Set<Cell> getAvailablePaths(Cell src, Board board, PlayerSetup setup, Set<Cell> rays) {
        Set<Cell> availablePaths = new HashSet<>();

        for (var jumpTarget : getJumpPaths(src, board)) {
            if (checkTargetRules(jumpTarget, board, setup, rays, false)) {
                availablePaths.add(jumpTarget);
            }
        }

        for (var neighbour : board.getNeighbours(src)) {
            if (checkTargetRules(neighbour, board, setup, rays, false)) {
                availablePaths.add(neighbour);
            }
        }

        return availablePaths;
    }

    private static List<AvailablePath> getAvailablePaths(
            Players player, Board board, PlayerSetup setup, Set<Cell> rays) {
        List<AvailablePath> availablePaths = new ArrayList<>();
        for (var cell : board.getCellsFromPlayer(player)) {
            availablePaths.add(new AvailablePath(cell, getAvailablePaths(cell, board, setup, rays)));
        }
        return availablePaths;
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
            if (player.equals(pieceOwner.get())) {
                defeatCellsCnt++;
            }
        }
        if (defeatCellsCnt > 0) {
            winner = player;
            return Optional.of(player);
        } else {
            return Optional.empty();
        }
    }

    List<AvailablePath> getAvailablePaths(Players player) {
        return getAvailablePaths(player, board, playerSetups.get(currentPlayer), rays);
    }

    Optional<Players> move(Cell src, Cell trg) {
        Objects.requireNonNull(src);
        Objects.requireNonNull(trg);

        if (winner != null) return Optional.of(winner);

        Optional<Players> pieceOwner = board.getPlayerFromCell(src);
        if (pieceOwner.isEmpty()) {
            throw new EngineException(EngineExceptionReasons.NO_PLAYER_ON_SRC, src.toString());
        }

        if (!pieceOwner.get().equals(currentPlayer)) {
            throw new EngineException(EngineExceptionReasons.NOT_YOUR_PIECE, src + trg.toString());
        }

        PlayerSetup setup = playerSetups.get(currentPlayer);
        checkTargetRules(trg, board, setup, rays, true);

        if (!board.getNeighbours(src).contains(trg) && !getJumpPaths(src, board).contains(trg)) {
            throw new EngineException(EngineExceptionReasons.CANNOT_MOVE, "src: " + src + " trg: " + trg);
        }

        board.move(currentPlayer, src, trg);
        Players prevPlayer = this.currentPlayer;
        getNext();

        return decideWinner(prevPlayer);
    }

    Optional<Players> move(Move move) {
        Objects.requireNonNull(move);
        return move(move.src(), move.trg());
    }

    Snapshot getSnapshot() {
        return new Snapshot(
                board.getHexagonRadius(),
                currentPlayer,
                turnOrder,
                playerSetups,
                board.getPlayersCells(),
                getAvailablePaths(currentPlayer),
                winner);
    }

    Setup getSetup() {
        return new Setup(playerSetups, board, turnOrder, currentPlayerIndex, Map.of(), winner);
    }

    Players getCurrentPlayer() {
        return currentPlayer;
    }

    Optional<Players> getWinner() {
        return Optional.ofNullable(winner);
    }
}
