package domain;

import java.util.Objects;

/** Direction-independent move wrapper used to detect repeated moves in bot history. */
public record UndirectedMove(Move move) {
    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        UndirectedMove that = (UndirectedMove) o;
        return move.src().equals(that.move.src()) && move.trg().equals(that.move.trg())
                || move.trg().equals(that.move.src()) && move.src().equals(that.move.trg());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(move.src()) + Objects.hashCode(move.trg());
    }
}
