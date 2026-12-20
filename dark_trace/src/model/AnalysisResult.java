package model;

/*
 * Everything the UI needs to show about one password,
 * produced from a single database lookup.
 */
public class AnalysisResult {

    private final boolean breached;
    private final boolean variantOfBreached;
    private final String rankText;
    private final Strength strength;
    private final int riskScore;
    private final String riskLevel;
    private final String recommendation;

    public AnalysisResult(boolean breached,
                          boolean variantOfBreached,
                          String rankText,
                          Strength strength,
                          int riskScore,
                          String riskLevel,
                          String recommendation) {
        this.breached = breached;
        this.variantOfBreached = variantOfBreached;
        this.rankText = rankText;
        this.strength = strength;
        this.riskScore = riskScore;
        this.riskLevel = riskLevel;
        this.recommendation = recommendation;
    }

    public boolean isBreached()          { return breached; }
    public boolean isVariantOfBreached() { return variantOfBreached; }
    public String getRankText()          { return rankText; }
    public Strength getStrength()        { return strength; }
    public int getRiskScore()            { return riskScore; }
    public String getRiskLevel()         { return riskLevel; }
    public String getRecommendation()    { return recommendation; }
}
