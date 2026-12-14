package models;

/** Number of spots of each type on one floor. */
public record FloorLayout(int compact, int medium, int large) {
    public FloorLayout {
        if (compact < 0 || medium < 0 || large < 0) throw new IllegalArgumentException("spot counts must be >= 0");
        if (compact + medium + large < 1) throw new IllegalArgumentException("a floor needs at least one spot");
    }
}
