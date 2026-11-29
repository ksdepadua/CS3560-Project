import java.util.Random;
import java.util.Scanner;

/**
 * Controls the overall flow of the WSS game.
 * Sets up the difficulty, map, and player, then
 * runs the player through the map one turn at a time,
 * waiting for the user to press n before each turn.
 */
public class Game {

    /** Maximum number of turns before the game is stopped. */
    public static final int MAX_TURNS = 2000;

    /** Menu choice for a cautious vision or brain. */
    public static final int CHOICE_CAUTIOUS = 1;
    /** Menu choice for a wide vision or goal-oriented brain. */
    public static final int CHOICE_SECOND   = 2;
    /** Menu choice for picking one of the above at random. */
    public static final int CHOICE_RANDOM   = 3;

    /** Starting strength/water/food per column of map width (30 on a 20-wide map). */
    private static final double START_PER_COLUMN = 1.5;

    private final Random rand = new Random();
    private Difficulty difficulty;
    private Map map;
    private Player player;
    private int turn;                 // turns taken so far
    private boolean turnLimitReached;

    /**
     * Sets the difficulty for this game.
     *
     * @param difficulty the chosen difficulty
     */
    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    /**
     * Creates the map using the selected difficulty.
     *
     * @param width  the width of the map
     * @param height the height of the map
     */
    public void setSize(int width, int height) {
        difficulty.setMap(width, height);
        this.map = difficulty.getMap();
    }

    /**
     * Creates the player with the chosen Vision and Brain.
     * A choice of CHOICE_RANDOM picks one of the two at random.
     * Starting strength, water, and food scale with the map
     * width, since every column crossed costs resources.
     *
     * @param visionChoice 1 = Cautious, 2 = Wide, 3 = Random
     * @param brainChoice  1 = Cautious, 2 = Goal-Oriented, 3 = Random
     */
    public void createPlayer(int visionChoice, int brainChoice) {
        Vision vision = resolve(visionChoice) == CHOICE_CAUTIOUS
            ? new CautiousVision(map)
            : new WideVision(map);
        Brain brain = resolve(brainChoice) == CHOICE_CAUTIOUS
            ? new CautiousBrain()
            : new GoalOrientedBrain();
        int start = (int) (map.getWidth() * START_PER_COLUMN);
        player = new Player(start, start, start, vision, brain, map);
    }

    /**
     * Turns a CHOICE_RANDOM into one of the two concrete choices.
     *
     * @param choice the menu choice
     * @return CHOICE_CAUTIOUS or CHOICE_SECOND
     */
    private int resolve(int choice) {
        if (choice == CHOICE_RANDOM) {
            return rand.nextBoolean() ? CHOICE_CAUTIOUS : CHOICE_SECOND;
        }
        return choice == CHOICE_CAUTIOUS ? CHOICE_CAUTIOUS : CHOICE_SECOND;
    }

    /**
     * Returns a short description of the player's Vision and Brain,
     * for example "WideVision + CautiousBrain".
     *
     * @return the chosen combination
     */
    public String describePlayer() {
        return player.getVision().getClass().getSimpleName()
            + " + " + player.getBrain().getClass().getSimpleName();
    }

    /**
     * Runs the game loop until the player escapes, dies, the
     * user quits, or the turn limit is reached. Each turn the
     * screen is drawn, then the game waits for the user to type
     * n (next) or q (quit). If scanner is null the game advances
     * on its own, pausing for Display's delay between turns
     * (used by SmokeTest).
     *
     * @param scanner the shared input scanner from Main, or null
     */
    public void run(Scanner scanner) {
        turn = 0;
        turnLimitReached = false;
        boolean quit = false;

        while (!player.hasEscaped() && !player.isDead()) {
            if (turn >= MAX_TURNS) {
                turnLimitReached = true;
                Display.printEvent(
                    "Turn limit reached (" + MAX_TURNS + " turns)."
                );
                break;
            }

            drawScreen(turn + 1);

            if (scanner == null) {
                Display.pause();
            } else if (!waitForNext(scanner)) {
                quit = true;
                break;
            }

            player.takeTurn();      // events are buffered, shown next draw
            turn++;
        }

        // Final screen
        Display.printEvent("Player: " + describePlayer());
        drawScreen(turn);

        if (player.hasEscaped()) {
            Display.printWin(turn);
        } else if (quit) {
            System.out.println("  You left the wilderness after "
                               + turn + " turns.");
        } else {
            Display.printGameOver(turn);
        }
    }

    /**
     * Clears the screen and draws the map, stats, warnings,
     * and everything that happened on the last turn.
     *
     * @param shownTurn the turn number to show in the stats header
     */
    private void drawScreen(int shownTurn) {
        Display.clearScreen();
        Display.drawMap(map, player.getRow(), player.getCol());
        Display.drawStats(player, shownTurn);
        printWarnings();
        Display.flushEvents();
    }

    /**
     * Waits until the user types n (next turn) or q (quit).
     *
     * @param scanner the shared input scanner
     * @return true to play the next turn, false to quit
     */
    private boolean waitForNext(Scanner scanner) {
        while (true) {
            System.out.print("  [n] next turn   [q] quit: ");

            if (!scanner.hasNextLine()) {
                return false;       // input closed
            }
            String input = scanner.nextLine().trim().toLowerCase();

            if (input.equals("n")) {
                return true;
            }
            if (input.equals("q")) {
                return false;
            }
            System.out.println("  Please type n or q.");
        }
    }

    /**
     * Buffers resource warnings if any stat is critically low.
     */
    private void printWarnings() {
        double strRatio =
            (double) player.getCurrentStrength() / player.getMaxStrength();
        double waterRatio =
            (double) player.getCurrentWater() / player.getMaxWater();
        double foodRatio =
            (double) player.getCurrentFood() / player.getMaxFood();

        if (strRatio < 0.3) {
            Display.printWarning("Strength is critically low!");
        }
        if (waterRatio < 0.3) {
            Display.printWarning("Water is critically low!");
        }
        if (foodRatio < 0.3) {
            Display.printWarning("Food is critically low!");
        }
    }

    // --- Getters ---

    /**
     * Returns the current player.
     *
     * @return the player
     */
    public Player getPlayer() {
        return player;
    }

    /**
     * Returns the game map.
     *
     * @return the map
     */
    public Map getMap() {
        return map;
    }

    /**
     * Returns the number of turns taken in the last run.
     *
     * @return turns taken
     */
    public int getTurnsTaken() {
        return turn;
    }

    /**
     * Returns whether the last run stopped at the turn limit.
     *
     * @return true if the turn limit was reached
     */
    public boolean isTurnLimitReached() {
        return turnLimitReached;
    }
}
