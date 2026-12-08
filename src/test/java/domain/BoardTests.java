package domain;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

public class BoardTests {

    static final int HEXAGON_RADIUS = 4;
    private static final Cell PLAYER_1_CELL = new Cell(0, 1);
    private static final Cell PLAYER_1_OTHER_CELL = new Cell(1, 0);
    private static final Cell PLAYER_2_CELL = new Cell(-1, 0);
    private static final Cell EMPTY_CELL = new Cell(0, 0);
    private static final Cell OUT_OF_BOARD_CELL = new Cell(5, 5);

    private Board board;

    @BeforeEach
    void setUp() {
        board = new Board(HEXAGON_RADIUS, Map.of(
                Players.PLAYER_1, Set.of(PLAYER_1_CELL, PLAYER_1_OTHER_CELL),
                Players.PLAYER_2, Set.of(PLAYER_2_CELL)
        ));
    }

    @Test
    void testValidMove() {
        board.move(Players.PLAYER_1, PLAYER_1_CELL, EMPTY_CELL);

        Assertions.assertNull(board.getPlayerFromCell(PLAYER_1_CELL));
        Assertions.assertEquals(Players.PLAYER_1, board.getPlayerFromCell(EMPTY_CELL));
    }

    @Test
    void testMoveEmptySource() {
        BoardException ex = Assertions.assertThrows(BoardException.class,
                () -> board.move(Players.PLAYER_1, OUT_OF_BOARD_CELL, EMPTY_CELL));
        Assertions.assertEquals(BoardExceptionReasons.EMPTY_SOURCE, ex.getReason());
    }

    @Test
    void testMoveNotYourPiece() {
        BoardException ex = Assertions.assertThrows(BoardException.class,
                () -> board.move(Players.PLAYER_1, PLAYER_2_CELL, EMPTY_CELL));
        Assertions.assertEquals(BoardExceptionReasons.NOT_YOUR_PIECE, ex.getReason());
    }

    @Test
    void testMoveEmptyTarget() {
        BoardException ex = Assertions.assertThrows(BoardException.class,
                () -> board.move(Players.PLAYER_1, PLAYER_1_CELL, OUT_OF_BOARD_CELL));
        Assertions.assertEquals(BoardExceptionReasons.EMPTY_TARGET, ex.getReason());
    }

    @Test
    void testMoveSameCell() {
        BoardException ex = Assertions.assertThrows(BoardException.class,
                () -> board.move(Players.PLAYER_1, PLAYER_1_CELL, PLAYER_1_CELL));
        Assertions.assertEquals(BoardExceptionReasons.SAME_CELL, ex.getReason());
    }

    @Test
    void testMoveCellOccupied() {
        BoardException ex = Assertions.assertThrows(BoardException.class,
                () -> board.move(Players.PLAYER_1, PLAYER_1_CELL, PLAYER_1_OTHER_CELL));
        Assertions.assertEquals(BoardExceptionReasons.CELL_OCCUPIED, ex.getReason());
    }
}
