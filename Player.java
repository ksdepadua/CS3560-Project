/**
 * Represents the player attempting to cross the map from
 * west to east. Tracks current and maximum resource levels
 * and delegates decision-making to the Brain and Vision.
 */
public class Player {

    private int maxStrength;
    private int maxWater;
    private int maxFood;
    private int currentStrength;
    private int currentWater;
    private int currentFood;
    private int currentGold;
    private int row;
    private int col;
    private Vision vision;
    private Brain brain;
    private Map map;

    /** Water owed from resting, in half units (0 or 1 between rests). */
    private int halfWaterOwed = 0;
    /** Food owed from resting, in half units (0 or 1 between rests). */
    private int halfFoodOwed  = 0;

    /** Max rounds of negotiation per trader visit. */
    private static final int MAX_TRADE_ROUNDS = 3;

    /** Strength regained by resting for one turn. */
    private static final int REST_STRENGTH_GAIN = 2;

    /**
     * Constructs a Player with the given starting values.
     *
     * @param maxStrength starting and maximum strength
     * @param maxWater    starting and maximum water
     * @param maxFood     starting and maximum food
     * @param vision      the Vision object for this player
     * @param brain       the Brain object for this player
     * @param map         the game map
     */
    public Player(
            int maxStrength, int maxWater, int maxFood,
            Vision vision, Brain brain, Map map) {
        this.maxStrength     = maxStrength;
        this.maxWater        = maxWater;
        this.maxFood         = maxFood;
        this.currentStrength = maxStrength;
        this.currentWater    = maxWater;
        this.currentFood     = maxFood;
        this.currentGold     = 0;
        this.vision          = vision;
        this.brain           = brain;
        this.map             = map;
        this.col             = 0;
        this.row             = map.getHeight() / 2;
        vision.updatePosition(row, col);
    }

    /**
     * Executes one full turn for the player.
     * Brain decides the move, then items are collected,
     * and a trade is attempted if a trader is present.
     */
    public void takeTurn() {
        brain.makeMove(this);
        Square current = map.getSquare(col, row);
        collectItems(current);
        if (current.hasTrader()) {
            conductTrade(current.getTrader());
        }
    }

    // ---------- Trading ----------

    /**
     * Negotiates with the given trader, following the Trader
     * state diagram: the trader opens, the player either takes
     * the deal or asks for more, and the trader accepts, counters,
     * or walks away. Up to MAX_TRADE_ROUNDS rounds are allowed.
     *
     * @param trader the trader to negotiate with
     */
    public void conductTrade(Trader trader) {
        Display.printEvent("A trader is here!");

        Offer current = trader.getOffer();
        Display.printEvent("Trader offers: " + current);

        for (int round = 0;
                current != null && round < MAX_TRADE_ROUNDS;
                round++) {

            // Can't pay what's on the table, so asking for more won't help
            if (!canAffordOffer(current)) {
                break;
            }

            // 1. Take the current deal if it gives us something we need
            if (needsOfferGoods(current) && trader.acceptOffer(current)) {
                applyTrade(current);
                Display.printEvent("Trade accepted!");
                return;
            }

            // 2. Ask for a little more
            Offer playerCounter = buildCounterOffer(current);
            Display.printEvent("Player counter-offers: " + playerCounter);

            if (trader.acceptOffer(playerCounter)) {
                applyTrade(playerCounter);
                Display.printEvent("Trader accepted our counter!");
                return;
            }

            // 3. Trader counters, or returns null and walks away
            current = trader.counterOffer(playerCounter);
            if (current == null) {
                Display.printEvent("The trader got fed up and left.");
            } else {
                Display.printEvent("Trader counters: " + current);
            }
        }

        trader.endTrade();      // back to WaitingForPlayer for next visit
        Display.printEvent("No trade was made.");
    }

    /**
     * Returns true if the player can afford to give away
     * the resources specified in the offer without dying.
     *
     * @param offer the offer to check
     * @return true if affordable
     */
    private boolean canAffordOffer(Offer offer) {
        return (currentWater - offer.getOfferedWater()) > 1
            && (currentFood  - offer.getOfferedFood())  > 1
            && (currentGold  - offer.getOfferedGold())  >= 0;
    }

    /**
     * Returns true if the player actually needs what the
     * offer provides (water or food below half max, or gold).
     *
     * @param offer the offer to evaluate
     * @return true if the received goods are needed
     */
    private boolean needsOfferGoods(Offer offer) {
        boolean needWater =
            offer.getRequestedWater() > 0
            && currentWater < maxWater / 2;
        boolean needFood  =
            offer.getRequestedFood() > 0
            && currentFood  < maxFood  / 2;
        boolean needGold  =
            offer.getRequestedGold() > 0;
        return needWater || needFood || needGold;
    }

    /**
     * Builds a counter-offer that asks for one extra unit
     * of whichever resource the player needs most.
     *
     * @param offer the offer currently on the table
     * @return a new offer more favorable to the player
     */
    private Offer buildCounterOffer(Offer offer) {
        if (currentWater < currentFood) {
            return offer.withRequestedWater(offer.getRequestedWater() + 1);
        }
        return offer.withRequestedFood(offer.getRequestedFood() + 1);
    }

    /**
     * Applies a completed trade offer to the player's resources.
     * The player pays the "offered" side and receives the
     * "requested" side.
     *
     * @param offer the accepted trade offer
     */
    public void applyTrade(Offer offer) {
        spend(0,
            offer.getOfferedWater(),
            offer.getOfferedFood(),
            offer.getOfferedGold(), 0);
        gain(0,
            offer.getRequestedWater(),
            offer.getRequestedFood(),
            offer.getRequestedGold(), 0);
        Display.printEvent("Trade applied: " + offer);
    }

    // ---------- Movement ----------

    /**
     * Moves the player one step in the given direction
     * and deducts the terrain costs of the new square.
     *
     * @param direction the direction to move
     * @return true if the move was successful
     */
    public boolean move(Direction direction) {
        int newRow = row + direction.getDRow();
        int newCol = col + direction.getDCol();

        if (newRow < 0 || newRow >= map.getHeight()
                || newCol < 0 || newCol >= map.getWidth()) {
            return false;
        }

        Square target = map.getSquare(newCol, newRow);
        if (!canEnter(target)) {
            return false;
        }

        Terrain t = target.getTerrain();
        spend(t.getMovementCost(),
              t.getWaterCost(),
              t.getFoodCost(), 0, 0);

        row = newRow;
        col = newCol;
        vision.updatePosition(row, col);    // keep Vision in sync
        Display.printEvent(
            "Moved " + direction +
            " to (" + col + "," + row + "), entering " + t
        );
        return true;
    }

    /**
     * The player stays in the current square for one turn.
     * Regains 2 strength and uses water and food at half the
     * square's normal rate.
     *
     * Half costs are tracked in half units so nothing is rounded
     * away. Resting owes half of each cost, which is the square's
     * full cost counted in half units, so that cost is added to the
     * owed counter (halfWaterOwed / halfFoodOwed). Whole units
     * (owed / 2) are spent now, and the leftover half (owed % 2)
     * carries over to the next rest, even if the player moves
     * in between.
     * So a cost of 1 is charged every other rest, a cost of 2 is
     * charged 1 per rest, and a cost of 3 alternates 1 and 2.
     */
    public void rest() {
        Terrain t  = map.getSquare(col, row).getTerrain();
        int water  = restWaterCost();
        int food   = restFoodCost();
        // keep the leftover half unit (0 or 1) for next time
        halfWaterOwed += t.getWaterCost() - 2 * water;
        halfFoodOwed  += t.getFoodCost()  - 2 * food;
        spend(0, water, food, 0, 0);
        gain(REST_STRENGTH_GAIN, 0, 0, 0, 0);
        Display.printEvent(
            "Rested at (" + col + "," + row + ") on " + t.getTerrainName()
            + ": +" + REST_STRENGTH_GAIN + " strength, -" + water
            + " water, -" + food + " food"
        );
    }

    /**
     * Returns exactly how much water the next rest() in the
     * current square will charge, given the half unit owed
     * from earlier rests.
     *
     * @return water the next rest will spend
     */
    public int restWaterCost() {
        Terrain t = map.getSquare(col, row).getTerrain();
        return (halfWaterOwed + t.getWaterCost()) / 2;
    }

    /**
     * Returns exactly how much food the next rest() in the
     * current square will charge, given the half unit owed
     * from earlier rests.
     *
     * @return food the next rest will spend
     */
    public int restFoodCost() {
        Terrain t = map.getSquare(col, row).getTerrain();
        return (halfFoodOwed + t.getFoodCost()) / 2;
    }

    /**
     * Returns whether the player can enter the given square
     * and still have at least 1 water and food left.
     * Strength only has to cover the movement cost: running out
     * of strength is not death, the player just has to rest.
     *
     * @param square the target square
     * @return true if the player can enter
     */
    public boolean canEnter(Square square) {
        if (square == null) return false;
        Terrain t = square.getTerrain();
        return currentStrength >= t.getMovementCost()
            && currentWater    > t.getWaterCost()
            && currentFood     > t.getFoodCost();
    }

    // ---------- Items ----------

    /**
     * Collects all available bonus items in the given square.
     * Each item applies its own effect to the player.
     * Traders are not in the item list; takeTurn() handles them.
     *
     * @param square the square to collect from
     */
    public void collectItems(Square square) {
        for (Item item : square.getItems()) {
            if (item.collect()) {
                item.applyTo(this);
                Display.printEvent("Collected: " + item);
            }
        }
    }

    // ---------- Resources ----------

    /**
     * Increases the player's current resource values.
     * Values are capped at their maximums.
     *
     * @param strength amount of strength to gain
     * @param water    amount of water to gain
     * @param food     amount of food to gain
     * @param gold     amount of gold to gain
     * @param unused   reserved for future use
     */
    public void gain(
            int strength, int water,
            int food, int gold, int unused) {
        currentStrength =
            Math.min(maxStrength, currentStrength + strength);
        currentWater =
            Math.min(maxWater, currentWater + water);
        currentFood =
            Math.min(maxFood, currentFood + food);
        currentGold += gold;
    }

    /**
     * Decreases the player's current resource values.
     *
     * @param strength amount of strength to spend
     * @param water    amount of water to spend
     * @param food     amount of food to spend
     * @param gold     amount of gold to spend
     * @param unused   reserved for future use
     */
    public void spend(
            int strength, int water,
            int food, int gold, int unused) {
        currentStrength -= strength;
        currentWater    -= water;
        currentFood     -= food;
        currentGold     -= gold;
    }

    /**
     * Returns whether the player has escaped the east edge.
     *
     * @return true if at or past the east edge
     */
    public boolean hasEscaped() {
        return col >= map.getWidth() - 1;
    }

    /**
     * Returns whether the player is dead (out of water or food).
     * Running out of strength is not death: the player just
     * cannot move and must rest.
     *
     * @return true if water or food is at zero or below
     */
    public boolean isDead() {
        return currentWater <= 0
            || currentFood  <= 0;
    }

    // --- Getters ---

    public int getMaxStrength()     { return maxStrength; }
    public int getMaxWater()        { return maxWater; }
    public int getMaxFood()         { return maxFood; }
    public int getCurrentStrength() { return currentStrength; }
    public int getCurrentWater()    { return currentWater; }
    public int getCurrentFood()     { return currentFood; }
    public int getCurrentGold()     { return currentGold; }
    public int getRow()             { return row; }
    public int getCol()             { return col; }
    public Vision getVision()       { return vision; }
    public Brain getBrain()         { return brain; }
    public Map getMap()             { return map; }

    @Override
    public String toString() {
        return "Player [pos=(" + col + "," + row + ")" +
               " str="   + currentStrength + "/" + maxStrength +
               " water=" + currentWater    + "/" + maxWater    +
               " food="  + currentFood     + "/" + maxFood     +
               " gold="  + currentGold + "]";
    }
}