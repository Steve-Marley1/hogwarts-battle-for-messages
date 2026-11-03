# Design diagrams

These UML diagrams were made to plan the project before the implementation, so some names and details differ from the final code.

- [Class diagram](#class-diagram)
- [State diagram](#state-diagram)
- [Activity diagram](#activity-diagram)

## Class diagram

Classes of the simulation and the relationships between them.

```mermaid
classDiagram
    %% Hogwarts Spell Hunt - UML class diagram (DESIGN version, for planning)
    class Simulation {
        -Map map
        -List~LivingBeing~ agents
        -Master[] masters
        -ConsoleDisplay display
        -String[] allMessages
        -int currentStep
        -int maxSteps
        +Simulation(int maxSteps)
        +initialize() void
        +run() void
        -executeStep() void
        -shuffleAgents() void
        -checkEndCondition() boolean
        +getWinner() House
    }
    class Map {
        -int width
        -int height
        -Tile[][] tiles
        -SafeZone[] safeZones
        +Map(int width, int height)
        +placeObstacles(double chance) void
        +getNeighbours(Tile tile) Tile[]
        +getNextTile(Tile from, Direction d) Tile
        +directionToSafeZone(LivingBeing being) Direction
        +canEnter(LivingBeing being, Tile tile) boolean
        +moveBeing(LivingBeing being, Tile to) void
    }
    class Tile {
        -int x
        -int y
        -boolean hasObstacle
        -LivingBeing occupant
        -SafeZone safeZone
        +getOccupant() LivingBeing
        +isFree() boolean
        +isBlocked() boolean
        +isNextTo(Tile other) boolean
    }
    class SafeZone {
        -House owner
        -int left
        -int top
        -int width
        -int height
        -Tile masterTile
        +contains(Tile tile) boolean
        +isAccessibleTo(LivingBeing being) boolean
    }
    class LivingBeing {
        <<abstract>>
        -int totalCount$
        #String name
        #Tile tile
        #SpellBook messages
        #int energyPoints
        #int maxEnergyPoints
        #Direction lastDirection
        #boolean lastMoveBlocked
        #AgentState state
        +move(Map map)* void
        +isAllyOf(LivingBeing other)* boolean
        +getHouse()* House
        #getMaster()* Master
        #takeTurn(Map map, Direction[] directions, int maxSteps) void
        #walk(Map map, Direction d, int steps) void
        #isInOwnSafeZone() boolean
        #rest(Map map) void
        #isTired() boolean
        #consumeEnergy(int amount) void
        #recoverEnergy(int amount) void
        #becomeObstacle() void
        +isActive() boolean
        +getMessages() SpellBook
        +describe() String
        +getTotalCount()$ int
    }
    class OrderOfThePhoenix {
        <<abstract>>
        +isAllyOf(LivingBeing other) boolean
    }
    class DarkAlliance {
        <<abstract>>
        +isAllyOf(LivingBeing other) boolean
    }
    class AgentState {
        <<enumeration>>
        RESTING
        EXPLORING
        GOING_HOME
        PETRIFIED
    }
    class Master {
        <<interface>>
        +getHouse()* House
        +getMessages()* SpellBook
        +collectMessages(LivingBeing student) void
        +getScore() int
        +hasAllMessages(int total) boolean
    }
    class SpellBook {
        -String[] spells
        +add(String spell) boolean
        +contains(String spell) boolean
        +size() int
        +clear() void
        +copyAllFrom(SpellBook other) int
        +copyRandomFrom(SpellBook other, int n) String[]
        +stealRandomFrom(SpellBook loser, int n) String[]
    }
    class Encounter {
        <<utility>>
        +meet(LivingBeing a, LivingBeing b)$ void
        -shareEverything(LivingBeing a, LivingBeing b)$ void
        -exchangeSome(LivingBeing a, LivingBeing b)$ void
        -confront(LivingBeing a, LivingBeing b)$ void
        -duel(LivingBeing a, LivingBeing b)$ LivingBeing
    }
    class DuelSpell {
        <<enumeration>>
        PROTEGO
        STUPEFY
        EXPELLIARMUS
        +beats(DuelSpell other) boolean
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
    }
    class RandomGenerator {
        <<utility>>
        -Random random$
        +setSeed(long seed)$ void
        +between(int min, int max)$ int
        +between(double min, double max)$ double
        +chance(double p)$ boolean
        +pick(List~T~ options)$ T
        +shuffle(List~T~ list)$ void
    }
    class ConsoleDisplay {
        -int delayMs
        +show(Simulation sim) void
        -pause() void
    }
    class Gryffindor {
        -int count$
        +move(Map map) void
        +getHouse() House
        #getMaster() Master
        +getCount()$ int
    }
    class Hufflepuff {
        -int count$
        +move(Map map) void
        +getHouse() House
        #getMaster() Master
        +getCount()$ int
    }
    class Ravenclaw {
        -int count$
        +move(Map map) void
        +getHouse() House
        #getMaster() Master
        +getCount()$ int
    }
    class Slytherin {
        -int count$
        +move(Map map) void
        +getHouse() House
        #getMaster() Master
        +getCount()$ int
    }
    class MasterGryffindor {
        <<singleton>>
        -MasterGryffindor instance$
        -MasterGryffindor()
        +getInstance()$ MasterGryffindor
        +move(Map map) void
    }
    class MasterHufflepuff {
        <<singleton>>
        -MasterHufflepuff instance$
        -MasterHufflepuff()
        +getInstance()$ MasterHufflepuff
        +move(Map map) void
    }
    class MasterRavenclaw {
        <<singleton>>
        -MasterRavenclaw instance$
        -MasterRavenclaw()
        +getInstance()$ MasterRavenclaw
        +move(Map map) void
    }
    class MasterSlytherin {
        <<singleton>>
        -MasterSlytherin instance$
        -MasterSlytherin()
        +getInstance()$ MasterSlytherin
        +move(Map map) void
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
    Simulation "1" *-- "1" Map
    Map "1" *-- "*" Tile : tiles
    Map "1" *-- "4" SafeZone : safeZones
    LivingBeing "1" *-- "1" SpellBook : messages
    Simulation "1" *-- "4..*" LivingBeing : agents
    Simulation "1" o-- "4" Master : masters
    Simulation --> "1" ConsoleDisplay : display
    LivingBeing "0..1" -- "1" Tile : stands on
    Tile "*" --> "0..1" SafeZone : part of
    Master "1" -- "1" SafeZone : stays in
    SafeZone "1" --> "1" House : owner
    LivingBeing --> "1" AgentState : state
    LivingBeing --> "0..1" Direction : lastDirection
    LivingBeing ..> Master : hands messages to
    LivingBeing ..> Encounter : meets
    Encounter ..> DuelSpell : enemies duel with
    Simulation ..> RandomGenerator : shuffles with
    Map ..> RandomGenerator : places obstacles with
    LivingBeing ..> RandomGenerator : picks moves with
    Encounter ..> RandomGenerator : picks duel spells with
    ConsoleDisplay ..> Simulation : shows
    Gryffindor ..> Direction : rook, straight lines, 1-5 squares
    Hufflepuff ..> Direction : king, any direction, 1-3 squares
    Ravenclaw ..> Direction : queen, any direction, 1-4 squares
    Slytherin ..> Direction : bishop, diagonals only, 1-5 squares
```

[View as an image](images/class-diagram.png)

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
