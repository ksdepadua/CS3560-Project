import java.util.Random;

/**
 * Medium difficulty: mixed terrain and a random mix
 * of nice and stingy traders.
 */
public class Medium extends Difficulty {

    /**
     * Returns one of each terrain type.
     *
     * @return terrain options
     */
    @Override
    public Terrain[] getTerrainOptions() {
        return new Terrain[]{
            Map.PLAINS, Map.FOREST, Map.MOUNTAIN, Map.DESERT, Map.SWAMP
        };
    }

    /**
     * Returns one item per six squares.
     *
     * @param width  the width of the map
     * @param height the height of the map
     * @return number of items
     */
    @Override
    public int getItemCount(int width, int height) {
        return (width * height) / 6;
    }

    /**
     * Returns 2 traders.
     *
     * @return number of traders
     */
    @Override
    public int getTraderCount() {
        return 2;
    }

    /**
     * Medium mode picks a NiceTrader or StingyTrader at random.
     *
     * @param sq   the square the trader will live in
     * @param rand random number generator
     * @return a new NiceTrader or StingyTrader
     */
    @Override
    public Trader createTrader(Square sq, Random rand) {
        return rand.nextBoolean()
            ? new NiceTrader(sq)
            : new StingyTrader(sq);
    }
}
