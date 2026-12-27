package exception;

public enum EngineExceptionReasons implements Reasonable {
    NO_PLAYER_ON_SRC("Selected source cell has no player piece"),
    NOT_YOUR_PIECE("Selected piece belongs to another player"),
    CANNOT_MOVE("Unreachable trg cell from src cell"),
    NOT_YOUR_RAY("Selected cell trg does not relate to your target ray"),
    TRG_ALREADY_OCCUPIED("Someone's piece stands on that very cell");

    private final String reason;

    EngineExceptionReasons(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}
