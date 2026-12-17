package engine;

public enum BotIntelligence {
    POTATO(1),
    SMARTASS(2),
    SKYNET(3);

    public final int searchDepth;

    BotIntelligence(int searchDepth) {
        this.searchDepth = searchDepth;
    }
}
