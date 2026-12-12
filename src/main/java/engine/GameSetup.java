package engine;

import domain.Board;
import domain.Players;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public record GameSetup(Map<Players, PlayerSetup> playerSetups, Board board, List<Players> turnOrder) {

    public GameSetup {
        Objects.requireNonNull(playerSetups);
        Objects.requireNonNull(turnOrder);
        Objects.requireNonNull(board);
        playerSetups = Map.copyOf(playerSetups);
        turnOrder = List.copyOf(turnOrder);
    }
}
