/**
 * Decides how the player moves each turn.
 * Subclasses (CautiousBrain, GoalOrientedBrain) define the
 * strategy in makeMove(); this class provides the shared
 * movement, resting, and camping helpers they both use.
 *
 * Subclasses must act only through these helpers (tryMove,
 * moveEastCheapest, sidestep, rest, camp), never by calling
 * player.move() or player.rest() directly. That way every
 * action other than camping resets the camp counter.
 */
public abstract class Brain {

    /** Most turns in a row the player may camp on one source. */
    protected static final int MAX_CAMP_TURNS = 6;

    /** The other resource must be above this share of max to camp. */
    protected static final double CAMP_OTHER_MIN = 0.25;

    /** Turns in a row spent camping; reset by any other action. */
    private int campTurns = 0;

    /**
     * Decides and performs the player's action for this turn.
     *
     * @param player the player being controlled
     */
    public abstract void makeMove(Player player);

    // ---------- Shared helpers for subclasses ----------

    /**
     * Moves one step in the cheapest safe eastward direction
     * (EAST, NORTHEAST, or SOUTHEAST). EAST wins ties.
     *
     * @param player the player to move
     * @return true if the player moved
     */
    protected boolean moveEastCheapest(Player player) {
        return moveCheapest(player, new Direction[] {
            Direction.EAST, Direction.NORTHEAST, Direction.SOUTHEAST
        }, "Heading east by the cheapest safe step");
    }

    /**
     * Steps north or south (whichever is cheaper and safe)
     * to get around terrain that blocks the way east.
     *
     * @param player the player to move
     * @return true if the player moved
     */
    protected boolean sidestep(Player player) {
        return moveCheapest(player, new Direction[] {
            Direction.NORTH, Direction.SOUTH
        }, "No safe step east, so stepping around");
    }

    /**
     * Moves in whichever of the given directions is safe and
     * has the lowest movement cost. Earlier directions win ties.
     *
     * @param player  the player to move
     * @param options directions to choose from
     * @param reason  why the brain chose this move, shown in the turn log
     * @return true if the player moved
     */
    private boolean moveCheapest(Player player, Direction[] options,
                                 String reason) {
        Direction best = null;
        int bestCost = Integer.MAX_VALUE;

        for (Direction d : options) {
            if (!MapUtils.isSafeMove(player, d)) {
                continue;
            }
            int cost = MapUtils.getNextSquare(player, d)
                               .getTerrain().getMovementCost();
            if (cost < bestCost) {
                best = d;
                bestCost = cost;
            }
        }

        if (best == null) {
            return false;
        }
        logDecision(reason);
        player.move(best);
        campTurns = 0;
        return true;
    }

    /**
     * Returns true if resting this turn won't use up the
     * player's last water or food. Uses Player.restWaterCost()
     * and restFoodCost(), so it matches what rest() will charge.
     *
     * @param player the player to check
     * @return true if resting is safe
     */
    protected boolean canRestSafely(Player player) {
        return player.getCurrentWater() - player.restWaterCost() >= 1
            && player.getCurrentFood()  - player.restFoodCost()  >= 1;
    }

    /**
     * Moves one step along a path if that step is safe.
     *
     * @param player the player to move
     * @param path   the path to follow (may be null)
     * @param reason why the brain chose this path, shown in the turn log
     * @return true if the player moved
     */
    protected boolean tryMove(Player player, Path path, String reason) {
        if (path == null || path.getPath().isEmpty()) {
            return false;
        }
        Direction next = path.getPath().get(0);
        if (MapUtils.isSafeMove(player, next)) {
            logDecision(reason);
            player.move(next);
            campTurns = 0;
            return true;
        }
        return false;
    }

    /**
     * Rests for a reason other than camping (to rebuild strength,
     * or as a last resort). Ends any camping streak.
     *
     * @param player the player who rests
     * @param reason why the brain chose to rest, shown in the turn log
     */
    protected void rest(Player player, String reason) {
        logDecision(reason);
        campTurns = 0;
        player.rest();
    }

    /**
     * Adds the brain's reason for this turn's action to the turn log,
     * so the output shows why the player did what it did. Called only
     * once an action is certain, so the log never shows a plan that
     * was not carried out.
     *
     * @param reason the reason for the action
     */
    protected void logDecision(String reason) {
        Display.printEvent("Decision: " + reason);
    }

    // ---------- Camping at repeating sources ----------

    /**
     * Returns true if the square holds a repeating, not-taken
     * item of the given type (for example a repeating WaterBonus).
     *
     * @param sq   the square to check
     * @param type the item class to look for
     * @return true if such an item is there
     */
    protected boolean hasRepeating(Square sq, Class<? extends Item> type) {
        for (Item item : sq.getItems()) {
            if (type.isInstance(item) && item.isRepeating()
                    && !item.isTaken()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns true if the player should camp (rest in place) on
     * its current square this turn. All of these must hold:
     * the square has a repeating WaterBonus and water is below
     * fillTarget of max, or a repeating FoodBonus and food is below
     * fillTarget of max; the resource the square does not refill is
     * above CAMP_OTHER_MIN of its max; resting is safe; and the
     * player has camped fewer than MAX_CAMP_TURNS turns in a row.
     *
     * @param player     the player being controlled
     * @param fillTarget camp until the resource reaches this share of max
     * @return true if the player should camp
     */
    protected boolean shouldCamp(Player player, double fillTarget) {
        if (campTurns >= MAX_CAMP_TURNS || !canRestSafely(player)) {
            return false;
        }
        Square here = currentSquare(player);
        boolean waterHere = hasRepeating(here, WaterBonus.class);
        boolean foodHere  = hasRepeating(here, FoodBonus.class);

        boolean needWater = waterHere
            && player.getCurrentWater() < fillTarget * player.getMaxWater()
            && (foodHere || player.getCurrentFood()
                    > CAMP_OTHER_MIN * player.getMaxFood());
        boolean needFood = foodHere
            && player.getCurrentFood() < fillTarget * player.getMaxFood()
            && (waterHere || player.getCurrentWater()
                    > CAMP_OTHER_MIN * player.getMaxWater());
        return needWater || needFood;
    }

    /**
     * Camps for one turn: rests on the current square (the repeating
     * bonus is collected again after the move, in Player.takeTurn)
     * and counts the turn toward MAX_CAMP_TURNS.
     *
     * @param player the player who camps
     */
    protected void camp(Player player) {
        Square here = currentSquare(player);
        boolean waterHere = hasRepeating(here, WaterBonus.class);
        boolean foodHere  = hasRepeating(here, FoodBonus.class);
        if (waterHere && foodHere) {
            logDecision("Camping at an oasis (repeating water and food)");
        } else if (waterHere) {
            logDecision("Camping at a stream (repeating water)");
        } else {
            logDecision("Camping by a herd (repeating food)");
        }
        player.rest();
        campTurns++;
    }

    /**
     * Returns the square the player is standing on.
     *
     * @param player the player
     * @return the player's current square
     */
    private Square currentSquare(Player player) {
        return player.getMap().getSquare(player.getCol(), player.getRow());
    }

    /**
     * Returns true if the player should rest because no safe move
     * east, northeast, or southeast is possible, at least one of them
     * is blocked only by low strength, and resting will not drop
     * water or food to 0.
     *
     * @param player the player being controlled
     * @return true if resting is the right call
     */
    protected boolean mustRestForStrength(Player player) {
        boolean blockedByStrength =
            MapUtils.isBlockedByStrength(player, Direction.EAST)
            || MapUtils.isBlockedByStrength(player, Direction.NORTHEAST)
            || MapUtils.isBlockedByStrength(player, Direction.SOUTHEAST);
        return blockedByStrength && canRestSafely(player);
    }
}
