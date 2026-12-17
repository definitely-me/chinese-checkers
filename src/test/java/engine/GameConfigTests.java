package engine;

import domain.Players;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

class GameConfigTests {

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 6})
    void testValidPlayersQuantity(int players) {
        GameConfig config = new GameConfig(players, 4);
        Assertions.assertEquals(players, config.playersQuantity());
        Assertions.assertEquals(4, config.hexagonRadius());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 5, 7, -1})
    void testInvalidPlayersQuantity(int players) {
        GameConfigException ex = Assertions.assertThrows(GameConfigException.class,
                () -> new GameConfig(players, 4));
        Assertions.assertEquals(GameConfigExceptionReasons.ILLEGAL_PLAYERS_QUANTITY, ex.getReason());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -5})
    void testInvalidHexagonRadius(int radius) {
        GameConfigException ex = Assertions.assertThrows(GameConfigException.class,
                () -> new GameConfig(2, radius));
        Assertions.assertEquals(GameConfigExceptionReasons.ILLEGAL_HEXAGON_RADIUS, ex.getReason());
    }

    @Test
    void testMinimalValidRadius() {
        GameConfig config = new GameConfig(2, 1);
        Assertions.assertEquals(1, config.hexagonRadius());
    }

    @Test
    void testValidBotsConfig() {
        Map<Players, BotIntelligence> bots = Map.of(
                Players.PLAYER_1, BotIntelligence.POTATO,
                Players.PLAYER_2, BotIntelligence.SKYNET
        );
        GameConfig config = new GameConfig(2, 4, bots);

        Assertions.assertEquals(bots, config.bots());
    }

    @Test
    void testInvalidBotsQuantity() {
        Map<Players, BotIntelligence> bots = Map.of(
                Players.PLAYER_1, BotIntelligence.POTATO,
                Players.PLAYER_2, BotIntelligence.SMARTASS,
                Players.PLAYER_3, BotIntelligence.SKYNET
        );

        GameConfigException ex = Assertions.assertThrows(GameConfigException.class,
                () -> new GameConfig(2, 4, bots));
        Assertions.assertEquals(GameConfigExceptionReasons.ILLEGAL_BOTS_QUANTITY, ex.getReason());
    }
}
