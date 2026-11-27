# Hogwarts: The Battle for the Messages

A turn-based console simulation written in Java for the *Concept Objet* practical lab. Students from the four Hogwarts houses roam a map (by default one flat 2D map; optionally several floors linked by stairs), exchange or fight over messages, and carry them back to their house Master. A house wins when its Master has collected every message.

## Requirements

- JDK 25 or later: `Main.java` uses a compact source file (`void main(String[] args)` without a class)

There are no external dependencies or build tools.

## Getting started

The program opens a window by default, with the simple game: the 2D view from above and one floor. The extras of the bonus (3D view, more floors) are off until you turn them on, see [The window](#the-window). Run everything from the project root, so that the `assets/` folder is found. If the art cannot be found, the program still runs and draws coloured circles instead.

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
| `--homing direct\|shortest` | Only with `--console`. How tired students go home: `direct` (default, the original rule) or `shortest`. See [Bonus](#bonus). |
| `--help`, `-h` | Prints the usage to the standard output and exits with code 0. |
| `--stats N` | Plays N games with each homing strategy, without display, and prints statistics. See [Bonus](#bonus). |
| `--seed S` | With `--console`: seed of the game, so it can be replayed. With `--stats`: seed of the first game (default 1). |
| `--events` | With `--console` or `--stats`. Turns on meteorites and viruses (off by default). |
| `--levels N` | With `--console` or `--stats`. Number of floors linked by stairs, from 1 to 3. The default is 1, the original map. See [Bonus](#bonus). |

For example, `./run.sh --console --delay 500` pauses half a second after each step, `./run.sh --stats 300 --events` compares the two homing strategies over 300 games with the random events on, and `./run.sh --stats 200 --levels 2 --events` does the same on a map with 2 floors. Any other argument, or an option used in the wrong mode, prints the usage on the error output and exits with code 2.

## The window

The map with the pixel-art characters is on the left and the console log is on the right. The log shows exactly the text of the console version, and the divider can be moved.

- **Map**: the grass is the open field, a coloured zone with a thick border is a SafeZone, and a rock is an obstacle. `M` marks a Master, `I` a student (in the colour of its house) and `X` a petrified student, which is drawn in grey. Under each student, a bar shows its energy (green above 50%, orange from 20% to 50%, red below 20%), and an envelope shows how many messages it carries. Hover over a character to see its details.
- **New game**: builds a new simulation with the settings next to it and clears the log.
- **Step**: runs one time step and animates it: each student walks its path in the order in which it acted. Duels show the two spells and the loser falls, friendly exchanges send envelopes, and a student that runs out of energy falls and turns grey.
- **Play / Pause**: runs the steps one after the other.
- **Speed**: from 0.25x to 4x.
- **Next game** (used when you click New game): students per house (1 to 8, default 3), maximum number of steps (1 to 1000, default 100) and an optional seed. A blank seed gives a random game, and the same seed gives the same game.
- **Bonus** (a separate group of the control bar, see [Bonus](#bonus)): the way home of tired students (direct by default, or shortest path), the meteorites and virus (off by default), the number of floors (1 to 3, default 1) and the 3D view (off by default). Every bonus option is off when the window opens, so it first shows the base game of the lab. The way home, the events and the floors are applied by New game. The 3D view changes at once.
- **Turn the 3D view on**: tick "3D view" in the Bonus group. The "Turn left" and "Turn right" buttons then appear and turn the map by a quarter turn. Untick it to come back to the 2D view.
- **Add floors**: set Floors to 2 or 3 in the Bonus group and click New game. In the 2D view, a tab per floor appears above the map (with the number of students on each floor), and the map shows the chosen floor. Stairs are drawn as a small staircase with a green arrow (up) or an orange arrow (down) and a letter. The two ends of a pair of stairs have the same letter. In the 3D view, all floors are stacked and a ladder links the stairs.
- **Bonus on the map**: a tired student shows its whole way home as a thin dashed line in its house colour. The line ends with a dot in its SafeZone, or with a red cross where it is blocked, which happens with the direct way but not with the shortest path. At the end of a step, a meteorite falls from the top of the map onto a red ring that marks its target, and its crater (a scorched patch under a rock) or its victim appears only when it lands. A virus shows as a green cloud. A bubble names the victim each time.
- **Legend**: under the map. The items for the bonus (crater, virus, stairs) only show when they can be seen in the current game.
- **Status bar**: the first line has the step counter, the score of each house in its colour and the result when the game ends. The second line has the settings of the current game (floors, way home, events), the number of petrified students and the last random event.
- **Log**: the Clear button empties it, and the check box hides the ASCII map lines.

The window starts with 3 students per house, 100 steps, one floor and the 2D view. The console mode keeps the original settings: a 10x10 map, 1 student per house, 7 steps and one floor.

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
new Simulation(width, height, levels, studentsPerHouse, maxSteps, initialMessages);
```

The constructor without `levels` builds the original map with one floor.

| Parameter | Default | Constraint |
|---|---|---|
| `width`, `height` | `10`, `10` | At least 10 |
| `levels` | `1` (console and window) | From 1 to 3 (`Map.MAX_LEVELS`) |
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

### Floors (bonus)

Floors are off by default. With `--levels 2` or `3`, or the Floors setting of the window, the map has several floors of the same size. The SafeZones and the Masters are on the ground floor, and the upper floors are open fields with obstacles. Two stairs link each floor to the one above, at the same place on both floors. A student who steps on stairs comes out on the other floor during the same step. A tired student on an upper floor first heads for stairs going down. With 1 floor, the game is exactly the original one.

When the other end of the stairs is not free:

- If an active student stands there, the walker stays on the stairs tile and meets that student. The tile where the student stands is part of the stairs move, so it counts as being on the planned path, like any other encounter. The walk ends there: the rest of the planned directions would start from the wrong tile. The stairs tile itself costs 1 energy point as usual, and the encounter costs nothing more. This is the only case where two students meet from two different floors. Every other encounter is between students on the same floor.
- If a petrified student stands there, the stairs are blocked like an obstacle: the walker stays on the stairs tile and goes on with its planned directions from there. The shortest path search then treats the stairs tile as an ordinary tile of the current floor.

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
- Below 20 points, a student heads back to their SafeZone and stops as soon as they reach it. By default they walk straight toward it; with the shortest path option they go around the obstacles (see [Bonus](#bonus)).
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

## Bonus

The following bonus items of the assignment are implemented.

**Random events** (`simulation/events/`). When they are turned on (`--events`, or "Meteorites & virus" in the window), at the end of each step, after every student has moved, two events may happen. `RandomEvent` is an abstract class that draws the chance, and each subclass applies the event in its own way (polymorphism):

| Event | Chance per step | Effect |
|---|---|---|
| `Meteor` | 5% | Falls on a random tile of the open field. On an empty tile it leaves an obstacle until the end of the game (refused next to a SafeZone, on or next to stairs, or if it would cut a SafeZone off; the console then says which). On an active student it petrifies the student. |
| `Virus` | 1% | Infects a random active student outside the SafeZones, who becomes an obstacle and loses their messages. |

The console shows them under "Random events" at each step and in the final history.

**Shortest path** (`livingBeings/homing/ShortestPathHoming`). The map is a graph: each tile is a node, and there is an edge to the neighbouring tile in each direction the student's house may use, so each house has its own graph. A breadth-first search finds the fewest tiles to the student's SafeZone, going around obstacles, petrified students, Masters and the other SafeZones. A tired student walks along this path, turning if needed, instead of stopping in front of an obstacle. If no path exists, the direct rule is used.

**Second design pattern: Strategy** (`livingBeings/homing/`). The way home is a `HomingStrategy` interface with two implementations, `DirectHoming` (the original straight line) and `ShortestPathHoming`. A student only knows the interface, so the strategy can be changed with `Simulation.setHomingStrategy()` without changing the simulation engine. The window also uses the Observer pattern for its buttons (`ControlPanel.Listener`).

**Statistics over several games** (`--stats N`, `simulation/SimulationStatistics`). Game i uses seed `S + i`, so every game is different and can be replayed, and both strategies play exactly the same seeds, so the same initial configurations. For each strategy, the program prints the wins of each house and the draws, the distinct messages delivered to the Masters, the petrified students, the number of games in which a Master collected every message and the average step at which it happened, and the unsuccessful games. Example with `--stats 300 --events`:

| Strategy | Petrified students per game | Games where a Master got every message | Average step |
|---|---|---|---|
| direct | 1.29 | 292 of 300 | 43.2 |
| shortest path | 0.73 | 297 of 300 | 41.1 |

With these seeds, the shortest path almost halves the number of petrified students and slightly raises the number of games in which a Master collects every message. This is the comparison on the default map, with one floor.

**3D world**. The bonus is covered in two ways.

- *A world with floors* (`environment/Map`, `environment/Tile`). Each tile has a floor (level), and stairs link two tiles one above the other (see [Floors](#floors-bonus)). The map is then a graph in 3D: the shortest path searches every floor and takes the stairs, while the direct way only heads for the nearest stairs going down. With 2 floors (`--stats 200 --levels 2 --events`), the shortest path makes an even bigger difference:

| Strategy | Petrified students per game | Games where a Master got every message | Average step |
|---|---|---|---|
| direct | 3.43 | 140 of 200 | 54.2 |
| shortest path | 0.78 | 180 of 200 | 55.7 |

The gap is larger here partly because the direct rule only heads for the nearest stairs going down and ignores the obstacles on the upper floors, so a student can get stuck there.

- *A 3D display* (`gui/IsoCamera`, `gui/MapPanel`), off by default (tick "3D view" in the window). It shows the map in isometric view, with no external library. The map is a slab of earth, the SafeZones are raised platforms in the colour of their house, and the rocks, Masters and students stand upright. They are drawn from the back to the front, so the nearest ones hide the others. `IsoCamera` holds the projection: it turns the map by quarter turns around its middle and projects each point of the map onto the screen, and the characters face the direction in which they walk on screen. The grass, the SafeZones and the ways home are drawn flat and then projected onto the ground with the same transform. The meteorites fall straight from the sky. With several floors, the floors are stacked, ladders link the stairs, and a student who takes the stairs climbs the ladder. The 2D view, with one tab per floor, is the default.

Not implemented: the coordinated agents with limited knowledge (part (i) of the advanced bonus). Part (ii), the interchangeable policies compared over documented seeds, is covered by the Strategy pattern and `--stats`.

## Project structure

```text
run.sh, run.bat               Compile and run (Linux and macOS, Windows)
assets/                       Sprites, tiles and CREDITS.md
docs/                         UML diagrams
src/
├── Main.java                 Entry point: window by default, --console or --stats
└── hogwarts/
    ├── environment/          Map, SafeZone, Tile
    ├── livingBeings/         LivingBeing base class, House, AgentState
    │   ├── alliances/        OrderOfThePhoenix, DarkAlliance
    │   ├── houses/           Student classes, one per house
    │   ├── homing/           HomingStrategy (Strategy pattern), DirectHoming,
    │   │                     ShortestPathHoming
    │   └── masters/          Master interface and its four singletons
    ├── simulation/           Simulation loop, setup, results, display,
    │   │                     statistics, Encounter, EncounterEvent, SpellBook
    │   ├── events/           RandomEvent, Meteor, Virus
    │   └── enums/            Direction, DuelSpell
    ├── gui/                  Swing window: GameWindow, MapPanel (2D and 3D
    │                         views), IsoCamera, FloorTabs, LegendPanel,
    │                         LogPanel, ControlPanel, StatusPanel,
    │                         animation classes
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
- Ernestina Afriyie Amoako
