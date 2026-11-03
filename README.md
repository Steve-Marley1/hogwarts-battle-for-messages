# Hogwarts: The Battle for the Messages

A turn-based console simulation written in Java for the *Concept Objet* practical lab. Students from the four Hogwarts houses roam a 2D map, exchange or fight over messages, and carry them back to their house Master. A house wins when its Master has collected every message.

## Requirements

- JDK 25 or later: `Main.java` uses a compact source file (`void main()` without a class)

There are no external dependencies or build tools.

## Getting started

Run these commands from the project root. Compiled classes go to `out/`, which is ignored by Git.

**PowerShell (Windows)**

```powershell
javac -d out (Get-ChildItem -Recurse -Filter *.java src).FullName
java -cp out Main
```

**Bash (Linux, macOS, Git Bash)**

```bash
javac -d out $(find src -name "*.java")
java -cp out Main
```

The main class is `Main`, not `hogwarts.Main`, because `Main.java` does not declare a package. Running `java src/hogwarts/Main.java` directly does not work: compile all the files first, as shown above.

## Example output

The program prints the map and a movement report at each step, then the final result and the encounter history.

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

The simulation is configured in [`src/hogwarts/Main.java`](src/hogwarts/Main.java):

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
- Each tile a student attempts to walk outside their own SafeZone costs 1 point.
- Below 20 points, a student heads back to their SafeZone.
- Inside their SafeZone, a student recovers 25 points per turn until full.
- At 0 points, a student is petrified: they lose their messages and become a permanent obstacle.

### Encounters

A student stops when their path is blocked by another active student. The outcome depends on who they meet:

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
- If `maxSteps` is reached first, no house wins and the highest score is reported.

## Project structure

```text
src/hogwarts/
├── Main.java                 Entry point and configuration
├── environment/              Map, SafeZone, Tile
├── livingBeings/             LivingBeing base class, House, AgentState
│   ├── alliances/            OrderOfThePhoenix, DarkAlliance
│   ├── houses/               Student classes, one per house
│   └── masters/              Master interface and its four singletons
├── simulation/               Simulation loop, setup, results, display,
│   │                         Encounter, SpellBook
│   └── enums/                Direction, DuelSpell
└── utils/                    RandomGenerator
```

## Documentation

The class, state and activity diagrams made to design the project are available in [`docs/diagrams.md`](docs/diagrams.md).

## Contributors

- Delia Fragă
- Borshon Alfred Gomes
- Steve-Marley Somo Toche
- tinaafriyie
