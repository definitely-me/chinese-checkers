package domain;

public enum BoardExceptionReasons {

    SAME_CELL("Cannot move a piece to the same cell"),
    CELL_OCCUPIED("Target cell is already occupied"),
    EMPTY_SOURCE("No piece found on the source cell"),
    EMPTY_TARGET("No piece found on the target cell");
    private final String reason;

    BoardExceptionReasons(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}