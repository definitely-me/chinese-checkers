package engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import domain.Board;
import domain.Cell;
import domain.Players;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

class SetupTests {

    final int HEXAGON_RADIUS = 4;
    final int CHECKERS_FOR_PLAYER = 10;

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 6})
    void testGameSetup(int playersQuantity) {
        Config config = new Config(playersQuantity, HEXAGON_RADIUS);
        Setup setup = SetupFactory.fromConfig(config);

        int expectedCheckersQuantity = playersQuantity * CHECKERS_FOR_PLAYER;
        Map<Players, PlayerSetup> playerSetups = setup.playerSetups();
        Board board = setup.board();
        List<Players> turnOrder = setup.turnOrder();

        // players count in setups and turnOrder without duplicates
        Assertions.assertEquals(playersQuantity, playerSetups.size());
        Assertions.assertEquals(playersQuantity, turnOrder.size());
        Assertions.assertEquals(turnOrder.size(),  Set.copyOf(turnOrder).size());

        int totalCellsCnt = 0;
        for (var player : turnOrder) {
            int cellsCnt = 0;

            Set<Cell> playerCells = board.getCellsFromPlayer(player);

            // cells on board are the same as required by the fromConfig
            Assertions.assertEquals(playerSetups.get(player).cells(), playerCells);

            // player is not a target for themselves
            Assertions.assertNotEquals(playerCells, playerSetups.get(player).targetCells());

            List<Cell> mirrorPlayerCells = new ArrayList<>();
            for (var cell : playerCells) {
                cellsCnt++;

                // each starting cell belongs to this player on board
                Assertions.assertTrue(board.getPlayerFromCell(cell).isPresent());
                Assertions.assertEquals(player, board.getPlayerFromCell(cell).get());
                mirrorPlayerCells.add(getMirrorCell(cell));
            }

            // target cells match player's mirrored cells
            Set<Cell> targetCells = playerSetups.get(player).targetCells();
            Assertions.assertEquals(mirrorPlayerCells.size(), targetCells.size());
            Assertions.assertEquals(Set.copyOf(mirrorPlayerCells), targetCells);

            // checkers count per player
            Assertions.assertEquals(cellsCnt, CHECKERS_FOR_PLAYER);

            totalCellsCnt += cellsCnt;
        }

        // total checkers count on board
        Assertions.assertEquals(expectedCheckersQuantity, totalCellsCnt);
    }

    @Test
    void testSnapshotJsonRoundTrip() throws Exception {
        Config config = new Config(3, HEXAGON_RADIUS, List.of(BotIntelligence.SMARTASS, BotIntelligence.POTATO));
        Setup base = SetupFactory.fromConfig(config);
        Setup setup1 = new Setup(base.playerSetups(), base.board(), base.turnOrder(), 1, base.bots(), null);

        Snapshot snapshot1 = new Session(setup1, s -> {}).getSnapshot();
        ObjectMapper mapper = new ObjectMapper();
        String json = mapper.writeValueAsString(snapshot1);
        Snapshot snapshot2 = mapper.readValue(json, Snapshot.class);
        Setup setup2 = SetupFactory.fromSnapshot(snapshot2);

        Assertions.assertEquals(setup1.playerSetups(), setup2.playerSetups());
        Assertions.assertEquals(setup1.turnOrder(), setup2.turnOrder());
        Assertions.assertEquals(setup1.currentPlayerIndex(), setup2.currentPlayerIndex());
        Assertions.assertEquals(setup1.winner(), setup2.winner());
        Assertions.assertEquals(setup1.board().getHexagonRadius(), setup2.board().getHexagonRadius());
        Assertions.assertEquals(setup1.board().getPlayersCells(), setup2.board().getPlayersCells());
        Assertions.assertEquals(Set.of(Players.PLAYER_2, Players.PLAYER_3), setup2.bots().keySet());
        setup1.bots().forEach((player, bot1) ->
                Assertions.assertEquals(bot1.intelligence(), setup2.bots().get(player).intelligence()));
    }

    private Cell getMirrorCell(Cell cell) {
        return new Cell(cell.x() * -1, cell.y() * -1);
    }

}
