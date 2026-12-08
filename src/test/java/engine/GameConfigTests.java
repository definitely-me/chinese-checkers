package engine;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class GameConfigTests {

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
}
