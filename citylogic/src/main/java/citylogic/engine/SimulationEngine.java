package citylogic.engine;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;
import citylogic.domain.GridCell;
import citylogic.event.AttackEvent;
import citylogic.event.BankLoanEvent;
import citylogic.event.EconomicCrashEvent;
import citylogic.event.FireEvent;
import citylogic.event.HeatwaveEvent;
import citylogic.event.RandomEvent;
import citylogic.event.RobberyEvent;
import citylogic.event.WildfireEvent;
import citylogic.factory.BuildingFactory;
import citylogic.model.Building;
import citylogic.model.BuildingType;
import citylogic.model.IndustrialBuilding;
import citylogic.observer.StatusLogger;
import citylogic.persistence.PersistenceManager;
import citylogic.policy.CityPolicy;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Controller (GRASP) for the simulation.
 * Receives all system operations from the UI layer and coordinates domain objects.
 * Implements:
 *  - US-01 (initialization), US-02 (placement), US-12 (demolition)
 *  - US-04 (building creation via Factory), US-05 (tick mechanism), US-06 (growth rules)
 *  - US-03/US-13/US-15 (causal chain: Buildings→Indices→Derived Metrics)
 *  - US-07 (activate/deactivate city policies via Strategy Pattern)
 *  - US-10 (save city state to JSON), US-11 (load city state from JSON)
 *  - US-14 (dynamic random events via Observer Pattern)
 *
 * Modified mechanics:
 *  - MECHANIC 1: demolishBuilding applica una perdita dinamica di Jobs per le industrie
 *  - MECHANIC 2: nextTick applica il Park Buff (–50% pollution) alle industrie vicine a parchi
 *  - MECHANIC 3: delegato a EnvironmentalTaxPolicy e IndustrialExpansionPolicy (×0.85 / ×1.15)
 */
public class SimulationEngine {

    private static final int DEFAULT_GRID_WIDTH = 20;
    private static final int DEFAULT_GRID_HEIGHT = 20;
    private static final double DEFAULT_INITIAL_BUDGET = 10000.0;
    private static final double INDUSTRIAL_HEALTH_PENALTY = -3.0;
    private static final int INDUSTRIAL_PENALTY_RADIUS = 2;
    private static final int POWER_PLANT_RADIUS = 3;
    private static final int WATER_TOWER_RADIUS = 3;
    private static final int PARK_RADIUS = 2; // MECHANIC 2: raggio di influenza del parco
    private static final double NATURAL_MORTALITY_RATE = 0.005;
    private static final int RESIDENTIAL_CAPACITY_PER_CELL = 40;
    private static final int MAX_BIRTHS_PER_TICK = 60;
    public static final int MAX_POPULATION_PER_RESIDENTIAL = 50;

    private CityGrid grid;
    private CityState cityState;
    private final BuildingFactory factory;
    private CityPolicy activePolicy;
    private final List<String> eventLog;
    private final PersistenceManager persistenceManager;
    private final List<RandomEvent> registeredEvents;
    private final Random random;
    private final StatusLogger statusLogger;
    private boolean randomEventsEnabled;
    private boolean fireLastTick;
    private boolean autoConstructEnabled;

    /**
     * Creates a new simulation with the specified grid dimensions and initial budget.
     * Satisfies US-01: all metrics are initialized to defaults, grid is empty, tick = 0.
     */
    public SimulationEngine(int gridWidth, int gridHeight, double initialBudget) {
        this.grid = new CityGrid(gridWidth, gridHeight);
        this.cityState = new CityState(initialBudget);
        this.factory = new BuildingFactory();
        this.activePolicy = null;
        this.eventLog = new ArrayList<>();
        this.persistenceManager = new PersistenceManager();
        this.registeredEvents = new ArrayList<>();
        this.random = new Random();
        this.statusLogger = new StatusLogger();
        this.randomEventsEnabled = true;
        this.fireLastTick = false;
        this.autoConstructEnabled = false;

        // Register default random events (US-14)
        registeredEvents.add(new FireEvent());
        registeredEvents.add(new EconomicCrashEvent());
        registeredEvents.add(new HeatwaveEvent());
        registeredEvents.add(new RobberyEvent());
        registeredEvents.add(new AttackEvent());
        registeredEvents.add(new BankLoanEvent());

        // Register the status logger as observer (US-09)
        cityState.registerObserver(statusLogger);
    }

    /**
     * Creates a new simulation with default parameters (20x20 grid, 10000 budget).
     */
    public SimulationEngine() {
        this(DEFAULT_GRID_WIDTH, DEFAULT_GRID_HEIGHT, DEFAULT_INITIAL_BUDGET);
    }

    /**
     * Resets the simulation to its initial state (same as a fresh start).
     * Preserves the current grid dimensions, initial budget, and registered observers.
     */
    public void reset(double initialBudget) {
        List<citylogic.observer.CityStateObserver> existingObservers = this.cityState.getObservers();
        int w = grid.getWidth();
        int h = grid.getHeight();
        this.grid = new CityGrid(w, h);
        this.cityState = new CityState(initialBudget);
        this.activePolicy = null;
        this.eventLog.clear();
        this.registeredEvents.clear();
        this.randomEventsEnabled = true;
        this.fireLastTick = false;
        this.autoConstructEnabled = false;

        registeredEvents.add(new FireEvent());
        registeredEvents.add(new EconomicCrashEvent());
        registeredEvents.add(new HeatwaveEvent());
        registeredEvents.add(new RobberyEvent());
        registeredEvents.add(new AttackEvent());
        registeredEvents.add(new BankLoanEvent());

        cityState.registerObserver(statusLogger);
        for (citylogic.observer.CityStateObserver obs : existingObservers) {
            if (obs != statusLogger) {
                cityState.registerObserver(obs);
            }
        }
        statusLogger.clear();
        cityState.notifyObservers();
    }

    /**
     * Places a building of the given type at the specified grid position.
     * Satisfies US-02 acceptance criteria:
     * - Cell must be empty
     * - Non-road buildings must be adjacent to the road network
     * - Budget must be sufficient
     * - Construction cost is deducted from budget
     * - Industrial buildings near residential cells apply health penalty
     *
     * @throws PlacementException if placement is rejected
     */
    public void placeBuilding(BuildingType type, int row, int col) {
        GridCell cell = grid.getCell(row, col);

        // Check cell is empty
        if (!cell.isEmpty()) {
            throw new PlacementException("Cell (" + row + ", " + col + ") is already occupied.");
        }

        // Check road connectivity (roads themselves don't need road adjacency)
        if (type != BuildingType.ROAD) {
            if (!grid.isConnectedToRoadNetwork(row, col)) {
                throw new PlacementException(
                        "Cell (" + row + ", " + col + ") is not adjacent to the road network.");
            }
        }

        // Create building via factory
        Building building = factory.createBuilding(type);

        // Check budget
        double cost = building.getConstructionCost();
        if (cityState.getBudget() < cost) {
            throw new PlacementException(
                    "Insufficient budget. Required: " + cost + ", available: " + cityState.getBudget());
        }

        // Deduct cost and place
        cityState.updateBudget(-cost);
        cell.setOccupant(building);

        // Industrial proximity penalty: if placing an industrial building,
        // check for nearby residential; if placing residential, check for nearby industrial
        applyIndustrialProximityPenalty(type, row, col);

        // Notify observers
        cityState.notifyObservers();
    }

    /**
     * Demolishes the building at the specified grid position.
     * Satisfies US-12 acceptance criteria:
     * - Refunds a configurable percentage of construction cost
     * - Cell returns to empty status
     * - Metrics and indices are recalculated on next tick
     *
     * MECHANIC 1 — Demolizione Industrie:
     *   Se l'edificio demolito è un IndustrialBuilding, la perdita di Jobs
     *   non è fissa ma calcolata come: -(totalJobs / numeroIndustrieAttuali).
     *   Il delta viene applicato prima di applyRemovalEffect (che non tocca più Jobs).
     *
     * @throws PlacementException if the cell is empty
     */
    public void demolishBuilding(int row, int col) {
        GridCell cell = grid.getCell(row, col);

        if (cell.isEmpty()) {
            throw new PlacementException("Cell (" + row + ", " + col + ") is empty — nothing to demolish.");
        }

        Building building = cell.getOccupant();

        // Check population/residential ratio constraint
        if (building.getType() == BuildingType.RESIDENTIAL) {
            String ratioViolation = checkResidentialRatioAfterRemoval();
            if (ratioViolation != null) {
                throw new PlacementException(ratioViolation);
            }
        }

        double refund = building.getDemolitionRefund();

        // Refund partial cost
        cityState.updateBudget(refund);

        // MECHANIC 1: calcolo dinamico della perdita di Jobs per le industrie
        if (building.getType() == BuildingType.INDUSTRIAL) {
            long industrialCount = grid.getOccupiedCells().stream()
                    .filter(c -> c.getOccupant().getType() == BuildingType.INDUSTRIAL)
                    .count();
            if (industrialCount > 0) {
                double jobsLoss = -(cityState.getIndices().getJobs() / industrialCount);
                cityState.updateIndices(jobsLoss, 0, 0);
            }
        }

        // Apply removal corrections (pollution, health, safety — Jobs gestiti sopra per le industrie)
        building.applyRemovalEffect(cityState);

        // Remove building from grid
        cell.clearOccupant();

        // Notify observers
        cityState.notifyObservers();
    }

    /**
     * Advances the simulation by one tick (US-05).
     * Deterministic update sequence:
     *  Step 1 — Reset per-tick resource accumulators
     *  Step 2 — Buildings apply effects → Budget, Pollution, resource supply/demand, Satisfaction Indices
     *            (MECHANIC 2: le industrie usano applyTickEffectWithParkModifier)
     *  Step 3 — Active policy applies modifiers to Indices and global metrics
     *  Step 4 — Trigger random events with configured probability (US-14)
     *  Step 5 — Evaluate resource constraints (US-13): flag deficits in event log
    *  Step 6 — Evaluate spatial/resource growth rules per cell (US-06)
     *  Step 7 — Compute and apply population growth derived from Jobs index (US-15)
     *  Step 8 — Increment tick counter
     *  Step 9 — Forward event log to StatusLogger (US-09)
     *  Step 10 — Notify all registered observers (dashboard, logger)
     */
    public void nextTick() {
        eventLog.clear();

        // 1. Reset per-tick resource accumulators
        cityState.resetTickAccumulators();

        // 2. Apply building effects (Budget, Pollution, Indices, resource supply/demand)
        //    MECHANIC 2 — Park Buff: le industrie vicine a un parco producono il 50% di pollution in meno
        for (GridCell cell : grid.getOccupiedCells()) {
            Building occupant = cell.getOccupant();

            if (occupant.getType() == BuildingType.INDUSTRIAL) {
                IndustrialBuilding industry = (IndustrialBuilding) occupant;
                boolean parkNearby = hasParkInRadius(cell.getRow(), cell.getCol());
                industry.applyTickEffectWithParkModifier(cityState, parkNearby);
            } else {
                occupant.applyTickEffect(cityState);
            }
        }

        // 2b. Natural pollution decay (2% per tick)
        double currentPollution = cityState.getPollution();
        if (currentPollution > 0) {
            cityState.setPollution(currentPollution * 0.98);
        }

        // 3. Apply active policy if set (US-07: Strategy Pattern)
        if (activePolicy != null) {
            activePolicy.applyPolicy(cityState);
            eventLog.add("Policy applied: " + activePolicy.getName());
        }

        // 4. Trigger random events (US-14)
        boolean fireThisTick = false;
        if (randomEventsEnabled) {
            double currentSafety = cityState.getIndices().getSafety();

            for (RandomEvent event : registeredEvents) {
                // Compute effective probability: safety-dependent for Robbery/Attack
                double effectiveProb;
                if (event instanceof RobberyEvent re) {
                    effectiveProb = re.getEffectiveProbability(currentSafety);
                } else if (event instanceof AttackEvent ae) {
                    effectiveProb = ae.getEffectiveProbability(currentSafety);
                } else {
                    effectiveProb = event.getProbability();
                }

                if (random.nextDouble() < effectiveProb) {
                    List<String> eventMessages = event.apply(cityState, grid);
                    eventLog.addAll(eventMessages);
                    if (event instanceof FireEvent) {
                        fireThisTick = true;
                    }
                }
            }

            // Conditional wildfire: can only trigger if fire occurred last tick
            if (fireLastTick) {
                WildfireEvent wildfire = new WildfireEvent();
                if (random.nextDouble() < wildfire.getProbability()) {
                    List<String> wildfireMessages = wildfire.apply(cityState, grid);
                    eventLog.addAll(wildfireMessages);
                }
            }
        }
        fireLastTick = fireThisTick;

        // 5. Evaluate resource constraints (US-13)
        boolean electricityDeficit = cityState.getElectricityBalance() < 0;
        boolean waterDeficit = cityState.getWaterBalance() < 0;
        if (electricityDeficit) {
            eventLog.add(String.format(
                "Resource deficit: electricity demand %.1f > supply %.1f",
                cityState.getElectricityDemand(),
                cityState.getElectricitySupply()));
        }
        if (waterDeficit) {
            eventLog.add(String.format(
                "Resource deficit: water demand %.1f > supply %.1f",
                cityState.getWaterDemand(),
                cityState.getWaterSupply()));
        }

    

        // 6. Compute population growth from Jobs index (US-15),
        //    constrained by resources and power plant proximity (US-06/US-13)
        boolean resourcesSufficient = !electricityDeficit && !waterDeficit;
        int populationGrowth = computePopulationGrowth(resourcesSufficient);
        if (populationGrowth != 0) {
            cityState.updatePopulation(populationGrowth);
        }

        // 7. Increment tick counter
        cityState.incrementTick();

        // 8. Auto-construct if enabled (before StatusLogger so messages are logged)
        if (autoConstructEnabled) {
            tryAutoConstruct();
        }

        // 9. Forward event log to StatusLogger (US-09)
        for (String msg : eventLog) {
            statusLogger.addEvent(msg);
        }

        // 10. Notify observers (dashboard, logger)
        cityState.notifyObservers();
    }

    /**
     * Computes population growth for this tick (US-05 step 4, US-06).
     * Growth rate is derived from Jobs index (US-15).
     * Each residential cell is checked individually against spatial and resource rules:
     *  - Power plant must exist within POWER_PLANT_RADIUS (US-06a)
     *  - Water tower must exist within WATER_TOWER_RADIUS (US-06a)
     *  - Total electricity and water supply must cover demand (US-06b)
     * Growth rule violations are silently skipped (not logged to the event log).
     */
    private int computePopulationGrowth(boolean resourcesSufficient) {
        int growingResidentialCount = 0;
        int residentialCount = 0;

        for (GridCell cell : grid.getOccupiedCells()) {
            Building building = cell.getOccupant();
            if (building.getType() != BuildingType.RESIDENTIAL) {
                continue;
            }
            residentialCount++;
            int r = cell.getRow();
            int c = cell.getCol();

            boolean powerNearby = hasPowerPlantInRadius(r, c);
            boolean waterNearby = hasWaterTowerInRadius(r, c);
            if (!powerNearby || !waterNearby) {
                continue;
            }

            // US-06b: Check resource sufficiency — silently skip, no log entry
            if (!resourcesSufficient) {
                continue;
            }

            growingResidentialCount++;
        }

        if (residentialCount == 0 || growingResidentialCount == 0) {
            // Even without growth, natural mortality still applies
            int deaths = (int) (cityState.getPopulation() * NATURAL_MORTALITY_RATE);
            return -deaths;
        }

        int currentPop = cityState.getPopulation();

        // Residential capacity limits growth (prevents exponential runaway).
        int carryingCapacity = residentialCount * RESIDENTIAL_CAPACITY_PER_CELL;
        int remainingCapacity = Math.max(0, carryingCapacity - currentPop);

        // Causal chain rebalanced: jobs drives growth, but happiness, health, safety,
        // and resource availability modulate it.
        double jobsFactor = cityState.getIndices().getJobs() / 100.0;
        double happinessFactor = cityState.getHappiness() / 100.0;
        double healthFactor = cityState.getIndices().getHealth() / 100.0;
        double safetyFactor = cityState.getIndices().getSafety() / 100.0;
        double qualityFactor = (0.40 * jobsFactor)
            + (0.25 * happinessFactor)
            + (0.20 * healthFactor)
            + (0.15 * safetyFactor);

        double servicedShare = (double) growingResidentialCount / residentialCount;
        double capacityPressure = (double) remainingCapacity / Math.max(1, carryingCapacity);

        // Base births from available serviced housing, slowed by quality/capacity terms.
        double rawBirths = growingResidentialCount
            * 1.2
            * qualityFactor
            * servicedShare
            * capacityPressure;
        int births = (int) Math.floor(rawBirths);
        if (growingResidentialCount > 0 && remainingCapacity > 0) {
            births = Math.max(1, births);
        }
        births = Math.min(births, Math.min(remainingCapacity, MAX_BIRTHS_PER_TICK));

        // Natural mortality: always applied.
        int deaths = Math.max(0, (int) Math.floor(currentPop * NATURAL_MORTALITY_RATE));

        // Net change clamped to int bounds.
        long net = (long) births - deaths;
        if (net > Integer.MAX_VALUE) return Integer.MAX_VALUE;
        if (net < Integer.MIN_VALUE) return Integer.MIN_VALUE;
        return (int) net;
    }

    /**
     * Checks whether a Power Plant exists within the configured radius of (row, col).
     */
    private boolean hasPowerPlantInRadius(int row, int col) {
        for (GridCell neighbour : grid.getNeighbours(row, col, POWER_PLANT_RADIUS)) {
            if (!neighbour.isEmpty()
                    && neighbour.getOccupant().getType() == BuildingType.POWER_PLANT) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks whether a Water Tower exists within the configured radius of (row, col).
     */
    private boolean hasWaterTowerInRadius(int row, int col) {
        for (GridCell neighbour : grid.getNeighbours(row, col, WATER_TOWER_RADIUS)) {
            if (!neighbour.isEmpty()
                    && neighbour.getOccupant().getType() == BuildingType.WATER_TOWER) {
                return true;
            }
        }
        return false;
    }

    /**
     * MECHANIC 2 — Park Buff:
     * Checks whether a Park exists within PARK_RADIUS cells of (row, col).
     * Used by nextTick() to halve the pollution of nearby industrial buildings.
     */
    private boolean hasParkInRadius(int row, int col) {
        for (GridCell neighbour : grid.getNeighbours(row, col, PARK_RADIUS)) {
            if (!neighbour.isEmpty()
                    && neighbour.getOccupant().getType() == BuildingType.PARK) {
                return true;
            }
        }
        return false;
    }

    /**
     * Activates a city policy (US-07). Only one policy is active at a time;
     * the new policy replaces any previously active one. The change takes
     * effect from the next tick onward.
     */
    public void activatePolicy(CityPolicy policy) {
        String oldName = (this.activePolicy != null) ? this.activePolicy.getName() : "None";
        String newName = (policy != null) ? policy.getName() : "None";
        this.activePolicy = policy;
        String msg = "Policy changed: " + oldName + " → " + newName;
        eventLog.add(msg);
        statusLogger.addEvent(msg);
    }

    /**
     * Deactivates the current policy (US-07). No policy modifiers will be
     * applied in subsequent ticks until a new policy is activated.
     */
    public void deactivatePolicy() {
        String oldName = (this.activePolicy != null) ? this.activePolicy.getName() : "None";
        this.activePolicy = null;
        String msg = "Policy changed: " + oldName + " → None";
        eventLog.add(msg);
        statusLogger.addEvent(msg);
    }

    public CityPolicy getActivePolicy() {
        return activePolicy;
    }

    public CityState getCityState() {
        return cityState;
    }

    public CityGrid getCityGrid() {
        return grid;
    }

    /**
     * Saves the full simulation state to a JSON file (US-10).
     * Serializes grid layout, building types, global metrics, Satisfaction
     * Indices, tick number, and active policy name.
     *
     * @param filePath path to the target JSON file
     * @throws IOException if writing fails
     */
    public void saveCity(String filePath) throws IOException {
        persistenceManager.save(filePath, grid, cityState, activePolicy);
    }

    /**
     * Loads a simulation state from a JSON file (US-11).
     * Restores grid, buildings, metrics, indices, tick, and active policy.
     * After loading the simulation is immediately operational.
     *
     * @param filePath path to the JSON file
     * @throws IOException if reading or parsing fails
     */
    public void loadCity(String filePath) throws IOException {
        PersistenceManager.RestoredState restored = persistenceManager.restore(
                persistenceManager.load(filePath));
        // Transfer observers from old CityState to the restored one
        List<citylogic.observer.CityStateObserver> existingObservers = this.cityState.getObservers();
        this.grid = restored.getGrid();
        this.cityState = restored.getCityState();
        for (citylogic.observer.CityStateObserver obs : existingObservers) {
            this.cityState.registerObserver(obs);
        }
        this.activePolicy = restored.getActivePolicy();
        this.eventLog.clear();
        cityState.notifyObservers();
    }

    /**
     * Returns the event log entries recorded during the last tick.
     * Includes resource deficit warnings and growth constraint messages.
     */
    public List<String> getEventLog() {
        return List.copyOf(eventLog);
    }

    // -----------------------------------------------------------------------
    // Placement & demolition validation helpers (UI preview)
    // -----------------------------------------------------------------------

    /**
     * Validates whether a building of the given type can be placed at (row, col)
     * without actually modifying the game state.
     * @return null if placement is legal; otherwise a human-readable reason string
     */
    public String canPlaceBuilding(BuildingType type, int row, int col) {
        if (row < 0 || row >= grid.getHeight() || col < 0 || col >= grid.getWidth()) {
            return "Out of grid bounds.";
        }
        GridCell cell = grid.getCell(row, col);
        if (!cell.isEmpty()) {
            return "Cell is already occupied by " + cell.getOccupant().getType() + ".";
        }
        if (type != BuildingType.ROAD && !grid.isConnectedToRoadNetwork(row, col)) {
            return "Not adjacent to road network.";
        }
        double cost = factory.createBuilding(type).getConstructionCost();
        if (cityState.getBudget() < cost) {
            return "Insufficient budget (need " + cost + ", have " + String.format("%.1f", cityState.getBudget()) + ").";
        }
        return null; // legal
    }

    /**
     * Validates whether the building at (row, col) can be demolished.
     * Rules:
     *  - Cannot demolish an empty cell
     *  - Cannot remove a road if any non-road building adjacent to it
     *    would lose its only road connection
     *  - Cannot remove a PowerPlant if it's the last one
     *  - Cannot remove a WaterTower if it's the last one
     * @return null if demolition is legal; otherwise a human-readable reason string
     */
    public String canDemolish(int row, int col) {
        if (row < 0 || row >= grid.getHeight() || col < 0 || col >= grid.getWidth()) {
            return "Out of grid bounds.";
        }
        GridCell cell = grid.getCell(row, col);
        if (cell.isEmpty()) {
            return "Cell is empty.";
        }
        BuildingType bt = cell.getOccupant().getType();

        // Protect last PowerPlant / WaterTower
        if (bt == BuildingType.POWER_PLANT) {
            long count = grid.getOccupiedCells().stream()
                    .filter(c -> c.getOccupant().getType() == BuildingType.POWER_PLANT).count();
            if (count <= 1) return "Cannot remove the last Power Plant.";
        }
        if (bt == BuildingType.WATER_TOWER) {
            long count = grid.getOccupiedCells().stream()
                    .filter(c -> c.getOccupant().getType() == BuildingType.WATER_TOWER).count();
            if (count <= 1) return "Cannot remove the last Water Tower.";
        }

        // Population/residential ratio check
        if (bt == BuildingType.RESIDENTIAL) {
            String ratioViolation = checkResidentialRatioAfterRemoval();
            if (ratioViolation != null) return ratioViolation;
        }

        // Road dependency check: if removing this road, would any adjacent non-road building
        // lose its road connection?
        if (bt == BuildingType.ROAD) {
            int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
            for (int[] d : dirs) {
                int nr = row + d[0], nc = col + d[1];
                if (nr < 0 || nr >= grid.getHeight() || nc < 0 || nc >= grid.getWidth()) continue;
                GridCell adj = grid.getCell(nr, nc);
                if (adj.isEmpty()) continue;
                if (adj.getOccupant().getType() == BuildingType.ROAD) continue;
                // This adjacent building relies on roads; check if it has another road neighbor
                boolean hasOtherRoad = false;
                for (int[] d2 : dirs) {
                    int nnr = nr + d2[0], nnc = nc + d2[1];
                    if (nnr == row && nnc == col) continue; // skip the road being removed
                    if (nnr < 0 || nnr >= grid.getHeight() || nnc < 0 || nnc >= grid.getWidth()) continue;
                    GridCell nn = grid.getCell(nnr, nnc);
                    if (!nn.isEmpty() && nn.getOccupant().getType() == BuildingType.ROAD) {
                        hasOtherRoad = true;
                        break;
                    }
                }
                if (!hasOtherRoad) {
                    return "Cannot remove: " + adj.getOccupant().getType() + " at (" + nr + "," + nc + ") would lose road connection.";
                }
            }
        }
        return null; // legal
    }

    /**
     * Checks whether removing one residential building would exceed the
     * MAX_POPULATION_PER_RESIDENTIAL ratio.
     * @return null if removal is safe; otherwise a human-readable reason string
     */
    private String checkResidentialRatioAfterRemoval() {
        long residentialCount = grid.getOccupiedCells().stream()
                .filter(c -> c.getOccupant().getType() == BuildingType.RESIDENTIAL).count();
        int population = cityState.getPopulation();
        long remainingResidential = residentialCount - 1;
        if (remainingResidential <= 0) {
            if (population > 0) {
                return "Cannot demolish residential building: no remaining residential buildings to house "
                        + population + " residents.";
            }
            return null;
        }
        double ratioAfterRemoval = (double) population / remainingResidential;
        if (ratioAfterRemoval > MAX_POPULATION_PER_RESIDENTIAL) {
            return "Cannot demolish residential building: population/residential ratio would be "
                    + String.format("%.1f", ratioAfterRemoval)
                    + " (max allowed: " + MAX_POPULATION_PER_RESIDENTIAL + ").";
        }
        return null;
    }

    /**
     * Safely demolishes a building after validating dependencies.
     * @throws PlacementException if demolition is not allowed
     */
    public void safeDemolish(int row, int col) {
        String reason = canDemolish(row, col);
        if (reason != null) {
            throw new PlacementException(reason);
        }
        demolishBuilding(row, col);
    }

    /**
     * Returns the BuildingFactory for cost/info queries.
     */
    public BuildingFactory getFactory() {
        return factory;
    }

    /**
     * Applies the health penalty when industrial and residential buildings
     * are within INDUSTRIAL_PENALTY_RADIUS cells of each other.
     */
    private void applyIndustrialProximityPenalty(BuildingType placedType, int row, int col) {
        if (placedType == BuildingType.INDUSTRIAL) {
            // Check if any residential building is nearby
            for (GridCell neighbour : grid.getNeighbours(row, col, INDUSTRIAL_PENALTY_RADIUS)) {
                if (!neighbour.isEmpty()
                        && neighbour.getOccupant().getType() == BuildingType.RESIDENTIAL) {
                    cityState.updateIndices(0, INDUSTRIAL_HEALTH_PENALTY, 0);
                }
            }
        } else if (placedType == BuildingType.RESIDENTIAL) {
            // Check if any industrial building is nearby
            for (GridCell neighbour : grid.getNeighbours(row, col, INDUSTRIAL_PENALTY_RADIUS)) {
                if (!neighbour.isEmpty()
                        && neighbour.getOccupant().getType() == BuildingType.INDUSTRIAL) {
                    cityState.updateIndices(0, INDUSTRIAL_HEALTH_PENALTY, 0);
                }
            }
        }
    }

    /** Returns the StatusLogger attached to this engine (US-09). */
    public StatusLogger getStatusLogger() {
        return statusLogger;
    }

    /** Returns the registered random events. */
    public List<RandomEvent> getRegisteredEvents() {
        return List.copyOf(registeredEvents);
    }

    /** Registers an additional random event (US-14). */
    public void registerEvent(RandomEvent event) {
        registeredEvents.add(event);
    }

    /** Enables or disables random event evaluation during nextTick. */
    public void setRandomEventsEnabled(boolean enabled) {
        this.randomEventsEnabled = enabled;
    }

    /** Returns whether random events are enabled. */
    public boolean isRandomEventsEnabled() {
        return randomEventsEnabled;
    }

    /** Enables or disables automatic building construction each tick. */
    public void setAutoConstructEnabled(boolean enabled) {
        this.autoConstructEnabled = enabled;
    }

    /** Returns whether automatic construction is active. */
    public boolean isAutoConstructEnabled() {
        return autoConstructEnabled;
    }

    /**
     * Attempts to automatically construct one building per tick.
     * Priority order:
     *  1. Fix actual electricity deficit (balance < 0) → build PowerPlant
     *  2. Fix actual water deficit (balance < 0) → build WaterTower
     *  3. Extend road network if no empty road-adjacent slot exists
     *  4. Build a regular building (Residential/Commercial/Industrial/Park at 6:2:1:1 ratio)
     *     only when budget covers cost and resources won't go into deficit
     */
    private void tryAutoConstruct() {
        boolean elecDeficit = cityState.getElectricityBalance() < 0;
        boolean waterDeficit = cityState.getWaterBalance() < 0;

        if (elecDeficit && tryBuildInfrastructure(BuildingType.POWER_PLANT)) return;
        if (waterDeficit && tryBuildInfrastructure(BuildingType.WATER_TOWER)) return;

        // Extend road if no free adjacent slot
        List<GridCell> freeSlots = getFreeRoadAdjacentCells();
        if (freeSlots.isEmpty()) {
            tryExtendRoad();
            return;
        }

        // Choose building type by ratio 6:2:1:1 (Residential:Commercial:Industrial:Park)
        // Parks are built at the same frequency as Industrial buildings, keeping the city
        // green without sacrificing economic growth.
        int residential = 0, commercial = 0, industrial = 0, park = 0;
        for (GridCell cell : grid.getOccupiedCells()) {
            BuildingType bt = cell.getOccupant().getType();
            if (bt == BuildingType.RESIDENTIAL) residential++;
            else if (bt == BuildingType.COMMERCIAL) commercial++;
            else if (bt == BuildingType.INDUSTRIAL) industrial++;
            else if (bt == BuildingType.PARK) park++;
        }
        double rRatio = residential / 6.0;
        double cRatio = commercial / 2.0;
        double iRatio = industrial / 1.0;
        double pRatio = park / 1.0;
        BuildingType chosen;
        if (rRatio <= cRatio && rRatio <= iRatio && rRatio <= pRatio) chosen = BuildingType.RESIDENTIAL;
        else if (cRatio <= iRatio && cRatio <= pRatio)                 chosen = BuildingType.COMMERCIAL;
        else if (iRatio <= pRatio)                                     chosen = BuildingType.INDUSTRIAL;
        else                                                           chosen = BuildingType.PARK;

        Building proto = factory.createBuilding(chosen);
        if (cityState.getBudget() < proto.getConstructionCost()) return;
        // Ensure placing this building won't immediately push a resource into deficit
        if (cityState.getElectricityBalance() - proto.getElectricityConsumption() < 0) {
            if (!tryBuildInfrastructure(BuildingType.POWER_PLANT)) return;
            return;
        }
        if (cityState.getWaterBalance() - proto.getWaterConsumption() < 0) {
            if (!tryBuildInfrastructure(BuildingType.WATER_TOWER)) return;
            return;
        }

        GridCell target = freeSlots.get(0);
        cityState.updateBudget(-proto.getConstructionCost());
        target.setOccupant(proto);
        applyIndustrialProximityPenalty(chosen, target.getRow(), target.getCol());
        eventLog.add("Auto-build: " + chosen + " placed at (" + target.getRow() + "," + target.getCol() + ")");
    }

    /**
     * Tries to place an infrastructure building (PowerPlant or WaterTower)
     * on the first available road-adjacent empty cell.
     * @return true if the building was placed, false otherwise
     */
    private boolean tryBuildInfrastructure(BuildingType type) {
        Building b = factory.createBuilding(type);
        if (cityState.getBudget() < b.getConstructionCost()) return false;
        List<GridCell> slots = getFreeRoadAdjacentCells();
        if (slots.isEmpty()) return false;
        GridCell target = slots.get(0);
        cityState.updateBudget(-b.getConstructionCost());
        target.setOccupant(b);
        eventLog.add("Auto-build: " + type + " placed at (" + target.getRow() + "," + target.getCol() + ")");
        return true;
    }

    /**
     * Returns all empty cells that are orthogonally adjacent to at least one road cell.
     */
    private List<GridCell> getFreeRoadAdjacentCells() {
        List<GridCell> result = new ArrayList<>();
        int h = grid.getHeight();
        int w = grid.getWidth();
        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                GridCell cell = grid.getCell(r, c);
                if (cell.isEmpty() && grid.isConnectedToRoadNetwork(r, c)) {
                    result.add(cell);
                }
            }
        }
        return result;
    }

    /**
     * Extends the road network by a segment of ROAD_EXTENSION_LENGTH cells.
     * Finds the last cell of the current road spine (rightmost/bottommost)
     * and continues in the same direction until ROAD_EXTENSION_LENGTH new road
     * cells are placed or the grid boundary is reached.
     * This opens multiple new road-adjacent slots at once for faster city growth.
     */
    private static final int ROAD_EXTENSION_LENGTH = 4;

    private void tryExtendRoad() {
        if (cityState.getBudget() < 50.0) return;
        int h = grid.getHeight();
        int w = grid.getWidth();

        // Find the "tip" of the road: scan east then south to find the road cell
        // with the highest column, then the highest row within that column.
        int tipR = -1, tipC = -1;
        for (int c = w - 1; c >= 0; c--) {
            for (int r = 0; r < h; r++) {
                GridCell cell = grid.getCell(r, c);
                if (!cell.isEmpty() && cell.getOccupant().getType() == BuildingType.ROAD) {
                    if (c > tipC || (c == tipC && r > tipR)) {
                        tipR = r;
                        tipC = c;
                    }
                }
            }
            if (tipC >= 0) break; // found rightmost road column
        }
        if (tipR < 0) return; // no road exists

        // Try to extend east first, then south
        int[][] primaryDirs = {{0, 1}, {1, 0}};
        for (int[] d : primaryDirs) {
            int r = tipR, c = tipC;
            int placed = 0;
            for (int i = 0; i < ROAD_EXTENSION_LENGTH; i++) {
                int nr = r + d[0], nc = c + d[1];
                if (nr < 0 || nr >= h || nc < 0 || nc >= w) break;
                GridCell next = grid.getCell(nr, nc);
                if (!next.isEmpty()) break;
                if (cityState.getBudget() < 50.0) break;
                cityState.updateBudget(-50.0);
                next.setOccupant(factory.createBuilding(BuildingType.ROAD));
                eventLog.add("Auto-build: ROAD extended to (" + nr + "," + nc + ")");
                r = nr; c = nc;
                placed++;
            }
            if (placed > 0) return;
        }
    }
}