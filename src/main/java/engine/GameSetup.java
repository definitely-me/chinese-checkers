package engine;

import domain.Board;
import domain.Players;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class GameSetup {

    private final Map<Players, PlayerSetup> playerSetups;
    private final Board board;
    private final List<Players> turnOrder;
    private final int currentPlayerIndex;

    GameSetup(Map<Players, PlayerSetup> playerSetups, Board board, List<Players> turnOrder) {
        this(playerSetups, board, turnOrder, 0);
    }

    GameSetup(Map<Players, PlayerSetup> playerSetups, Board board, List<Players> turnOrder, int currentPlayerIndex) {
        Objects.requireNonNull(playerSetups);
        Objects.requireNonNull(board);
        Objects.requireNonNull(turnOrder);
        this.playerSetups = Map.copyOf(playerSetups);
        this.board = new Board(board);
        this.turnOrder = List.copyOf(turnOrder);
        this.currentPlayerIndex = currentPlayerIndex;
    }

    Map<Players, PlayerSetup> playerSetups() {
        return Map.copyOf(playerSetups);
    }

    Board board() {
        return new Board(board);
    }

    List<Players> turnOrder() {
        return List.copyOf(turnOrder);
    }

    int currentPlayerIndex() {
        return currentPlayerIndex;
    }
}
