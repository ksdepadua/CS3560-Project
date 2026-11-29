/**
 * Checks half-rate resting and camping at repeating sources on
 * tiny hand-built maps. Prints PASS/FAIL for each check and exits
 * with code 1 if anything fails. Brain helpers are protected, so
 * this class (in the same default package) can call them directly.
 */
public class RestAndCampTest {

    private static int failures = 0;

    /**
     * Runs all checks.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        testRestOnPlains();
        testRestOnDesert();
        testCanRestSafelyAgrees();
        testCampsUntilNinetyPercent();
        testCampStopsAtMaxTurns();
        testCampCounterResetsAfterMove();
        testNoCampWhenFoodLow();

        System.out.println();
        if (failures > 0) {
            System.out.println(failures + " check(s) FAILED.");
            System.exit(1);
        }
        System.out.println("All checks passed.");
    }

    // ---------- Checks ----------

    /** 1. Four rests on plains cost 2 water and 2 food, +2 strength each. */
    private static void testRestOnPlains() {
        Map map = buildMap(3, 1, Map.PLAINS);
        Player p = new Player(20, 20, 20,
            new WideVision(map), new CautiousBrain(), map);
        p.spend(10, 0, 0, 0, 0);             // strength 10

        boolean strengthOk = true;
        for (int i = 0; i < 4; i++) {
            int before = p.getCurrentStrength();
            p.rest();
            strengthOk &= p.getCurrentStrength() == before + 2;
        }
        check("1a. 4 rests on plains use exactly 2 water and 2 food",
            p.getCurrentWater() == 18 && p.getCurrentFood() == 18,
            "water=" + p.getCurrentWater() + " food=" + p.getCurrentFood());
        check("1b. each rest gives +2 strength",
            strengthOk && p.getCurrentStrength() == 18,
            "strength=" + p.getCurrentStrength());

        Player q = new Player(20, 20, 20,
            new WideVision(map), new CautiousBrain(), map);
        q.spend(1, 0, 0, 0, 0);              // strength 19
        q.rest();
        check("1c. rest strength gain is capped at max",
            q.getCurrentStrength() == 20,
            "strength=" + q.getCurrentStrength());
    }

    /** 2. Resting on desert (water cost 2) uses exactly 1 water per rest. */
    private static void testRestOnDesert() {
        Map map = buildMap(3, 1, Map.DESERT);
        Player p = new Player(20, 20, 20,
            new WideVision(map), new CautiousBrain(), map);
        boolean eachOne = true;
        for (int i = 0; i < 4; i++) {
            int before = p.getCurrentWater();
            p.rest();
            eachOne &= before - p.getCurrentWater() == 1;
        }
        check("2. rest on desert uses exactly 1 water per rest",
            eachOne && p.getCurrentWater() == 16,
            "water=" + p.getCurrentWater());
    }

    /** 3. canRestSafely matches what rest() actually charges. */
    private static void testCanRestSafelyAgrees() {
        boolean allAgree = true;
        String detail = "";
        Terrain[] terrains = { Map.PLAINS, Map.DESERT, Map.MOUNTAIN, Map.SWAMP };
        for (Terrain t : terrains) {
            for (int water = 1; water <= 4; water++) {
                Map map = buildMap(3, 1, t);
                CautiousBrain brain = new CautiousBrain();
                Player p = new Player(20, 20, 20, new WideVision(map), brain, map);
                p.spend(0, 20 - water, 17, 0, 0);    // food 3
                // two rests in a row, so the owed counter is 0 then 0 or 1
                for (int r = 0; r < 2 && !p.isDead(); r++) {
                    boolean predicted = brain.canRestSafely(p);
                    int w = p.getCurrentWater(), f = p.getCurrentFood();
                    int expectW = p.restWaterCost(), expectF = p.restFoodCost();
                    p.rest();
                    boolean chargedAsSaid = w - p.getCurrentWater() == expectW
                                         && f - p.getCurrentFood()  == expectF;
                    boolean actuallySafe  = p.getCurrentWater() >= 1
                                         && p.getCurrentFood()  >= 1;
                    if (!chargedAsSaid || predicted != actuallySafe) {
                        allAgree = false;
                        detail = t.getTerrainName() + " water=" + w + " rest#" + (r + 1);
                    }
                }
            }
        }
        check("3a. canRestSafely and restXCost match rest() on all terrains",
            allAgree, detail);

        // The owed-counter case: plains, water 1. First rest is free
        // (owed becomes 1); the second would charge 1 and kill.
        Map map = buildMap(3, 1, Map.PLAINS);
        CautiousBrain brain = new CautiousBrain();
        Player p = new Player(20, 20, 20, new WideVision(map), brain, map);
        p.spend(0, 19, 10, 0, 0);            // water 1, food 10
        boolean firstSafe = brain.canRestSafely(p) && p.restWaterCost() == 0;
        p.rest();
        boolean stillOne  = p.getCurrentWater() == 1;
        boolean nowUnsafe = !brain.canRestSafely(p) && p.restWaterCost() == 1;
        check("3b. with water 1: rest is safe while owed=0, unsafe once owed=1",
            firstSafe && stillOne && nowUnsafe,
            "firstSafe=" + firstSafe + " stillOne=" + stillOne
            + " nowUnsafe=" + nowUnsafe);
    }

    /** 4a. CautiousBrain camps on repeating water until 90% of max. */
    private static void testCampsUntilNinetyPercent() {
        Map map = buildMap(5, 1, Map.PLAINS);
        Square start = map.getSquare(0, 0);
        start.addItem(new WaterBonus("water", true, start, 3));
        Player p = new Player(30, 30, 30,
            new WideVision(map), new CautiousBrain(), map);
        p.spend(0, 15, 0, 0, 0);             // water 15 (50%)

        int campTurns = 0;
        int waterWhenLeft = -1;
        boolean rising = true;
        for (int turn = 0; turn < 10; turn++) {
            int waterBefore = p.getCurrentWater();
            p.takeTurn();
            if (p.getCol() == 0) {
                campTurns++;
                rising &= p.getCurrentWater() > waterBefore;
            } else {
                waterWhenLeft = waterBefore;
                break;
            }
        }
        check("4a. camps on repeating water while below 90%, water rising",
            campTurns > 0 && rising, "campTurns=" + campTurns);
        check("4b. leaves once water reaches 90% (before the camp limit)",
            waterWhenLeft >= 27 && campTurns < Brain.MAX_CAMP_TURNS,
            "left with water=" + waterWhenLeft + " after "
            + campTurns + " camp turns");
    }

    /** 4c. Camping stops after MAX_CAMP_TURNS even if not full. */
    private static void testCampStopsAtMaxTurns() {
        Map map = buildMap(5, 1, Map.PLAINS);
        Square start = map.getSquare(0, 0);
        start.addItem(new WaterBonus("water", true, start, 1));   // slow refill
        Player p = new Player(30, 30, 30,
            new WideVision(map), new CautiousBrain(), map);
        p.spend(0, 15, 0, 0, 0);             // water 15 (50%)

        int campTurns = countCampTurns(p, 0, 12);
        check("4c. leaves after exactly MAX_CAMP_TURNS when not yet full",
            campTurns == Brain.MAX_CAMP_TURNS
                && p.getCol() == 1
                && p.getCurrentWater() < 27,
            "campTurns=" + campTurns + " col=" + p.getCol()
            + " water=" + p.getCurrentWater());
    }

    /** 5. After a normal move the camp counter resets, so camping restarts. */
    private static void testCampCounterResetsAfterMove() {
        Map map = buildMap(5, 1, Map.PLAINS);
        for (int x = 0; x <= 1; x++) {
            Square sq = map.getSquare(x, 0);
            sq.addItem(new WaterBonus("water", true, sq, 1));
        }
        CautiousBrain brain = new CautiousBrain();
        Player p = new Player(30, 30, 30, new WideVision(map), brain, map);
        p.spend(0, 15, 0, 0, 0);             // water 15 (50%)

        int firstCamp  = countCampTurns(p, 0, 12);   // ends by moving to col 1
        boolean moved  = p.getCol() == 1;
        boolean canCampAgain = brain.shouldCamp(p, 0.9);
        int secondCamp = countCampTurns(p, 1, 12);
        check("5. camp counter resets after a move, camping starts again",
            firstCamp == Brain.MAX_CAMP_TURNS && moved
                && canCampAgain && secondCamp >= 1,
            "firstCamp=" + firstCamp + " moved=" + moved
            + " canCampAgain=" + canCampAgain + " secondCamp=" + secondCamp);
    }

    /** 6. No camping for water when food is at or below 25% of max. */
    private static void testNoCampWhenFoodLow() {
        Map map = buildMap(5, 1, Map.PLAINS);
        Square start = map.getSquare(0, 0);
        start.addItem(new WaterBonus("water", true, start, 3));

        CautiousBrain brain = new CautiousBrain();
        Player p = new Player(20, 20, 20, new WideVision(map), brain, map);
        p.spend(0, 10, 15, 0, 0);            // water 10 (50%), food 5 (25%)
        boolean noCamp = !brain.shouldCamp(p, 0.9);
        p.takeTurn();
        boolean left = p.getCol() != 0;
        check("6a. food at exactly 25%: does not camp for water, moves on",
            noCamp && left, "noCamp=" + noCamp + " left=" + left);

        CautiousBrain brain2 = new CautiousBrain();
        Map map2 = buildMap(5, 1, Map.PLAINS);
        Square start2 = map2.getSquare(0, 0);
        start2.addItem(new WaterBonus("water", true, start2, 3));
        Player q = new Player(20, 20, 20, new WideVision(map2), brain2, map2);
        q.spend(0, 10, 14, 0, 0);            // water 10 (50%), food 6 (30%)
        check("6b. control: food at 30% does camp for water",
            brain2.shouldCamp(q, 0.9), "");
    }

    // ---------- Helpers ----------

    /**
     * Builds a w x h map filled with one terrain, without generate().
     * The player starts at column 0, row h / 2.
     *
     * @param w       width
     * @param h       height
     * @param terrain terrain for every square
     * @return the map
     */
    private static Map buildMap(int w, int h, Terrain terrain) {
        Map map = new Map(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                map.getGridMap()[y][x] = new Square(terrain);
            }
        }
        return map;
    }

    /**
     * Calls takeTurn() until the player leaves the given column,
     * and returns how many turns it stayed there (camping).
     *
     * @param p        the player
     * @param col      the column the player is camping in
     * @param maxTurns safety limit
     * @return turns spent in that column
     */
    private static int countCampTurns(Player p, int col, int maxTurns) {
        int turns = 0;
        while (turns < maxTurns) {
            p.takeTurn();
            if (p.getCol() != col) {
                break;
            }
            turns++;
        }
        return turns;
    }

    /**
     * Prints PASS or FAIL for one check and records failures.
     *
     * @param name   what is being checked
     * @param ok     whether it passed
     * @param detail extra info shown on failure
     */
    private static void check(String name, boolean ok, String detail) {
        if (ok) {
            System.out.println("PASS  " + name);
        } else {
            failures++;
            System.out.println("FAIL  " + name + "  [" + detail + "]");
        }
    }
}
