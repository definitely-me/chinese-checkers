package exception;

public class ServiceException extends ReasonableException {

    public ServiceException(ServiceExceptionReasons reason, String details) {
        super(reason, details);
    }
}
