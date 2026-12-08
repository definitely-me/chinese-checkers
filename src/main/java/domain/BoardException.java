package domain;

public class BoardException extends RuntimeException {
    private final BoardExceptionReasons reason;
    public BoardException(BoardExceptionReasons reason, String message) {
        super(reason.getReason() + ": " + message);
        this.reason = reason;
    }

    public BoardExceptionReasons getReason() {
        return reason;
    }
}
