package exception;

public class SnapshotException extends ReasonableException {

    public SnapshotException(SnapshotExceptionReasons reason, String details) {
        super(reason, details);
    }
}
