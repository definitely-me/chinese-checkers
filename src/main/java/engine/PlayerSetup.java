package engine;

import domain.Cell;

import java.util.Objects;
import java.util.Set;

/** Starting ({@code cells}) and target ({@code targetCells}) corner rays assigned to a player. */
public record PlayerSetup(Set<Cell> cells, Set<Cell> targetCells) {

    public PlayerSetup {
        Objects.requireNonNull(cells);
        Objects.requireNonNull(targetCells);
        cells = Set.copyOf(cells);
        targetCells = Set.copyOf(targetCells);
    }
}
