import java.io.OutputStream;
import java.io.PrintStream;

/**
 * Runs every combination of difficulty, vision, and brain on a
 * 20x10 map without user input or delays, and prints one result
 * line per run. The map is reset and a fresh Player is created
 * between runs on the same map, so the reset logic is exercised.
 */
public class SmokeTest {

    /**
     * Runs all 12 combinations and prints a results table.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        Display.setDelay(0);
        PrintStream realOut = System.out;
        PrintStream silent  = new PrintStream(OutputStream.nullOutputStream());

        Difficulty[] difficulties = { new Easy(), new Medium(), new Hard() };
        int[] visions = { Game.CHOICE_CAUTIOUS, Game.CHOICE_SECOND };
        int[] brains  = { Game.CHOICE_CAUTIOUS, Game.CHOICE_SECOND };

        realOut.printf("%-10s %-15s %-18s %-10s %6s  %s%n",
            "Difficulty", "Vision", "Brain", "Result", "Turns", "Final stats");

        int runs = 0;
        for (Difficulty difficulty : difficulties) {
            Game game = new Game();
            game.setDifficulty(difficulty);
            game.setSize(20, 10);
            Map map = game.getMap();

            for (int v : visions) {
                for (int b : brains) {
                    map.reset();
                    game.createPlayer(v, b);
                    Player player = game.getPlayer();

                    System.setOut(silent);
                    try {
                        game.run(null);
                    } finally {
                        System.setOut(realOut);
                    }

                    String result = player.hasEscaped() ? "escaped"
                        : player.isDead() ? "died"
                        : game.isTurnLimitReached() ? "turn-limit"
                        : "???";
                    realOut.printf("%-10s %-15s %-18s %-10s %6d  %s%n",
                        difficulty.getClass().getSimpleName(),
                        player.getVision().getClass().getSimpleName(),
                        player.getBrain().getClass().getSimpleName(),
                        result, game.getTurnsTaken(), player);
                    runs++;
                }
            }
        }
        realOut.println();
        realOut.println(runs + " runs finished without exceptions.");
    }
}
