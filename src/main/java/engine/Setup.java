package engine;

import domain.Board;
import domain.Players;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Setup {
    private final Map<Players, PlayerSetup> playerSetups;
    private final Board board;
    private final List<Players> turnOrder;
    private final int currentPlayerIndex;
    private final Map<Players, Bot> bots;

    Setup(Map<Players, PlayerSetup> playerSetups, Board board, List<Players> turnOrder) {
        this(playerSetups, board, turnOrder, 0, new HashMap<>());
    }

    Setup(Map<Players, PlayerSetup> playerSetups, Board board, List<Players> turnOrder, int currentPlayerIndex) {
        this(playerSetups, board, turnOrder, currentPlayerIndex, new HashMap<>());
    }

    Setup(Map<Players, PlayerSetup> playerSetups, Board board, List<Players> turnOrder, Map<Players, Bot> bots) {
        this(playerSetups, board, turnOrder, 0, bots);
    }

    Setup(
            Map<Players, PlayerSetup> playerSetups,
            Board board,
            List<Players> turnOrder,
            int currentPlayerIndex,
            Map<Players, Bot> bots) {
        Objects.requireNonNull(playerSetups);
        Objects.requireNonNull(board);
        Objects.requireNonNull(turnOrder);
        Objects.requireNonNull(bots);
        this.playerSetups = Map.copyOf(playerSetups);
        this.bots = Map.copyOf(bots);
        this.board = new Board(board);
        this.turnOrder = List.copyOf(turnOrder);
        this.currentPlayerIndex = currentPlayerIndex;
    }

    Map<Players, PlayerSetup> playerSetups() {
        return playerSetups;
    }

    Board board() {
        return new Board(board);
    }

    List<Players> turnOrder() {
        return turnOrder;
    }

    int currentPlayerIndex() {
        return currentPlayerIndex;
    }

    Map<Players, Bot> bots() {
        return bots;
    }
}
