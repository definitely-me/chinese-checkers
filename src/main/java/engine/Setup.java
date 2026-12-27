package engine;

import domain.Board;
import domain.Players;

import java.util.List;
import java.util.Map;
import java.util.Objects;

record Setup(
        Map<Players, PlayerSetup> playerSetups,
        Board board,
        List<Players> turnOrder,
        int currentPlayerIndex,
        Map<Players, Bot> bots,
        Players winner) {
    Setup(Map<Players, PlayerSetup> playerSetups, Board board, List<Players> turnOrder, Map<Players, Bot> bots) {
        this(playerSetups, board, turnOrder, 0, bots, null);
    }

    Setup(Setup setup, Map<Players, Bot> bots) {
        this(setup.playerSetups, setup.board, setup.turnOrder, setup.currentPlayerIndex, bots, setup.winner);
    }

    Setup(
            Map<Players, PlayerSetup> playerSetups,
            Board board,
            List<Players> turnOrder,
            int currentPlayerIndex,
            Map<Players, Bot> bots,
            Players winner) {
        Objects.requireNonNull(playerSetups);
        Objects.requireNonNull(board);
        Objects.requireNonNull(turnOrder);
        Objects.requireNonNull(bots);
        this.playerSetups = Map.copyOf(playerSetups);
        this.bots = Map.copyOf(bots);
        this.board = new Board(board);
        this.turnOrder = List.copyOf(turnOrder);
        this.currentPlayerIndex = currentPlayerIndex;
        this.winner = winner;
    }

    @Override
    public Board board() {
        return new Board(board);
    }
}
