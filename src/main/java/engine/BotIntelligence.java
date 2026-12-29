package engine;

public enum BotIntelligence {
    POTATO(1, 1, 1),
    SMARTASS(2, 1.5, 0.9),
    SKYNET(3, 1.8, 0.4);

    /**
     * fair but not spectacular
     * POTATO(1, 1, 1),
     * SMARTASS(2, 1.5, 0.5),
     * SKYNET(3, 1.5, 0.4);
     */

    public final int searchDepth;

    public final double aggro;
    public final double futureConfidence;


    BotIntelligence(int searchDepth, double aggro, double futureConfidence) {
        this.searchDepth = searchDepth;
        this.aggro = aggro;
        this.futureConfidence = futureConfidence;
    }
}
