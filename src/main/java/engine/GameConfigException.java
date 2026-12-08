package engine;

public class GameConfigException extends RuntimeException {

    private final GameConfigExceptionReasons reason;

    public GameConfigException(GameConfigExceptionReasons reason, String details) {
        super(reason.getReason() + ": " + details);
        this.reason = reason;
    }

    public GameConfigExceptionReasons getReason() {
        return reason;
    }
}
