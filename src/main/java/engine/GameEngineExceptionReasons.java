package engine;

public enum GameEngineExceptionReasons {

    NULL_SRC("Src cell is null"),
    NULL_TRG("Trg cell is null"),
    EMPTY_SRC("No piece found on src cell"),
    NOT_YOUR_PIECE("Selected piece belongs to another player"),
    CANNOT_MOVE("Unreachable trg cell from src cell"),
    NOT_YOUR_RAY("Selected cell trg does not relate to your target ray");

    private final String reason;

    GameEngineExceptionReasons(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}
