# SimCity Lite Engine – Design Document

**Università di Padova** | Anno Accademico 2025–26 | Corso di Ingegneria del Software

---

## 1. Domain Model

### 1.1 Domain Model Diagram

The Domain Model represents conceptual classes from the problem domain. It shows only logical attributes and associations — no methods, no visibility modifiers, no software types.

```mermaid
classDiagram
    class CityGrid {
        width
        height
    }

    class GridCell {
        row
        col
    }

    class CityState {
        budget
        population
        pollution
        electricityBalance
        waterBalance
        currentTick
    }

    class SatisfactionIndices {
        jobs
        health
        safety
        happiness [derived]
        populationGrowthRate [derived]
    }

    class Building {
        type
        constructionCost
        demolitionRefundRate
        electricityConsumption
        waterConsumption
    }

    class ResidentialBuilding
    class IndustrialBuilding
    class CommercialBuilding
    class PowerPlant {
        electricityProduction
    }
    class WaterTower {
        waterProduction
    }
    class Park
    class Road

    class BuildingType {
        <<enumeration>>
        RESIDENTIAL
        INDUSTRIAL
        COMMERCIAL
        POWER_PLANT
        WATER_TOWER
        PARK
        ROAD
    }

    class CityPolicy {
        name
    }

    class IndustrialExpansionPolicy
    class EnvironmentalTaxPolicy

    class BuildingFactory

    class SimulationEngine

    class RandomEvent {
        name
        probability
    }

    class FireEvent
    class EconomicCrashEvent
    class HeatwaveEvent
    class RobberyEvent
    class AttackEvent
    class BankLoanEvent
    class WildfireEvent

    class PersistenceManager

    CityGrid "1" *-- "400" GridCell : contains
    GridCell "1" o-- "0..1" Building : occupant
    Building <|-- ResidentialBuilding
    Building <|-- IndustrialBuilding
    Building <|-- CommercialBuilding
    Building <|-- PowerPlant
    Building <|-- WaterTower
    Building <|-- Park
    Building <|-- Road
    Building -- BuildingType : has type
    CityState "1" *-- "1" SatisfactionIndices : tracks
    SimulationEngine "1" -- "1" CityGrid : manages
    SimulationEngine "1" -- "1" CityState : updates
    SimulationEngine "1" -- "0..1" CityPolicy : active policy
    SimulationEngine "1" -- "*" RandomEvent : triggers
    BuildingFactory ..> Building : creates
    PersistenceManager ..> CityState : persists
    RandomEvent ..> CityState : affects
    RandomEvent <|-- FireEvent
    RandomEvent <|-- EconomicCrashEvent
    RandomEvent <|-- HeatwaveEvent
    RandomEvent <|-- RobberyEvent
    RandomEvent <|-- AttackEvent
    RandomEvent <|-- BankLoanEvent
    RandomEvent <|-- WildfireEvent
    CityPolicy <|-- IndustrialExpansionPolicy
    CityPolicy <|-- EnvironmentalTaxPolicy
```

### 1.2 Textual Description

The domain model captures the conceptual entities of the SimCity Lite simulation and how they relate to one another.

**CityGrid / GridCell.** The city is represented as a 20×20 logic grid. Each GridCell holds a row/col position and optionally references a Building. The grid supports spatial queries such as proximity and connectivity.

**Building hierarchy.** Building is a general concept representing any entity that can occupy a grid cell. Specializations include ResidentialBuilding, IndustrialBuilding, CommercialBuilding, PowerPlant, WaterTower, Park, and Road. Each building type has a construction cost and resource consumption. PowerPlant produces electricity; WaterTower produces water; other buildings consume these resources.

**CityState and SatisfactionIndices.** CityState is the central shared state of the simulation, holding two layers of information:
1. *Direct metrics* — budget, population, pollution, electricityBalance, waterBalance.
2. *Satisfaction Indices* — jobs, health, safety (range 0–100).

Happiness and population growth rate are **derived** from the indices, never stored independently. This enforces the causal chain:

> **Buildings / Policies → Satisfaction Indices (Jobs, Health, Safety) → Derived Metrics (Happiness, Population growth)**

**CityPolicy.** Represents an interchangeable city ordinance (e.g., IndustrialExpansionPolicy, EnvironmentalTaxPolicy) that alters how indices and metrics evolve each tick.

**BuildingFactory.** The single point of creation for all building types, decoupling the engine from concrete classes.

**RandomEvent.** Represents an unexpected occurrence that affects the City State during a simulation tick. Specializations include: FireEvent (destroys a building), EconomicCrashEvent (budget penalty), HeatwaveEvent (health penalty), RobberyEvent (safety-dependent probability), AttackEvent (destroys buildings, safety-dependent), BankLoanEvent (conditional aid when budget is negative), and WildfireEvent (conditional on fire in previous tick, destroys multiple buildings).

**PersistenceManager.** Responsible for saving and loading the city state to/from JSON files via serialization snapshots.

---

## 2. System Sequence Diagrams

The System Sequence Diagrams treat the system as a **black box**. They show only external actors, system operations (input events), and return values. No internal objects, UI widgets, or implementation details are shown.

### 2.1 SSD – Place a Building

```mermaid
sequenceDiagram
    actor Planner as City Planner
    participant System as :System

    Planner->>System: placeBuilding(type, row, col)
    alt all checks passed
        System-->>Planner: confirmation, updated metrics
    else placement rejected
        System-->>Planner: error description
    end
```

### 2.2 SSD – Advance Simulation (Tick)

```mermaid
sequenceDiagram
    actor Planner as City Planner
    participant System as :System

    Planner->>System: nextTick()
    System-->>Planner: updated metrics, event log entries
```

### 2.3 SSD – Activate a City Policy

```mermaid
sequenceDiagram
    actor Planner as City Planner
    participant System as :System

    Planner->>System: activatePolicy(policyName)
    System-->>Planner: confirmation, active policy name
```

### 2.4 SSD – Save City State

```mermaid
sequenceDiagram
    actor Planner as City Planner
    participant System as :System

    Planner->>System: saveState(filePath)
    alt save successful
        System-->>Planner: success confirmation
    else save failed
        System-->>Planner: error description
    end
```

### 2.5 SSD – Load City State

```mermaid
sequenceDiagram
    actor Planner as City Planner
    participant System as :System

    Planner->>System: loadState(filePath)
    alt load successful
        System-->>Planner: restored metrics, restored grid
    else load failed
        System-->>Planner: error description
    end
```

### 2.6 SSD – Demolish a Building

```mermaid
sequenceDiagram
    actor Planner as City Planner
    participant System as :System

    Planner->>System: demolishBuilding(row, col)
    alt cell has a building
        System-->>Planner: confirmation, refund amount, updated metrics
    else cell is empty
        System-->>Planner: error description
    end
```

---

## 3. Design Class Model

The Design Class Model is a rigorous blueprint that maps 1-to-1 with the Java code. It includes visibility symbols (`+` public, `-` private, `#` protected), exact Java types for all attributes, and complete method signatures with parameters and return types.

### 3.1 Core Domain Classes

```mermaid
classDiagram
    class CityGrid {
        -int width
        -int height
        -GridCell[][] cells
        +CityGrid(int width, int height)
        +getCell(int row, int col) GridCell
        +getOccupiedCells() List~GridCell~
        +getNeighbours(int row, int col, int radius) List~GridCell~
        +isConnectedToRoadNetwork(int row, int col) boolean
        +getWidth() int
        +getHeight() int
    }

    class GridCell {
        -int row
        -int col
        -Building occupant
        +GridCell(int row, int col)
        +isEmpty() boolean
        +getOccupant() Building
        +setOccupant(Building building) void
        +clearOccupant() void
        +getRow() int
        +getCol() int
    }

    class CityState {
        -double budget
        -int population
        -double pollution
        -double electricitySupply
        -double electricityDemand
        -double waterSupply
        -double waterDemand
        -int currentTick
        -SatisfactionIndices indices
        -List~CityStateObserver~ observers
        +CityState(double initialBudget)
        +CityState()
        +updateBudget(double delta) void
        +getBudget() double
        +setBudget(double budget) void
        +updatePopulation(int delta) void
        +getPopulation() int
        +setPopulation(int population) void
        +updatePollution(double delta) void
        +getPollution() double
        +setPollution(double pollution) void
        +addElectricitySupply(double amount) void
        +addElectricityDemand(double amount) void
        +getElectricityBalance() double
        +getElectricitySupply() double
        +getElectricityDemand() double
        +addWaterSupply(double amount) void
        +addWaterDemand(double amount) void
        +getWaterBalance() double
        +getWaterSupply() double
        +getWaterDemand() double
        +updateIndices(double dJobs, double dHealth, double dSafety) void
        +getIndices() SatisfactionIndices
        +getHappiness() double
        +getPopulationGrowthRate() double
        +getCurrentTick() int
        +setCurrentTick(int tick) void
        +incrementTick() void
        +resetTickAccumulators() void
        +registerObserver(CityStateObserver observer) void
        +removeObserver(CityStateObserver observer) void
        +getObservers() List~CityStateObserver~
        +notifyObservers() void
        -clampMetric(double value) double
    }

    class SatisfactionIndices {
        -double jobs
        -double health
        -double safety
        +SatisfactionIndices()
        +update(double dJobs, double dHealth, double dSafety) void
        +scaleWeights(double jobsFactor, double healthFactor, double safetyFactor) void
        +getJobs() double
        +setJobs(double jobs) void
        +getHealth() double
        +setHealth(double health) void
        +getSafety() double
        +setSafety(double safety) void
        +getHappiness() double
        +getPopulationGrowthRate() double
        +reset() void
        -clamp(double value) double
    }

    CityGrid "1" *-- "400" GridCell
    GridCell "1" o-- "0..1" Building
    CityState "1" *-- "1" SatisfactionIndices
```

### 3.2 Building Hierarchy

```mermaid
classDiagram
    class Building {
        <<abstract>>
        #BuildingType type
        #double constructionCost
        #double demolitionRefundRate
        #double electricityConsumption
        #double waterConsumption
        +Building(BuildingType type, double cost, double refundRate, double elecCons, double waterCons)
        +applyTickEffect(CityState state) void*
        +applyRemovalEffect(CityState state) void
        +getConstructionCost() double
        +getDemolitionRefund() double
        +getType() BuildingType
        +getElectricityConsumption() double
        +getWaterConsumption() double
    }

    class ResidentialBuilding {
        -int residents
        +ResidentialBuilding()
        +applyTickEffect(CityState state) void
        +getResidents() int
        +setResidents(int residents) void
    }

    class IndustrialBuilding {
        -double productionRate
        +IndustrialBuilding()
        +applyTickEffect(CityState state) void
        +applyTickEffectWithParkModifier(CityState state, boolean parkNearby) void
        +applyRemovalEffect(CityState state) void
        +getProductionRate() double
    }

    class CommercialBuilding {
        -double revenueRate
        +CommercialBuilding()
        +applyTickEffect(CityState state) void
        +getRevenueRate() double
    }

    class PowerPlant {
        -double electricityProduction
        +PowerPlant()
        +applyTickEffect(CityState state) void
        +getElectricityProduction() double
    }

    class WaterTower {
        -double waterProduction
        +WaterTower()
        +applyTickEffect(CityState state) void
        +getWaterProduction() double
    }

    class Park {
        +Park()
        +applyTickEffect(CityState state) void
    }

    class Road {
        +Road()
        +applyTickEffect(CityState state) void
    }

    class BuildingType {
        <<enumeration>>
        RESIDENTIAL
        INDUSTRIAL
        COMMERCIAL
        POWER_PLANT
        WATER_TOWER
        PARK
        ROAD
    }

    Building <|-- ResidentialBuilding
    Building <|-- IndustrialBuilding
    Building <|-- CommercialBuilding
    Building <|-- PowerPlant
    Building <|-- WaterTower
    Building <|-- Park
    Building <|-- Road
    Building --> BuildingType
```

### 3.3 Engine and Supporting Classes

```mermaid
classDiagram
    class SimulationEngine {
        -CityGrid grid
        -CityState cityState
        -BuildingFactory factory
        -CityPolicy activePolicy
        -List~String~ eventLog
        -PersistenceManager persistenceManager
        -List~RandomEvent~ registeredEvents
        -Random random
        -StatusLogger statusLogger
        -boolean randomEventsEnabled
        -boolean fireLastTick
        -boolean autoConstructEnabled
        +SimulationEngine(int gridWidth, int gridHeight, double initialBudget)
        +SimulationEngine()
        +reset(double initialBudget) void
        +placeBuilding(BuildingType type, int row, int col) void
        +demolishBuilding(int row, int col) void
        +nextTick() void
        +activatePolicy(CityPolicy policy) void
        +deactivatePolicy() void
        +getActivePolicy() CityPolicy
        +getCityState() CityState
        +getCityGrid() CityGrid
        +saveCity(String filePath) void
        +loadCity(String filePath) void
        +getEventLog() List~String~
        +canPlaceBuilding(BuildingType type, int row, int col) String
        +canDemolish(int row, int col) String
        +safeDemolish(int row, int col) void
        +getFactory() BuildingFactory
        +getStatusLogger() StatusLogger
        +getRegisteredEvents() List~RandomEvent~
        +registerEvent(RandomEvent event) void
        +setRandomEventsEnabled(boolean enabled) void
        +isRandomEventsEnabled() boolean
        +setAutoConstructEnabled(boolean enabled) void
        +isAutoConstructEnabled() boolean
        -computePopulationGrowth(boolean resourcesSufficient) int
        -hasPowerPlantInRadius(int row, int col) boolean
        -hasWaterTowerInRadius(int row, int col) boolean
        -hasParkInRadius(int row, int col) boolean
        -applyIndustrialProximityPenalty(BuildingType placedType, int row, int col) void
        -checkResidentialRatioAfterRemoval() String
        -tryAutoConstruct() void
        -tryBuildInfrastructure(BuildingType type) boolean
        -getFreeRoadAdjacentCells() List~GridCell~
        -tryExtendRoad() void
    }

    class PlacementException {
        +PlacementException(String message)
    }

    class BuildingFactory {
        -Map~BuildingType, Supplier~Building~~ registry
        +BuildingFactory()
        +register(BuildingType type, Supplier~Building~ supplier) void
        +createBuilding(BuildingType type) Building
    }

    class RandomEvent {
        <<interface>>
        +getName() String
        +getProbability() double
        +apply(CityState state, CityGrid grid) List~String~
    }

    class FireEvent {
        -double probability
        +FireEvent()
        +FireEvent(double probability)
        +getName() String
        +getProbability() double
        +apply(CityState state, CityGrid grid) List~String~
    }

    class EconomicCrashEvent {
        -double probability
        +EconomicCrashEvent()
        +EconomicCrashEvent(double probability)
        +getName() String
        +getProbability() double
        +apply(CityState state, CityGrid grid) List~String~
    }

    class HeatwaveEvent {
        -double probability
        +HeatwaveEvent()
        +HeatwaveEvent(double probability)
        +getName() String
        +getProbability() double
        +apply(CityState state, CityGrid grid) List~String~
    }

    class RobberyEvent {
        -double baseProbability
        +RobberyEvent()
        +RobberyEvent(double baseProbability)
        +getName() String
        +getProbability() double
        +getEffectiveProbability(double currentSafety) double
        +apply(CityState state, CityGrid grid) List~String~
    }

    class AttackEvent {
        -double baseProbability
        +AttackEvent()
        +AttackEvent(double baseProbability)
        +getName() String
        +getProbability() double
        +getEffectiveProbability(double currentSafety) double
        +apply(CityState state, CityGrid grid) List~String~
    }

    class BankLoanEvent {
        +getName() String
        +getProbability() double
        +apply(CityState state, CityGrid grid) List~String~
    }

    class WildfireEvent {
        -double probability
        +WildfireEvent()
        +WildfireEvent(double probability)
        +getName() String
        +getProbability() double
        +apply(CityState state, CityGrid grid) List~String~
    }

    class PersistenceManager {
        -ObjectMapper objectMapper
        -BuildingFactory factory
        +PersistenceManager()
        +createSnapshot(CityGrid grid, CityState cityState, CityPolicy activePolicy) CitySnapshot
        +save(String filePath, CityGrid grid, CityState cityState, CityPolicy activePolicy) void
        +load(String filePath) CitySnapshot
        +restore(CitySnapshot snapshot) RestoredState
    }

    class CitySnapshot {
        -int gridWidth
        -int gridHeight
        -double budget
        -int population
        -double pollution
        -double jobs
        -double health
        -double safety
        -int currentTick
        -String activePolicyName
        -List~GridCellDto~ cells
        +getGridWidth() int
        +setGridWidth(int gridWidth) void
        +getGridHeight() int
        +setGridHeight(int gridHeight) void
        +getBudget() double
        +setBudget(double budget) void
        +getPopulation() int
        +setPopulation(int population) void
        +getPollution() double
        +setPollution(double pollution) void
        +getJobs() double
        +setJobs(double jobs) void
        +getHealth() double
        +setHealth(double health) void
        +getSafety() double
        +setSafety(double safety) void
        +getCurrentTick() int
        +setCurrentTick(int currentTick) void
        +getActivePolicyName() String
        +setActivePolicyName(String activePolicyName) void
        +getCells() List~GridCellDto~
        +setCells(List~GridCellDto~ cells) void
    }

    class GridCellDto {
        -int row
        -int col
        -BuildingType buildingType
        +GridCellDto()
        +GridCellDto(int row, int col, BuildingType buildingType)
        +getRow() int
        +setRow(int row) void
        +getCol() int
        +setCol(int col) void
        +getBuildingType() BuildingType
        +setBuildingType(BuildingType buildingType) void
    }

    SimulationEngine --> CityGrid
    SimulationEngine --> CityState
    SimulationEngine --> CityPolicy
    SimulationEngine --> BuildingFactory
    SimulationEngine --> PersistenceManager
    SimulationEngine --> StatusLogger
    SimulationEngine --> RandomEvent
    PlacementException --|> RuntimeException
    RandomEvent <|.. FireEvent
    RandomEvent <|.. EconomicCrashEvent
    RandomEvent <|.. HeatwaveEvent
    RandomEvent <|.. RobberyEvent
    RandomEvent <|.. AttackEvent
    RandomEvent <|.. BankLoanEvent
    RandomEvent <|.. WildfireEvent
    PersistenceManager ..> CitySnapshot : produces
    PersistenceManager ..> GridCellDto : uses
    BuildingFactory ..> Building : creates
```

### 3.4 Design Patterns

```mermaid
classDiagram

    %% --- FACTORY PATTERN ---
    class BuildingFactory {
        +createBuilding(BuildingType type) Building
    }
    class Building {
        <<abstract>>
        +applyTickEffect(CityState state) void*
    }
    class ResidentialBuilding {
        +applyTickEffect(CityState state) void
    }
    class IndustrialBuilding {
        +applyTickEffect(CityState state) void
    }
    class CommercialBuilding {
        +applyTickEffect(CityState state) void
    }
    class PowerPlant {
        +applyTickEffect(CityState state) void
    }
    class WaterTower {
        +applyTickEffect(CityState state) void
    }
    class Park {
        +applyTickEffect(CityState state) void
    }
    class Road {
        +applyTickEffect(CityState state) void
    }

    BuildingFactory ..> Building : creates
    Building <|-- ResidentialBuilding
    Building <|-- IndustrialBuilding
    Building <|-- CommercialBuilding
    Building <|-- PowerPlant
    Building <|-- WaterTower
    Building <|-- Park
    Building <|-- Road

    %% --- STRATEGY PATTERN ---
    class CityPolicy {
        <<interface>>
        +applyPolicy(CityState state) void
        +getName() String
    }
    class IndustrialExpansionPolicy {
        +applyPolicy(CityState state) void
        +getName() String
    }
    class EnvironmentalTaxPolicy {
        +applyPolicy(CityState state) void
        +getName() String
    }
    class SimulationEngine {
        -CityPolicy activePolicy
        +activatePolicy(CityPolicy policy) void
        +nextTick() void
    }

    CityPolicy <|.. IndustrialExpansionPolicy
    CityPolicy <|.. EnvironmentalTaxPolicy
    SimulationEngine o-- CityPolicy : activePolicy

    %% --- OBSERVER PATTERN ---
    class CityStateObserver {
        <<interface>>
        +onCityStateUpdated(CityState state) void
    }
    class CityDashboard {
        +onCityStateUpdated(CityState state) void
    }
    class StatusLogger {
        +onCityStateUpdated(CityState state) void
    }
    class CityState {
        -List~CityStateObserver~ observers
        +registerObserver(CityStateObserver observer) void
        +removeObserver(CityStateObserver observer) void
        +notifyObservers() void
    }

    CityStateObserver <|.. CityDashboard
    CityStateObserver <|.. StatusLogger
    CityState --> CityStateObserver : notifies
    SimulationEngine --> CityState
```

**Pattern summary:**

| Pattern | Role in design | Key classes |
|---|---|---|
| **Factory** | Decouples engine from concrete building types; OCP for new types | `BuildingFactory`, `Building` hierarchy |
| **Strategy** | Swappable city policy without changing engine | `CityPolicy`, `IndustrialExpansionPolicy`, `EnvironmentalTaxPolicy` |
| **Observer** | Dashboard and logger notified after every state change; no direct coupling | `CityStateObserver`, `CityDashboard`, `StatusLogger` |

### 3.5 GRASP Principles Application

**Controller.** `SimulationEngine` is the single controller that receives all system operations from the UI layer (`placeBuilding`, `nextTick`, `activatePolicy`, `demolishBuilding`, `saveCity`, `loadCity`). It coordinates domain objects without performing domain logic itself. The CityDashboard (UI) never calls domain objects directly — it always goes through the controller.

**Information Expert.** Responsibilities are assigned to the class that owns the relevant data:
- `CityState` computes derived metrics (`getHappiness()`, `getPopulationGrowthRate()`) because it holds the `SatisfactionIndices`.
- `Building` subclasses implement `applyTickEffect()` because each concrete type knows its own budget, pollution, and index contributions.
- `SimulationEngine` evaluates spatial rules (power/water radius, park proximity) because it has access to the grid topology and configuration constants.

**Creator.** `BuildingFactory` is the sole creator of `Building` instances. `SimulationEngine` does not instantiate concrete buildings — it delegates to the factory, which maintains an internal registry of type → supplier mappings. This also satisfies the Open/Closed Principle: adding a new building type requires only a new class and a factory registration.

**Low Coupling.** The Observer pattern ensures that `CityState` does not depend on `CityDashboard` or `StatusLogger` — it knows only the `CityStateObserver` interface. The Strategy pattern ensures that `SimulationEngine` does not depend on concrete policy classes — it knows only the `CityPolicy` interface.

**High Cohesion.** Each class has a single, focused responsibility:
- `CityState` = state management and observer notification
- `SatisfactionIndices` = index tracking and derived metric computation
- `SimulationEngine` = tick orchestration, spatial rule evaluation, auto-construction logic
- `PersistenceManager` = persistence only (save/load via Jackson)

### 3.6 Technical Memos — GoF Pattern Rationale

**Technical Memo: Factory Pattern**
- *Problem:* The simulation engine needs to create buildings of different types based on user input. If the engine instantiates concrete classes directly, adding a new building type would require modifying the engine code — violating OCP.
- *Decision:* Introduce `BuildingFactory` with a single `createBuilding(BuildingType)` method. The engine depends only on the abstract `Building` class.
- *Alternatives considered:* (1) Direct instantiation via switch/case inside the engine — rejected because it couples the engine to every concrete type. (2) Abstract Factory with separate factories per category — rejected as over-engineering for the current number of types.
- *Consequence:* Adding a new building type (e.g., Hospital) requires creating a new subclass and registering it in the factory. Zero changes to `SimulationEngine`.

**Technical Memo: Strategy Pattern**
- *Problem:* City policies dynamically alter how budget, pollution, and satisfaction indices are computed each tick. Hard-coding policy logic into the engine would make it impossible to add new policies without modifying existing code.
- *Decision:* Define a `CityPolicy` interface with `applyPolicy(CityState)`. Each concrete policy (e.g., `IndustrialExpansionPolicy`, `EnvironmentalTaxPolicy`) encapsulates its own calculation logic. The active policy is swapped at runtime via `SimulationEngine.activatePolicy()`.
- *Alternatives considered:* (1) Enum-based switch inside the engine — rejected because it violates OCP and creates a "God class". (2) Decorator pattern — rejected because policies are mutually exclusive, not composable.
- *Consequence:* Adding a new policy requires only a new class implementing `CityPolicy`. The engine and existing policies remain untouched.

**Technical Memo: Observer Pattern**
- *Problem:* The CityDashboard and StatusLogger need to update whenever the City State changes (after each tick, placement, or demolition). Direct coupling between `CityState` and UI components would violate MVC separation and make the domain layer depend on the presentation layer.
- *Decision:* `CityState` maintains a list of `CityStateObserver` instances and calls `notifyObservers()` after every state mutation. `CityDashboard` and `StatusLogger` implement this interface.
- *Alternatives considered:* (1) Polling from the UI layer — rejected because it introduces latency and unnecessary computation. (2) Java PropertyChangeSupport — viable but less explicit than a custom interface; the custom interface makes the design intent clearer in UML.
- *Consequence:* Any new observer (e.g., a web API endpoint) can be added by implementing `CityStateObserver` — no changes to `CityState` or `SimulationEngine`.

---

## 4. Internal Sequence Diagrams

Internal Sequence Diagrams show how software objects collaborate to fulfill a system operation. Lifelines use the UML notation `instance : Class` (or `: Class` for anonymous instances). Each ISD begins with the system operation identified in the corresponding SSD.

### 4.1 ISD – nextTick()

Corresponds to SSD §2.2. Shows the deterministic internal update sequence.

```mermaid
sequenceDiagram
    participant engine as :SimulationEngine
    participant grid as :CityGrid
    participant cell as cell : GridCell
    participant b as b : Building
    participant state as :CityState
    participant idx as :SatisfactionIndices
    participant policy as :CityPolicy
    participant event as event : RandomEvent
    participant obs as obs : CityStateObserver

    activate engine
    engine->>state: resetTickAccumulators()

    engine->>grid: getOccupiedCells()
    activate grid
    grid-->>engine: List~GridCell~
    deactivate grid

    loop for each cell in occupiedCells
        engine->>cell: getOccupant()
        activate cell
        cell-->>engine: b : Building
        deactivate cell

        engine->>b: applyTickEffect(cityState)
        activate b
        b->>state: updateBudget(delta)
        b->>state: updatePollution(delta)
        b->>state: addElectricitySupply/Demand(delta)
        b->>state: addWaterSupply/Demand(delta)
        b->>state: updateIndices(dJobs, dHealth, dSafety)
        activate state
        state->>idx: update(dJobs, dHealth, dSafety)
        deactivate state
        deactivate b
    end

    opt activePolicy != null
        engine->>policy: applyPolicy(cityState)
        activate policy
        policy->>idx: scaleWeights(jobsFactor, healthFactor, safetyFactor)
        deactivate policy
    end

    engine->>engine: computePopulationGrowth(resourcesSufficient)
    engine->>state: updatePopulation(growth)

    opt randomEventsEnabled
        loop for each registeredEvent
            engine->>event: getProbability()
            activate event
            event-->>engine: double
            deactivate event

            opt random triggers event
                engine->>event: apply(cityState, grid)
                activate event
                event->>state: updateBudget/updatePollution/updateIndices
                event-->>engine: List~String~ (log messages)
                deactivate event
            end
        end
    end

    opt autoConstructEnabled
        engine->>engine: tryAutoConstruct()
    end

    engine->>state: incrementTick()
    engine->>state: notifyObservers()
    activate state
    loop for each registered observer
        state->>obs: onCityStateUpdated(cityState)
    end
    deactivate state
    deactivate engine
```

### 4.2 ISD – placeBuilding(type, row, col)

Corresponds to SSD §2.1. Shows internal validation, factory creation, and state update.

```mermaid
sequenceDiagram
    participant engine as :SimulationEngine
    participant grid as :CityGrid
    participant cell as cell : GridCell
    participant factory as :BuildingFactory
    participant b as b : Building
    participant state as :CityState
    participant obs as obs : CityStateObserver

    activate engine

    engine->>grid: getCell(row, col)
    activate grid
    grid-->>engine: cell : GridCell
    deactivate grid

    engine->>cell: isEmpty()
    activate cell
    cell-->>engine: boolean
    deactivate cell

    alt cell is not empty
        engine-->>engine: throw PlacementException
    end

    alt type != ROAD
        engine->>grid: isConnectedToRoadNetwork(row, col)
        activate grid
        grid-->>engine: boolean
        deactivate grid

        alt not connected
            engine-->>engine: throw PlacementException
        end
    end

    engine->>factory: createBuilding(type)
    activate factory
    create participant newB as newB : Building
    factory->>newB: <<create>>
    factory-->>engine: newB : Building
    deactivate factory

    engine->>newB: getConstructionCost()
    activate newB
    newB-->>engine: double
    deactivate newB

    engine->>state: getBudget()
    activate state
    state-->>engine: double
    deactivate state

    alt budget < constructionCost
        engine-->>engine: throw PlacementException
    end

    engine->>state: updateBudget(-constructionCost)
    engine->>cell: setOccupant(newB)

    engine->>state: notifyObservers()
    activate state
    loop for each registered observer
        state->>obs: onCityStateUpdated(cityState)
    end
    deactivate state

    deactivate engine
```

### 4.3 ISD – activatePolicy(policyName)

Corresponds to SSD §2.3. Shows policy swap and observer notification.

```mermaid
sequenceDiagram
    participant engine as :SimulationEngine
    participant state as :CityState
    participant obs as obs : CityStateObserver

    activate engine
    engine->>engine: resolve policyName to CityPolicy instance
    engine->>engine: setActivePolicy(newPolicy)
    engine->>state: logEvent("Policy changed to " + policyName)

    loop for each registered observer
        engine->>obs: onCityStateUpdated(cityState)
    end
    deactivate engine
```

---

## Appendix – Package Structure

```
src/main/java/citylogic/
├── Main.java
├── domain/
│   ├── CityState.java
│   ├── SatisfactionIndices.java
│   ├── CityGrid.java
│   └── GridCell.java
├── model/
│   ├── Building.java              (abstract)
│   ├── ResidentialBuilding.java
│   ├── IndustrialBuilding.java
│   ├── CommercialBuilding.java
│   ├── PowerPlant.java
│   ├── WaterTower.java
│   ├── Park.java
│   ├── Road.java
│   └── BuildingType.java          (enum)
├── factory/
│   └── BuildingFactory.java
├── engine/
│   ├── SimulationEngine.java
│   └── PlacementException.java
├── policy/
│   ├── CityPolicy.java            (interface)
│   ├── IndustrialExpansionPolicy.java
│   └── EnvironmentalTaxPolicy.java
├── observer/
│   ├── CityStateObserver.java     (interface)
│   └── StatusLogger.java
├── event/
│   ├── RandomEvent.java           (interface)
│   ├── FireEvent.java
│   ├── EconomicCrashEvent.java
│   ├── HeatwaveEvent.java
│   ├── RobberyEvent.java
│   ├── AttackEvent.java
│   ├── BankLoanEvent.java
│   └── WildfireEvent.java
├── persistence/
│   ├── PersistenceManager.java
│   ├── CitySnapshot.java
│   └── GridCellDto.java
└── view/
    └── CityDashboard.java
```
