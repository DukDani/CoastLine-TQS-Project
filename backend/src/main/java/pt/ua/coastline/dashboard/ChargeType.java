package pt.ua.coastline.dashboard;

/** What a line of the tourist's charges is for (US3.4). */
public enum ChargeType {
    /** A pass or single trip bought (US2.1). */
    PASS,
    /** The deposit held while a pass runs (BR7). */
    DEPOSIT_HOLD,
    /** Time beyond the maximum trip duration (BR5). */
    OVERTIME
}
