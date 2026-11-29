/**
 * Represents a food bonus item that restores food to the player.
 */
public class FoodBonus extends Item {

    private int amount;

    /**
     * Constructs a FoodBonus item.
     *
     * @param name      the name of the item
     * @param repeating whether collectible multiple times
     * @param position  the square this item is in
     * @param amount    the amount of food this bonus provides
     */
    public FoodBonus(
            String name, boolean repeating,
            Square position, int amount) {
        super(name, repeating, position);
        this.amount = amount;
    }

    /**
     * Returns the amount of food this bonus provides.
     *
     * @return food bonus amount
     */
    @Override
    public int getBonusAmount() {
        return amount;
    }

    /**
     * Gives this bonus's food to the player.
     *
     * @param player the player collecting this item
     */
    @Override
    public void applyTo(Player player) {
        player.gain(0, 0, amount, 0, 0);
    }
}
