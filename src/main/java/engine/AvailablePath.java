package engine;

import domain.Cell;

import java.util.Objects;
import java.util.Set;

/** Legal destination cells reachable from a single piece {@code cell}. */
public record AvailablePath(Cell cell, Set<Cell> targets) {

    public AvailablePath {
        Objects.requireNonNull(cell);
        Objects.requireNonNull(targets);
        targets = Set.copyOf(targets);
    }
}
