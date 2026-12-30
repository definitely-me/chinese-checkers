package engine;

import exception.ConfigException;
import exception.ConfigExceptionReasons;

import java.util.List;
import java.util.Objects;

/**
 * Validated game creation parameters (player count, board radius, and optional bots assigned to the last players).
 */
public record Config(int playersQuantity, int hexagonRadius, List<BotIntelligence> bots) {

    public Config {
        Objects.requireNonNull(bots);
        int meatQuantity = playersQuantity - bots.size();

        if (playersQuantity < 2 || playersQuantity == 5 || playersQuantity > 6) {
            throw new ConfigException(ConfigExceptionReasons.ILLEGAL_PLAYERS_QUANTITY, String.valueOf(playersQuantity));
        }

        if (hexagonRadius < 1) {
            throw new ConfigException(ConfigExceptionReasons.ILLEGAL_HEXAGON_RADIUS, String.valueOf(hexagonRadius));
        }

        if (meatQuantity < 0) {
            throw new ConfigException(
                    ConfigExceptionReasons.ILLEGAL_BOTS_QUANTITY, playersQuantity + " " + bots.size());
        }

        bots = List.copyOf(bots);
    }

    /** Creates a config with no bots (all human players). */
    public Config(int playersQuantity, int hexagonRadius) {
        this(playersQuantity, hexagonRadius, List.of());
    }
}
