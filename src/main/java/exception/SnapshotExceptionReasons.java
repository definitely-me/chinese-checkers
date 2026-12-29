package exception;

public enum SnapshotExceptionReasons implements Reasonable {
    MISSING_REQUIRED_FIELD("Required snapshot field is missing"),
    ILLEGAL_HEXAGON_RADIUS("Illegal hexagon radius"),
    ILLEGAL_PLAYERS_QUANTITY("Illegal number of players"),
    DUPLICATE_PLAYERS_IN_TURN_ORDER("Duplicate players in turn order"),
    CURRENT_PLAYER_NOT_IN_TURN_ORDER("Current player is not in turn order"),
    INVALID_BOTS("Bots do not match players in turn order"),
    INVALID_PLAYER_SETUPS("Player setups do not match turn order or board rays"),
    INVALID_PLAYER_CELLS("Player cells do not match turn order, setup, or board"),
    DUPLICATE_CELL("Cell is occupied by more than one player"),
    CELL_IN_FOREIGN_RAY("Player piece is placed in a foreign ray"),
    INVALID_WINNER("Winner is invalid for the current snapshot state");

    private final String reason;

    SnapshotExceptionReasons(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}
