# Hogwarts: The Battle for the Messages

A turn-based console simulation written in Java for the *Concept Objet* practical lab. Students from the four Hogwarts houses roam a 2D map, exchange or fight over messages, and carry them back to their house Master. A house wins when its Master has collected every message.

## Requirements

- JDK 25 or later: `Main.java` uses a compact source file (`void main(String[] args)` without a class)

There are no external dependencies or build tools.

## Getting started

The program opens a window by default. Run everything from the project root, so that the `assets/` folder is found. If the art cannot be found, the program still runs and draws coloured circles instead.

There are three ways to start the program. All of them need JDK 25 or later.

**1. Run scripts** (compile into `out/` and start)

```bash
./run.sh              # Linux, macOS, Git Bash: open the window
./run.sh --console    # text version
```

```powershell
run.bat               # Windows: open the window
run.bat --console     # text version
```

Both scripts check that a JDK 25 or later is installed and pass their arguments to the program.

**2. Source launcher** (no compile step)

```bash
java src/Main.java              # open the window
java src/Main.java --console    # text version
```

**3. Classic compile and run**

Compiled classes go to `out/`, which is ignored by Git.

PowerShell (Windows)

```powershell
javac -d out (Get-ChildItem -Recurse -Filter *.java src).FullName
java -cp out Main
java -cp out Main --console
```

Bash (Linux, macOS, Git Bash)

```bash
javac -d out $(find src -name "*.java")
java -cp out Main
java -cp out Main --console
```

`Main.java` does not declare a package, so the main class is `Main`, not `hogwarts.Main`.

**Console options**

| Argument | Effect |
|---|---|
| `--console` | Runs the text version instead of the window. |
| `--delay N` | Only with `--console`. Waits N milliseconds after each step, so that you can follow the run. The default is 0 (no pause). |

For example, `./run.sh --console --delay 500` pauses half a second after each step. Any other argument prints a short usage message and exits with code 2.

## The window

The map with the pixel-art characters is on the left and the console log is on the right. The log shows exactly the text of the console version, and the divider can be moved.

- **Map**: the grass is the open field, a coloured zone with a thick border is a SafeZone, and a rock is an obstacle. `M` marks a Master, `I` a student (in the colour of its house) and `X` a petrified student, which is drawn in grey. Under each student, a bar shows its energy (green above 50%, orange from 20% to 50%, red below 20%), and an envelope shows how many messages it carries. Hover over a character to see its details.
- **New game**: builds a new simulation with the settings next to it and clears the log.
- **Step**: runs one time step and animates it: each student walks its path in the order in which it acted. Duels show the two spells and the loser falls, friendly exchanges send envelopes, and a student that runs out of energy falls and turns grey.
- **Play / Pause**: runs the steps one after the other.
- **Speed**: from 0.25x to 4x.
- **Settings** (used by the next new game): students per house (1 to 8, default 3), maximum number of steps (1 to 1000, default 100), and an optional seed. A blank seed gives a random game, and the same seed gives the same game.
- **Status line**: step counter, the score of each house in its colour, and the result when the game ends.
- **Log**: the Clear button empties it, and the check box hides the ASCII map lines.

The window starts with the settings above (3 students per house, 100 steps). The console mode keeps the original settings: a 10x10 map, 1 student per house and 7 steps.

## Example output

The program first prints the number of instances of each class. At each step, it then prints a movement report, the map, the scores and the encounters. It ends with the final result and the full encounter history.

```text
=== STATE AFTER STEP 7 ===
+-------------------------------+
| GM :: :: .. r1 .. g1 :: :: SM |
| :: :: :: .. .. .. .. :: :: :: |
| :: :: :: .. .. .. .. :: :: :: |
| .. .. .. .. .. .. .. .. .. .. |
| .. .. .. .. .. .. .. .. s1 .. |
| .. .. .. .. .. .. .. ## .. .. |
| .. .. .. .. .. .. .. .. h1 .. |
| :: :: :: .. .. ## .. :: :: :: |
| :: :: :: .. .. .. .. :: :: :: |
| RM :: :: .. .. .. .. :: :: HM |
+-------------------------------+
```

| Symbol | Meaning |
|---|---|
| `GM`, `HM`, `RM`, `SM` | House Masters |
| `g1`, `h1`, `r1`, `s1` | Students (house letter and number) |
| `##` | Obstacle |
| `xx` | Petrified student |
| `::` | Empty SafeZone tile |
| `..` | Empty tile |

## Configuration

The console mode is configured in [`src/Main.java`](src/Main.java), and the window builds its simulations from its settings fields. Both use the same constructor and the same message list (`Simulation.DEFAULT_MESSAGES`):

```java
new Simulation(width, height, studentsPerHouse, maxSteps, initialMessages);
```

| Parameter | Default | Constraint |
|---|---|---|
| `width`, `height` | `10`, `10` | At least 10 |
| `studentsPerHouse` | `1` | At least 1, and must fit in a SafeZone (8 on the default map) |
| `maxSteps` | `7` | At least 1 |
| `initialMessages` | 10 spell names | At least 1 |

With the default `maxSteps` of 7, games almost always end before any house can collect every message, and students never run low on energy. Set it to 100 or more to see wins, returns home and petrification.

## Simulation rules

### Map

- Each house has a SafeZone in one corner of the map, and its Master stays on the corner tile.
- Only members of the owning house can enter a SafeZone.
- About 10% of the open field is covered with obstacles, which never touch a SafeZone.
- A tile holds at most one obstacle or one individual.

```text
GRYFFINDOR ......... SLYTHERIN
    .                    .
RAVENCLAW .......... HUFFLEPUFF
```

### Houses

| House | Alliance | Directions | Tiles per turn |
|---|---|---|---|
| Gryffindor | Order of the Phoenix | Straight lines | 1 to 5 |
| Hufflepuff | Order of the Phoenix | All 8 directions | 1 to 3 |
| Ravenclaw | Dark Alliance | All 8 directions | 1 to 4 |
| Slytherin | Dark Alliance | Diagonals only | 1 to 5 |

### Energy

- Students start with 100 energy points.
- Each tile walked costs 1 point, unless it ends inside the student's own SafeZone.
- A student stopped by an obstacle, a petrified student, a Master, the map edge or another house's SafeZone loses 1 point per tile they had left to walk. This does not apply inside their own SafeZone.
- Below 20 points, a student heads back to their SafeZone and stops as soon as they reach it.
- Inside their SafeZone, a student recovers 25 points per turn until full.
- At 0 points, a student is petrified: they lose their messages and become a permanent obstacle.

### Encounters

A student stops when their path is blocked by another active student, which costs no energy. The outcome depends on who they meet:

| Students | Outcome |
|---|---|
| Same house | Both end up with all the messages either of them knows. |
| Same alliance | Each copies 1 to 3 random messages from the other. |
| Opposing alliances | They duel, and the winner takes 1 to 3 random messages from the loser. |

Duels work like rock-paper-scissors: Protego beats Stupefy, Stupefy beats Expelliarmus, and Expelliarmus beats Protego. A draw is cast again. No duel can take place if either student is in a SafeZone.

### End of the game

- A student's messages are copied to their Master when they enter their SafeZone, and the student keeps their own copies.
- A Master's score is the number of distinct messages they hold.
- The game ends as soon as a step finishes with a Master holding every message. If several Masters reach this during the same step, the game is a draw.
- If `maxSteps` is reached first, the house with the highest score wins, and equal highest scores are a draw.

## Project structure

```text
run.sh, run.bat               Compile and run (Linux and macOS, Windows)
assets/                       Sprites, tiles and CREDITS.md
docs/                         UML diagrams
src/
├── Main.java                 Entry point: window by default, --console [--delay N] for text
└── hogwarts/
    ├── environment/          Map, SafeZone, Tile
    ├── livingBeings/         LivingBeing base class, House, AgentState
    │   ├── alliances/        OrderOfThePhoenix, DarkAlliance
    │   ├── houses/           Student classes, one per house
    │   └── masters/          Master interface and its four singletons
    ├── simulation/           Simulation loop, setup, results, display,
    │   │                     Encounter, EncounterEvent, SpellBook
    │   └── enums/            Direction, DuelSpell
    ├── gui/                  Swing window: GameWindow, MapPanel, LogPanel,
    │                         ControlPanel, StatusPanel, animation classes
    └── utils/                RandomGenerator
```

## Art credits

The sprites and terrain tiles come from the Liberated Pixel Cup and OpenGameArt. Authors and licenses are listed in [`assets/CREDITS.md`](assets/CREDITS.md).

## Documentation

The UML class, state and activity diagrams are available in [`docs/diagrams.md`](docs/diagrams.md).

## Contributors

- Delia Fragă
- Borshon Alfred Gomes
- Steve-Marley Somo Toche
- tinaafriyie
