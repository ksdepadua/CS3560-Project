import java.util.Random;

/**
 * Easy difficulty: mostly plains terrain, plenty of items,
 * and nice traders.
 */
public class Easy extends Difficulty {

    /**
     * Returns mostly plains with some forest.
     *
     * @return terrain options
     */
    @Override
    public Terrain[] getTerrainOptions() {
        return new Terrain[]{
            Map.PLAINS, Map.PLAINS, Map.PLAINS, Map.FOREST, Map.PLAINS
        };
    }

    /**
     * Returns one item per four squares.
     *
     * @param width  the width of the map
     * @param height the height of the map
     * @return number of items
     */
    @Override
    public int getItemCount(int width, int height) {
        return (width * height) / 4;
    }

    /**
     * Returns 4 traders.
     *
     * @return number of traders
     */
    @Override
    public int getTraderCount() {
        return 4;
    }

    /**
     * Easy mode always uses NiceTraders.
     *
     * @param sq   the square the trader will live in
     * @param rand random number generator (unused)
     * @return a new NiceTrader
     */
    @Override
    public Trader createTrader(Square sq, Random rand) {
        return new NiceTrader(sq);
    }
}
