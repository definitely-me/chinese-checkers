package engine;

public class ConfigException extends RuntimeException {

    private final ConfigExceptionReasons reason;

    public ConfigException(ConfigExceptionReasons reason, String details) {
        super(reason.getReason() + ": " + details);
        this.reason = reason;
    }

    public ConfigExceptionReasons getReason() {
        return reason;
    }
}
