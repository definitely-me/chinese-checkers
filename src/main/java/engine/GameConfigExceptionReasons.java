package engine;

public enum GameConfigExceptionReasons {

    ILLEGAL_PLAYERS_QUANTITY("Illegal number of players"), ILLEGAL_HEXAGON_RADIUS("Illegal hexagon radius"), ILLEGAL_BOTS_QUANTITY("Illegal number of bots");

    private final String reason;

    GameConfigExceptionReasons(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}
