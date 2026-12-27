package exception;

public class EngineException extends ReasonableException {
    public EngineException(EngineExceptionReasons reason, String details) {
        super(reason, details);
    }
}
