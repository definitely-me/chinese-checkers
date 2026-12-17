package engine;

public class EngineException extends RuntimeException {

    private final EngineExceptionReasons reason;

    public EngineException(EngineExceptionReasons reason, String message) {
        super(reason.getReason() + ": " + message);
        this.reason = reason;
    }

    public EngineExceptionReasons getReason() {
        return reason;
    }
}
