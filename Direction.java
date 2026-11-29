/**
 * Enum representing the possible directions a player can move.
 * Each direction stores its row and column offset
 * (rows grow southward, columns grow eastward).
 */
public enum Direction {
    NORTH(-1, 0),
    SOUTH(1, 0),
    EAST(0, 1),
    WEST(0, -1),
    NORTHEAST(-1, 1),
    NORTHWEST(-1, -1),
    SOUTHEAST(1, 1),
    SOUTHWEST(1, -1);

    private final int dRow;
    private final int dCol;

    /**
     * Constructs a direction with the given offsets.
     *
     * @param dRow change in row (-1 north, +1 south)
     * @param dCol change in column (-1 west, +1 east)
     */
    Direction(int dRow, int dCol) {
        this.dRow = dRow;
        this.dCol = dCol;
    }

    /**
     * Returns the change in row for one step in this direction.
     *
     * @return row offset
     */
    public int getDRow() {
        return dRow;
    }

    /**
     * Returns the change in column for one step in this direction.
     *
     * @return column offset
     */
    public int getDCol() {
        return dCol;
    }

    /**
     * Returns the direction with the given offsets.
     *
     * @param dRow change in row (-1, 0, or 1)
     * @param dCol change in column (-1, 0, or 1)
     * @return matching direction, or null for (0, 0)
     */
    public static Direction fromDelta(int dRow, int dCol) {
        for (Direction d : values()) {
            if (d.dRow == dRow && d.dCol == dCol) {
                return d;
            }
        }
        return null;
    }
}
