package pt.ua.coastline.season;

/** BR8: a period may not share a day with another, so every date stays in exactly one season. */
public class SeasonPeriodOverlapException extends RuntimeException {

    public SeasonPeriodOverlapException(SeasonPeriod other) {
        super("The period overlaps " + other.getName() + " (" + other.getStartsOn() + " to " + other.getEndsOn()
                + "); every date belongs to exactly one season");
    }

    /** Another request saved an overlapping period between the check and the insert; the database refused it. */
    public SeasonPeriodOverlapException() {
        super("The period overlaps another period; every date belongs to exactly one season");
    }
}
