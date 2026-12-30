package domain;

import java.util.Objects;

/** Directed move from {@code src} to {@code trg}. */
public record Move(Cell src, Cell trg) {

    public Move {
        Objects.requireNonNull(src);
        Objects.requireNonNull(trg);
    }

    /** Returns the opposite move from {@code trg} back to {@code src}. */
    public Move reverse() {
        return new Move(this.trg(), this.src());
    }
}
