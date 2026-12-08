package engine;

public record GameConfig(int playersQuantity, int hexagonRadius) {

    public GameConfig {
        if (playersQuantity < 2 || playersQuantity == 5 || playersQuantity > 6) {
            throw new GameConfigException(GameConfigExceptionReasons.ILLEGAL_PLAYERS_QUANTITY,
                    String.valueOf(playersQuantity));
        }

        if (hexagonRadius < 1) {
            throw new GameConfigException(GameConfigExceptionReasons.ILLEGAL_HEXAGON_RADIUS,
                    String.valueOf(hexagonRadius));
        }

    }
}
