/**
 * Utility class with shared helper methods used across
 * Brain subclasses and other game logic.
 */
public class MapUtils {

    /**
     * Returns the square one step in the given direction
     * from the player's current position.
     *
     * @param player    the current player
     * @param direction the direction to look
     * @return the square in that direction, or null if out of bounds
     */
    public static Square getNextSquare(
            Player player, Direction direction) {
        int r   = player.getRow() + direction.getDRow();
        int c   = player.getCol() + direction.getDCol();
        Map map = player.getMap();

        if (r >= 0 && r < map.getHeight()
                && c >= 0 && c < map.getWidth()) {
            return map.getSquare(c, r);
        }
        return null;
    }

    /**
     * Returns true if the player can safely afford to move
     * in the given direction: strength covers the movement cost,
     * and water and food both stay at 1 or more afterwards.
     *
     * @param player    the current player
     * @param direction the direction to check
     * @return true if the move is safe
     */
    public static boolean isSafeMove(
            Player player, Direction direction) {
        Square sq = getNextSquare(player, direction);
        if (sq == null) {
            return false;
        }
        Terrain t = sq.getTerrain();
        return player.getCurrentStrength() >= t.getMovementCost()
            && leavesWaterAndFood(player, t);
    }

    /**
     * Returns true if a move in the given direction is blocked
     * only by low strength: the square exists and water and food
     * would stay at 1 or more, but strength is below the movement cost.
     *
     * @param player    the current player
     * @param direction the direction to check
     * @return true if resting would make this move possible
     */
    public static boolean isBlockedByStrength(
            Player player, Direction direction) {
        Square sq = getNextSquare(player, direction);
        if (sq == null) {
            return false;
        }
        Terrain t = sq.getTerrain();
        return player.getCurrentStrength() < t.getMovementCost()
            && leavesWaterAndFood(player, t);
    }

    /**
     * Returns true if paying the terrain's water and food costs
     * leaves the player with at least 1 of each.
     *
     * @param player  the current player
     * @param terrain the terrain being entered
     * @return true if water and food stay at 1 or more
     */
    private static boolean leavesWaterAndFood(
            Player player, Terrain terrain) {
        return player.getCurrentWater() - terrain.getWaterCost() >= 1
            && player.getCurrentFood()  - terrain.getFoodCost()  >= 1;
    }
}
