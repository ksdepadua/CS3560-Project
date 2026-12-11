/**
 * A cautious brain that prioritizes survival. Each turn it
 * takes the first of these that applies:
 * <ol>
 *   <li>Camp: if standing on a repeating water/food source and
 *       that resource is below 90% of max (see Brain.shouldCamp),
 *       rest here to refill and rebuild strength.</li>
 *   <li>If water is below 50% of max, step toward the closest
 *       repeating water, else the closest water.</li>
 *   <li>If food is below 50% of max, step toward the closest
 *       repeating food, else the closest food.</li>
 *   <li>If water or food is below 40% of max and the player has
 *       gold, step toward the closest trader.</li>
 *   <li>If strength is below 40% of max and resting is safe, rest.</li>
 *   <li>Take the cheapest safe step east (E, NE, or SE).</li>
 *   <li>If the way east is blocked only by low strength, rest.</li>
 *   <li>Sidestep north or south.</li>
 *   <li>Last resort: rest.</li>
 * </ol>
 */
public class CautiousBrain extends Brain {

    /** Camp until the resource reaches this share of max. */
    private static final double CAMP_FILL = 0.9;

    /** Water or food below this share of max counts as low. */
    private static final double LOW_RATIO = 0.5;

    /** Look for a trader when water or food is below this share. */
    private static final double TRADER_RATIO = 0.4;

    /** Rest when strength drops below this fraction of max. */
    private static final double REST_BELOW = 0.4;

    /**
     * Makes a move based on a cautious survival strategy.
     * See the class description for the order of checks.
     *
     * @param player the player being controlled
     */
    @Override
    public void makeMove(Player player) {
        Vision vision = player.getVision();
        vision.updatePosition(player.getRow(), player.getCol());

        // 1. Camp at a repeating source until nearly full
        if (shouldCamp(player, CAMP_FILL)) {
            camp(player);
            return;
        }

        // 2. Seek water if low (repeating sources first)
        if (player.getCurrentWater() < LOW_RATIO * player.getMaxWater()) {
            if (tryMove(player, vision.closestRepeatingWater(),
                    "Water below 50%, heading to repeating water")) return;
            if (tryMove(player, vision.closestWater(),
                    "Water below 50%, heading to the closest water")) return;
        }

        // 3. Seek food if low (repeating sources first)
        if (player.getCurrentFood() < LOW_RATIO * player.getMaxFood()) {
            if (tryMove(player, vision.closestRepeatingFood(),
                    "Food below 50%, heading to repeating food")) return;
            if (tryMove(player, vision.closestFood(),
                    "Food below 50%, heading to the closest food")) return;
        }

        // 4. Seek a trader if water or food is getting low
        //    (every trader's opening offer costs gold)
        if (player.getCurrentGold() > 0
                && (player.getCurrentWater() < TRADER_RATIO * player.getMaxWater()
                 || player.getCurrentFood()  < TRADER_RATIO * player.getMaxFood())) {
            if (tryMove(player, vision.closestTrader(),
                    "Water or food below 40%, heading to a trader")) return;
        }

        // 5. Rest before strength runs out
        double strengthRatio =
            (double) player.getCurrentStrength() / player.getMaxStrength();
        if (strengthRatio < REST_BELOW && canRestSafely(player)) {
            rest(player, "Strength below 40%, resting to recover");
            return;
        }

        // 6. Cheapest step east (E, NE, or SE)
        if (moveEastCheapest(player)) return;

        // 7. Blocked: rest only if strength is what blocks the way east
        if (mustRestForStrength(player)) {
            rest(player, "Too weak to step east, resting");
            return;
        }

        // 8. Step around
        if (sidestep(player)) return;

        // 9. Last resort
        rest(player, "No safe move, resting in place");
    }
}
