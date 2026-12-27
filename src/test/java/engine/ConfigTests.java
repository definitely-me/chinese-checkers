package engine;

import exception.ConfigException;
import exception.ConfigExceptionReasons;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

class ConfigTests {

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 6})
    void testValidPlayersQuantity(int players) {
        Config config = new Config(players, 4);
        Assertions.assertEquals(players, config.playersQuantity());
        Assertions.assertEquals(4, config.hexagonRadius());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 5, 7, -1})
    void testInvalidPlayersQuantity(int players) {
        ConfigException ex = Assertions.assertThrows(ConfigException.class,
                () -> new Config(players, 4));
        Assertions.assertEquals(ConfigExceptionReasons.ILLEGAL_PLAYERS_QUANTITY, ex.getReason());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -5})
    void testInvalidHexagonRadius(int radius) {
        ConfigException ex = Assertions.assertThrows(ConfigException.class,
                () -> new Config(2, radius));
        Assertions.assertEquals(ConfigExceptionReasons.ILLEGAL_HEXAGON_RADIUS, ex.getReason());
    }

    @Test
    void testMinimalValidRadius() {
        Config config = new Config(2, 1);
        Assertions.assertEquals(1, config.hexagonRadius());
    }

    @Test
    void testValidBotsConfig() {
        List<BotIntelligence> bots = new ArrayList<>(List.of(BotIntelligence.POTATO, BotIntelligence.SKYNET));
        Config config = new Config(2, 4, bots);
        bots.clear();

        Assertions.assertEquals(List.of(BotIntelligence.POTATO, BotIntelligence.SKYNET), config.bots());
    }

    @Test
    void testPartialBotsConfig() {
        List<BotIntelligence> bots = List.of(BotIntelligence.SMARTASS);
        Config config = new Config(3, 4, bots);

        Assertions.assertEquals(bots, config.bots());
    }

    @Test
    void testInvalidBotsQuantity() {
        List<BotIntelligence> bots = List.of(
                BotIntelligence.POTATO,
                BotIntelligence.SMARTASS,
                BotIntelligence.SKYNET
        );

        ConfigException ex = Assertions.assertThrows(ConfigException.class,
                () -> new Config(2, 4, bots));
        Assertions.assertEquals(ConfigExceptionReasons.ILLEGAL_BOTS_QUANTITY, ex.getReason());
    }

    @Test
    void testNullBotsList() {
        Assertions.assertThrows(NullPointerException.class, () -> new Config(2, 4, null));
    }

    @Test
    void testNullBotElement() {
        List<BotIntelligence> bots = Arrays.asList(BotIntelligence.POTATO, null);
        Assertions.assertThrows(NullPointerException.class, () -> new Config(2, 4, bots));
    }
}
