package exception;

public enum ServiceExceptionReasons implements Reasonable {

    WEBSOCKET_NOT_CONNECTED("Websocket not connected"),
    SESSION_NOT_STARTED("Session not started"),
    STILL_IN_BOT_CYCLE("Still in bot cycle");

    private final String reason;

    ServiceExceptionReasons(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}
