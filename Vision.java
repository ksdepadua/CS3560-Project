import java.util.List;
import java.util.function.Predicate;

/**
 * The Vision class examines neighboring squares on the map
 * and returns Path objects for the player's Brain to use.
 * Subclasses define how many squares can be seen.
 */
public abstract class Vision {

    protected Map map;
    protected int playerRow;
    protected int playerCol;

    /**
     * Constructs a Vision object tied to the given map.
     *
     * @param map the game map
     */
    public Vision(Map map) {
        this.map = map;
    }

    /**
     * Updates the player's current position.
     * The Player calls this after every move.
     *
     * @param row the player's current row
     * @param col the player's current column
     */
    public void updatePosition(int row, int col) {
        this.playerRow = row;
        this.playerCol = col;
    }

    /**
     * Returns all squares this vision can currently see.
     * Subclasses define which squares are visible.
     *
     * @return list of visible [row, col] coordinate pairs
     */
    protected abstract List<int[]> getVisibleSquares();

    // ---------- Closest searches ----------

    /**
     * Finds the path to the closest square with a food bonus.
     * Closest means shortest path; ties are broken by lowest
     * movement cost, then furthest east.
     *
     * @return path to closest food, or null if none found
     */
    public Path closestFood() {
        return findClosest(sq -> hasAvailable(sq, FoodBonus.class), false);
    }

    /**
     * Finds the path to the closest square with a water bonus.
     *
     * @return path to closest water, or null if none found
     */
    public Path closestWater() {
        return findClosest(sq -> hasAvailable(sq, WaterBonus.class), false);
    }

    /**
     * Finds the path to the closest square with a repeating
     * water bonus. Same closeness and tie-break rules as closestWater().
     *
     * @return path to closest repeating water, or null if none found
     */
    public Path closestRepeatingWater() {
        return findClosest(sq -> hasAvailable(sq, WaterBonus.class, true), false);
    }

    /**
     * Finds the path to the closest square with a repeating
     * food bonus. Same closeness and tie-break rules as closestFood().
     *
     * @return path to closest repeating food, or null if none found
     */
    public Path closestRepeatingFood() {
        return findClosest(sq -> hasAvailable(sq, FoodBonus.class, true), false);
    }

    /**
     * Finds the path to the closest square with a gold bonus.
     *
     * @return path to closest gold, or null if none found
     */
    public Path closestGold() {
        return findClosest(sq -> hasAvailable(sq, GoldBonus.class), false);
    }

    /**
     * Finds the path to the closest square with a trader.
     *
     * @return path to closest trader, or null if none found
     */
    public Path closestTrader() {
        return findClosest(Square::hasTrader, false);
    }

    /**
     * Finds the second closest square with a food bonus.
     *
     * @return path to second closest food, or null
     */
    public Path secondClosestFood() {
        return findClosest(sq -> hasAvailable(sq, FoodBonus.class), true);
    }

    /**
     * Finds the second closest square with a water bonus.
     *
     * @return path to second closest water, or null
     */
    public Path secondClosestWater() {
        return findClosest(sq -> hasAvailable(sq, WaterBonus.class), true);
    }

    /**
     * Finds the second closest square with a gold bonus.
     *
     * @return path to second closest gold, or null
     */
    public Path secondClosestGold() {
        return findClosest(sq -> hasAvailable(sq, GoldBonus.class), true);
    }

    /**
     * Finds the second closest square with a trader.
     *
     * @return path to second closest trader, or null
     */
    public Path secondClosestTrader() {
        return findClosest(Square::hasTrader, true);
    }

    /**
     * Finds the path to the square with the lowest movement cost.
     * Ties are broken by the square furthest east.
     *
     * @return path to easiest square
     */
    public Path easiestPath() {
        Path best = null;
        int lowestCost = Integer.MAX_VALUE;
        int bestCol = -1;

        for (int[] coord : getVisibleSquares()) {
            int r = coord[0], c = coord[1];
            Square sq = map.getSquare(c, r);
            if (sq == null) {
                continue;
            }
            int cost = sq.getTerrain().getMovementCost();
            if (cost < lowestCost
                    || (cost == lowestCost && c > bestCol)) {
                lowestCost = cost;
                bestCol = c;
                best = buildPath(r, c);
            }
        }
        return best;
    }

    // ---------- Search helpers ----------

    /**
     * Returns true if the square holds an untaken item of the given type.
     * Uses the item's class (FoodBonus, WaterBonus, GoldBonus), so Item
     * does not need a bonus-type field.
     *
     * @param sq   the square to check
     * @param type the bonus class to look for
     * @return true if an available item of that type is there
     */
    private boolean hasAvailable(Square sq, Class<? extends Item> type) {
        return hasAvailable(sq, type, false);
    }

    /**
     * Returns true if the square holds an untaken item of the given
     * type, optionally only counting repeating items.
     *
     * @param sq            the square to check
     * @param type          the bonus class to look for
     * @param repeatingOnly if true, only repeating items count
     * @return true if a matching item is there
     */
    private boolean hasAvailable(
            Square sq, Class<? extends Item> type, boolean repeatingOnly) {
        for (Item item : sq.getItems()) {
            if (type.isInstance(item) && !item.isTaken()
                    && (!repeatingOnly || item.isRepeating())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Finds the closest (or second closest) visible square that
     * matches the given test. Used for bonuses and traders alike.
     *
     * @param matches    test a square must pass
     * @param secondBest if true, returns the second best option
     * @return the best or second best path, or null
     */
    private Path findClosest(Predicate<Square> matches, boolean secondBest) {
        Path best = null;
        Path second = null;
        int bestCol = -1;
        int secondCol = -1;

        for (int[] coord : getVisibleSquares()) {
            int r = coord[0], c = coord[1];
            Square sq = map.getSquare(c, r);
            if (sq == null || !matches.test(sq)) {
                continue;
            }

            Path p = buildPath(r, c);
            if (isBetter(p, c, best, bestCol)) {
                second = best;
                secondCol = bestCol;
                best = p;
                bestCol = c;
            } else if (isBetter(p, c, second, secondCol)) {
                second = p;
                secondCol = c;
            }
        }
        return secondBest ? second : best;
    }

    /**
     * Returns true if path p is strictly better than other:
     * shorter path first, then lower movement cost,
     * then further east.
     *
     * @param p        the candidate path
     * @param col      the candidate target's column
     * @param other    the path to beat (may be null)
     * @param otherCol the column of the path to beat
     * @return true if p is better than other
     */
    private boolean isBetter(Path p, int col, Path other, int otherCol) {
        if (other == null) {
            return true;
        }
        if (p.getLength() != other.getLength()) {
            return p.getLength() < other.getLength();
        }
        if (p.getTotalMovementCost() != other.getTotalMovementCost()) {
            return p.getTotalMovementCost() < other.getTotalMovementCost();
        }
        return col > otherCol;
    }

    /**
     * Builds a Path from the player's position to the target.
     *
     * @param targetRow the target row
     * @param targetCol the target column
     * @return a Path representing the route
     */
    protected Path buildPath(int targetRow, int targetCol) {
        Square start = map.getSquare(playerCol, playerRow);
        Path path = new Path(start);

        int r = playerRow;
        int c = playerCol;

        while (r != targetRow || c != targetCol) {
            // Step diagonally until lined up, then straight
            Direction dir = Direction.fromDelta(
                Integer.signum(targetRow - r),
                Integer.signum(targetCol - c)
            );
            int nextR = r + dir.getDRow();
            int nextC = c + dir.getDCol();

            Square next = map.getSquare(nextC, nextR);
            path.addMove(
                dir,
                next.getTerrain().getMovementCost(),
                next.getTerrain().getWaterCost(),
                next.getTerrain().getFoodCost()
            );
            r = nextR;
            c = nextC;
        }
        return path;
    }
}