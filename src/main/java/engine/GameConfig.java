package engine;

import domain.Players;

import java.util.Map;
import java.util.Objects;

public record GameConfig(int playersQuantity, int hexagonRadius, Map<Players, BotIntelligence> bots) {

    public GameConfig {
        Objects.requireNonNull(bots);

        if (playersQuantity < 2 || playersQuantity == 5 || playersQuantity > 6) {
            throw new GameConfigException(GameConfigExceptionReasons.ILLEGAL_PLAYERS_QUANTITY, String.valueOf(playersQuantity));
        }

        if (hexagonRadius < 1) {
            throw new GameConfigException(GameConfigExceptionReasons.ILLEGAL_HEXAGON_RADIUS, String.valueOf(hexagonRadius));
        }

        if (bots.size() > playersQuantity) {
            throw new GameConfigException(GameConfigExceptionReasons.ILLEGAL_BOTS_QUANTITY, playersQuantity + " " + bots.size());
        }

        bots = Map.copyOf(bots);
    }

    public GameConfig(int playersQuantity, int hexagonRadius) {
        this(playersQuantity, hexagonRadius, Map.of());
    }
}
