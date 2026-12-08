package pt.ua.coastline.pass;

/** Where a bought pass is in its life (BR6). */
public enum PassStatus {
    /** Paid and never unlocked: its validity has not started. */
    NOT_STARTED,
    /** Started and still within its validity. */
    ACTIVE,
    /** A single trip that has been used. */
    USED,
    /** A pass past 23:59 on its last day. */
    EXPIRED
}
