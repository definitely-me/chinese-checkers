package engine;

import domain.Board;
import domain.Cell;
import domain.Players;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameEngineTests {

    private static final int PLAYERS_QUANTITY = 2;
    private static final int HEXAGON_RADIUS = 4;
    private static final Cell CENTER_EMPTY_CELL = new Cell(0, 0);
    private static final Cell CENTER_NEIGHBOUR_CELL = new Cell(0, 1);

    private GameSetup setup;
    private GameEngine engine;

    @BeforeEach
    void setUp() {
        GameConfig config = new GameConfig(PLAYERS_QUANTITY, HEXAGON_RADIUS);
        this.setup = GameSetupFactory.setup(config);
        this.engine = new GameEngine(config);
    }

    @Test
    void testMoveNullSrc() {
        GameEngineException ex = Assertions.assertThrows(GameEngineException.class,
                () -> engine.move(null, CENTER_EMPTY_CELL));
        Assertions.assertEquals(GameEngineExceptionReasons.NULL_SRC, ex.getReason());
    }

    @Test
    void testMoveNullTrg() {
        Cell player1Cell = setup.playerSetups().get(Players.PLAYER_1).cells().iterator().next();

        GameEngineException ex = Assertions.assertThrows(GameEngineException.class,
                () -> engine.move(player1Cell, null));
        Assertions.assertEquals(GameEngineExceptionReasons.NULL_TRG, ex.getReason());
    }

    @Test
    void testMoveNotYourRay() {
        PlayerSetup player1Setup = setup.playerSetups().get(Players.PLAYER_1);
        Cell player1Cell = player1Setup.cells().iterator().next();
        Cell foreignRayCell = Board.getRays(HEXAGON_RADIUS).stream()
                .filter(ray -> !ray.equals(player1Setup.cells()) && !ray.equals(player1Setup.targetCells()))
                .findFirst()
                .orElseThrow()
                .iterator()
                .next();

        GameEngineException ex = Assertions.assertThrows(GameEngineException.class,
                () -> engine.move(player1Cell, foreignRayCell));
        Assertions.assertEquals(GameEngineExceptionReasons.NOT_YOUR_RAY, ex.getReason());
    }

    @Test
    void testMoveNotYourPiece() {
        Cell player2Cell = setup.playerSetups().get(Players.PLAYER_2).cells().iterator().next();

        GameEngineException ex = Assertions.assertThrows(GameEngineException.class,
                () -> engine.move(player2Cell, CENTER_EMPTY_CELL));
        Assertions.assertEquals(GameEngineExceptionReasons.NOT_YOUR_PIECE, ex.getReason());
    }

    @Test
    void testCannotMove() {
        Cell player1Cell = setup.playerSetups().get(Players.PLAYER_1).cells().iterator().next();

        GameEngineException ex = Assertions.assertThrows(GameEngineException.class,
                () -> engine.move(player1Cell, CENTER_EMPTY_CELL));
        Assertions.assertEquals(GameEngineExceptionReasons.CANNOT_MOVE, ex.getReason());
    }

    @Test
    void testMoveEmptySrc() {
        GameEngineException ex = Assertions.assertThrows(GameEngineException.class,
                () -> engine.move(CENTER_EMPTY_CELL, CENTER_NEIGHBOUR_CELL));
        Assertions.assertEquals(GameEngineExceptionReasons.EMPTY_SRC, ex.getReason());
    }
}
