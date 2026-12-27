package engine;

import domain.Cell;

import java.util.Objects;

record ScoredCell(Cell cell, double score) implements Comparable<ScoredCell> {

    ScoredCell {
        Objects.requireNonNull(cell);
    }

    @Override
    public int compareTo(ScoredCell scoredCell) {
        return Double.compare(this.score, scoredCell.score);
    }
}
