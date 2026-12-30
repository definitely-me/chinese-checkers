package engine;

import domain.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

class Bot {

    private final BotIntelligence intelligence;
    private final Players player;
    private final Map<UndirectedMove, Integer> movesTimeline = new HashMap<>();
    private int time = 0;

    Bot(BotIntelligence intelligence, Players player) {
        this.intelligence = intelligence;
        this.player = player;
    }

    public BotIntelligence intelligence() {
        return intelligence;
    }

    Move move(Setup setup) {
        Board board = setup.board();
        Set<Cell> allRays = Engine.getAllRays(board);
        PlayerSetup playerSetup = setup.playerSetups().get(player);
        Set<Cell> target = playerSetup.targetCells();
        Cell farthestInRay = getFarthestInRay(target, board);

        Move move = getScoreR(farthestInRay, board, allRays, playerSetup, 0).move();

        movesTimeline.put(new UndirectedMove(move), time++);
        return move;
    }

    private ScoredMove getScoreR(
            Cell farthestInRay, Board board, Set<Cell> allRays, PlayerSetup playerSetup, int currDepth) {
        Set<Cell> target = playerSetup.targetCells();
        if (currDepth > 0 && target.containsAll(board.getCellsFromPlayer(player))) {
            return new ScoredMove(null, 1000.0);
        }
        if (intelligence.searchDepth == currDepth) {
            return new ScoredMove(null, 0.0);
        }

        Move bestMove = null;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (var src : board.getCellsFromPlayer(player)) {
            Set<Cell> availablePaths = Engine.getAvailablePaths(src, board, playerSetup, allRays);
            for (var trg : availablePaths) {
                double moveScore = getScore(src, trg, farthestInRay, target);
                Move move = new Move(src, trg);
                board.move(player, move);
                UndirectedMove undirectedMove = new UndirectedMove(move);
                Integer prevTime = movesTimeline.put(undirectedMove, time);
                time++;
                double futureScore = intelligence.futureConfidence
                        * getScoreR(farthestInRay, board, allRays, playerSetup, currDepth + 1)
                                .score();
                time--;
                restoreTimeline(undirectedMove, prevTime);
                board.move(player, move.reverse());
                double totalScore = moveScore + futureScore;
                if (bestMove == null || totalScore > bestScore) {
                    bestScore = totalScore;
                    bestMove = move;
                }
            }
        }

        return new ScoredMove(bestMove, bestScore);
    }

    private double getScore(Cell src, Cell trg, Cell farthestInRay, Set<Cell> targetRay) {
        int srcToFarthest = (int) (hexDistance(src, farthestInRay) * intelligence.aggro);
        int trgToFarthest = hexDistance(trg, farthestInRay);
        int base = srcToFarthest - trgToFarthest;
        double additionMult = 1;
        int cycleBase = -100;
        UndirectedMove curr = new UndirectedMove(new Move(src, trg));
        Integer lastTime = movesTimeline.get(curr);
        double cycleMult = (lastTime == null) ? 0 : customLorentzianFunction(time - lastTime, 2);
        if (targetRay.contains(trg) && !targetRay.contains(src)) {
            additionMult = 2;
        }
        if (targetRay.contains(src) && !targetRay.contains(trg)) {
            if (Integer.signum(base) == 1) {
                additionMult = -200;
            } else {
                additionMult = 200;
            }
        }
        if (targetRay.contains(src) && targetRay.contains(trg)) {
            additionMult = 0.5;
        }
        return base * additionMult + cycleBase * cycleMult;
    }

    private int hexDistance(Cell a, Cell b) {
        Objects.requireNonNull(a);
        Objects.requireNonNull(b);
        int dx = a.x() - b.x();
        int dy = a.y() - b.y();
        return Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dx + dy)));
    }

    private void restoreTimeline(UndirectedMove move, Integer prevTime) {
        if (prevTime == null) {
            movesTimeline.remove(move);
        } else {
            movesTimeline.put(move, prevTime);
        }
    }

    private double customLorentzianFunction(double x, double halfWidth) {
        return x == 0 ? 0 : 1 / ((1 + ((x - 1) / halfWidth) * ((x - 1) / halfWidth)));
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

    private record ScoredMove(Move move, double score) {}
}
