package engine;

import domain.Board;
import domain.Cell;
import domain.Players;
import exception.SnapshotException;
import exception.SnapshotExceptionReasons;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;

class SnapshotTests {

    private static final int RADIUS = 1;

    private List<Set<Cell>> rays;
    private Set<Cell> ray0;
    private Set<Cell> ray1;
    private Set<Cell> ray3;
    private List<Players> turnOrder;
    private Map<Players, PlayerSetup> setups;
    private Map<Players, Set<Cell>> cells;

    @BeforeEach
    void setUp() {
        rays = Board.getRays(RADIUS);
        ray0 = rays.get(0);
        ray1 = rays.get(1);
        ray3 = rays.get(3);
        turnOrder = List.of(Players.PLAYER_1, Players.PLAYER_2);
        setups = Map.of(
                Players.PLAYER_1, new PlayerSetup(ray0, ray3),
                Players.PLAYER_2, new PlayerSetup(ray3, ray0)
        );
        cells = Map.of(
                Players.PLAYER_1, ray0,
                Players.PLAYER_2, ray3
        );
    }

    private static void assertReason(SnapshotExceptionReasons expected, Executable call) {
        SnapshotException ex = Assertions.assertThrows(SnapshotException.class, call);
        Assertions.assertEquals(expected, ex.getReason());
    }

    @Test
    void testValidSnapshot() {
        Snapshot snapshot = Snapshot.fromJson(
                RADIUS, Players.PLAYER_1, turnOrder, Map.of(Players.PLAYER_2, BotIntelligence.POTATO),
                setups, cells, null, null);

        Assertions.assertEquals(RADIUS, snapshot.getHexagonRadius());
        Assertions.assertEquals(Players.PLAYER_1, snapshot.getCurrentPlayer());
        Assertions.assertEquals(List.of(), snapshot.getAvailablePaths());
        Assertions.assertNull(snapshot.getWinner());
    }

    @Test
    void testMissingRequiredFields() {
        assertReason(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD,
                () -> Snapshot.fromJson(RADIUS, null, turnOrder, Map.of(), setups, cells, null, null));
        assertReason(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, null, Map.of(), setups, cells, null, null));
        assertReason(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, null, setups, cells, null, null));
        assertReason(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, Map.of(), null, cells, null, null));
        assertReason(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, Map.of(), setups, null, null, null));
        assertReason(SnapshotExceptionReasons.MISSING_REQUIRED_FIELD,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, Arrays.asList(Players.PLAYER_1, null),
                        Map.of(), setups, cells, null, null));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void testIllegalRadius(int radius) {
        assertReason(SnapshotExceptionReasons.ILLEGAL_HEXAGON_RADIUS,
                () -> Snapshot.fromJson(radius, Players.PLAYER_1, turnOrder, Map.of(), setups, cells, null, null));
    }

    @Test
    void testIllegalPlayersQuantity() {
        assertReason(SnapshotExceptionReasons.ILLEGAL_PLAYERS_QUANTITY,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, List.of(Players.PLAYER_1),
                        Map.of(), setups, cells, null, null));
        assertReason(SnapshotExceptionReasons.ILLEGAL_PLAYERS_QUANTITY,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1,
                        List.of(Players.PLAYER_1, Players.PLAYER_2, Players.PLAYER_3, Players.PLAYER_4, Players.PLAYER_5),
                        Map.of(), setups, cells, null, null));
    }

    @Test
    void testDuplicatePlayersInTurnOrder() {
        assertReason(SnapshotExceptionReasons.DUPLICATE_PLAYERS_IN_TURN_ORDER,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, List.of(Players.PLAYER_1, Players.PLAYER_1),
                        Map.of(), setups, cells, null, null));
    }

    @Test
    void testCurrentPlayerNotInTurnOrder() {
        assertReason(SnapshotExceptionReasons.CURRENT_PLAYER_NOT_IN_TURN_ORDER,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_3, turnOrder, Map.of(), setups, cells, null, null));
    }

    @Test
    void testInvalidBots() {
        assertReason(SnapshotExceptionReasons.INVALID_BOTS,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder,
                        Map.of(Players.PLAYER_3, BotIntelligence.POTATO), setups, cells, null, null));
    }

    @Test
    void testInvalidPlayerSetupsKeysMismatch() {
        Map<Players, PlayerSetup> badSetups = Map.of(Players.PLAYER_1, new PlayerSetup(ray0, ray3));
        assertReason(SnapshotExceptionReasons.INVALID_PLAYER_SETUPS,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, Map.of(), badSetups, cells, null, null));
    }

    @Test
    void testInvalidPlayerSetupsNotOppositeRays() {
        Map<Players, PlayerSetup> badSetups = Map.of(
                Players.PLAYER_1, new PlayerSetup(ray0, ray1),
                Players.PLAYER_2, new PlayerSetup(ray3, ray0)
        );
        assertReason(SnapshotExceptionReasons.INVALID_PLAYER_SETUPS,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, Map.of(), badSetups, cells, null, null));
    }

    @Test
    void testInvalidPlayerSetupsDuplicateHomeRay() {
        Map<Players, PlayerSetup> badSetups = Map.of(
                Players.PLAYER_1, new PlayerSetup(ray0, ray3),
                Players.PLAYER_2, new PlayerSetup(ray0, ray3)
        );
        assertReason(SnapshotExceptionReasons.INVALID_PLAYER_SETUPS,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, Map.of(), badSetups, cells, null, null));
    }

    @Test
    void testInvalidPlayerCellsKeysMismatch() {
        Map<Players, Set<Cell>> badCells = Map.of(Players.PLAYER_1, ray0);
        assertReason(SnapshotExceptionReasons.INVALID_PLAYER_CELLS,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, Map.of(), setups, badCells, null, null));
    }

    @Test
    void testInvalidPlayerCellsWrongCount() {
        Map<Players, Set<Cell>> badCells = Map.of(
                Players.PLAYER_1, Set.of(),
                Players.PLAYER_2, ray3
        );
        assertReason(SnapshotExceptionReasons.INVALID_PLAYER_CELLS,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, Map.of(), setups, badCells, null, null));
    }

    @Test
    void testInvalidPlayerCellsOutOfBoard() {
        Map<Players, Set<Cell>> badCells = Map.of(
                Players.PLAYER_1, Set.of(new Cell(10, 10)),
                Players.PLAYER_2, ray3
        );
        assertReason(SnapshotExceptionReasons.INVALID_PLAYER_CELLS,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, Map.of(), setups, badCells, null, null));
    }

    @Test
    void testCellInForeignRay() {
        Map<Players, Set<Cell>> badCells = Map.of(
                Players.PLAYER_1, ray1,
                Players.PLAYER_2, ray3
        );
        assertReason(SnapshotExceptionReasons.CELL_IN_FOREIGN_RAY,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, Map.of(), setups, badCells, null, null));
    }

    @Test
    void testDuplicateCell() {
        Map<Players, Set<Cell>> badCells = Map.of(
                Players.PLAYER_1, ray0,
                Players.PLAYER_2, ray0
        );
        assertReason(SnapshotExceptionReasons.DUPLICATE_CELL,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, Map.of(), setups, badCells, null, null));
    }

    @Test
    void testInvalidWinnerNotInTurnOrder() {
        assertReason(SnapshotExceptionReasons.INVALID_WINNER,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, Map.of(), setups, cells, null, Players.PLAYER_3));
    }

    @Test
    void testInvalidWinnerNotActuallyWon() {
        assertReason(SnapshotExceptionReasons.INVALID_WINNER,
                () -> Snapshot.fromJson(RADIUS, Players.PLAYER_1, turnOrder, Map.of(), setups, cells, null, Players.PLAYER_1));
    }
}
