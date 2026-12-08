package pt.ua.coastline.season;

/**
 * BR8: every date belongs to exactly one season. When periods of the calendar overlap, the season with the higher
 * precedence wins, so an event inside high season makes those days EVENT; a date outside every period is LOW.
 */
public enum Season {
    LOW(0),
    MID(1),
    HIGH(2),
    EVENT(3);

    private final int precedence;

    Season(int precedence) {
        this.precedence = precedence;
    }

    public boolean outranks(Season other) {
        return precedence > other.precedence;
    }
}
