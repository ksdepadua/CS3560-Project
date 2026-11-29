import java.util.Random;

/**
 * Hard difficulty: heavy mountains and desert terrain,
 * few items, and stingy traders.
 */
public class Hard extends Difficulty {

    /**
     * Returns mostly mountain and desert with some swamp.
     *
     * @return terrain options
     */
    @Override
    public Terrain[] getTerrainOptions() {
        return new Terrain[]{
            Map.MOUNTAIN, Map.DESERT, Map.DESERT, Map.SWAMP, Map.MOUNTAIN
        };
    }

    /**
     * Returns one item per eight squares.
     *
     * @param width  the width of the map
     * @param height the height of the map
     * @return number of items
     */
    @Override
    public int getItemCount(int width, int height) {
        return (width * height) / 8;
    }

    /**
     * Returns 1 trader.
     *
     * @return number of traders
     */
    @Override
    public int getTraderCount() {
        return 1;
    }

    /**
     * Hard mode always uses StingyTraders.
     *
     * @param sq   the square the trader will live in
     * @param rand random number generator (unused)
     * @return a new StingyTrader
     */
    @Override
    public Trader createTrader(Square sq, Random rand) {
        return new StingyTrader(sq);
    }
}
