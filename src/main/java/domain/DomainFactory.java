package domain;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class DomainFactory {

    public static Board board(int hexagonRadius, Map<Players, Set<Cell>> startCellsPositions) {
        return new Board(hexagonRadius, startCellsPositions);
    }

    public static List<Set<Cell>> getEquilateralTriangles(int hexagonRadius) {
        return Graph.getEquilateralTriangles(hexagonRadius);
    }
}
