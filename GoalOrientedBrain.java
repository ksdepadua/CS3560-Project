/**
 * A goal-oriented brain that pushes east as aggressively
 * as possible. It only detours or camps when water or food is
 * critical (below 25% of max), and only rests when it has to.
 * Each turn it takes the first of these that applies:
 * <ol>
 *   <li>If water or food is critical:
 *     <ol type="a">
 *       <li>Camp: if standing on a repeating source of a resource
 *           below 50% of max (see Brain.shouldCamp), rest here.</li>
 *       <li>If water is critical, step toward the closest repeating
 *           water, else the closest water.</li>
 *       <li>If food is critical, step toward the closest repeating
 *           food, else the closest food.</li>
 *       <li>If the player has gold, step toward the closest trader.</li>
 *     </ol>
 *   </li>
 *   <li>Take the cheapest safe step east (E, NE, or SE).</li>
 *   <li>If the way east is blocked only by low strength, rest.</li>
 *   <li>Sidestep north or south.</li>
 *   <li>Last resort: rest.</li>
 * </ol>
 */
public class GoalOrientedBrain extends Brain {

    /** Water or food below this share of max is critical. */
    private static final double CRITICAL_RATIO = 0.25;

    /** Camp until the resource reaches this share of max. */
    private static final double CAMP_FILL = 0.5;

    /**
     * Makes a move based on a goal-oriented strategy.
     * See the class description for the order of checks.
     *
     * @param player the player being controlled
     */
    @Override
    public void makeMove(Player player) {
        Vision vision = player.getVision();
        vision.updatePosition(player.getRow(), player.getCol());

        boolean waterCritical =
            player.getCurrentWater() < CRITICAL_RATIO * player.getMaxWater();
        boolean foodCritical  =
            player.getCurrentFood()  < CRITICAL_RATIO * player.getMaxFood();

        // 1. Only camp or detour if critically low
        if (waterCritical || foodCritical) {
            // 1a. Camp at a repeating source
            if (shouldCamp(player, CAMP_FILL)) {
                camp(player);
                return;
            }
            // 1b. Water (repeating sources first)
            if (waterCritical) {
                if (tryMove(player, vision.closestRepeatingWater(),
                        "Water critical (below 25%), heading to repeating water")) return;
                if (tryMove(player, vision.closestWater(),
                        "Water critical (below 25%), heading to the closest water")) return;
            }
            // 1c. Food (repeating sources first)
            if (foodCritical) {
                if (tryMove(player, vision.closestRepeatingFood(),
                        "Food critical (below 25%), heading to repeating food")) return;
                if (tryMove(player, vision.closestFood(),
                        "Food critical (below 25%), heading to the closest food")) return;
            }
            // 1d. Trader (only worth it with gold to pay)
            if (player.getCurrentGold() > 0
                    && tryMove(player, vision.closestTrader(),
                        "Supplies critical, heading to a trader")) return;
        }

        // 2. Cheapest step east (E, NE, or SE)
        if (moveEastCheapest(player)) return;

        // 3. Blocked: rest only if strength is what blocks the way east
        if (mustRestForStrength(player)) {
            rest(player, "Too weak to step east, resting");
            return;
        }

        // 4. Step around
        if (sidestep(player)) return;

        // 5. Last resort
        rest(player, "No safe move, resting in place");
    }
}
