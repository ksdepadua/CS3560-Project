import java.util.Scanner;

/**
 * Entry point for the Wilderness Survival System (WSS).
 * Prompts the user for map size, difficulty, vision, and brain,
 * then runs the game.
 */
public class Main {

    /** Smallest allowed map width (start and goal must differ). */
    private static final int MIN_WIDTH  = 2;
    /** Smallest allowed map height. */
    private static final int MIN_HEIGHT = 1;
    /** Largest allowed map width. */
    private static final int MAX_WIDTH  = 60;
    /** Largest allowed map height. */
    private static final int MAX_HEIGHT = 30;

    /**
     * Reads the game settings from the user and runs the game.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        Display.clearScreen();
        Display.printTitle();

        // Recommend a sensible default size
        System.out.println(
            "  Tip: use a small map to start (e.g. 20 wide, 10 tall)"
        );
        System.out.println(
            "  Your terminal needs to be wide enough to fit the map."
        );
        System.out.println();

        int width  = readInt(scanner,
            "  Enter map width  (recommended: 20): ", MIN_WIDTH, MAX_WIDTH);
        int height = readInt(scanner,
            "  Enter map height (recommended: 10): ", MIN_HEIGHT, MAX_HEIGHT);

        // ---------- Difficulty ----------
        System.out.println();
        System.out.println("  Select difficulty:");
        System.out.println("    1.  Easy   -- mostly plains, nice traders");
        System.out.println("    2.  Medium -- mixed terrain");
        System.out.println("    3.  Hard   -- mountains/desert, stingy traders");
        int difficultyChoice = readInt(scanner, "  Enter choice (1-3): ", 1, 3);

        Difficulty difficulty;
        switch (difficultyChoice) {
            case 1:  difficulty = new Easy();   break;
            case 3:  difficulty = new Hard();   break;
            default: difficulty = new Medium(); break;
        }

        // ---------- Vision ----------
        System.out.println();
        System.out.println("  Select a vision (what the player can see):");
        System.out.println("    1.  Cautious -- north, south, and east only");
        System.out.println("    2.  Wide     -- all 8 neighboring squares");
        System.out.println("    3.  Random");
        int visionChoice = readInt(scanner, "  Enter choice (1-3): ", 1, 3);

        // ---------- Brain ----------
        System.out.println();
        System.out.println("  Select a brain (player strategy):");
        System.out.println("    1.  Cautious      -- keeps resources topped up, rests often");
        System.out.println("    2.  Goal-Oriented -- heads east as fast as it can");
        System.out.println("    3.  Random");
        int brainChoice = readInt(scanner, "  Enter choice (1-3): ", 1, 3);

        System.out.println();
        System.out.println("  Generating map...");

        Game game = new Game();
        game.setDifficulty(difficulty);
        game.setSize(width, height);
        game.createPlayer(visionChoice, brainChoice);

        System.out.println("  Player: " + game.describePlayer());
        System.out.println();

        game.run(scanner);      // share the one Scanner

        scanner.close();
    }

    /**
     * Asks for a whole number until the user types one in range.
     * Reads a full line each time, so no leftover Enter is left
     * behind for the game's n/q prompt. Exits the program if
     * input ends before a valid number is read.
     *
     * @param scanner the input scanner
     * @param prompt  text to show
     * @param min     smallest allowed value
     * @param max     largest allowed value
     * @return the number the user entered
     */
    private static int readInt(Scanner scanner, String prompt,
                               int min, int max) {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                System.out.println();
                System.out.println("  No more input. Exiting.");
                System.exit(1);
            }
            String line = scanner.nextLine().trim();
            try {
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // not a number, fall through and ask again
            }
            System.out.println("  Please enter a number from "
                               + min + " to " + max + ".");
        }
    }
}