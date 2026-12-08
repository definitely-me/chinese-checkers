package domain;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.*;

public class GraphTests {

    static final int HEXAGON_RADIUS = 4;

    static final Map<Integer, Integer> expected = Map.of(
            2, 6,
            4, 12 * (HEXAGON_RADIUS - 1),
            5, 6,
            6, getCellCount(HEXAGON_RADIUS - 1)
    );

    @Test
    void testCellsQuantity() {
        Graph graph = new Graph(HEXAGON_RADIUS);
        int quantity = graph.cellsQuantity();
        int expected = getCellCount(HEXAGON_RADIUS);
        Assertions.assertEquals(expected, quantity,
                "Quantity of cells: " + quantity + " Expected: " + expected);
    }

    @Test
    void testCellsBounds() {
        Map<Integer, Integer> quantities = new HashMap<>();
        Set<Cell> visited = new HashSet<>();
        Graph graph = new Graph(HEXAGON_RADIUS);
        testCellsBoundsR(quantities, visited, graph, graph.getAdamCell());

        Assertions.assertEquals(expected, quantities);
    }

    private void testCellsBoundsR(Map<Integer, Integer> quantities, Set<Cell> visited, Graph graph, Cell curr) {
        List<Cell> neighbours = graph.getNeighbours(curr);
        for (var neighbour : neighbours) {
            if (!visited.contains(neighbour)) {
                visited.add(neighbour);
                int seniorNeighboursQuantity = graph.getNeighbours(neighbour).size();
                quantities.put(seniorNeighboursQuantity, quantities.getOrDefault(seniorNeighboursQuantity, 0) + 1);
                testCellsBoundsR(quantities, visited, graph, neighbour);
            }
        }
    }

    private static int getCellCount(int hexagonRadius) {
        return hexagonRadius * hexagonRadius * 6 + hexagonRadius * 6 + 1;
    }
}
