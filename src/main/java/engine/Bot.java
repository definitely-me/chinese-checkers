package engine;

import domain.Board;
import domain.Cell;
import domain.Move;
import domain.Players;

import java.util.*;

record Bot(BotIntelligence intelligence, Players player) {

    Move move(Setup setup) {
        Board board = setup.board();
        Set<Cell> allRays = Engine.getAllRays(board);
        PlayerSetup playerSetup = setup.playerSetups().get(player);
        Set<Cell> target = playerSetup.targetCells();
        Cell farthestInRay = getFarthestInRay(target, board);
        Set<Cell> botCells = board.getCellsFromPlayer(player);
        Map<Cell, ScoredCell> scores = new HashMap<>();

        for (var src : botCells) {
            Set<Cell> availablePaths = Engine.getAvailablePaths(src, board, playerSetup, allRays);
            Map<Cell, Integer> trgScores = new HashMap<>();

            if (availablePaths.isEmpty()) continue;

            for (var trg : availablePaths) {
                trgScores.put(trg, getScore(src, trg, farthestInRay));
                Move move = new Move(src, trg);
                board.move(player, move);
                trgScores.merge(trg, getScoreR(trg, farthestInRay, board, allRays, playerSetup, 1, 2), Integer::sum);
                board.move(player, move.reverse());
            }

            Map.Entry<Cell, Integer> bestEntry = trgScores.entrySet().stream()
                    .max(Comparator.comparingInt(Map.Entry::getValue))
                    .orElseThrow();

            scores.put(src, new ScoredCell(bestEntry.getKey(), bestEntry.getValue()));
        }

        Map.Entry<Cell, ScoredCell> bestEntry = scores.entrySet().stream()
                .max(Map.Entry.comparingByValue(Comparator.comparingInt(ScoredCell::score)))
                .orElseThrow();

        return new Move(bestEntry.getKey(), bestEntry.getValue().cell());
    }

    private int getScoreR(
            Cell src,
            Cell farthestInRay,
            Board board,
            Set<Cell> allRays,
            PlayerSetup playerSetup,
            int currDepth,
            int currDivisor) {
        if (intelligence.searchDepth == currDepth) return 0;

        Set<Cell> availablePaths = Engine.getAvailablePaths(src, board, playerSetup, allRays);

        int additionalScore = 0;
        for (var trg : availablePaths) {
            additionalScore += getScore(src, trg, farthestInRay);
            Move move = new Move(src, trg);
            board.move(player, move);
            additionalScore +=
                    getScoreR(trg, farthestInRay, board, allRays, playerSetup, currDepth + 1, currDivisor + 1);
            board.move(player, move.reverse());
        }

        int divisor = currDivisor * (availablePaths.isEmpty() ? 1 : availablePaths.size());
        return additionalScore / divisor;
    }

    private int getScore(Cell src, Cell trg, Cell farthestInRay) {
        int srcToTrg = hexDistance(src, trg);
        int trgToFarthest = hexDistance(trg, farthestInRay);
        return srcToTrg - trgToFarthest;
    }

    private int hexDistance(Cell a, Cell b) {
        Objects.requireNonNull(a);
        Objects.requireNonNull(b);
        int dx = a.x() - b.x();
        int dy = a.y() - b.y();
        return Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dx + dy)));
    }

    private Cell getFarthestInRay(Set<Cell> target, Board board) {
        Cell adam = board.getAdamCell();
        Cell farthest = adam;
        int maxDst = Integer.MIN_VALUE;

        for (var cell : target) {
            int hexDst = hexDistance(cell, adam);
            if (hexDst > maxDst) {
                farthest = cell;
                maxDst = hexDst;
            }
        }
        return farthest;
    }
}
