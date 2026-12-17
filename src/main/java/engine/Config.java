package engine;

import domain.Players;

import java.util.Map;
import java.util.Objects;

public record Config(int playersQuantity, int hexagonRadius, Map<Players, BotIntelligence> bots) {

    public Config {
        Objects.requireNonNull(bots);

        if (playersQuantity < 2 || playersQuantity == 5 || playersQuantity > 6) {
            throw new ConfigException(ConfigExceptionReasons.ILLEGAL_PLAYERS_QUANTITY, String.valueOf(playersQuantity));
        }

        if (hexagonRadius < 1) {
            throw new ConfigException(ConfigExceptionReasons.ILLEGAL_HEXAGON_RADIUS, String.valueOf(hexagonRadius));
        }

        if (bots.size() > playersQuantity) {
            throw new ConfigException(
                    ConfigExceptionReasons.ILLEGAL_BOTS_QUANTITY, playersQuantity + " " + bots.size());
        }

        bots = Map.copyOf(bots);
    }

    public Config(int playersQuantity, int hexagonRadius) {
        this(playersQuantity, hexagonRadius, Map.of());
    }
}
