package model;

public enum Strength {
    VERY_WEAK, WEAK, MODERATE, STRONG;

    /** Returns whichever of the two is weaker. */
    public static Strength weakerOf(Strength a, Strength b) {
        return a.ordinal() <= b.ordinal() ? a : b;
    }
}
