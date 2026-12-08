package engine;

import domain.Cell;
import domain.Players;

import java.util.Objects;
import java.util.Set;

public record PlayerSetup(Set<Cell> cells, Set<Cell> targetCells, Players target) {

    public PlayerSetup {
        Objects.requireNonNull(cells);
        Objects.requireNonNull(targetCells);
        cells = Set.copyOf(cells);
        targetCells = Set.copyOf(targetCells);
    }
}