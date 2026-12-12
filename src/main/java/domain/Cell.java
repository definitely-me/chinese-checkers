package domain;

public record Cell(int x, int y) {

    public static Cell normalizeDiff(Cell minuend, Cell subtrahend) {
        return new Cell(
                Integer.signum(minuend.x() - subtrahend.x()),
                Integer.signum(minuend.y() - subtrahend.y())
        );
    }

    public static Cell diff(Cell minuend, Cell subtrahend) {
        return new Cell(minuend.x() - subtrahend.x(), minuend.y() - subtrahend.y());
    }
}
