package engine;

import domain.Board;
import domain.Cell;
import domain.Players;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

class GameSetupTests {

    final int HEXAGON_RADIUS = 4;
    final int CHECKERS_FOR_PLAYER = 10;

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 6})
    void testGameSetup(int playersQuantity) {
        GameConfig config = new GameConfig(playersQuantity, HEXAGON_RADIUS);
        GameSetup setup = GameSetupFactory.setup(config);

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

            Set<Cell> playerCells = board.getCellsFromPlayerCopy(player);

            // cells on board are the same as required by the setup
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

    private Cell getMirrorCell(Cell cell) {
        return new Cell(cell.x() * -1, cell.y() * -1);
    }

}
