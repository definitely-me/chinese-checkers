package exception;

public enum ConfigExceptionReasons implements Reasonable {
    ILLEGAL_PLAYERS_QUANTITY("Illegal number of players"),
    ILLEGAL_HEXAGON_RADIUS("Illegal hexagon radius"),
    ILLEGAL_BOTS_QUANTITY("Illegal number of bots");

    private final String reason;

    ConfigExceptionReasons(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}
