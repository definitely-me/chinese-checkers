package domain;

import java.util.Objects;

public record Move(Cell src, Cell trg) {

    public Move {
        Objects.requireNonNull(src);
        Objects.requireNonNull(trg);
    }

    public Move reverse() {
        return new Move(this.trg(), this.src());
    }
}
