package exception;

public enum SessionExceptionReasons implements Reasonable {

    CALLBACK_FAILED("Failed to deliver snapshot");

    private final String reason;

    SessionExceptionReasons(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}
