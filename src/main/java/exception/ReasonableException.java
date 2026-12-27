package exception;

public class ReasonableException extends RuntimeException {
  private final Reasonable reason;

  public ReasonableException(Reasonable reason, String details) {
    super(reason.getReason() + ": " + details);
    this.reason = reason;
  }

  public Reasonable getReason() {
    return reason;
  }
}
