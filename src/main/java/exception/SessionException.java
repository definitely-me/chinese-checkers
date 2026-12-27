package exception;

public class SessionException extends ReasonableException {

    public SessionException(SessionExceptionReasons reason, String details) {
        super(reason, details);
    }
}
