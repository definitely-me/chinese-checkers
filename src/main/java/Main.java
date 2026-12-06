import domain.HexagramGraph;
import domain.Cell;


public class Main {
    public static void main(String[] args) {
        HexagramGraph graph = new HexagramGraph();
        graph.printGraph();
        System.out.println(graph.getNeighbours(new Cell(0, 0)));
    }

}
