import java.util.Random;

/**
 * Represents the game map — a rectangular grid of squares.
 * Responsible for generating terrain and placing items
 * based on the selected difficulty.
 *
 * Terrain costs are balanced for a player who starts with
 * 1.5x the map width in strength, water, and food
 * (30 each on a 20-wide map; see Game.createPlayer).
 */
public class Map {

    private int width;
    private int height;
    private Square[][] gridMap;

    // Terrain types: (name, moveCost, waterCost, foodCost)
    // Costs are kept low so the game is survivable.
    // Public so each Difficulty can choose its terrain mix.
    /** Plains terrain: cheapest to cross. */
    public static final Terrain PLAINS =
        new Terrain("plains",   1, 1, 1);
    /** Mountain terrain: high movement cost. */
    public static final Terrain MOUNTAIN =
        new Terrain("mountain", 3, 1, 2);
    /** Desert terrain: high water cost. */
    public static final Terrain DESERT =
        new Terrain("desert",   2, 2, 1);
    /** Swamp terrain: costs extra food. */
    public static final Terrain SWAMP =
        new Terrain("swamp",    2, 1, 2);
    /** Forest terrain: a little harder than plains. */
    public static final Terrain FOREST =
        new Terrain("forest",   2, 1, 1);

    /** Attempts allowed per trader before giving up on placement. */
    private static final int PLACEMENT_ATTEMPTS_PER_TRADER = 100;

    /**
     * Constructs a Map with the given dimensions.
     *
     * @param width  number of squares from west to east
     * @param height number of squares from north to south
     */
    public Map(int width, int height) {
        this.width   = width;
        this.height  = height;
        this.gridMap = new Square[height][width];
    }

    /**
     * Returns the width of the map.
     *
     * @return width
     */
    public int getWidth() {
        return width;
    }

    /**
     * Returns the height of the map.
     *
     * @return height
     */
    public int getHeight() {
        return height;
    }

    /**
     * Returns the square at the given coordinates.
     *
     * @param x column (west to east)
     * @param y row (north to south)
     * @return the square at (x, y)
     */
    public Square getSquare(int x, int y) {
        return gridMap[y][x];
    }

    /**
     * Returns the full grid of squares.
     *
     * @return 2D array of squares
     */
    public Square[][] getGridMap() {
        return gridMap;
    }

    /**
     * Populates the map with terrain, items, and traders using
     * the settings supplied by the given difficulty.
     *
     * @param difficulty the selected difficulty
     */
    public void generate(Difficulty difficulty) {
        Random rand = new Random();
        Terrain[] options = difficulty.getTerrainOptions();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Terrain t = options[rand.nextInt(options.length)];
                gridMap[y][x] = new Square(t);
            }
        }

        placeItems(difficulty, rand);
    }

    /**
     * Places items and traders on the map based on difficulty.
     * Trader placement retries on squares that already hold a
     * trader until the requested count is placed or the attempt
     * limit is reached (so a tiny map cannot loop forever).
     *
     * @param difficulty the selected difficulty
     * @param rand       random number generator
     */
    private void placeItems(Difficulty difficulty, Random rand) {
        int itemCount   = difficulty.getItemCount(width, height);
        int traderCount = difficulty.getTraderCount();

        for (int i = 0; i < itemCount; i++) {
            int x = rand.nextInt(width);
            int y = rand.nextInt(height);
            Square sq = gridMap[y][x];
            int type = rand.nextInt(3);
            boolean repeating = rand.nextBoolean();
            int amount = rand.nextInt(4) + 2; // 2-5

            if (type == 0) {
                sq.addItem(
                    new FoodBonus("food", repeating, sq, amount)
                );
            } else if (type == 1) {
                sq.addItem(
                    new WaterBonus("water", repeating, sq, amount)
                );
            } else {
                sq.addItem(
                    new GoldBonus(
                        "gold", false, sq,
                        rand.nextInt(5) + 1
                    )
                );
            }
        }

        int placed   = 0;
        int attempts = 0;
        int maxAttempts = traderCount * PLACEMENT_ATTEMPTS_PER_TRADER;
        while (placed < traderCount && attempts < maxAttempts) {
            attempts++;
            int x = rand.nextInt(width);
            int y = rand.nextInt(height);
            Square sq = gridMap[y][x];
            if (!sq.hasTrader()) {
                sq.setTrader(difficulty.createTrader(sq, rand));
                placed++;
            }
        }
    }

    /**
     * Resets all squares on the map (for a new player run).
     */
    public void reset() {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                gridMap[y][x].reset();
            }
        }
    }

    /**
     * Prints a simple text representation of the map.
     */
    public void printMap() {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                String t =
                    gridMap[y][x].getTerrain().getTerrainName();
                System.out.print(t.charAt(0) + " ");
            }
            System.out.println();
        }
    }
}