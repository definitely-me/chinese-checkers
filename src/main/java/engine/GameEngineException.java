package engine;

public class GameEngineException extends RuntimeException {

    private final GameEngineExceptionReasons reason;

    public GameEngineException(GameEngineExceptionReasons reason, String message) {
        super(reason.getReason() + ": " + message);
        this.reason = reason;
    }

    public GameEngineExceptionReasons getReason() {
        return reason;
    }
}
