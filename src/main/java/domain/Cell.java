package domain;

/** Axial coordinate of a cell on the hexagram board. */
public record Cell(int x, int y) {

    /** Returns the sign vector from {@code subtrahend} toward {@code minuend}. */
    public static Cell normalizeDiff(Cell minuend, Cell subtrahend) {
        return new Cell(Integer.signum(minuend.x() - subtrahend.x()), Integer.signum(minuend.y() - subtrahend.y()));
    }

    /** Returns the coordinate difference {@code minuend - subtrahend}. */
    public static Cell diff(Cell minuend, Cell subtrahend) {
        return new Cell(minuend.x() - subtrahend.x(), minuend.y() - subtrahend.y());
    }
}
