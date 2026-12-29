package engine;

import domain.Board;
import domain.Cell;
import domain.Players;
import exception.EngineException;
import exception.EngineExceptionReasons;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

class EngineTests {

    private static final int HEXAGON_RADIUS = 4;
    private static final Cell CENTER_EMPTY_CELL = new Cell(0, 0);
    private static final Cell CENTER_NEIGHBOUR_CELL = new Cell(0, 1);

    private static final Cell P1_STEP_START = new Cell(-2, 2);
    private static final Cell P1_STEP_TRG = new Cell(-1, 2);
    private static final Cell P2_STEP_START = new Cell(-4, 2);
    private static final Cell P2_STEP_TRG = new Cell(-3, 2);

    private static final Cell P1_JUMP_START = new Cell(-2, 0);
    private static final Cell P1_SINGLE_JUMP_TRG = CENTER_EMPTY_CELL;
    private static final Cell P1_CHAIN_JUMP_TRG = new Cell(2, -2);
    private static final Cell BRIDGE_1 = new Cell(-1, 0);
    private static final Cell BRIDGE_2 = new Cell(1, 0);
    private static final Cell BRIDGE_3 = new Cell(2, -1);

    private static final Cell WIN_ENTRY_TARGET = new Cell(1, -5);
    private static final Cell WIN_BEFORE_ENTRY = new Cell(1, -4);

    private Setup setup;
    private Engine engine;

    @BeforeEach
    void setUp() {
        List<Set<Cell>> rays = Board.getRays(HEXAGON_RADIUS);
        Set<Cell> p1HomeRay = rays.get(0);
        Set<Cell> p1TargetRay = rays.get(3);
        Set<Cell> p2HomeRay = rays.get(2);
        Set<Cell> p2TargetRay = rays.get(5);

        Map<Players, PlayerSetup> playerSetups = Map.of(
                Players.PLAYER_1, new PlayerSetup(p1HomeRay, p1TargetRay),
                Players.PLAYER_2, new PlayerSetup(p2HomeRay, p2TargetRay)
        );

        Set<Cell> p1Cells = new HashSet<>(p1HomeRay);
        p1Cells.addAll(p1TargetRay);
        p1Cells.remove(WIN_ENTRY_TARGET);
        p1Cells.add(WIN_BEFORE_ENTRY);
        p1Cells.add(P1_STEP_START);
        p1Cells.add(P1_JUMP_START);
        p1Cells.add(BRIDGE_3);

        Set<Cell> p2Cells = new HashSet<>(p2HomeRay);
        p2Cells.add(P2_STEP_START);
        p2Cells.add(BRIDGE_1);
        p2Cells.add(BRIDGE_2);

        Board board = new Board(HEXAGON_RADIUS, Map.of(
                Players.PLAYER_1, p1Cells,
                Players.PLAYER_2, p2Cells
        ));

        this.setup = new Setup(playerSetups, board, List.of(Players.PLAYER_1, Players.PLAYER_2), 0, Map.of(), null);
        this.engine = new Engine(this.setup);
    }

    @Test
    void testMoveNotYourRay() {
        PlayerSetup player1Setup = setup.playerSetups().get(Players.PLAYER_1);
        Cell player1Cell = player1Setup.cells().iterator().next();
        Cell foreignRayCell = setup.board().getRays().stream()
                .filter(ray -> !ray.equals(player1Setup.cells()) && !ray.equals(player1Setup.targetCells()))
                .findFirst()
                .orElseThrow()
                .iterator()
                .next();

        EngineException ex = Assertions.assertThrows(EngineException.class,
                () -> engine.move(player1Cell, foreignRayCell));
        Assertions.assertEquals(EngineExceptionReasons.NOT_YOUR_RAY, ex.getReason());
    }

    @Test
    void testMoveNotYourPiece() {
        Cell player2Cell = setup.playerSetups().get(Players.PLAYER_2).cells().iterator().next();

        EngineException ex = Assertions.assertThrows(EngineException.class,
                () -> engine.move(player2Cell, CENTER_EMPTY_CELL));
        Assertions.assertEquals(EngineExceptionReasons.NOT_YOUR_PIECE, ex.getReason());
    }

    @Test
    void testCannotMove() {
        Cell player1Cell = setup.playerSetups().get(Players.PLAYER_1).cells().iterator().next();

        EngineException ex = Assertions.assertThrows(EngineException.class,
                () -> engine.move(player1Cell, CENTER_EMPTY_CELL));
        Assertions.assertEquals(EngineExceptionReasons.CANNOT_MOVE, ex.getReason());
    }

    @Test
    void testMoveEmptySrc() {
        EngineException ex = Assertions.assertThrows(EngineException.class,
                () -> engine.move(CENTER_EMPTY_CELL, CENTER_NEIGHBOUR_CELL));
        Assertions.assertEquals(EngineExceptionReasons.NO_PLAYER_ON_SRC, ex.getReason());
    }

    @Test
    void testStepMoveAndTurnOrder() {
        Assertions.assertEquals(Optional.empty(), engine.move(P1_STEP_START, P1_STEP_TRG));
        Board boardAfterP1 = engine.getSetup().board();
        Assertions.assertTrue(boardAfterP1.getPlayerFromCell(P1_STEP_START).isEmpty());
        Assertions.assertEquals(Optional.of(Players.PLAYER_1), boardAfterP1.getPlayerFromCell(P1_STEP_TRG));

        Assertions.assertEquals(Optional.empty(), engine.move(P2_STEP_START, P2_STEP_TRG));
        Board boardAfterP2 = engine.getSetup().board();
        Assertions.assertTrue(boardAfterP2.getPlayerFromCell(P2_STEP_START).isEmpty());
        Assertions.assertEquals(Optional.of(Players.PLAYER_2), boardAfterP2.getPlayerFromCell(P2_STEP_TRG));

        Assertions.assertEquals(Optional.empty(), engine.move(P1_STEP_TRG, P1_STEP_START));
        Board boardAfterP1Back = engine.getSetup().board();
        Assertions.assertTrue(boardAfterP1Back.getPlayerFromCell(P1_STEP_TRG).isEmpty());
        Assertions.assertEquals(Optional.of(Players.PLAYER_1), boardAfterP1Back.getPlayerFromCell(P1_STEP_START));
    }

    @Test
    void testSingleJump() {
        Assertions.assertEquals(Optional.empty(), engine.move(P1_JUMP_START, P1_SINGLE_JUMP_TRG));
        Board board = engine.getSetup().board();
        Assertions.assertTrue(board.getPlayerFromCell(P1_JUMP_START).isEmpty());
        Assertions.assertEquals(Optional.of(Players.PLAYER_1), board.getPlayerFromCell(P1_SINGLE_JUMP_TRG));
        Assertions.assertEquals(Optional.of(Players.PLAYER_2), board.getPlayerFromCell(BRIDGE_1));
    }

    @Test
    void testChainJump() {
        Assertions.assertEquals(Optional.empty(), engine.move(P1_JUMP_START, P1_CHAIN_JUMP_TRG));
        Board board = engine.getSetup().board();
        Assertions.assertTrue(board.getPlayerFromCell(P1_JUMP_START).isEmpty());
        Assertions.assertTrue(board.getPlayerFromCell(P1_SINGLE_JUMP_TRG).isEmpty());
        Assertions.assertEquals(Optional.of(Players.PLAYER_1), board.getPlayerFromCell(P1_CHAIN_JUMP_TRG));
        Assertions.assertEquals(Optional.of(Players.PLAYER_2), board.getPlayerFromCell(BRIDGE_1));
        Assertions.assertEquals(Optional.of(Players.PLAYER_2), board.getPlayerFromCell(BRIDGE_2));
        Assertions.assertEquals(Optional.of(Players.PLAYER_1), board.getPlayerFromCell(BRIDGE_3));
    }

    @Test
    void testSnapshotIsolationAndRestore() {
        Assertions.assertEquals(Optional.empty(), engine.move(P1_STEP_START, P1_STEP_TRG));
        Setup snapshot = engine.getSetup();

        Assertions.assertEquals(Optional.empty(), engine.move(P2_STEP_START, P2_STEP_TRG));
        Board snapshotBoard = snapshot.board();
        Assertions.assertEquals(Optional.of(Players.PLAYER_2), snapshotBoard.getPlayerFromCell(P2_STEP_START));
        Assertions.assertTrue(snapshotBoard.getPlayerFromCell(P2_STEP_TRG).isEmpty());

        Engine restored = new Engine(snapshot);
        Assertions.assertEquals(Optional.empty(), restored.move(P2_STEP_START, P2_STEP_TRG));
        Board restoredBoard = restored.getSetup().board();
        Assertions.assertTrue(restoredBoard.getPlayerFromCell(P2_STEP_START).isEmpty());
        Assertions.assertEquals(Optional.of(Players.PLAYER_2), restoredBoard.getPlayerFromCell(P2_STEP_TRG));
    }

    @Test
    void testMoveTargetOccupied() {
        EngineException ex = Assertions.assertThrows(EngineException.class,
                () -> engine.move(P1_JUMP_START, BRIDGE_1));
        Assertions.assertEquals(EngineExceptionReasons.TRG_ALREADY_OCCUPIED, ex.getReason());
    }

    @Test
    void testWinningMoveInTargetRay() {
        Assertions.assertEquals(Optional.of(Players.PLAYER_1), engine.move(WIN_BEFORE_ENTRY, WIN_ENTRY_TARGET));
        Board board = engine.getSetup().board();
        Assertions.assertTrue(board.getPlayerFromCell(WIN_BEFORE_ENTRY).isEmpty());
        Assertions.assertEquals(Optional.of(Players.PLAYER_1), board.getPlayerFromCell(WIN_ENTRY_TARGET));
    }

    @Test
    void testMoveAfterWinnerSet() {
        Assertions.assertEquals(Optional.of(Players.PLAYER_1), engine.move(WIN_BEFORE_ENTRY, WIN_ENTRY_TARGET));
        Assertions.assertEquals(Optional.of(Players.PLAYER_1), engine.move(P2_STEP_START, P2_STEP_TRG));
        Board board = engine.getSetup().board();
        Assertions.assertEquals(Optional.of(Players.PLAYER_2), board.getPlayerFromCell(P2_STEP_START));
        Assertions.assertTrue(board.getPlayerFromCell(P2_STEP_TRG).isEmpty());
    }
}
