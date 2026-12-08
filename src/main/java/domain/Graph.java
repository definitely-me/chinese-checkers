package domain;

import java.util.*;
import java.util.stream.IntStream;

class Graph {

    private static final CardinalDirections[] directions = CardinalDirections.values();
    final int HEXAGON_RADIUS;
    private final Map<Cell, Map<CardinalDirections, Cell>> graph = new HashMap<>();

    Graph(int hexagonRadius) {
        if (hexagonRadius < 1) {
            throw new IllegalArgumentException("Hexagon radius must be >= 1, got: " + hexagonRadius);
        }
        this.HEXAGON_RADIUS = hexagonRadius;
        generateHexagon();
        for (var triangle : getEquilateralTriangles(HEXAGON_RADIUS)) {
            for (var cell : triangle) {
                graph.put(cell, new HashMap<>());
            }
        }
        boundCells();
    }

    List<Cell> getNeighbours(Cell cell) {
        Objects.requireNonNull(cell);
        if (!graph.containsKey(cell)) {
            throw new IllegalArgumentException("Cell is not on board:" + cell);
        }
        return graph.get(cell).values().stream().toList();
    }

    Cell getAdamCell() {
        return new Cell(0, 0);
    }

    int cellsQuantity() {
        return graph.size();
    }

    boolean containsKey(Cell cell) {
        return graph.containsKey(cell);
    }

    static List<Set<Cell>> getEquilateralTriangles(int hexagonRadius) {
        List<Cell[]> trianglesData = generateEquilateralTrianglesData(hexagonRadius);
        List<Set<Cell>> triangles = new ArrayList<>();
        for (var trianglesDatum : trianglesData) {
            triangles.add(generateEquilateralTriangle(trianglesDatum));
        }
        return triangles;
    }

    private static List<Cell[]> generateEquilateralTrianglesData(int hexagonRadius) {
        List<Cell[]> triangles = new ArrayList<>();
        for (int i = 0; i < directions.length; i++) {
            Cell[] triangle = new Cell[3];
            CardinalDirections dir = directions[i];
            CardinalDirections nextDir = directions[(i + 1) % directions.length];
            triangle[0] = new Cell(dir.dx * hexagonRadius + nextDir.dx, dir.dy * hexagonRadius +  nextDir.dy);
            triangle[1] = new Cell(nextDir.dx * hexagonRadius + dir.dx, nextDir.dy * hexagonRadius + dir.dy);
            triangle[2] = new Cell((dir.dx + nextDir.dx) * hexagonRadius, (dir.dy + nextDir.dy) * hexagonRadius);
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
        for (var cell : graph.keySet()) {
            for (var dir : directions) {
                Cell neighbor = new Cell(cell.x() + dir.dx, cell.y() + dir.dy);
                if (graph.containsKey(neighbor)) {
                    graph.get(cell).put(dir, neighbor);
                }
            }
        }
    }

    private static Set<Cell> generateEquilateralTriangle(Cell[] triangle) {
        Set<Cell> equilateralTriangle = new HashSet<>();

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
            equilateralTriangle.add(base1);
            equilateralTriangle.add(base2);
            for (int j = 1; j < max_dy - i; j++) {
                Cell cell = new Cell(base1.x() + vecBetween.x() * j,
                        base1.y() + vecBetween.y() * j);
                equilateralTriangle.add(cell);
            }
            base1 = new Cell(base1.x() + vec1.x(), base1.y() + vec1.y());
            base2 = new Cell(base2.x() + vec2.x(), base2.y() + vec2.y());
        }

        return equilateralTriangle;
    }

    private static Cell normalizeDiff(Cell minuend, Cell subtrahend) {
        return new Cell(
                Integer.signum(minuend.x() - subtrahend.x()),
                Integer.signum(minuend.y() - subtrahend.y())
        );
    }

    private static Cell diff(Cell minuend, Cell subtrahend) {
        return new Cell(minuend.x() - subtrahend.x(), minuend.y() - subtrahend.y());
    }

    public static void main(String[] args) {
        final int HEXAGON_RADIUS = 4;
        Map<Cell, Map<CardinalDirections, Cell>> graph = new Graph(HEXAGON_RADIUS).graph;

        int[][] output = new int[20][20];
        for (var cell : graph.keySet()) {
            int neighbours = graph.get(cell).size();
            int x = cell.x();
            int y = cell.y();
            output[x + 10][y + 10] = neighbours;
        }
        Map<Integer, Integer> cells = new HashMap<>();
        for (int row = 0; row < output.length; row++) {
            for (int col = 0; col < output[0].length; col++) {
                if (output[row][col] == 0) {
                    System.out.print("  ");
                }
                else {
                    System.out.print(output[row][col] + " ");
                    cells.put(output[row][col], cells.getOrDefault(output[row][col], 0) + 1);
                }
            }
            System.out.print("\n");
        }
        System.out.print("Cells bounds quantities: ");
        System.out.println(cells);
    }
}
