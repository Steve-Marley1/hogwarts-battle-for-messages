# UML diagrams

The class diagram matches the final code. The state and activity diagrams come from the design phase, so some names and details differ from the implementation.

- [Class diagram](#class-diagram)
- [State diagram](#state-diagram)
- [Activity diagram](#activity-diagram)

## Class diagram

Classes of the simulation and the relationships between them, with all their attributes and methods. Visibility: `+` public, `#` protected, `-` private, `~` package-private. Static members end with `$` and abstract methods with `*`.

```mermaid
classDiagram
    %% Hogwarts simulation - UML class diagram of the final code
    class Main {
        ~main() void
    }
    class Simulation {
        -Map map
        -List~LivingBeing~ mobileBeings
        -int maxSteps
        -SimulationResults results
        -SimulationPrinter printer
        -SimulationIntroduction introduction
        +Simulation(int, int, int, int, List~String~)
        +run() void
    }
    class SimulationSetup {
        <<utility>>
        -SimulationSetup()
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
        +displayMovementReport(int, LivingBeing, int, int, int, int, int, int) void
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
        -int unionCount$
        -int exchangeCount$
        -int duelCount$
        -List~String~ log$
        -Encounter()
        +meet(LivingBeing, LivingBeing)$ void
        -shareEverything(LivingBeing, LivingBeing)$ void
        -exchangeSome(LivingBeing, LivingBeing)$ void
        -confront(LivingBeing, LivingBeing)$ void
        -duel(LivingBeing, LivingBeing)$ LivingBeing
        +deliverToMaster(LivingBeing, Master)$ void
        -isInAnySafeZone(LivingBeing)$ boolean
        -tag(LivingBeing)$ String
        +getLog()$ List~String~
        +clearLog()$ void
        +getUnionCount()$ int
        +getExchangeCount()$ int
        +getDuelCount()$ int
    }
    class SpellBook {
        -int INITIAL_CAPACITY$
        -String[] spells
        -int size
        +SpellBook()
        +add(String) boolean
        +contains(String) boolean
        +size() int
        +isEmpty() boolean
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
        -int MAX_OBSTACLE_ATTEMPTS$
        +String LEGEND$
        -int width
        -int height
        -Tile[][] tiles
        -SafeZone[] safeZones
        +Map(int, int)
        +Map(int, int, int, int)
        -createSafeZones(int, int) void
        -addSafeZone(SafeZone, Tile) void
        +placeObstacles(double) void
        +countObstacles() int
        -clearObstacles() void
        -canHoldObstacle(Tile) boolean
        -allSafeZonesConnected() boolean
        -touchesReachedField(SafeZone, boolean[][]) boolean
        +getTile(int, int) Tile
        +getNeighbours(Tile) Tile[]
        +getNextTile(Tile, Direction) Tile
        +directionToSafeZone(LivingBeing) Direction
        +canEnter(LivingBeing, Tile) boolean
        +moveBeing(LivingBeing, Tile) void
        +placeInSafeZone(LivingBeing) Tile
        +getFreeTiles(SafeZone) List~Tile~
        +getWidth() int
        +getHeight() int
        +getSafeZone(House) SafeZone
        +getSafeZones() SafeZone[]
        +render() String
        -symbolOf(Tile) String
        +letterOf(House)$ char
        -directionOf(int, int)$ Direction
        -clamp(int, int, int)$ int
        +toString() String
    }
    class Tile {
        -int x
        -int y
        -boolean hasObstacle
        -LivingBeing occupant
        -SafeZone safeZone
        +Tile(int, int)
        +getOccupant() LivingBeing
        +isFree() boolean
        +isBlocked() boolean
        +isNextTo(Tile) boolean
        +isInSafeZone() boolean
        +getX() int
        +getY() int
        +hasObstacle() boolean
        +getSafeZone() SafeZone
        ~setOccupant(LivingBeing) void
        ~setObstacle(boolean) void
        ~setSafeZone(SafeZone) void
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
        +getArea() int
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
        +int MAX_ENERGY$
        +int RECOVERY_PER_ACTION$
        +int COST_PER_TILE$
        +double TIRED_RATIO$
        #String name
        #Tile tile
        #SpellBook messages
        #int energyPoints
        #int maxEnergyPoints
        #Direction lastDirection
        #boolean lastMoveBlocked
        #AgentState state
        #String lastTurnReason
        #int lastTurnTilesMoved
        #LivingBeing(String)
        +move(Map)* void
        +isAllyOf(LivingBeing)* boolean
        +getHouse()* House
        #getMaster()* Master
        #takeTurn(Map, Direction[], int) void
        #walk(Map, Direction, int) void
        -stopWalking(String, int) void
        #rest(Map) void
        #isInOwnSafeZone() boolean
        #deliverToMaster() void
        -randomAllowed(Direction[]) Direction
        -closestAllowed(Direction, Direction[]) Direction
        -candidates(Direction[]) List~Direction~
        #consumeEnergy(int) void
        #recoverEnergy(int) void
        #isTired() boolean
        #becomeObstacle() void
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
        +describe() String
        +getTotalCount()$ int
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
    }
    class Master {
        <<interface>>
        +getHouse()* House
        +getMessages()* SpellBook
        +collectMessages(LivingBeing) void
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
        +between(int, int)$ int
        +between(double, double)$ double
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
    Simulation "1" *-- "1" Map : map
    Simulation "1" o-- "4..*" LivingBeing : mobileBeings
    Simulation "1" *-- "1" SimulationResults : results
    Simulation "1" *-- "1" SimulationPrinter : printer
    Simulation "1" *-- "1" SimulationIntroduction : introduction
    Simulation ..> SimulationSetup : initializes with
    Simulation ..> Encounter : clears the log of
    Simulation ..> RandomGenerator : shuffles with
    SimulationSetup ..> Map : places beings on
    SimulationSetup ..> LivingBeing : creates
    SimulationSetup ..> RandomGenerator : shuffles with
    SimulationResults "1" *-- "4" MasterEntry : masters
    MasterEntry "1" --> "1" Master : master
    SimulationPrinter ..> Encounter : reads the log of
    SimulationPrinter ..> SimulationResults : displays
    SimulationPrinter ..> Map : renders
    SimulationPrinter ..> LivingBeing : describes and counts
    Map "1" *-- "*" Tile : tiles
    Map "1" *-- "4" SafeZone : safeZones
    Map ..> RandomGenerator : places obstacles with
    Tile "*" --> "0..1" SafeZone : part of
    Tile "1" --> "0..1" LivingBeing : occupant
    LivingBeing "0..1" --> "1" Tile : tile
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

## State diagram

Life cycle of a mobile agent, based on its energy points (EP).

```mermaid
stateDiagram-v2
    [*] --> ACTIVE : agentCreated
    state ACTIVE {
        [*] --> Moving
        Moving --> Moving : move [EP >= 20] / randomMovement
        Moving --> ReturningToSafeZone : move [EP < 20] / moveTowardSafeZone
        ReturningToSafeZone --> Moving : energyRecovered [EP >= 20]
        ReturningToSafeZone --> RecoveringEnergy : enterSafeZone
        RecoveringEnergy --> RecoveringEnergy : recoverEnergy / recoverEP (+25, max 100)
        RecoveringEnergy --> Moving : leaveSafeZone
        Moving --> Moving : encounter / exchangeMessages
        ReturningToSafeZone --> ReturningToSafeZone : encounter / exchangeMessages
        Moving --> EXHAUSTED : energyConsumed [EP == 0] / loseMessages
        ReturningToSafeZone --> EXHAUSTED : energyConsumed [EP == 0] / loseMessages
        note right of Moving
            Movement costs 1 EP per tile.
            Safe-zone threshold: 20 EP.
        end note
        note right of RecoveringEnergy
            Recovery: +25 EP per action.
            Maximum EP: 100.
            EP cannot exceed 100.
        end note
    }
    EXHAUSTED --> OBSTACLE : becomeObstacle
    OBSTACLE --> [*]
```

[View as an image](images/state-diagram.png)

## Activity diagram

Flow of a simulation, from initialization to the final result.

```mermaid
flowchart TD
    %% =========================================================
    %% START / INITIALIZATION
    %% =========================================================
    START((Start))
    INIT["Initialize simulation"]
    INIT_MAP["Initialize map"]
    GENERATE_OBSTACLES["Generate random obstacles"]
    INIT_SAFEZONES["Initialize four SafeZones"]
    INIT_MASTERS["Initialize four Masters"]
    INIT_AGENTS["Initialize mobile agents"]
    INIT_MESSAGES["Initialize initial messages"]
    INIT_ALLIANCES["Initialize two alliances"]
    START_SIM["Start simulation"]
    %% =========================================================
    %% MAIN SIMULATION LOOP
    %% =========================================================
    SHUFFLE["Shuffle mobile agents"]
    SELECT_AGENT["Select next mobile agent"]
    MORE_AGENTS{"Another agent to process?"}
    ACTIVE{"Agent is still active?"}
    %% =========================================================
    %% MOVEMENT
    %% =========================================================
    MOVE["Call polymorphic move"]
    APPLY_MOVEMENT["Apply movement and energy effects immediately"]
    %% =========================================================
    %% ENCOUNTER
    %% =========================================================
    ENCOUNTER{"Encounter occurred during path?"}
    SAME_POPULATION{"Same population?"}
    UNION_MESSAGES["Union knowledge of both agents"]
    SAME_ALLIANCE{"Same alliance?"}
    EXCHANGE_MESSAGES["Exchange a random number of messages"]
    CONFRONT["Confrontation: winner receives a random number of messages"]
    %% =========================================================
    %% MASTER MESSAGE TRANSFER
    %% =========================================================
    NEAR_MASTER{"Close enough to own Master?"}
    TRANSFER_MESSAGES["Transfer agent messages to own Master"]
    NEXT_AGENT["Continue with next agent"]
    %% =========================================================
    %% END OF TIME STEP
    %% =========================================================
    INCREMENT_STEP["Increment currentStep"]
    END_CONDITION{"End condition reached?"}
    ALL_MESSAGES["A Master has collected all distinct initial messages"]
    MAX_STEPS["Maximum number of steps reached"]
    DETERMINE_WINNER["Determine winning group or draw"]
    DISPLAY_RESULT["Display final simulation result"]
    END((End))
    %% =========================================================
    %% INITIALIZATION FLOW
    %% =========================================================
    START --> INIT
    INIT --> INIT_MAP
    INIT_MAP --> GENERATE_OBSTACLES
    GENERATE_OBSTACLES --> INIT_SAFEZONES
    INIT_SAFEZONES --> INIT_MASTERS
    INIT_MASTERS --> INIT_AGENTS
    INIT_AGENTS --> INIT_MESSAGES
    INIT_MESSAGES --> INIT_ALLIANCES
    INIT_ALLIANCES --> START_SIM
    %% =========================================================
    %% MAIN SIMULATION LOOP
    %% =========================================================
    START_SIM --> SHUFFLE
    SHUFFLE --> SELECT_AGENT
    SELECT_AGENT --> MORE_AGENTS
    MORE_AGENTS -->|"[yes]"| ACTIVE
    MORE_AGENTS -->|"[no]"| INCREMENT_STEP
    %% =========================================================
    %% AGENT PROCESSING
    %% =========================================================
    ACTIVE -->|"[yes]"| MOVE
    ACTIVE -->|"[no]"| NEXT_AGENT
    MOVE --> APPLY_MOVEMENT
    APPLY_MOVEMENT --> ENCOUNTER
    %% =========================================================
    %% ENCOUNTER LOGIC
    %% =========================================================
    ENCOUNTER -->|"[yes]"| SAME_POPULATION
    ENCOUNTER -->|"[no]"| NEAR_MASTER
    SAME_POPULATION -->|"[yes]"| UNION_MESSAGES
    SAME_POPULATION -->|"[no]"| SAME_ALLIANCE
    UNION_MESSAGES --> NEAR_MASTER
    SAME_ALLIANCE -->|"[yes]"| EXCHANGE_MESSAGES
    SAME_ALLIANCE -->|"[no]"| CONFRONT
    EXCHANGE_MESSAGES --> NEAR_MASTER
    CONFRONT --> NEAR_MASTER
    %% =========================================================
    %% MASTER TRANSFER
    %% =========================================================
    NEAR_MASTER -->|"[yes]"| TRANSFER_MESSAGES
    NEAR_MASTER -->|"[no]"| NEXT_AGENT
    TRANSFER_MESSAGES --> NEXT_AGENT
    NEXT_AGENT --> SELECT_AGENT
    %% =========================================================
    %% END OF TIME STEP
    %% =========================================================
    INCREMENT_STEP --> END_CONDITION
    END_CONDITION -->|"[Master has all distinct messages]"| ALL_MESSAGES
    END_CONDITION -->|"[currentStep >= maxSteps]"| MAX_STEPS
    END_CONDITION -->|"[otherwise]"| SHUFFLE
    ALL_MESSAGES --> DETERMINE_WINNER
    MAX_STEPS --> DETERMINE_WINNER
    DETERMINE_WINNER --> DISPLAY_RESULT
    DISPLAY_RESULT --> END
```

[View as an image](images/activity-diagram.png)
