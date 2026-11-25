package citylogic.event;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;
import citylogic.domain.GridCell;
import citylogic.engine.SimulationEngine;
import citylogic.model.BuildingType;

import java.util.ArrayList;
import java.util.List;

/**
 * Random event: Terrorist Attack.
 * Destroys one building (same last-of-kind protection rules as Fire),
 * heavily reduces Safety and Health, and costs emergency budget.
 * Its effective probability scales inversely with Safety — an unsafe
 * city is more vulnerable.
 */
public class AttackEvent implements RandomEvent {

    private static final String NAME = "Terrorist Attack";
    private static final double DEFAULT_BASE_PROBABILITY = 0.008;
    private static final double EMERGENCY_COST = 1000.0;
    private static final double SAFETY_PENALTY = -8.0;
    private static final double HEALTH_PENALTY = -4.0;
    private static final double JOBS_PENALTY = -2.0;
    private static final int CASUALTIES = 5;

    private final double baseProbability;

    public AttackEvent() {
        this(DEFAULT_BASE_PROBABILITY);
    }

    public AttackEvent(double baseProbability) {
        this.baseProbability = baseProbability;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public double getProbability() {
        return baseProbability;
    }

    /**
     * Returns the effective probability given the current safety level.
     * Rarer than Robbery even at maximum insecurity.
     */
    public double getEffectiveProbability(double currentSafety) {
        return baseProbability * (100.0 - Math.max(0, Math.min(100, currentSafety))) / 100.0;
    }

    @Override
    public List<String> apply(CityState state, CityGrid grid) {
        List<String> log = new ArrayList<>();
        List<GridCell> candidates = getBurnableCandidates(grid, state);

        // Destroy one building if possible (same rules as Fire)
        if (!candidates.isEmpty()) {
            GridCell target = candidates.get((int) (Math.random() * candidates.size()));
            BuildingType type = target.getOccupant().getType();
            int row = target.getRow();
            int col = target.getCol();
            target.getOccupant().applyRemovalEffect(state);
            target.clearOccupant();

            log.add("Event [Terrorist Attack]: destroyed " + type + " at (" + row + "," + col + ")");
        } else {
            log.add("Event [Terrorist Attack]: no buildings destroyed (all protected)");
        }

        // Always apply metrics penalties, casualties, and emergency cost
        state.updateBudget(-EMERGENCY_COST);
        state.updatePopulation(-CASUALTIES);
        state.updateIndices(JOBS_PENALTY, HEALTH_PENALTY, SAFETY_PENALTY);

        log.add("Event [Terrorist Attack]: emergency cost " + String.format("%.0f", EMERGENCY_COST)
                + ", casualties " + CASUALTIES
                + ", Safety " + SAFETY_PENALTY + ", Health " + HEALTH_PENALTY
                + ", Jobs " + JOBS_PENALTY);
        return log;
    }

    /**
     * Returns the list of grid cells eligible for destruction.
     * Same protection rules as FireEvent: roads never targeted,
     * last-of-kind critical buildings (PowerPlant, WaterTower, Residential) are protected.
     * Residential buildings are also protected if removing one would exceed the
     * MAX_POPULATION_PER_RESIDENTIAL ratio.
     */
    static List<GridCell> getBurnableCandidates(CityGrid grid, CityState state) {
        List<GridCell> candidates = new ArrayList<>();

        long powerPlantCount = grid.getOccupiedCells().stream()
                .filter(c -> c.getOccupant().getType() == BuildingType.POWER_PLANT).count();
        long waterTowerCount = grid.getOccupiedCells().stream()
                .filter(c -> c.getOccupant().getType() == BuildingType.WATER_TOWER).count();
        long residentialCount = grid.getOccupiedCells().stream()
                .filter(c -> c.getOccupant().getType() == BuildingType.RESIDENTIAL).count();

        // Check if removing a residential building would violate the population ratio
        boolean residentialProtected = false;
        if (residentialCount <= 1) {
            residentialProtected = true;
        } else {
            double ratioAfterRemoval = (double) state.getPopulation() / (residentialCount - 1);
            if (ratioAfterRemoval > SimulationEngine.MAX_POPULATION_PER_RESIDENTIAL) {
                residentialProtected = true;
            }
        }

        for (GridCell cell : grid.getOccupiedCells()) {
            BuildingType t = cell.getOccupant().getType();
            if (t == BuildingType.ROAD) continue;
            if (t == BuildingType.POWER_PLANT && powerPlantCount == 1) continue;
            if (t == BuildingType.WATER_TOWER && waterTowerCount == 1) continue;
            if (t == BuildingType.RESIDENTIAL && residentialProtected) continue;
            candidates.add(cell);
        }
        return candidates;
    }

    /**
     * Overload for backward compatibility (without CityState).
     * @deprecated Use {@link #getBurnableCandidates(CityGrid, CityState)} instead.
     */
    static List<GridCell> getBurnableCandidates(CityGrid grid) {
        List<GridCell> candidates = new ArrayList<>();

        long powerPlantCount = grid.getOccupiedCells().stream()
                .filter(c -> c.getOccupant().getType() == BuildingType.POWER_PLANT).count();
        long waterTowerCount = grid.getOccupiedCells().stream()
                .filter(c -> c.getOccupant().getType() == BuildingType.WATER_TOWER).count();
        long residentialCount = grid.getOccupiedCells().stream()
                .filter(c -> c.getOccupant().getType() == BuildingType.RESIDENTIAL).count();

        for (GridCell cell : grid.getOccupiedCells()) {
            BuildingType t = cell.getOccupant().getType();
            if (t == BuildingType.ROAD) continue;
            if (t == BuildingType.POWER_PLANT && powerPlantCount == 1) continue;
            if (t == BuildingType.WATER_TOWER && waterTowerCount == 1) continue;
            if (t == BuildingType.RESIDENTIAL && residentialCount == 1) continue;
            candidates.add(cell);
        }
        return candidates;
    }
}
