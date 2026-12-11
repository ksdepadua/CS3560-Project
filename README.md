# WSS — Wilderness Survival System

A text-based survival game built for CS3560. The player starts on the west edge of a map and attempts to cross to the east edge, managing strength, water, and food while navigating terrain, collecting items, and trading with traders.

---

## How to Run

Requires Java 8 or later.

```bash
git clone https://github.com/ksdepadua/CS3560-Project.git
cd CS3560-Project

javac *.java
java Main
```

From the submission ZIP, the Java files are in `src/`:

```bash
unzip CS3560_WSS_Submission.zip
cd CS3560_WSS_Submission/src
javac *.java
java Main
```

When the program starts it asks for:
- **Map size** (width and height; 20 by 10 is a good start)
- **Difficulty** (Easy, Medium, or Hard)
- **Vision** (Cautious, Wide, or Random)
- **Brain** (Cautious, Goal-Oriented, or Random)

The game then creates the map, places terrain, items, and traders, and sends the player across. Type `n` to play the next turn or `q` to quit. Each turn's log shows the brain's decision, the square and terrain entered, items collected, and any trade.

`sample_output.txt` is a full recorded game.

### Tests

```bash
java SmokeTest        # plays all 12 difficulty/vision/brain combinations
java RestAndCampTest  # checks the resting and camping rules
```

---

## Class Overview

### Game
Controls the overall flow of the program. Holds a `Difficulty` setting and sets up the map and player.

### Difficulty (`Easy`, `Medium`, `Hard`)
Subclasses of `Difficulty`. Each sets the trader behavior, brain type, and map configuration differently.

### Map
A rectangular grid of `Square` objects. Stores width, height, and the 2D grid. Responsible for generating terrain and placing items based on difficulty.

### Square
A single cell on the map. Contains a `Terrain` type and optionally one or more `Item` objects.

### Terrain
Defines the properties of a square: movement cost, water cost, and food cost. Each terrain type (plains, mountain, desert, swamp, forest) has different costs.

### Item
Represents a collectible in a square. Has a name, bonus type (food/water/gold), whether it is repeating, and whether it has been taken. Subclasses: `FoodBonus`, `WaterBonus`, `GoldBonus`.

### Trader (`StingyTrader`, `NiceTrader`)
A special item in a square. The player can propose trades (food/water/gold exchanges). The trader can accept, counter-offer, or reject. `StingyTrader` is harder to deal with; `NiceTrader` is more generous.

### Player
The main character. Tracks max and current values for strength, water, food, and gold. Has a `Vision` object and a `Brain` object. Can move, rest, collect items, and trade.

### Vision
Looks at neighboring squares and returns `Path` objects. Methods include:
- `closestFood()`, `closestWater()`, `closestGold()`, `closestTrader()`
- `easiestPath()`
- `secondClosestFood()`, `secondClosestWater()`, `secondClosestGold()`, `secondClosestTrader()`

Subclasses have different scopes of visibility: `CautiousVision` sees only north, south, and east; `WideVision` sees all 8 neighboring squares.

### Brain (`CautiousBrain`, `GoalOrientedBrain`)
Decides what the player does each turn. Calls `Vision` to find nearby options, evaluates the player's current resource levels, then tells the player to move, rest, or camp on a repeating water or food source. `CautiousBrain` keeps resources topped up; `GoalOrientedBrain` heads east and only detours when supplies are critical.

### Path
A short sequence of moves (e.g. MoveNorth, MoveEast) returned by `Vision`. Includes a summary of movement, water, and food cost.

---

## Authors

- Michelle Lee
- Keana De Padua
- Angelina Liu
