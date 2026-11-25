package citylogic.event;

import citylogic.domain.CityGrid;
import citylogic.domain.CityState;
import citylogic.domain.GridCell;
import citylogic.model.BuildingType;

import java.util.ArrayList;
import java.util.List;

/**
 * Random event: Fire (US-14).
 * Removes one occupied building from the grid (not roads) and reduces the budget
 * to represent emergency costs. The affected cell coordinates and building type
 * are recorded in the event log.
 */
public class FireEvent implements RandomEvent {

    private static final String NAME = "Fire";
    private static final double DEFAULT_PROBABILITY = 0.05;
    private static final double EMERGENCY_COST = 500.0;
    private static final double SAFETY_PENALTY = -3.0;
    private static final double HEALTH_PENALTY = -1.0;
    private static final int CASUALTIES = 2;

    private final double probability;

    public FireEvent() {
        this(DEFAULT_PROBABILITY);
    }

    public FireEvent(double probability) {
        this.probability = probability;
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public double getProbability() {
        return probability;
    }

    @Override
    public List<String> apply(CityState state, CityGrid grid) {
        List<String> log = new ArrayList<>();
        List<GridCell> candidates = AttackEvent.getBurnableCandidates(grid, state);

        if (candidates.isEmpty()) {
            log.add("Event [Fire]: no buildings to burn");
            return log;
        }

        // Pick a random building to burn
        GridCell target = candidates.get((int) (Math.random() * candidates.size()));
        BuildingType type = target.getOccupant().getType();
        int row = target.getRow();
        int col = target.getCol();

        target.getOccupant().applyRemovalEffect(state);
        target.clearOccupant();
        state.updateBudget(-EMERGENCY_COST);
        state.updatePopulation(-CASUALTIES);
        state.updateIndices(0, HEALTH_PENALTY, SAFETY_PENALTY);

        log.add("Event [Fire]: destroyed " + type + " at (" + row + "," + col
                + "), emergency cost " + EMERGENCY_COST + ", casualties " + CASUALTIES
                + ", Safety " + SAFETY_PENALTY + ", Health " + HEALTH_PENALTY);
        return log;
    }
}
