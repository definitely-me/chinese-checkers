package engine;

public enum GameConfigExceptionReasons {

    ILLEGAL_PLAYERS_QUANTITY("Illegal number of players"),
    ILLEGAL_HEXAGON_RADIUS("Illegal hexagon radius");

    private final String reason;

    GameConfigExceptionReasons(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}
