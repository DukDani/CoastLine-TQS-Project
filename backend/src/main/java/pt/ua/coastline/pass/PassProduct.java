package pt.ua.coastline.pass;

/** What a tourist can buy (US2.1): one trip, or a pass valid for a number of calendar days (BR6). */
public enum PassProduct {
    SINGLE_TRIP(0),
    DAY(1),
    THREE_DAY(3),
    SEVEN_DAY(7);

    private final int days;

    PassProduct(int days) {
        this.days = days;
    }

    /** Calendar days the pass covers, counting the day of its first unlock; 0 for a single trip. */
    public int days() {
        return days;
    }

    public boolean isSingleTrip() {
        return this == SINGLE_TRIP;
    }
}
