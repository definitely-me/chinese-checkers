package exception;

public class ConfigException extends ReasonableException {

    public ConfigException(ConfigExceptionReasons reason, String details) {
        super(reason, details);
    }
}
