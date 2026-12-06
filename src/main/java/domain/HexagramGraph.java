package domain;

import java.util.*;
import java.util.stream.IntStream;

public class HexagramGraph {

    private static final CardinalDirections[] directions = CardinalDirections.values();
    private final int HEXAGON_RADIUS = 4;
    private final Map<Cell, Map<CardinalDirections, Cell>> graph = new HashMap<>();

    public HexagramGraph() {
        generateHexagon();
        List<Cell[]> triangles = generateEquilateralTrianglesData();

        for (Cell[] triangle : triangles) {
            generateEquilateralTriangle(triangle);
        }
        boundCells();
    }

    public List<Cell> getNeighbours(Cell cell) {
        if (cell == null) {
            throw new IllegalArgumentException("Cell is null");
        }
        if (!graph.containsKey(cell)) {
            throw new IllegalArgumentException("Cell is not on board:" + cell);
        }
        return graph.get(cell).values().stream().toList();
    }

    private List<Cell[]> generateEquilateralTrianglesData() {
        CardinalDirections[] dirs = CardinalDirections.values();
        List<Cell[]> triangles = new ArrayList<>();
        for (int i = 0; i < dirs.length; i++) {
            Cell[] triangle = new Cell[3];
            CardinalDirections dir = dirs[i];
            CardinalDirections nextDir = dirs[(i + 1) % dirs.length];
            triangle[0] = new Cell(dir.dx * HEXAGON_RADIUS + nextDir.dx, dir.dy * HEXAGON_RADIUS +  nextDir.dy);
            triangle[1] = new Cell(nextDir.dx * HEXAGON_RADIUS + dir.dx, nextDir.dy * HEXAGON_RADIUS + dir.dy);
            triangle[2] = new Cell((dir.dx + nextDir.dx) * HEXAGON_RADIUS, (dir.dy + nextDir.dy) * HEXAGON_RADIUS);
            triangles.add(triangle);
        }
        return triangles;
    }

    private void generateHexagon() {

        for (int x = -1 * HEXAGON_RADIUS; x <= HEXAGON_RADIUS; x++) {
            for (int y = -1 * HEXAGON_RADIUS; y <= HEXAGON_RADIUS; y++) {
                if (Math.abs(x + y) <= HEXAGON_RADIUS) {
                    graph.put(new Cell(x, y), new HashMap<>());
                }
            }
        }


    }

    private void boundCells() {
        for (Cell cell : graph.keySet()) {
            for (CardinalDirections dir : CardinalDirections.values()) {
                Cell neighbor = new Cell(cell.x() + dir.dx, cell.y() + dir.dy);
                if (graph.containsKey(neighbor)) {
                    graph.get(cell).put(dir, neighbor);
                }
            }
        }
    }

    private void generateEquilateralTriangle(Cell[] triangle) {
        Cell base1 = triangle[0];
        Cell base2 = triangle[1];
        Cell top = triangle[2];

        Cell vec1 = diff(top, base1);
        Cell vec2 = diff(top, base2);
        Cell vecBetween = diff(base2, base1);
        int max_dy = IntStream.of(Math.abs(vec1.y()), Math.abs(vec2.y()),
                Math.abs(vecBetween.y())).max().getAsInt();

        vec1 = normalizeDiff(top, base1);
        vec2 = normalizeDiff(top, base2);
        vecBetween = normalizeDiff(base2, base1);

        for (int i = 0; i <= max_dy; i++) {
            graph.put(base1, new HashMap<>());
            graph.put(base2, new HashMap<>());
            for (int j = 1; j < max_dy - i; j++) {
                graph.put(new Cell(base1.x() + vecBetween.x() * j,
                        base1.y() + vecBetween.y() * j), new  HashMap<>());
            }
            base1 = new Cell(base1.x() + vec1.x(), base1.y() + vec1.y());
            base2 = new Cell(base2.x() + vec2.x(), base2.y() + vec2.y());
        }
    }

    private Cell normalizeDiff(Cell minuend, Cell subtrahend) {
        return new Cell(
                Integer.signum(minuend.x() - subtrahend.x()),
                Integer.signum(minuend.y() - subtrahend.y())
        );
    }

    private Cell diff(Cell minuend, Cell subtrahend) {
        return new Cell(minuend.x() - subtrahend.x(), minuend.y() - subtrahend.y());
    }

    public void printGraph() {
        int[][] output = new int[20][20];
        for (Cell cell : graph.keySet()) {
            int neighbours = graph.get(cell).size();
            int x = cell.x();
            int y = cell.y();
            output[x + 10][y + 10] = neighbours;
        }
        for (int row = 0; row < output.length; row++) {
            for (int col = 0; col < output[0].length; col++) {
                if (output[row][col] == 0) {
                    System.out.print("  ");
                }
                else {System.out.print(output[row][col] + " ");}
            }
            System.out.print("\n");
        }
    }
}
