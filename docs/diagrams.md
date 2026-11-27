# UML diagrams

All diagrams match the final code. The class diagrams were checked member by member against the compiled classes (`javap -p`).

- [Class diagram: simulation model](#class-diagram-simulation-model)
- [Class diagram: Swing window](#class-diagram-swing-window)
- [State diagram](#state-diagram)
- [Activity diagram](#activity-diagram)

Notation used in the class diagrams: visibility `+` public, `#` protected, `-` private, `~` package-private. Static members end with `$` and abstract methods with `*`. Compiler-generated members (enum `values()`/`valueOf()`, record `equals()`/`hashCode()`/`toString()`, lambdas) are left out.

## Class diagram: simulation model

Classes of the simulation (packages `environment`, `livingBeings`, `simulation`, `utils` and the `Main` entry point) with all their attributes and methods.

The three object concepts and the design pattern can be read on this diagram:

- **Encapsulation**: every attribute is private, and the state is reached through getters or through behaviour methods (`move`, `meet`, `collectMessages`). The `Tile` and `SafeZone` setters are package-private, so only `Map` can change the terrain.
- **Inheritance**: `LivingBeing` → alliance (`OrderOfThePhoenix`, `DarkAlliance`) → house (`Gryffindor`, `Hufflepuff`, `Ravenclaw`, `Slytherin`) → Master.
- **Polymorphism**: `Simulation.step()` calls the abstract `move(Map)` on every `LivingBeing`. Each house overrides it with its own movement rule, and each Master overrides it again to stay still. `isAllyOf()` is resolved by the alliance class.
- **Singleton**: the four classes `MasterGryffindor`, `MasterHufflepuff`, `MasterRavenclaw` and `MasterSlytherin` have a private constructor and a static `getInstance()`.
- **Strategy** (bonus, second design pattern): a student asks its `HomingStrategy` for the way home; `DirectHoming` and `ShortestPathHoming` can be swapped without changing `LivingBeing` or `Simulation`.
- **Random events** (bonus): `RandomEvent.happen()` is abstract and implemented differently by `Meteor` and `Virus`.
- **3D world** (bonus): each `Tile` has a level, and the `stairs` association links two tiles one above the other. `Map` holds the floors, and `ShortestPathHoming` searches them all.
- **Static attributes**: `LivingBeing.totalCount` and the `count` of each house give the number of instances, which is printed at each step.

```mermaid
classDiagram
    %% Hogwarts simulation - UML class diagram of the simulation model
    class Main {
        ~main(String[]) void
        ~usage() void
    }
    class Simulation {
        +List~String~ DEFAULT_MESSAGES$
        -double OBSTACLE_RATIO$
        -Map map
        -List~LivingBeing~ mobileBeings
        -int maxSteps
        -SimulationResults results
        -SimulationPrinter printer
        -SimulationIntroduction introduction
        -List~LivingBeing~ lastActingOrder
        -int currentStep
        -boolean finished
        -List~RandomEvent~ randomEvents
        -boolean randomEventsEnabled
        -List~EventOutcome~ lastRandomEvents
        +Simulation(int, int, int, int, List~String~)
        +Simulation(int, int, int, int, int, List~String~)
        +run() void
        +run(long) void
        -pause(long)$ void
        +displayIntroduction() void
        +displayInitialState() void
        +step() void
        +isFinished() boolean
        +finish() void
        +getCurrentStep() int
        +getMaxSteps() int
        +getMap() Map
        +getMobileBeings() List~LivingBeing~
        +getLastActingOrder() List~LivingBeing~
        +getResults() SimulationResults
        +setRandomEventsEnabled(boolean) void
        +isRandomEventsEnabled() boolean
        +getLastRandomEvents() List~EventOutcome~
        +setHomingStrategy(HomingStrategy) void
        +getHomingStrategyName() String
        +countPetrified() int
    }
    class SimulationStatistics {
        +int MAP_SIZE$
        +int STUDENTS_PER_HOUSE$
        +int MAX_STEPS$
        -int games
        -long firstSeed
        -boolean randomEvents
        -int levels
        +SimulationStatistics(int, long, boolean)
        +SimulationStatistics(int, long, boolean, int)
        +run() void
        -play(HomingStrategy) Summary
    }
    class Summary["SimulationStatistics.Summary"] {
        -String name
        -int[] wins
        -int draws
        -int games
        -int targetReached
        -long stepsToTarget
        -long bestScores
        -long allScores
        -long petrified
        -Summary(String)
        -add(Simulation) void
        -print() void
    }
    class RandomEvent {
        <<abstract>>
        -double probability
        #RandomEvent(double)
        +tryToHappen(Map, List~LivingBeing~) EventOutcome
        #happen(Map, List~LivingBeing~)* EventOutcome
        +getProbability() double
    }
    class Meteor {
        +double DEFAULT_PROBABILITY$
        +Meteor()
        #happen(Map, List~LivingBeing~) EventOutcome
    }
    class Virus {
        +double DEFAULT_PROBABILITY$
        +Virus()
        #happen(Map, List~LivingBeing~) EventOutcome
    }
    class EventOutcome {
        <<record>>
        -OutcomeKind kind
        -Tile tile
        -LivingBeing victim
        -boolean newObstacle
        -String description
        +kind() OutcomeKind
        +tile() Tile
        +victim() LivingBeing
        +newObstacle() boolean
        +description() String
        +toString() String
    }
    class OutcomeKind["EventOutcome.Kind"] {
        <<enumeration>>
        METEOR
        VIRUS
    }
    class HomingStrategy {
        <<interface>>
        +planRoute(LivingBeing, Map, Direction[], int)* List~Direction~
        +getName()* String
    }
    class DirectHoming {
        +planRoute(LivingBeing, Map, Direction[], int) List~Direction~
        +getName() String
    }
    class ShortestPathHoming {
        -HomingStrategy fallback
        +planRoute(LivingBeing, Map, Direction[], int) List~Direction~
        +getName() String
    }
    class SimulationSetup {
        <<utility>>
        -SimulationSetup()
        +resetWorld()$ void
        +initialize(Map, List~LivingBeing~, int, List~String~)$ int
        -placeMasters(Map)$ void
        -createStudents(Map, List~LivingBeing~, int)$ void
        -createStudent(House, int)$ LivingBeing
        -distributeMessages(List~LivingBeing~, Set~String~)$ void
    }
    class SimulationResults {
        -int totalMessages
        -List~MasterEntry~ masters
        +SimulationResults(int)
        +hasWinner() boolean
        +getScore(House) int
        +getTotalMessages() int
        +getScoreLines() List~String~
        +getHighestScoringHouses() List~String~
        +getWinningHouses() List~String~
    }
    class MasterEntry {
        <<record>>
        -String houseName
        -Master master
        -MasterEntry(String, Master)
        +houseName() String
        +master() Master
    }
    class SimulationPrinter {
        -List~String~ encounterHistory
        +SimulationPrinter()
        +displayInitialState(Map, List~LivingBeing~, SimulationResults) void
        +displayStep(int, Map, List~LivingBeing~, SimulationResults) void
        -displayInstanceCounts() void
        -displayStepEncounters(int) void
        -displayMobileBeings(List~LivingBeing~) void
        -displayScores(SimulationResults) void
        -displayEncounters() void
        +displayMovementReportHeader(int) void
        +displayMovementReport(LivingBeing, int, int, int, int, int, int) void
        +displayRandomEvents(int, List~?~) void
        +displayResult(SimulationResults) void
    }
    class SimulationIntroduction {
        +SimulationIntroduction()
        +display() void
    }
    class Encounter {
        <<utility>>
        +int MAX_EXCHANGE$
        +int MAX_STOLEN$
        -List~String~ log$
        -List~EncounterEvent~ events$
        -DuelSpell lastSpellA$
        -DuelSpell lastSpellB$
        -Encounter()
        +meet(LivingBeing, LivingBeing)$ void
        -shareEverything(LivingBeing, LivingBeing)$ void
        -exchangeSome(LivingBeing, LivingBeing)$ void
        -confront(LivingBeing, LivingBeing)$ void
        -duel(LivingBeing, LivingBeing)$ LivingBeing
        +deliverToMaster(LivingBeing, Master)$ void
        -event(Type, LivingBeing, LivingBeing, LivingBeing, DuelSpell, DuelSpell)$ EncounterEvent
        -isInAnySafeZone(LivingBeing)$ boolean
        -tag(LivingBeing)$ String
        +getLog()$ List~String~
        +getEvents()$ List~EncounterEvent~
        +clearLog()$ void
    }
    class EncounterEvent {
        <<record>>
        -Type type
        -LivingBeing a
        -LivingBeing b
        -LivingBeing winner
        -DuelSpell spellA
        -DuelSpell spellB
        -Tile at
        -int pathIndex
        +EncounterEvent(Type, LivingBeing, LivingBeing, LivingBeing, DuelSpell, DuelSpell, Tile, int)
        +loser() LivingBeing
        +type() Type
        +a() LivingBeing
        +b() LivingBeing
        +winner() LivingBeing
        +spellA() DuelSpell
        +spellB() DuelSpell
        +at() Tile
        +pathIndex() int
    }
    class EncounterType["EncounterEvent.Type"] {
        <<enumeration>>
        UNION
        EXCHANGE
        DUEL
        NO_DUEL_SAFEZONE
        DELIVERY
    }
    class SpellBook {
        -int INITIAL_CAPACITY$
        -String[] spells
        -int size
        +SpellBook()
        +add(String) boolean
        +contains(String) boolean
        +size() int
        +clear() void
        +toArray() String[]
        +copyAllFrom(SpellBook) int
        +copyRandomFrom(SpellBook, int) String[]
        +stealRandomFrom(SpellBook, int) String[]
        -pickMissing(SpellBook, int) List~String~
        -remove(String) boolean
        +toString() String
    }
    class Map {
        +int MIN_SIZE$
        +int MAX_LEVELS$
        +int STAIRS_PER_FLOOR$
        -int MAX_OBSTACLE_ATTEMPTS$
        +String LEGEND$
        +String STAIRS_LEGEND$
        -int width
        -int height
        -int levels
        -Tile[][][] tiles
        -SafeZone[] safeZones
        +Map(int, int)
        +Map(int, int, int)
        +Map(int, int, int, int)
        +Map(int, int, int, int, int)
        -createSafeZones(int, int) void
        -addSafeZone(SafeZone, Tile) void
        -placeStairs() void
        -canHoldStairs(Tile) boolean
        +placeObstacles(double) void
        +addObstacle(Tile) ObstacleResult
        -clearObstacles() void
        -canHoldObstacle(Tile) boolean
        -checkObstacle(Tile) ObstacleResult
        -allSafeZonesConnected() boolean
        -touchesReachedField(SafeZone, boolean[][]) boolean
        +getTile(int, int) Tile
        +getTile(int, int, int) Tile
        +getAllTiles() List~Tile~
        +getNeighbours(Tile) Tile[]
        +getNextTile(Tile, Direction) Tile
        +directionToSafeZone(LivingBeing) Direction
        -nearestStairsDown(Tile) Tile
        +canEnter(LivingBeing, Tile) boolean
        +moveBeing(LivingBeing, Tile) void
        +placeInSafeZone(LivingBeing) Tile
        +getFreeTiles(SafeZone) List~Tile~
        +getWidth() int
        +getHeight() int
        +getLevels() int
        +getSafeZone(House) SafeZone
        +getSafeZones() SafeZone[]
        +render() String
        -symbolOf(Tile) String
        +letterOf(House)$ char
        -directionOf(int, int)$ Direction
        -clamp(int, int, int)$ int
        +toString() String
    }
    class ObstacleResult["Map.ObstacleResult"] {
        <<enumeration>>
        ADDED
        OCCUPIED
        IN_SAFEZONE
        NEXT_TO_SAFEZONE
        ON_STAIRS
        NEXT_TO_STAIRS
        CUTS_MAP
        +getReason() String
    }
    class Tile {
        -int x
        -int y
        -int level
        -boolean hasObstacle
        -LivingBeing occupant
        -SafeZone safeZone
        -Tile stairs
        +Tile(int, int)
        +Tile(int, int, int)
        +getOccupant() LivingBeing
        +isFree() boolean
        +isBlocked() boolean
        +isNextTo(Tile) boolean
        +isInSafeZone() boolean
        +getX() int
        +getY() int
        +getLevel() int
        +getStairs() Tile
        +hasStairs() boolean
        +hasObstacle() boolean
        +getSafeZone() SafeZone
        ~setOccupant(LivingBeing) void
        ~setObstacle(boolean) void
        ~setSafeZone(SafeZone) void
        ~setStairs(Tile) void
        +toString() String
    }
    class SafeZone {
        -House owner
        -int left
        -int top
        -int width
        -int height
        -Tile masterTile
        +SafeZone(House, int, int, int, int)
        +contains(Tile) boolean
        +isAccessibleTo(LivingBeing) boolean
        +getOwner() House
        +getLeft() int
        +getTop() int
        +getWidth() int
        +getHeight() int
        +getMasterTile() Tile
        ~setMasterTile(Tile) void
        +toString() String
    }
    class LivingBeing {
        <<abstract>>
        -int totalCount$
        -int MAX_ENERGY$
        -int RECOVERY_PER_ACTION$
        -int COST_PER_TILE$
        -double TIRED_RATIO$
        -String name
        -Tile tile
        -SpellBook messages
        -int energyPoints
        -int maxEnergyPoints
        -Direction lastDirection
        -boolean lastMoveBlocked
        -AgentState state
        -String lastTurnReason
        -int lastTurnTilesMoved
        -List~Tile~ lastPath
        -HomingStrategy homingStrategy
        -Direction[] movementDirections
        #LivingBeing(String)
        +move(Map)* void
        +isAllyOf(LivingBeing)* boolean
        +getHouse()* House
        #getMaster()* Master
        #takeTurn(Map, Direction[], int) void
        -walk(Map, List~Direction~) void
        -noteStairs() void
        -startPath() void
        -stopWalking(String, int) void
        -rest() void
        -isInOwnSafeZone() boolean
        -deliverToMaster() void
        -randomAllowed(Direction[]) Direction
        +candidateDirections(Direction[]) List~Direction~
        -consumeEnergy(int) void
        -recoverEnergy(int) void
        -isTired() boolean
        -becomeObstacle() void
        +strike() void
        +getHomingStrategy() HomingStrategy
        +setHomingStrategy(HomingStrategy) void
        +previewRouteHome(Map) List~Tile~
        +isActive() boolean
        +getMessages() SpellBook
        +getTile() Tile
        +setTile(Tile) void
        +getName() String
        +getEnergyPoints() int
        +getMaxEnergyPoints() int
        +getState() AgentState
        +getLastDirection() Direction
        +getLastTurnReason() String
        +getLastTurnTilesMoved() int
        +getLastPath() List~Tile~
        +describe() String
        +getTotalCount()$ int
        +resetTotalCount(int)$ void
    }
    class OrderOfThePhoenix {
        <<abstract>>
        #OrderOfThePhoenix(String)
        +isAllyOf(LivingBeing) boolean
    }
    class DarkAlliance {
        <<abstract>>
        #DarkAlliance(String)
        +isAllyOf(LivingBeing) boolean
    }
    class Gryffindor {
        -int count$
        -Direction[] ALLOWED$
        -int MAX_STEPS$
        +Gryffindor(String)
        +move(Map) void
        +getHouse() House
        #getMaster() Master
        +getCount()$ int
        +resetCount(int)$ void
    }
    class Hufflepuff {
        -int count$
        -Direction[] ALLOWED$
        -int MAX_STEPS$
        +Hufflepuff(String)
        +move(Map) void
        +getHouse() House
        #getMaster() Master
        +getCount()$ int
        +resetCount(int)$ void
    }
    class Ravenclaw {
        -int count$
        -Direction[] ALLOWED$
        -int MAX_STEPS$
        +Ravenclaw(String)
        +move(Map) void
        +getHouse() House
        #getMaster() Master
        +getCount()$ int
        +resetCount(int)$ void
    }
    class Slytherin {
        -int count$
        -Direction[] ALLOWED$
        -int MAX_STEPS$
        +Slytherin(String)
        +move(Map) void
        +getHouse() House
        #getMaster() Master
        +getCount()$ int
        +resetCount(int)$ void
    }
    class Master {
        <<interface>>
        +getHouse()* House
        +getMessages()* SpellBook
        +setTile(Tile)* void
        +collectMessages(LivingBeing) void
        +resetForNewGame() void
        +getScore() int
        +hasAllMessages(int) boolean
    }
    class MasterGryffindor {
        <<singleton>>
        -MasterGryffindor instance$
        -MasterGryffindor()
        +getInstance()$ MasterGryffindor
        +move(Map) void
    }
    class MasterHufflepuff {
        <<singleton>>
        -MasterHufflepuff instance$
        -MasterHufflepuff()
        +getInstance()$ MasterHufflepuff
        +move(Map) void
    }
    class MasterRavenclaw {
        <<singleton>>
        -MasterRavenclaw instance$
        -MasterRavenclaw()
        +getInstance()$ MasterRavenclaw
        +move(Map) void
    }
    class MasterSlytherin {
        <<singleton>>
        -MasterSlytherin instance$
        -MasterSlytherin()
        +getInstance()$ MasterSlytherin
        +move(Map) void
    }
    class AgentState {
        <<enumeration>>
        RESTING
        EXPLORING
        GOING_HOME
        PETRIFIED
    }
    class House {
        <<enumeration>>
        GRYFFINDOR
        HUFFLEPUFF
        RAVENCLAW
        SLYTHERIN
    }
    class Direction {
        <<enumeration>>
        N
        NE
        E
        SE
        S
        SW
        W
        NW
        -int dx
        -int dy
        -Direction(int, int)
        +getDx() int
        +getDy() int
    }
    class DuelSpell {
        <<enumeration>>
        PROTEGO
        STUPEFY
        EXPELLIARMUS
        +beats(DuelSpell) boolean
    }
    class RandomGenerator {
        <<utility>>
        -Random random$
        -RandomGenerator()
        +setSeed(long)$ void
        +setRandomSeed()$ void
        +between(int, int)$ int
        +chance(double)$ boolean
        +pick(List~T~)$ T
        +shuffle(List~T~)$ void
    }
    LivingBeing <|-- OrderOfThePhoenix
    LivingBeing <|-- DarkAlliance
    OrderOfThePhoenix <|-- Gryffindor
    OrderOfThePhoenix <|-- Hufflepuff
    DarkAlliance <|-- Ravenclaw
    DarkAlliance <|-- Slytherin
    Gryffindor <|-- MasterGryffindor
    Hufflepuff <|-- MasterHufflepuff
    Ravenclaw <|-- MasterRavenclaw
    Slytherin <|-- MasterSlytherin
    Master <|.. MasterGryffindor
    Master <|.. MasterHufflepuff
    Master <|.. MasterRavenclaw
    Master <|.. MasterSlytherin
    Main ..> Simulation : creates and runs
    Main ..> SimulationStatistics : runs with --stats
    SimulationStatistics ..> Simulation : plays many games of
    SimulationStatistics *-- Summary : one per strategy
    SimulationStatistics ..> HomingStrategy : compares
    SimulationStatistics ..> RandomGenerator : seeds
    Simulation "1" *-- "2" RandomEvent : randomEvents
    RandomEvent <|-- Meteor
    RandomEvent <|-- Virus
    RandomEvent ..> RandomGenerator : draws its chance with
    Meteor ..> Map : adds obstacles to
    Map ..> ObstacleResult : addObstacle returns
    RandomEvent ..> LivingBeing : strikes
    RandomEvent ..> EventOutcome : returns
    EventOutcome --> "1" OutcomeKind : kind
    Simulation "1" o-- "*" EventOutcome : lastRandomEvents
    HomingStrategy <|.. DirectHoming
    HomingStrategy <|.. ShortestPathHoming
    ShortestPathHoming "1" *-- "1" DirectHoming : fallback
    LivingBeing "*" --> "1" HomingStrategy : homingStrategy
    HomingStrategy ..> Map : plans on
    Simulation "1" *-- "1" Map : map
    Simulation "1" o-- "4..*" LivingBeing : mobileBeings
    Simulation "1" --> "0..*" LivingBeing : lastActingOrder
    Simulation "1" *-- "1" SimulationResults : results
    Simulation "1" *-- "1" SimulationPrinter : printer
    Simulation "1" *-- "1" SimulationIntroduction : introduction
    Simulation ..> SimulationSetup : resets and initializes with
    Simulation ..> Encounter : clears the log of
    Simulation ..> RandomGenerator : shuffles with
    SimulationSetup ..> Master : resets the four singletons
    SimulationSetup ..> Map : places beings on
    SimulationSetup ..> LivingBeing : creates
    SimulationSetup ..> RandomGenerator : shuffles with
    SimulationResults "1" *-- "4" MasterEntry : masters
    MasterEntry "1" --> "1" Master : master
    SimulationPrinter ..> Encounter : reads the log of
    SimulationPrinter ..> SimulationResults : displays
    SimulationPrinter ..> Map : renders
    SimulationPrinter ..> LivingBeing : describes and counts
    Encounter "1" *-- "0..*" EncounterEvent : events
    EncounterEvent --> "1" EncounterType : type
    EncounterEvent --> "1..3" LivingBeing : a, b, winner
    EncounterEvent --> "0..2" DuelSpell : spellA, spellB
    EncounterEvent --> "0..1" Tile : at
    Map "1" *-- "*" Tile : tiles
    Tile "0..1" --> "0..1" Tile : stairs
    Map "1" *-- "4" SafeZone : safeZones
    Map ..> RandomGenerator : places obstacles with
    Tile "*" --> "0..1" SafeZone : part of
    Tile "1" --> "0..1" LivingBeing : occupant
    LivingBeing "0..1" --> "1" Tile : tile
    LivingBeing "1" --> "0..*" Tile : lastPath
    LivingBeing "1" *-- "1" SpellBook : messages
    LivingBeing --> "1" AgentState : state
    LivingBeing --> "0..1" Direction : lastDirection
    LivingBeing ..> Master : hands messages to
    LivingBeing ..> Encounter : meets
    LivingBeing ..> RandomGenerator : picks moves with
    SafeZone "1" --> "1" House : owner
    SafeZone "1" --> "1" Tile : masterTile
    Master "1" --> "1" SpellBook : messages
    Encounter ..> DuelSpell : enemies duel with
    Encounter ..> RandomGenerator : picks duel spells with
    SpellBook ..> RandomGenerator : picks spells with
    Gryffindor ..> Direction : rook, straight lines, 1-5 tiles
    Hufflepuff ..> Direction : king, any direction, 1-3 tiles
    Ravenclaw ..> Direction : queen, any direction, 1-4 tiles
    Slytherin ..> Direction : bishop, diagonals only, 1-5 tiles
```

## Class diagram: Swing window

Classes of the `gui` package, which draws the simulation in a window. The window only reads the model: it calls `Simulation.step()` and then animates what happened, using `getLastActingOrder()`, `LivingBeing.getLastPath()` and `Encounter.getEvents()`. Except for `GameWindow` and `GameController`, the members are package-private (`~`) because the classes are only used inside the package.

The buttons use the **Observer** pattern: `ControlPanel` knows only the `ControlPanel.Listener` interface, and `GameController` implements it to react to "New game", "Step", "Play / Pause", "3D view" and the turn buttons. In the 3D view, `MapPanel` uses an `IsoCamera` to project the map (bonus).

```mermaid
classDiagram
    %% Hogwarts simulation - UML class diagram of the Swing window
    class JFrame {
        <<Swing>>
    }
    class JPanel {
        <<Swing>>
    }
    class OutputStream {
        <<java.io>>
    }
    class GameWindow {
        -long serialVersionUID$
        -String TITLE$
        -GameWindow(Sprites)
        +open()$ void
        -reportMissing(List~String~)$ void
    }
    class GameController {
        -int FRAME_MS$
        -int MAP_SIZE$
        -Component parent
        -MapPanel mapPanel
        -StatusPanel statusPanel
        -LogPanel logPanel
        -Timer timer
        -ControlPanel controlPanel
        -FloorTabs floorTabs
        -LegendPanel legend
        -Simulation simulation
        -Scene scene
        -StepAnimator animator
        -long lastTickNanos
        -boolean animating
        -boolean playing
        -boolean finished
        ~GameController(Component, MapPanel, StatusPanel, LogPanel)
        ~attach(ControlPanel, FloorTabs, LegendPanel) void
        +onNewGame() void
        +onStep() void
        +onPlayPause() void
        +onViewChanged(boolean) void
        +onTurn(int) void
        -step() void
        -tick() void
        -endOfStep() void
        -endOfGame() void
        -describeOutcome(SimulationResults)$ String
        -refreshFloorTabs() void
        -refreshControls() void
        -readSeed() Long
    }
    class ControlPanel {
        -long serialVersionUID$
        -int GAP$
        -JButton newGame
        -JButton step
        -JButton play
        -JSlider speed
        -JLabel speedLabel
        -JSpinner students
        -JSpinner maxSteps
        -JTextField seed
        -JComboBox~String~ homing
        -JCheckBox events
        -JSpinner floors
        -JCheckBox view3d
        -JButton turnLeft
        -JButton turnRight
        ~ControlPanel(Listener)
        -group(String)$ JPanel
        -showTurnButtons() void
        ~setState(boolean, boolean, boolean) void
        ~getSpeed() double
        ~getStudentsPerHouse() int
        ~getMaxSteps() int
        ~getFloors() int
        ~isThreeD() boolean
        ~getSeedText() String
        ~getHomingStrategy() HomingStrategy
        ~isRandomEventsEnabled() boolean
    }
    class Listener["ControlPanel.Listener"] {
        <<interface>>
        +onNewGame()* void
        +onStep()* void
        +onPlayPause()* void
        +onViewChanged(boolean)* void
        +onTurn(int)* void
    }
    class MapPanel {
        -long serialVersionUID$
        -int PADDING$
        -double TOP_ROOM$
        -Color BACKGROUND$
        -int GROUND_PIXELS$
        -double ZONE_HEIGHT$
        -double SLAB_HEIGHT$
        -double FIGURE_ROOM$
        -double FLOOR_CLEARANCE$
        -int ZONE_ALPHA_2D$
        -int ZONE_ALPHA_3D$
        -Sprites sprites
        -Scene scene
        -int tileSize
        -int originX
        -int originY
        -int shownLevel
        -int zoneAlpha
        -boolean flatGround
        -IsoCamera camera
        -boolean threeD
        -List~Standing~ lastStanding
        ~MapPanel(Sprites)
        ~setScene(Scene) void
        ~setShownLevel(int) void
        ~setThreeD(boolean) void
        ~isThreeD() boolean
        ~turn(int) void
        #paintComponent(Graphics) void
        -screenX(double) int
        -screenY(double) int
        -drawTerrain(Graphics2D, Map, int) void
        -stairLabel(Map, Tile)$ String
        ~paintStairs(Graphics2D, int, int, int, boolean, String)$ void
        -drawZones(Graphics2D, Map) void
        -drawObstacles(Graphics2D, Map, int) void
        -drawRoutesHome(Graphics2D, Map, int) void
        -paintRock(Graphics2D, int, int, int, boolean) void
        ~paintCrater(Graphics2D, int, int, int)$ void
        -collectFigures(Map) List~Figure~
        -drawFigures(Graphics2D, Map, int) void
        -drawFigure(Graphics2D, Figure, int, int, Facing) void
        -currentFrame(LivingBeing, BeingView, Facing) BufferedImage
        -paintFallbackCircle(Graphics2D, int, int, Color) void
        -paintEnergyBar(Graphics2D, LivingBeing, int, int) void
        -paintMessageCount(Graphics2D, int, int, int) void
        ~paintBadge(Graphics2D, String, Color, Color, Color, int, int, int)$ void
        ~paintEnvelope(Graphics2D, int, int, int)$ void
        -drawEffects(Graphics2D, int) void
        -paintTarget(Graphics2D, int, int, double, double) void
        -paintMeteor(Graphics2D, int, int) void
        -paintVirus(Graphics2D, int, int, double) void
        -paintBubble(Graphics2D, String, int, int) void
        -paint3D(Graphics2D, Map) void
        -paintShadow(Graphics2D, Map) void
        -drawRim(Graphics2D, Map, double) void
        -drawFloorName(Graphics2D, Map, int, double) void
        -drawStanding(Graphics2D, Standing, double) void
        -floorRise(Map)$ double
        -drawGroundImage(Graphics2D, BufferedImage, double, Rectangle) void
        -drawLadder(Graphics2D, Tile, double) void
        -paintGround(Map, int) BufferedImage
        -drawRaisedZone(Graphics2D, SafeZone, BufferedImage) void
        -drawBox(Graphics2D, double, double, double, double, double, double, Color) void
        -heightAt(Map, double, double, double) double
        -groundPoint(double, double, double) Point2D.Double
        -collectStanding(Map, double) List~Standing~
        +getToolTipText(MouseEvent) String
    }
    class Figure["MapPanel.Figure"] {
        <<record>>
        -LivingBeing being
        -BeingView view
        -double y
        -Figure(LivingBeing, BeingView, double)
        +being() LivingBeing
        +view() BeingView
        +y() double
    }
    class Standing["MapPanel.Standing"] {
        <<record>>
        -double level
        -double depth
        -Figure figure
        -Tile rock
        -Tile ladder
        -int px
        -int py
        -Facing facing
    }
    class IsoCamera {
        ~double TILT$
        ~double HEIGHT$
        -int quarterTurns
        -int mapWidth
        -int mapHeight
        -double half
        -double originX
        -double originY
        ~turn(int) void
        ~getQuarterTurns() int
        ~layout(int, int, int, int, int, double, double) void
        ~getHalf() double
        -turnedWidth() int
        -turnedHeight() int
        -turnTransform() AffineTransform
        -projection() AffineTransform
        ~groundTransform() AffineTransform
        ~toScreen(double, double, double) Point2D.Double
        ~toGround(double, double) Point2D.Double
        ~onScreen(Facing) Facing
    }
    class LegendPanel {
        -long serialVersionUID$
        -int ICON$
        -int ROW_HEIGHT$
        -int MARGIN$
        -int GAP$
        -Sprites sprites
        -boolean showCrater
        -boolean showVirus
        -boolean showStairs
        -int rows
        ~LegendPanel(Sprites)
        ~update(Scene) void
        -items() List~Item~
        -paintRock(Graphics2D, int, int) void
        #paintComponent(Graphics) void
    }
    class FloorTabs {
        -long serialVersionUID$
        -IntConsumer onSelect
        -List~JToggleButton~ tabs
        -int selected
        ~FloorTabs(IntConsumer)
        ~getSelected() int
        ~setLevels(int) void
        ~setCounts(int[]) void
        -name(int)$ String
    }
    class StatusPanel {
        -long serialVersionUID$
        -JLabel stepLabel
        -EnumMap~House, JLabel~ scoreLabels
        -JLabel resultLabel
        -JLabel bonusLabel
        -JLabel eventLabel
        -String lastEvent
        ~StatusPanel()
        ~update(Simulation) void
        ~setResult(String) void
    }
    class LogPanel {
        -long serialVersionUID$
        -int MAX_CHARS$
        -int KEEP_CHARS$
        -JTextArea area
        -JCheckBox showMap
        ~LogPanel()
        ~append(String) void
        ~appendHighlighted(String) void
        ~clear() void
        -appendNow(String, boolean) void
        -trim() void
        -isMapLine(String) boolean
    }
    class ConsoleCapture {
        -PrintStream original
        -Consumer~String~ listener
        -ByteArrayOutputStream line
        -ConsoleCapture(PrintStream, Consumer~String~)
        ~install(Consumer~String~)$ void
        +write(int) void
        +flush() void
        -sendLine() void
    }
    class Scene {
        -Simulation simulation
        -IdentityHashMap~LivingBeing, BeingView~ views
        -List~BeingView~ viewList
        -List~Effect~ effects
        -Set~Tile~ hiddenObstacles
        -Set~Tile~ craters
        -boolean showingRoutes
        -boolean virusSeen
        ~Scene(Simulation)
        ~snapToModel() void
        ~getSimulation() Simulation
        ~viewOf(LivingBeing) BeingView
        ~getViews() List~BeingView~
        ~getEffects() List~Effect~
        ~getHiddenObstacles() Set~Tile~
        ~getCraters() Set~Tile~
        ~isVirusSeen() boolean
        ~setVirusSeen(boolean) void
        ~isShowingRoutes() boolean
        ~setShowingRoutes(boolean) void
    }
    class BeingView {
        -LivingBeing being
        -double x
        -double y
        -double level
        -Facing facing
        -Pose pose
        -double poseTime
        -boolean petrified
        ~BeingView(LivingBeing)
        ~snapToModel() void
        ~faceLastDirection() void
        ~play(Pose) void
        ~getBeing() LivingBeing
        ~getX() double
        ~getY() double
        ~setPosition(double, double) void
        ~getLevel() double
        ~setLevel(double) void
        ~getFacing() Facing
        ~setFacing(Facing) void
        ~getPose() Pose
        ~getPoseTime() double
        ~setPoseTime(double) void
        ~isPetrified() boolean
        ~setPetrified(boolean) void
    }
    class Pose["BeingView.Pose"] {
        <<enumeration>>
        IDLE
        WALK
        CAST
        HURT
    }
    class Effect {
        -Kind kind
        -double fromX
        -double fromY
        -double toX
        -double toY
        -String text
        -Color color
        -double progress
        -double level
        -Effect(Kind, double, double, double, double, String, Color)
        ~envelope(double, double, double, double)$ Effect
        ~flash(double, double, Color)$ Effect
        ~bubble(double, double, String)$ Effect
        ~meteor(double, double)$ Effect
        ~virus(double, double)$ Effect
        ~getKind() Kind
        ~getX() double
        ~getY() double
        ~getText() String
        ~getColor() Color
        ~getTargetX() double
        ~getTargetY() double
        ~onLevel(double) Effect
        ~getLevel() double
        ~getProgress() double
        ~setProgress(double) void
    }
    class Kind["Effect.Kind"] {
        <<enumeration>>
        ENVELOPE
        FLASH
        BUBBLE
        METEOR
        VIRUS
    }
    class StepAnimator {
        -double TILE_MS$
        -double WALK_FRAME_MS$
        -double ACTION_FRAME_MS$
        -double CAST_MS$
        -double HURT_MS$
        -double LINK_MS$
        -double BUBBLE_MS$
        -double FALL_MS$
        -double IMPACT_MS$
        -Scene scene
        -Deque~Stage~ stages
        -double elapsed
        -boolean started
        ~StepAnimator(Scene)
        ~start() void
        -planWalk(BeingView, List~Tile~) void
        -planEvent(EncounterEvent) void
        -planUnion(EncounterEvent) void
        -planExchange(EncounterEvent) void
        -planDelivery(EncounterEvent) void
        -planBubble(EncounterEvent) void
        -planDuel(EncounterEvent) void
        -planPetrification(BeingView) void
        -planRandomEvent(EventOutcome) void
        -effectStage(double, Supplier~List~Effect~~) Stage
        -centreOf(LivingBeing) double[]
        -play(BeingView, Pose)$ void
        -time(BeingView, double)$ void
        -idle(BeingView)$ void
        -spellName(DuelSpell)$ String
        ~isDone() boolean
        ~tick(double) void
        ~walkFrameMillis()$ double
        ~actionFrameMillis()$ double
    }
    class Stage["StepAnimator.Stage"] {
        <<record>>
        -double duration
        -Runnable onStart
        -DoubleConsumer onProgress
        -Runnable onEnd
        -Stage(double, Runnable, DoubleConsumer, Runnable)
        +duration() double
        +onStart() Runnable
        +onProgress() DoubleConsumer
        +onEnd() Runnable
    }
    class Sprites {
        ~int FRAME$
        -Anchor DEFAULT_ANCHOR$
        -HashMap~String, BufferedImage[]~ strips
        -HashMap~String, BufferedImage~ statues
        -HashMap~String, Anchor~ anchors
        -List~String~ missing
        -List~String~ searched
        -Path assetsDir
        -BufferedImage grass
        -BufferedImage stone
        -BufferedImage rock
        -Sprites()
        ~load()$ Sprites
        -findAssetsDir() Path
        -readTile(String) BufferedImage
        -readStrip(House, boolean, Clip) BufferedImage[]
        -readImage(Path) BufferedImage
        ~frames(House, boolean, Clip) BufferedImage[]
        ~anchor(House, boolean) Anchor
        ~statue(House) BufferedImage
        ~grass() BufferedImage
        ~stone() BufferedImage
        ~rock() BufferedImage
        ~getMissing() List~String~
        -key(House, boolean, Clip)$ String
        -measureAnchor(House, boolean) Anchor
        -visibleBox(BufferedImage)$ int[]
        -trim(BufferedImage)$ BufferedImage
        -toGrey(BufferedImage)$ BufferedImage
    }
    class Anchor["Sprites.Anchor"] {
        <<record>>
        -int centerX
        -int feetY
        ~Anchor(int, int)
        +centerX() int
        +feetY() int
    }
    class Clip["Sprites.Clip"] {
        <<enumeration>>
        WALK_DOWN
        WALK_UP
        WALK_LEFT
        WALK_RIGHT
        CAST
        HURT
        -String suffix
        -Clip(String)
        ~walk(Facing)$ Clip
    }
    class Facing {
        <<enumeration>>
        DOWN
        UP
        LEFT
        RIGHT
        ~of(Direction)$ Facing
        ~between(Tile, Tile)$ Facing
        -of(int, int)$ Facing
    }
    class HouseColors {
        <<utility>>
        -Color GRYFFINDOR$
        -Color HUFFLEPUFF$
        -Color RAVENCLAW$
        -Color SLYTHERIN$
        -HouseColors()
        ~of(House)$ Color
        ~textOn(House)$ Color
        ~nameOf(House)$ String
    }
    class Simulation {
        <<model>>
    }
    class Encounter {
        <<model>>
    }
    class EncounterEvent {
        <<model>>
    }
    class LivingBeing {
        <<model>>
    }
    class RandomGenerator {
        <<model>>
    }
    class HomingStrategy {
        <<model>>
    }
    class EventOutcome {
        <<model>>
    }
    JFrame <|-- GameWindow
    ControlPanel ..> HomingStrategy : creates the chosen
    JPanel <|-- ControlPanel
    JPanel <|-- MapPanel
    JPanel <|-- LegendPanel
    JPanel <|-- FloorTabs
    JPanel <|-- StatusPanel
    JPanel <|-- LogPanel
    OutputStream <|-- ConsoleCapture
    Listener <|.. GameController
    GameWindow *-- "1" ControlPanel
    GameWindow *-- "1" MapPanel
    GameWindow *-- "1" LegendPanel
    GameWindow *-- "1" FloorTabs
    GameWindow *-- "1" StatusPanel
    GameWindow *-- "1" LogPanel
    GameWindow *-- "1" GameController
    GameWindow ..> ConsoleCapture : redirects System.out with
    GameWindow ..> Sprites : loads
    ControlPanel "1" --> "1" Listener : notifies
    GameController "1" --> "1" Simulation : simulation
    GameController "1" --> "1" Scene : scene
    GameController "1" --> "0..1" StepAnimator : animator
    GameController --> MapPanel
    GameController --> StatusPanel
    GameController --> LogPanel
    GameController --> ControlPanel
    GameController --> FloorTabs
    GameController --> LegendPanel
    GameController ..> RandomGenerator : sets the seed of
    ConsoleCapture ..> LogPanel : sends lines to
    MapPanel "1" --> "1" Scene : scene
    MapPanel "1" --> "1" Sprites : sprites
    MapPanel ..> Figure : sorts by depth
    MapPanel "1" *-- "1" IsoCamera : camera
    MapPanel ..> Standing : sorts by depth in 3D
    IsoCamera ..> Facing : turns
    MapPanel ..> HouseColors
    LegendPanel --> "1" Sprites : sprites
    StatusPanel ..> Simulation : reads scores of
    StatusPanel ..> HouseColors
    Scene "1" --> "1" Simulation : simulation
    Scene "1" *-- "*" BeingView : views
    Scene "1" *-- "*" Effect : effects
    BeingView "1" --> "1" LivingBeing : being
    BeingView --> "1" Facing : facing
    BeingView --> "1" Pose : pose
    Effect --> "1" Kind : kind
    StepAnimator "1" --> "1" Scene : scene
    StepAnimator "1" *-- "*" Stage : stages
    StepAnimator ..> Encounter : reads the events of
    StepAnimator ..> EncounterEvent : animates
    StepAnimator ..> Effect : creates
    StepAnimator ..> EventOutcome : animates
    MapPanel ..> LivingBeing : draws the way home of
    Sprites *-- "*" Anchor : anchors
    Sprites ..> Clip
    Clip ..> Facing
```

## State diagram

Life cycle of a mobile student, as coded in `LivingBeing.takeTurn()` and `walk()`. The substates of `ACTIVE` are the values of the `AgentState` enumeration. Labels follow the UML notation `event [guard] / action`. Masters never change state: their `move()` does nothing.

```mermaid
stateDiagram-v2
    [*] --> ACTIVE : studentCreated (EP = 100)
    state ACTIVE {
        [*] --> RESTING
        RESTING --> RESTING : move [EP < 100] / recoverEP (+25, max 100)
        RESTING --> EXPLORING : move [EP == 100]
        EXPLORING --> EXPLORING : move [EP >= 20] / randomMovement
        EXPLORING --> EXPLORING : encounter / exchangeMessages
        EXPLORING --> GOING_HOME : move [EP < 20] / planRouteHome
        GOING_HOME --> GOING_HOME : move [outside own SafeZone] / followRoute
        GOING_HOME --> GOING_HOME : encounter / exchangeMessages
        GOING_HOME --> RESTING : enterOwnSafeZone / deliverToMaster
        EXPLORING --> RESTING : enterOwnSafeZone [EP < 100] / deliverToMaster
    }
    ACTIVE --> PETRIFIED : energyConsumed [EP == 0] / loseMessages
    ACTIVE --> PETRIFIED : struckByMeteorOrVirus [outside SafeZone] / loseMessages
    PETRIFIED --> [*] : becomeObstacle
    note right of RESTING
        Recovery: +25 EP per turn.
        Maximum EP: 100.
        Messages copied to the Master.
    end note
    note right of EXPLORING
        Movement costs 1 EP per tile.
        Threshold for going home: 20 EP.
        Stairs: change floor in the same step.
        Stairs, active student at the other end: stop and meet him.
    end note
```

[View as an image](images/state-diagram.png)

## Activity diagram

Flow of a simulation, from initialization to the final result, as coded in `Simulation` (constructor, `run()`, `step()`, `finish()`) and `LivingBeing.takeTurn()`. Decisions are diamonds with guards in brackets, and the merge node "Continue with next student" closes the loop over the students.

```mermaid
flowchart TD
    %% =========================================================
    %% START / INITIALIZATION (Simulation constructor)
    %% =========================================================
    START((Start))
    INIT["Initialize simulation (reset Masters and counters)"]
    INIT_MAP["Initialize map (1 to 3 floors)"]
    INIT_SAFEZONES["Initialize four SafeZones on the ground floor"]
    PLACE_STAIRS["Place stairs between the floors"]
    GENERATE_OBSTACLES["Generate random obstacles"]
    INIT_MASTERS["Initialize four Masters"]
    INIT_AGENTS["Initialize students in their SafeZones"]
    INIT_MESSAGES["Distribute initial messages"]
    START_SIM["Start simulation"]
    %% =========================================================
    %% MAIN SIMULATION LOOP (Simulation.step)
    %% =========================================================
    END_CONDITION{"End condition reached?"}
    INCREMENT_STEP["Increment currentStep"]
    SHUFFLE["Shuffle students"]
    SELECT_AGENT["Select next student"]
    MORE_AGENTS{"Another student to process?"}
    ACTIVE{"Student is still active?"}
    %% =========================================================
    %% MOVEMENT (polymorphic move, LivingBeing.takeTurn)
    %% =========================================================
    TIRED{"EP < 20?"}
    HOMING["Plan the way home with the HomingStrategy (shortest path or direct)"]
    RANDOM_DIR["Choose a random allowed direction"]
    WALK["Walk tile by tile: -1 EP per tile outside own SafeZone"]
    STAIRS{"Stepped on stairs?"}
    CHANGE_FLOOR["Go to the other floor (if an active student stands at the other end, stay on the stairs and meet him)"]
    %% =========================================================
    %% ENCOUNTER (Encounter.meet)
    %% =========================================================
    ENCOUNTER{"Encounter occurred during path?"}
    SAME_POPULATION{"Same house?"}
    UNION_MESSAGES["Union knowledge of both students"]
    SAME_ALLIANCE{"Same alliance?"}
    EXCHANGE_MESSAGES["Exchange 1 to 3 random messages"]
    IN_SAFEZONE{"Either one in a SafeZone?"}
    CONFRONT["Duel: winner takes 1 to 3 messages"]
    %% =========================================================
    %% MASTER TRANSFER AND ENERGY
    %% =========================================================
    NEAR_MASTER{"Inside own SafeZone?"}
    TRANSFER_MESSAGES["Transfer messages to own Master"]
    EP_ZERO{"EP == 0?"}
    PETRIFY["Become an obstacle and lose all messages"]
    NEXT_AGENT["Continue with next student"]
    %% =========================================================
    %% END OF TIME STEP
    %% =========================================================
    RANDOM_EVENT{"Random event? (meteorite 5%, virus 1%)"}
    STRIKE["Petrify the student hit, or add an obstacle"]
    DISPLAY_STEP["Display movements, map, scores and encounters"]
    ALL_MESSAGES["A Master has collected all distinct messages"]
    MAX_STEPS["Maximum number of steps reached"]
    DETERMINE_WINNER["Determine winning house or draw"]
    DISPLAY_RESULT["Display final simulation result"]
    END((End))
    %% =========================================================
    %% INITIALIZATION FLOW
    %% =========================================================
    START --> INIT
    INIT --> INIT_MAP
    INIT_MAP --> INIT_SAFEZONES
    INIT_SAFEZONES --> PLACE_STAIRS
    PLACE_STAIRS --> GENERATE_OBSTACLES
    GENERATE_OBSTACLES --> INIT_MASTERS
    INIT_MASTERS --> INIT_AGENTS
    INIT_AGENTS --> INIT_MESSAGES
    INIT_MESSAGES --> START_SIM
    START_SIM --> END_CONDITION
    %% =========================================================
    %% MAIN SIMULATION LOOP
    %% =========================================================
    END_CONDITION -->|"[otherwise]"| INCREMENT_STEP
    INCREMENT_STEP --> SHUFFLE
    SHUFFLE --> SELECT_AGENT
    SELECT_AGENT --> MORE_AGENTS
    MORE_AGENTS -->|"[yes]"| ACTIVE
    MORE_AGENTS -->|"[no]"| RANDOM_EVENT
    %% =========================================================
    %% STUDENT PROCESSING
    %% =========================================================
    ACTIVE -->|"[no]"| NEXT_AGENT
    ACTIVE -->|"[yes]"| TIRED
    TIRED -->|"[yes]"| HOMING
    TIRED -->|"[no]"| RANDOM_DIR
    HOMING --> WALK
    RANDOM_DIR --> WALK
    WALK --> STAIRS
    STAIRS -->|"[yes]"| CHANGE_FLOOR
    STAIRS -->|"[no]"| ENCOUNTER
    CHANGE_FLOOR --> ENCOUNTER
    %% =========================================================
    %% ENCOUNTER LOGIC
    %% =========================================================
    ENCOUNTER -->|"[yes]"| SAME_POPULATION
    ENCOUNTER -->|"[no]"| NEAR_MASTER
    SAME_POPULATION -->|"[yes]"| UNION_MESSAGES
    SAME_POPULATION -->|"[no]"| SAME_ALLIANCE
    SAME_ALLIANCE -->|"[yes]"| EXCHANGE_MESSAGES
    SAME_ALLIANCE -->|"[no]"| IN_SAFEZONE
    IN_SAFEZONE -->|"[no]"| CONFRONT
    IN_SAFEZONE -->|"[yes]"| NEAR_MASTER
    UNION_MESSAGES --> NEAR_MASTER
    EXCHANGE_MESSAGES --> NEAR_MASTER
    CONFRONT --> NEAR_MASTER
    %% =========================================================
    %% MASTER TRANSFER AND ENERGY
    %% =========================================================
    NEAR_MASTER -->|"[yes]"| TRANSFER_MESSAGES
    NEAR_MASTER -->|"[no]"| EP_ZERO
    TRANSFER_MESSAGES --> NEXT_AGENT
    EP_ZERO -->|"[yes]"| PETRIFY
    EP_ZERO -->|"[no]"| NEXT_AGENT
    PETRIFY --> NEXT_AGENT
    NEXT_AGENT --> SELECT_AGENT
    %% =========================================================
    %% END OF TIME STEP
    %% =========================================================
    RANDOM_EVENT -->|"[yes]"| STRIKE
    RANDOM_EVENT -->|"[no]"| DISPLAY_STEP
    STRIKE --> DISPLAY_STEP
    DISPLAY_STEP --> END_CONDITION
    END_CONDITION -->|"[Master has all distinct messages]"| ALL_MESSAGES
    END_CONDITION -->|"[currentStep >= maxSteps]"| MAX_STEPS
    ALL_MESSAGES --> DETERMINE_WINNER
    MAX_STEPS --> DETERMINE_WINNER
    DETERMINE_WINNER --> DISPLAY_RESULT
    DISPLAY_RESULT --> END
```

[View as an image](images/activity-diagram.png)
