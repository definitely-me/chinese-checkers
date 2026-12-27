package engine;

import domain.*;

import java.util.*;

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

    public Players player() {
        return player;
    }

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
            Map<Cell, Double> trgScores = new HashMap<>();

            if (availablePaths.isEmpty()) continue;

            for (var trg : availablePaths) {
                trgScores.put(trg, getScore(src, trg, farthestInRay, target));
                Move move = new Move(src, trg);
                board.move(player, move);
                trgScores.merge(trg, intelligence.futureConfidence * getScoreR(farthestInRay, board, allRays, playerSetup, 1, 2), Double::sum);
                board.move(player, move.reverse());
            }

            Map.Entry<Cell, Double> bestEntry = trgScores.entrySet().stream()
                    .max(Comparator.comparingDouble(Map.Entry::getValue))
                    .orElseThrow();

            scores.put(src, new ScoredCell(bestEntry.getKey(), bestEntry.getValue()));
        }

        Map.Entry<Cell, ScoredCell> bestEntry = scores.entrySet().stream()
                .max(Map.Entry.comparingByValue(Comparator.comparingDouble(ScoredCell::score)))
                .orElseThrow();
        Move move = new Move(bestEntry.getKey(), bestEntry.getValue().cell());
        movesTimeline.put(new UndirectedMove(move), time);
        time++;
        return move;
    }

    private double getScoreR(
            Cell farthestInRay,
            Board board,
            Set<Cell> allRays,
            PlayerSetup playerSetup,
            int currDepth,
            double currDivisor) {
        if (intelligence.searchDepth == currDepth) return 0;
        if (playerSetup.targetCells().containsAll(board.getCellsFromPlayer(player))) return 1000.0;

        double additionalScore = Double.NEGATIVE_INFINITY;

        for (var trg : board.getCellsFromPlayer(player)) {
            Set<Cell> availablePaths = Engine.getAvailablePaths(trg, board, playerSetup, allRays);
            double score = Double.NEGATIVE_INFINITY;
            for (var trg1 : availablePaths) {
                score = Math.max(getScore(trg, trg1, farthestInRay, playerSetup.targetCells()), score);
                Move move = new Move(trg, trg1);
                board.move(player, move);
                score = Math.max(
                        score,
                        intelligence.futureConfidence * getScoreR(farthestInRay, board, allRays, playerSetup, currDepth + 1, currDivisor + 0));
                board.move(player, move.reverse());
            }
            additionalScore = Math.max(additionalScore, score);
        }

        return additionalScore;
    }

    private double getScore(Cell src, Cell trg, Cell farthestInRay, Set<Cell> targetRay) {
        int srcToFarthest = (int) (hexDistance(src, farthestInRay) * intelligence.aggro);
        int trgToFarthest = hexDistance(trg, farthestInRay);
        int srcToTrg = hexDistance(src, trg);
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
}
